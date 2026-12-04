package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AirAlertStatus
import com.example.model.DEFAULT_WARNING_CHANNELS
import com.example.model.KYIV_ZONE
import com.example.model.WarningChannelConfig
import com.example.model.WarningFeedData
import com.example.model.WarningPost
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit

private val Context.warningsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "svitlo_warnings_prefs"
)

class WarningRepository(private val context: Context) {

    companion object {
        private const val USER_AGENT =
            "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"

        private val KEY_CHANNELS_JSON = stringPreferencesKey("warning_channels_json")
        private val KEY_WARNING_FEED_JSON = stringPreferencesKey("cached_warning_feed_json")

        fun normalizeTelegramUsername(rawInput: String): String {
            var cleaned = rawInput.trim()
            cleaned = cleaned.removePrefix("https://")
                .removePrefix("http://")
                .removePrefix("t.me/s/")
                .removePrefix("t.me/")
                .removePrefix("@")
                .substringBefore("?")
                .substringBefore("/")
                .trim()
            return cleaned.lowercase()
        }

        fun buildChannelUrl(username: String): String = "https://t.me/s/$username"
    }

    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    val channelsFlow: Flow<List<WarningChannelConfig>> = context.warningsDataStore.data.map { prefs ->
        val raw = prefs[KEY_CHANNELS_JSON]
        if (raw.isNullOrBlank()) {
            DEFAULT_WARNING_CHANNELS
        } else {
            decodeChannels(raw).ifEmpty { DEFAULT_WARNING_CHANNELS }
        }
    }

    val cachedWarningFeedFlow: Flow<WarningFeedData?> = context.warningsDataStore.data.map { prefs ->
        prefs[KEY_WARNING_FEED_JSON]?.let { decodeFeedData(it) }
    }

    suspend fun toggleChannelEnabled(username: String) {
        context.warningsDataStore.edit { prefs ->
            val current = prefs[KEY_CHANNELS_JSON]?.let { decodeChannels(it) }
                ?.ifEmpty { DEFAULT_WARNING_CHANNELS }
                ?: DEFAULT_WARNING_CHANNELS

            val updated = current.map { ch ->
                if (ch.username.equals(username, ignoreCase = true)) {
                    ch.copy(isEnabled = !ch.isEnabled)
                } else {
                    ch
                }
            }
            prefs[KEY_CHANNELS_JSON] = encodeChannels(updated)
        }
    }

    suspend fun addCustomChannel(rawUsername: String): Boolean {
        val normalized = normalizeTelegramUsername(rawUsername)
        if (normalized.isBlank() || !normalized.matches(Regex("^[a-z0-9_]{3,64}$"))) {
            return false
        }
        context.warningsDataStore.edit { prefs ->
            val current = prefs[KEY_CHANNELS_JSON]?.let { decodeChannels(it) }
                ?.ifEmpty { DEFAULT_WARNING_CHANNELS }
                ?: DEFAULT_WARNING_CHANNELS

            if (current.any { it.username.equals(normalized, ignoreCase = true) }) {
                val updated = current.map { ch ->
                    if (ch.username.equals(normalized, ignoreCase = true)) ch.copy(isEnabled = true) else ch
                }
                prefs[KEY_CHANNELS_JSON] = encodeChannels(updated)
            } else {
                val updated = current + WarningChannelConfig(
                    username = normalized,
                    displayName = "@$normalized",
                    isEnabled = true,
                    isDefault = false
                )
                prefs[KEY_CHANNELS_JSON] = encodeChannels(updated)
            }
        }
        return true
    }

    suspend fun removeCustomChannel(username: String) {
        context.warningsDataStore.edit { prefs ->
            val current = prefs[KEY_CHANNELS_JSON]?.let { decodeChannels(it) }
                ?.ifEmpty { DEFAULT_WARNING_CHANNELS }
                ?: DEFAULT_WARNING_CHANNELS

            val updated = current.filterNot { !it.isDefault && it.username.equals(username, ignoreCase = true) }
            prefs[KEY_CHANNELS_JSON] = encodeChannels(updated)
        }
    }

    suspend fun fetchAndCacheWarnings(): Result<WarningFeedData> = withContext(Dispatchers.IO) {
        runCatching {
            val channels = channelsFlow.first().filter { it.isEnabled }
            val nowKyiv = ZonedDateTime.now(KYIV_ZONE)

            val (sitrepResult, channelResults) = coroutineScope {
                val sitrepDeferred = async {
                    runCatching {
                        fetchPlainText(AlertsSitrepParser.ACTIVE_SITREP_URL)
                    }
                }
                val postsDeferred = channels.map { channel ->
                    async {
                        runCatching {
                            val html = fetchPlainText(buildChannelUrl(channel.username))
                            WarningHtmlParser.parseChannelPosts(
                                html = html,
                                channel = channel,
                                nowKyiv = nowKyiv
                            )
                        }
                    }
                }
                sitrepDeferred.await() to postsDeferred.awaitAll()
            }

            val anySucceeded = sitrepResult.isSuccess || channelResults.any { it.isSuccess }
            if (!anySucceeded) {
                throw sitrepResult.exceptionOrNull()
                    ?: channelResults.firstNotNullOfOrNull { it.exceptionOrNull() }
                    ?: IOException("Не вдалося завантажити дані тривог")
            }

            val sitrepMarkdown = sitrepResult.getOrNull()
            val status = if (sitrepMarkdown != null) {
                AlertsSitrepParser.parseCherkasyAlertStatus(sitrepMarkdown)
            } else {
                AirAlertStatus.Unknown
            }
            val targets = if (sitrepMarkdown != null) {
                AlertsSitrepParser.parseCherkasyTargets(sitrepMarkdown)
            } else {
                emptyList()
            }

            val mergedPosts = channelResults
                .flatMap { it.getOrDefault(emptyList()) }
                .sortedByDescending { it.publishedAtEpochMillis }

            val feed = WarningFeedData(
                airAlertStatus = status,
                posts = mergedPosts,
                sitrepMarkdown = sitrepMarkdown,
                targets = targets,
                fetchedAtMillis = System.currentTimeMillis()
            )

            context.warningsDataStore.edit { prefs ->
                prefs[KEY_WARNING_FEED_JSON] = encodeFeedData(feed)
            }
            feed
        }
    }

    suspend fun refreshSitrepOnly(): Result<WarningFeedData> = withContext(Dispatchers.IO) {
        runCatching {
            val sitrepMarkdown = fetchPlainText(AlertsSitrepParser.ACTIVE_SITREP_URL)
            val status = AlertsSitrepParser.parseCherkasyAlertStatus(sitrepMarkdown)
            val targets = AlertsSitrepParser.parseCherkasyTargets(sitrepMarkdown)
            val existing = cachedWarningFeedFlow.first()

            val updatedFeed = WarningFeedData(
                airAlertStatus = status,
                posts = existing?.posts.orEmpty(),
                sitrepMarkdown = sitrepMarkdown,
                targets = targets,
                fetchedAtMillis = System.currentTimeMillis()
            )

            context.warningsDataStore.edit { prefs ->
                prefs[KEY_WARNING_FEED_JSON] = encodeFeedData(updatedFeed)
            }
            updatedFeed
        }
    }

    private fun fetchPlainText(url: String): String {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", USER_AGENT)
            .header("Cache-Control", "no-cache")
            .header("Pragma", "no-cache")
            .header("Accept-Language", "uk-UA,uk;q=0.9,en-US;q=0.8")
            .build()

        httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IOException("HTTP ${response.code}")
            }
            return response.body?.string() ?: throw IOException("Порожня відповідь")
        }
    }

    private fun encodeChannels(channels: List<WarningChannelConfig>): String {
        return JSONArray().apply {
            channels.forEach { ch ->
                put(JSONObject().apply {
                    put("username", ch.username)
                    put("displayName", ch.displayName)
                    put("isEnabled", ch.isEnabled)
                    put("isDefault", ch.isDefault)
                })
            }
        }.toString()
    }

    private fun decodeChannels(json: String): List<WarningChannelConfig> {
        return runCatching {
            val arr = JSONArray(json)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val username = obj.optString("username").trim()
                    if (username.isBlank()) continue
                    add(
                        WarningChannelConfig(
                            username = username,
                            displayName = obj.optString("displayName", "@$username"),
                            isEnabled = obj.optBoolean("isEnabled", true),
                            isDefault = obj.optBoolean("isDefault", false)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun encodeFeedData(data: WarningFeedData): String {
        val statusObj = JSONObject().apply {
            when (val st = data.airAlertStatus) {
                is AirAlertStatus.Unknown -> put("level", "UNKNOWN")
                is AirAlertStatus.Green -> put("level", "GREEN")
                is AirAlertStatus.Yellow -> {
                    put("level", "YELLOW")
                    put("raions", st.raions ?: "")
                }
                is AirAlertStatus.Red -> {
                    put("level", "RED")
                    put("raions", st.raions ?: "")
                }
            }
        }
        val postsArr = JSONArray().apply {
            data.posts.forEach { post ->
                put(JSONObject().apply {
                    put("id", post.id)
                    put("username", post.channelUsername)
                    put("badge", post.channelBadge)
                    put("epoch", post.publishedAtEpochMillis)
                    put("display", post.publishedDisplayUk)
                    put("text", post.text)
                    put("relevant", post.isThreatRelevant)
                })
            }
        }
        return JSONObject().apply {
            put("status", statusObj)
            put("posts", postsArr)
            put("sitrepMarkdown", data.sitrepMarkdown ?: "")
            put("fetchedAtMillis", data.fetchedAtMillis)
        }.toString()
    }

    private fun decodeFeedData(json: String): WarningFeedData? {
        return runCatching {
            val root = JSONObject(json)
            val statusObj = root.optJSONObject("status")
            val status: AirAlertStatus = when (statusObj?.optString("level")) {
                "RED" -> {
                    val raions = statusObj.optString("raions").takeIf { it.isNotBlank() }
                    AirAlertStatus.Red(raions = raions)
                }
                "YELLOW" -> {
                    val raions = statusObj.optString("raions").takeIf { it.isNotBlank() }
                    AirAlertStatus.Yellow(raions = raions)
                }
                "GREEN" -> AirAlertStatus.Green
                else -> AirAlertStatus.Unknown
            }
            val postsArr = root.optJSONArray("posts") ?: JSONArray()
            val posts = buildList {
                for (i in 0 until postsArr.length()) {
                    val obj = postsArr.optJSONObject(i) ?: continue
                    add(
                        WarningPost(
                            id = obj.optString("id"),
                            channelUsername = obj.optString("username"),
                            channelBadge = obj.optString("badge"),
                            publishedAtEpochMillis = obj.optLong("epoch", 0L),
                            publishedDisplayUk = obj.optString("display"),
                            text = obj.optString("text"),
                            isThreatRelevant = obj.optBoolean("relevant", false)
                        )
                    )
                }
            }
            val sitrep = root.optString("sitrepMarkdown").takeIf { it.isNotBlank() }
            WarningFeedData(
                airAlertStatus = status,
                posts = posts,
                sitrepMarkdown = sitrep,
                targets = sitrep?.let { AlertsSitrepParser.parseCherkasyTargets(it) }.orEmpty(),
                fetchedAtMillis = root.optLong("fetchedAtMillis", 0L)
            )
        }.getOrNull()
    }
}
