package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.ALL_QUEUES
import com.example.model.ChannelPost
import com.example.model.DaySchedule
import com.example.model.EmergencyAlert
import com.example.model.GopAlert
import com.example.model.KYIV_ZONE
import com.example.model.OutageInterval
import com.example.model.ParsedChannelData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.time.OffsetDateTime
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit

private val Context.svitloDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "svitlo_cherkasy_prefs"
)

class PowerRepository(private val context: Context) {

    companion object {
        const val CHANNEL_URL = "https://t.me/s/pat_cherkasyoblenergo"
        const val CHANNEL_FALLBACK_GPV_URL = "https://t.me/s/pat_cherkasyoblenergo?q=%D0%93%D0%9F%D0%92"
        const val FIND_QUEUE_URL = "https://www.cherkasyoblenergo.com/off"

        private const val USER_AGENT =
            "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"

        private val KEY_SELECTED_QUEUES = stringSetPreferencesKey("selected_queues")
        private val KEY_CACHED_DATA_JSON = stringPreferencesKey("cached_channel_data_json")
        private val KEY_DISMISSED_ALERT_ID = stringPreferencesKey("dismissed_emergency_post_id")
        private val KEY_GOP_ALERT_JSON = stringPreferencesKey("gop_alert_json")

        internal fun mergeGopAlert(existing: GopAlert?, incoming: GopAlert?): GopAlert? {
            if (incoming == null) return existing
            if (existing == null) return incoming

            val cmp = compareTimestamps(incoming.timestampIso, existing.timestampIso)
            return when {
                cmp > 0 -> incoming.copy(isDismissed = false)
                cmp == 0 -> incoming.copy(isDismissed = existing.isDismissed)
                else -> existing
            }
        }

        private fun compareTimestamps(firstIso: String, secondIso: String): Int {
            val firstInstant = runCatching { OffsetDateTime.parse(firstIso).toInstant() }.getOrNull()
            val secondInstant = runCatching { OffsetDateTime.parse(secondIso).toInstant() }.getOrNull()
            return if (firstInstant != null && secondInstant != null) {
                firstInstant.compareTo(secondInstant)
            } else {
                firstIso.compareTo(secondIso)
            }
        }
    }

    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    val selectedQueuesFlow: Flow<Set<String>> = context.svitloDataStore.data.map { prefs ->
        val saved = prefs[KEY_SELECTED_QUEUES]
        if (saved == null) {
            setOf("1.1")
        } else {
            saved.filter { it in ALL_QUEUES }.toSet()
        }
    }

    val cachedChannelDataFlow: Flow<ParsedChannelData?> = context.svitloDataStore.data.map { prefs ->
        prefs[KEY_CACHED_DATA_JSON]?.let { decodeChannelData(it) }
    }

    val dismissedEmergencyIdFlow: Flow<String?> = context.svitloDataStore.data.map { prefs ->
        prefs[KEY_DISMISSED_ALERT_ID]
    }

    val gopAlertFlow: Flow<GopAlert?> = context.svitloDataStore.data.map { prefs ->
        prefs[KEY_GOP_ALERT_JSON]?.let { decodeGopAlertJson(it) }
    }

    suspend fun saveSelectedQueues(queues: Set<String>) {
        context.svitloDataStore.edit { prefs ->
            prefs[KEY_SELECTED_QUEUES] = queues
        }
    }

    suspend fun toggleQueue(queue: String) {
        if (queue !in ALL_QUEUES) return
        context.svitloDataStore.edit { prefs ->
            val current = prefs[KEY_SELECTED_QUEUES] ?: setOf("1.1")
            val updated = if (queue in current) current - queue else current + queue
            prefs[KEY_SELECTED_QUEUES] = updated
        }
    }

    suspend fun dismissEmergencyAlert(postId: String) {
        context.svitloDataStore.edit { prefs ->
            prefs[KEY_DISMISSED_ALERT_ID] = postId
        }
    }

    suspend fun dismissGopAlert() {
        context.svitloDataStore.edit { prefs ->
            val current = prefs[KEY_GOP_ALERT_JSON]?.let { decodeGopAlertJson(it) } ?: return@edit
            prefs[KEY_GOP_ALERT_JSON] = encodeGopAlert(current.copy(isDismissed = true)).toString()
        }
    }

    suspend fun fetchAndCacheLatest(): Result<ParsedChannelData> = withContext(Dispatchers.IO) {
        runCatching {
            val nowKyiv = ZonedDateTime.now(KYIV_ZONE)
            val primaryHtml = fetchHtml(CHANNEL_URL)
            val primaryParsed = TelegramHtmlParser.parse(primaryHtml, nowKyiv = nowKyiv)

            val combinedParsed = if (primaryParsed.todaySchedule == null && primaryParsed.tomorrowSchedule == null) {
                val fallbackHtml = fetchHtml(CHANNEL_FALLBACK_GPV_URL)
                val fallbackParsed = TelegramHtmlParser.parse(fallbackHtml, nowKyiv = nowKyiv)
                primaryParsed.copy(
                    todaySchedule = fallbackParsed.todaySchedule,
                    tomorrowSchedule = fallbackParsed.tomorrowSchedule
                )
            } else {
                primaryParsed
            }

            var resolvedParsed = combinedParsed
            context.svitloDataStore.edit { prefs ->
                val existingGop = prefs[KEY_GOP_ALERT_JSON]?.let { decodeGopAlertJson(it) }
                val mergedGop = mergeGopAlert(existingGop, combinedParsed.gopAlert)
                if (mergedGop != null) {
                    prefs[KEY_GOP_ALERT_JSON] = encodeGopAlert(mergedGop).toString()
                }
                resolvedParsed = combinedParsed.copy(gopAlert = mergedGop)
                prefs[KEY_CACHED_DATA_JSON] = encodeChannelData(resolvedParsed)
            }
            resolvedParsed
        }
    }

    private fun fetchHtml(url: String): String {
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
            return response.body?.string() ?: throw IOException("Порожня відповідь сервера")
        }
    }

    private fun encodeChannelData(data: ParsedChannelData): String {
        return JSONObject().apply {
            put("fetchedAtMillis", data.fetchedAtMillis)
            put("todaySchedule", data.todaySchedule?.let { encodeDaySchedule(it) } ?: JSONObject.NULL)
            put("tomorrowSchedule", data.tomorrowSchedule?.let { encodeDaySchedule(it) } ?: JSONObject.NULL)
            put("emergencyAlert", data.emergencyAlert?.let { encodeEmergencyAlert(it) } ?: JSONObject.NULL)
            put("gopAlert", data.gopAlert?.let { encodeGopAlert(it) } ?: JSONObject.NULL)
            put("latestPosts", JSONArray().apply {
                data.latestPosts.forEach { put(encodePost(it)) }
            })
        }.toString()
    }

    private fun encodeDaySchedule(schedule: DaySchedule): JSONObject {
        val queuesJson = JSONObject()
        schedule.queues.forEach { (queue, intervals) ->
            val arr = JSONArray()
            intervals.forEach { interval ->
                arr.put(JSONObject().apply {
                    put("s", interval.startMinute)
                    put("e", interval.endMinute)
                })
            }
            queuesJson.put(queue, arr)
        }
        return JSONObject().apply {
            put("dateIso", schedule.dateIso)
            put("displayDateUk", schedule.displayDateUk)
            put("queues", queuesJson)
            put("sourcePostTimeIso", schedule.sourcePostTimeIso)
            put("rawHeader", schedule.rawHeader)
        }
    }

    private fun encodeEmergencyAlert(alert: EmergencyAlert): JSONObject {
        return JSONObject().apply {
            put("isActive", alert.isActive)
            put("title", alert.title)
            put("message", alert.message)
            put("publishedDisplayUk", alert.publishedDisplayUk)
            put("postId", alert.postId)
        }
    }

    private fun encodeGopAlert(alert: GopAlert): JSONObject {
        return JSONObject().apply {
            put("isActive", alert.isActive)
            put("text", alert.text)
            put("timestampIso", alert.timestampIso)
            put("targetDateIso", alert.targetDateIso)
            put("isDismissed", alert.isDismissed)
        }
    }

    private fun encodePost(post: ChannelPost): JSONObject {
        return JSONObject().apply {
            put("id", post.id)
            put("publishedAtIso", post.publishedAtIso)
            put("publishedDisplayUk", post.publishedDisplayUk)
            put("text", post.text)
            put("isEmergencyNotice", post.isEmergencyNotice)
        }
    }

    private fun decodeChannelData(jsonStr: String): ParsedChannelData? {
        return runCatching {
            val root = JSONObject(jsonStr)
            val fetchedAtMillis = root.optLong("fetchedAtMillis", 0L)
            val todaySchedule = root.optJSONObject("todaySchedule")?.let { decodeDaySchedule(it) }
            val tomorrowSchedule = root.optJSONObject("tomorrowSchedule")?.let { decodeDaySchedule(it) }
            val emergencyAlert = root.optJSONObject("emergencyAlert")?.let { decodeEmergencyAlert(it) }
            val gopAlert = root.optJSONObject("gopAlert")?.let { decodeGopAlert(it) }

            val postsArray = root.optJSONArray("latestPosts") ?: JSONArray()
            val posts = buildList {
                for (i in 0 until postsArray.length()) {
                    val obj = postsArray.optJSONObject(i) ?: continue
                    add(
                        ChannelPost(
                            id = obj.optString("id"),
                            publishedAtIso = obj.optString("publishedAtIso"),
                            publishedDisplayUk = obj.optString("publishedDisplayUk"),
                            text = obj.optString("text"),
                            isEmergencyNotice = obj.optBoolean("isEmergencyNotice", false)
                        )
                    )
                }
            }

            ParsedChannelData(
                todaySchedule = todaySchedule,
                tomorrowSchedule = tomorrowSchedule,
                emergencyAlert = emergencyAlert,
                latestPosts = posts,
                fetchedAtMillis = fetchedAtMillis,
                gopAlert = gopAlert
            )
        }.getOrNull()
    }

    private fun decodeDaySchedule(obj: JSONObject): DaySchedule {
        val queuesObj = obj.optJSONObject("queues") ?: JSONObject()
        val queues = linkedMapOf<String, List<OutageInterval>>()
        for (queue in ALL_QUEUES) {
            val arr = queuesObj.optJSONArray(queue)
            val intervals = if (arr != null) {
                buildList {
                    for (i in 0 until arr.length()) {
                        val item = arr.optJSONObject(i) ?: continue
                        val start = item.optInt("s", -1)
                        val end = item.optInt("e", -1)
                        if (start in 0..1439 && end in 1..1440 && start < end) {
                            add(OutageInterval(start, end))
                        }
                    }
                }
            } else {
                emptyList()
            }
            queues[queue] = intervals
        }
        return DaySchedule(
            dateIso = obj.optString("dateIso"),
            displayDateUk = obj.optString("displayDateUk"),
            queues = queues,
            sourcePostTimeIso = obj.optString("sourcePostTimeIso"),
            rawHeader = obj.optString("rawHeader")
        )
    }

    private fun decodeEmergencyAlert(obj: JSONObject): EmergencyAlert {
        return EmergencyAlert(
            isActive = obj.optBoolean("isActive", false),
            title = obj.optString("title"),
            message = obj.optString("message"),
            publishedDisplayUk = obj.optString("publishedDisplayUk"),
            postId = obj.optString("postId")
        )
    }

    private fun decodeGopAlertJson(jsonStr: String): GopAlert? {
        return runCatching { decodeGopAlert(JSONObject(jsonStr)) }.getOrNull()
    }

    private fun decodeGopAlert(obj: JSONObject): GopAlert? {
        return runCatching {
            val timestampIso = obj.optString("timestampIso")
            val targetDateIso = obj.optString("targetDateIso")
            if (timestampIso.isBlank() || targetDateIso.isBlank()) return null
            GopAlert(
                isActive = obj.optBoolean("isActive", false),
                text = obj.optString("text"),
                timestampIso = timestampIso,
                targetDateIso = targetDateIso,
                isDismissed = obj.optBoolean("isDismissed", false)
            )
        }.getOrNull()
    }
}
