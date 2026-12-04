package com.example.data

import com.example.model.KYIV_ZONE
import com.example.model.UKRAINIAN_LOCALE
import com.example.model.WarningChannelConfig
import com.example.model.WarningPost
import org.jsoup.Jsoup
import org.jsoup.nodes.Element
import java.time.OffsetDateTime
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

object WarningHtmlParser {

    private val POST_TIME_FORMATTER = DateTimeFormatter.ofPattern("d MMM, HH:mm", UKRAINIAN_LOCALE)
    private val TIME_ONLY_FORMATTER = DateTimeFormatter.ofPattern("HH:mm", Locale.US)

    private val RELEVANCE_REGEXES = listOf(
        Regex("(?<![а-яіїєґa-z])бпла(?![а-яіїєґa-z])"),
        Regex("шахед[а-яіїєґ]*"),
        Regex("дрон[а-яіїєґ]*"),
        Regex("ракет[а-яіїєґ]*"),
        Regex("балістик[а-яіїєґ]*"),
        Regex("пуск[а-яіїєґ]*"),
        Regex("(?<![а-яіїєґ])каб(и|ів|ами)?(?![а-яіїєґ])"),
        Regex("тривог[а-яіїєґ]*"),
        Regex("відб(ій|ою)"),
        Regex("загроз[а-яіїєґ]*"),
        Regex("вибух[а-яіїєґ]*"),
        Regex("(?<![а-яіїєґ])ппо(?![а-яіїєґ])"),
        Regex("(?<![а-яіїєґ])курс[а-яіїєґ]*"),
        Regex("черкас[а-яіїєґ]*"),
        Regex("уман[а-яіїєґ]*"),
        Regex("сміл[а-яіїєґ]*"),
        Regex("канів[а-яіїєґ]*"),
        Regex("золотонош[а-яіїєґ]*"),
        Regex("звенигород[а-яіїєґ]*"),
        Regex("шпол[а-яіїєґ]*"),
        Regex("корсун[а-яіїєґ]*"),
        Regex("чигирин[а-яіїєґ]*")
    )

    private data class RawChannelMessage(
        val id: String,
        val text: String,
        val publishedKyiv: ZonedDateTime?
    )

    fun parseChannelPosts(
        html: String,
        channel: WarningChannelConfig,
        nowKyiv: ZonedDateTime = ZonedDateTime.now(KYIV_ZONE),
        maxPosts: Int = 20
    ): List<WarningPost> {
        val today = nowKyiv.toLocalDate()
        return extractRawMessagesNewestFirst(html)
            .take(maxPosts)
            .map { msg ->
                val epochMillis = msg.publishedKyiv?.toInstant()?.toEpochMilli() ?: 0L
                WarningPost(
                    id = "${channel.username}_${msg.id}",
                    channelUsername = channel.username,
                    channelBadge = channel.displayName,
                    publishedAtEpochMillis = epochMillis,
                    publishedDisplayUk = formatPostTimestamp(msg.publishedKyiv, today),
                    text = msg.text,
                    isThreatRelevant = isThreatRelevant(msg.text)
                )
            }
    }

    internal fun isThreatRelevant(text: String): Boolean {
        val lower = text.lowercase(UKRAINIAN_LOCALE)
        return RELEVANCE_REGEXES.any { it.containsMatchIn(lower) }
    }

    private fun extractRawMessagesNewestFirst(html: String): List<RawChannelMessage> {
        val doc = Jsoup.parse(html)
        val wraps = doc.select(".tgme_widget_message_wrap")
        return wraps.asReversed().mapNotNull { wrap ->
            val textElement = wrap.selectFirst(".tgme_widget_message_text") ?: return@mapNotNull null
            val text = extractTextPreservingLineBreaks(textElement)
            if (text.isBlank()) return@mapNotNull null

            val postId = wrap.selectFirst(".tgme_widget_message")
                ?.attr("data-post")
                ?.takeIf { it.isNotBlank() }
                ?: text.hashCode().toString()

            val datetimeAttr = wrap.selectFirst("time[datetime]")?.attr("datetime").orEmpty()
            val publishedKyiv = parseKyivTimestamp(datetimeAttr)

            RawChannelMessage(
                id = postId,
                text = text,
                publishedKyiv = publishedKyiv
            )
        }
    }

    private fun extractTextPreservingLineBreaks(textElement: Element): String {
        val clone = textElement.clone()
        clone.select("br").after(" \uE000 ")
        clone.select("p").after(" \uE000 ")
        return clone.text()
            .replace("\uE000", "\n")
            .lines()
            .joinToString("\n") { line ->
                line.replace('\u00A0', ' ')
                    .replace(Regex("\\s+"), " ")
                    .trim()
            }
            .replace(Regex("\n{3,}"), "\n\n")
            .trim()
    }

    private fun parseKyivTimestamp(datetimeAttr: String): ZonedDateTime? {
        if (datetimeAttr.isBlank()) return null
        return runCatching {
            OffsetDateTime.parse(datetimeAttr).atZoneSameInstant(KYIV_ZONE)
        }.getOrNull()
    }

    private fun formatPostTimestamp(postTimeKyiv: ZonedDateTime?, today: java.time.LocalDate): String {
        if (postTimeKyiv == null) return ""
        return if (postTimeKyiv.toLocalDate() == today) {
            "Сьогодні о ${postTimeKyiv.format(TIME_ONLY_FORMATTER)}"
        } else {
            postTimeKyiv.format(POST_TIME_FORMATTER)
        }
    }
}
