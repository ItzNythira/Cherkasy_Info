package com.example.data

import com.example.model.ALL_QUEUES
import com.example.model.ChannelPost
import com.example.model.DaySchedule
import com.example.model.EmergencyAlert
import com.example.model.GopAlert
import com.example.model.KYIV_ZONE
import com.example.model.OutageInterval
import com.example.model.ParsedChannelData
import com.example.model.UKRAINIAN_LOCALE
import org.jsoup.Jsoup
import org.jsoup.nodes.Element
import java.time.Duration
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

object TelegramHtmlParser {

    private val QUEUE_LINE_REGEX = Regex("^([1-6]\\.[12])(?:[:\\s\\-–—]+(.*))?$")
    private val LEADING_DECORATION_REGEX = Regex("^[\\s•▪⚡🔌*]+")
    private val INTERVAL_REGEX = Regex("(\\d{1,2}):(\\d{2})\\s*[-–—]\\s*(\\d{1,2}):(\\d{2})")
    private val MONTH_DATE_REGEX = Regex(
        "(\\d{1,2})\\s+(січня|січень|лютого|лютий|березня|березень|квітня|квітень|" +
            "травня|травень|червня|червень|липня|липень|серпня|серпень|" +
            "вересня|вересень|жовтня|жовтень|листопада|листопад|грудня|грудень)"
    )
    private val NUMERIC_DATE_REGEX = Regex("\\b(\\d{1,2})\\.(\\d{1,2})(?:\\.(\\d{2,4}))?\\b")
    private val GOP_MENTION_REGEX = Regex(
        "(?:^|[^\\p{L}\\p{N}_])гоп(?:$|[^\\p{L}\\p{N}_])|" +
            "графік[иа]?\\s+обмеження\\s+потужності|" +
            "обмеження\\s+електричної\\s+потужності"
    )
    private val GOP_ACTIVATION_REGEX = Regex(
        "будуть\\s+застосовані|" +
            "(?:^|[^\\p{L}\\p{N}_])застосовані(?:$|[^\\p{L}\\p{N}_])|" +
            "діятимуть|" +
            "введен[оя]|" +
            "застосуванн[яі]|" +
            "(?:^|[^\\p{L}\\p{N}_])діє(?:$|[^\\p{L}\\p{N}_])|" +
            "розпорядженн[яі]"
    )

    private val UKRAINIAN_MONTHS = mapOf(
        "січня" to 1, "січень" to 1,
        "лютого" to 2, "лютий" to 2,
        "березня" to 3, "березень" to 3,
        "квітня" to 4, "квітень" to 4,
        "травня" to 5, "травень" to 5,
        "червня" to 6, "червень" to 6,
        "липня" to 7, "липень" to 7,
        "серпня" to 8, "серпень" to 8,
        "вересня" to 9, "вересень" to 9,
        "жовтня" to 10, "жовтень" to 10,
        "листопада" to 11, "листопад" to 11,
        "грудня" to 12, "грудень" to 12
    )

    private val DISPLAY_DATE_FORMATTER = DateTimeFormatter.ofPattern("d MMMM", UKRAINIAN_LOCALE)
    private val POST_TIME_FORMATTER = DateTimeFormatter.ofPattern("d MMM, HH:mm", UKRAINIAN_LOCALE)
    private val TIME_ONLY_FORMATTER = DateTimeFormatter.ofPattern("HH:mm", Locale.US)

    private data class RawMessage(
        val id: String,
        val text: String,
        val publishedKyiv: ZonedDateTime?
    )

    fun parse(
        html: String,
        nowKyiv: ZonedDateTime = ZonedDateTime.now(KYIV_ZONE),
        fetchedAtMillis: Long = System.currentTimeMillis()
    ): ParsedChannelData {
        val doc = Jsoup.parse(html)
        val wraps = doc.select(".tgme_widget_message_wrap")
        // Iterate in reverse order (newest post at the bottom first)
        val rawMessages = wraps.asReversed().mapNotNull { wrap ->
            extractRawMessage(wrap)
        }

        val todayDate = nowKyiv.toLocalDate()
        val tomorrowDate = todayDate.plusDays(1)

        var todaySchedule: DaySchedule? = null
        var tomorrowSchedule: DaySchedule? = null

        for (msg in rawMessages) {
            if (todaySchedule != null && tomorrowSchedule != null) break

            val parsedQueues = parseQueuesFromMessage(msg.text)
            if (parsedQueues.size < 6) continue

            val targetDate = detectTargetDate(
                text = msg.text,
                postTimeKyiv = msg.publishedKyiv,
                today = todayDate,
                tomorrow = tomorrowDate
            )

            val sourceTimeIso = msg.publishedKyiv?.toOffsetDateTime()?.toString().orEmpty()
            val headerLine = msg.text.lines()
                .firstOrNull { it.isNotBlank() }
                ?.take(120)
                .orEmpty()

            when (targetDate) {
                tomorrowDate -> {
                    if (tomorrowSchedule == null) {
                        tomorrowSchedule = DaySchedule(
                            dateIso = tomorrowDate.toString(),
                            displayDateUk = formatDisplayDate(tomorrowDate),
                            queues = normalizeAllQueues(parsedQueues),
                            sourcePostTimeIso = sourceTimeIso,
                            rawHeader = headerLine
                        )
                    }
                }
                todayDate -> {
                    if (todaySchedule == null) {
                        todaySchedule = DaySchedule(
                            dateIso = todayDate.toString(),
                            displayDateUk = formatDisplayDate(todayDate),
                            queues = normalizeAllQueues(parsedQueues),
                            sourcePostTimeIso = sourceTimeIso,
                            rawHeader = headerLine
                        )
                    }
                }
                null -> {
                    // Fallback: if no date was explicitly parsed in text, only assign to today
                    // if the message itself was published today and todaySchedule is still missing
                    val publishedDate = msg.publishedKyiv?.toLocalDate()
                    if (publishedDate == todayDate && todaySchedule == null) {
                        todaySchedule = DaySchedule(
                            dateIso = todayDate.toString(),
                            displayDateUk = formatDisplayDate(todayDate),
                            queues = normalizeAllQueues(parsedQueues),
                            sourcePostTimeIso = sourceTimeIso,
                            rawHeader = headerLine
                        )
                    }
                }
            }
        }

        val emergencyAlert = detectEmergencyAlert(rawMessages, nowKyiv)
        val gopAlert = detectGopAlert(rawMessages, nowKyiv)

        val latestPosts = rawMessages
            .take(10)
            .map { msg ->
                ChannelPost(
                    id = msg.id,
                    publishedAtIso = msg.publishedKyiv?.toOffsetDateTime()?.toString().orEmpty(),
                    publishedDisplayUk = formatPostTimestamp(msg.publishedKyiv, todayDate),
                    text = msg.text,
                    isEmergencyNotice = isEmergencyMention(msg.text)
                )
            }

        return ParsedChannelData(
            todaySchedule = todaySchedule,
            tomorrowSchedule = tomorrowSchedule,
            emergencyAlert = emergencyAlert,
            latestPosts = latestPosts,
            fetchedAtMillis = fetchedAtMillis,
            gopAlert = gopAlert
        )
    }

    private fun extractRawMessage(wrap: Element): RawMessage? {
        val textElement = wrap.selectFirst(".tgme_widget_message_text") ?: return null
        val text = extractTextPreservingLineBreaks(textElement)
        if (text.isBlank()) return null

        val messageNode = wrap.selectFirst(".tgme_widget_message")
        val postId = messageNode?.attr("data-post")?.takeIf { it.isNotBlank() }
            ?: text.hashCode().toString()

        val datetimeAttr = wrap.selectFirst("time[datetime]")?.attr("datetime").orEmpty()
        val publishedKyiv = parseKyivTimestamp(datetimeAttr)

        return RawMessage(
            id = postId,
            text = text,
            publishedKyiv = publishedKyiv
        )
    }

    internal fun extractTextPreservingLineBreaks(textElement: Element): String {
        val clone = textElement.clone()
        // Convert <br> tags to newline sentinels BEFORE text extraction so queue lines never merge
        clone.select("br").after(" \uE000 ")
        clone.select("p").after(" \uE000 ")
        val raw = clone.text()
        return raw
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

    internal fun parseQueuesFromMessage(text: String): Map<String, List<OutageInterval>> {
        val result = linkedMapOf<String, List<OutageInterval>>()
        for (rawLine in text.lines()) {
            val cleanedLine = rawLine
                .replace(LEADING_DECORATION_REGEX, "")
                .trim()
            if (cleanedLine.isEmpty()) continue

            val match = QUEUE_LINE_REGEX.matchEntire(cleanedLine) ?: continue
            val queueId = match.groupValues[1]
            val tail = match.groupValues[2]

            val intervals = parseIntervals(tail)
            val existing = result[queueId].orEmpty()
            result[queueId] = mergeIntervals(existing + intervals)
        }
        return result
    }

    internal fun parseIntervals(text: String): List<OutageInterval> {
        if (text.isBlank()) return emptyList()
        val parsed = mutableListOf<OutageInterval>()
        for (m in INTERVAL_REGEX.findAll(text)) {
            val startHour = m.groupValues[1].toIntOrNull() ?: continue
            val startMin = m.groupValues[2].toIntOrNull() ?: continue
            val endHour = m.groupValues[3].toIntOrNull() ?: continue
            val endMin = m.groupValues[4].toIntOrNull() ?: continue

            if (startHour !in 0..23 || startMin !in 0..59) continue
            if (endHour !in 0..24 || endMin !in 0..59) continue
            if (endHour == 24 && endMin > 0) continue

            val startTotal = startHour * 60 + startMin
            val rawEndTotal = endHour * 60 + endMin
            val endTotal = when {
                endHour == 24 && endMin == 0 -> 1440
                rawEndTotal == 0 && startTotal > 0 -> 1440
                else -> rawEndTotal
            }

            if (startTotal in 0..1439 && endTotal in 1..1440 && startTotal < endTotal) {
                parsed.add(OutageInterval(startTotal, endTotal))
            }
        }
        return mergeIntervals(parsed)
    }

    private fun mergeIntervals(intervals: List<OutageInterval>): List<OutageInterval> {
        if (intervals.isEmpty()) return emptyList()
        val sorted = intervals.sortedWith(compareBy({ it.startMinute }, { it.endMinute }))
        val merged = mutableListOf<OutageInterval>()
        for (item in sorted) {
            val last = merged.lastOrNull()
            if (last == null || item.startMinute > last.endMinute) {
                merged.add(item)
            } else {
                merged[merged.lastIndex] = OutageInterval(
                    startMinute = last.startMinute,
                    endMinute = maxOf(last.endMinute, item.endMinute)
                )
            }
        }
        return merged
    }

    private fun normalizeAllQueues(parsed: Map<String, List<OutageInterval>>): Map<String, List<OutageInterval>> {
        val normalized = linkedMapOf<String, List<OutageInterval>>()
        for (queue in ALL_QUEUES) {
            normalized[queue] = parsed[queue].orEmpty()
        }
        return normalized
    }

    internal fun detectTargetDate(
        text: String,
        postTimeKyiv: ZonedDateTime?,
        today: LocalDate,
        tomorrow: LocalDate
    ): LocalDate? {
        // Inspect lines before the first queue line (post header)
        val lines = text.lines()
        val firstQueueIdx = lines.indexOfFirst { line ->
            val cleaned = line.replace(LEADING_DECORATION_REGEX, "").trim()
            QUEUE_LINE_REGEX.matches(cleaned)
        }
        val headerText = if (firstQueueIdx > 0) {
            lines.take(firstQueueIdx).joinToString(" ")
        } else {
            lines.take(5).joinToString(" ")
        }.lowercase(UKRAINIAN_LOCALE)

        // 1. Check Ukrainian month names ("30 листопада", "1 грудня", etc.)
        val monthMatch = MONTH_DATE_REGEX.find(headerText)
        if (monthMatch != null) {
            val day = monthMatch.groupValues[1].toIntOrNull()
            val month = UKRAINIAN_MONTHS[monthMatch.groupValues[2]]
            if (day != null && month != null) {
                val resolved = resolveClosestDate(day, month, today)
                if (resolved == today || resolved == tomorrow) return resolved
                if (resolved != null) return resolved
            }
        }

        // 2. Check numeric dates ("30.11", "01.12.2026")
        val numericMatch = NUMERIC_DATE_REGEX.find(headerText)
        if (numericMatch != null) {
            val day = numericMatch.groupValues[1].toIntOrNull()
            val month = numericMatch.groupValues[2].toIntOrNull()
            if (day != null && month != null && month in 1..12 && day in 1..31) {
                val resolved = resolveClosestDate(day, month, today)
                if (resolved == today || resolved == tomorrow) return resolved
                if (resolved != null) return resolved
            }
        }

        // 3. Check explicit Ukrainian keywords
        if (headerText.contains("на завтра") || headerText.contains("завтра")) {
            return tomorrow
        }
        if (headerText.contains("на сьогодні") || headerText.contains("сьогодні")) {
            return today
        }

        // Fallback to post date if it's from today
        return if (postTimeKyiv?.toLocalDate() == today) today else null
    }

    private fun resolveClosestDate(day: Int, month: Int, referenceDate: LocalDate): LocalDate? {
        val candidateYears = listOf(referenceDate.year - 1, referenceDate.year, referenceDate.year + 1)
        val candidates = candidateYears.mapNotNull { year ->
            runCatching { LocalDate.of(year, month, day) }.getOrNull()
        }
        return candidates.minByOrNull { candidate ->
            kotlin.math.abs(Duration.between(referenceDate.atStartOfDay(), candidate.atStartOfDay()).toDays())
        }
    }

    private fun detectEmergencyAlert(
        rawMessagesNewestFirst: List<RawMessage>,
        nowKyiv: ZonedDateTime
    ): EmergencyAlert? {
        val today = nowKyiv.toLocalDate()
        // Inspect the newest 5 messages (if timestamps exist, limit to last 18 hours)
        for (msg in rawMessagesNewestFirst.take(5)) {
            val msgTime = msg.publishedKyiv
            if (msgTime != null) {
                val hoursAgo = Duration.between(msgTime, nowKyiv).toHours()
                if (hoursAgo > 18) continue
            }

            if (!isEmergencyMention(msg.text)) continue

            val lower = msg.text.lowercase(UKRAINIAN_LOCALE)
            val isCancellation = lower.contains("скасован") ||
                lower.contains("відмінен") ||
                lower.contains("знято") ||
                lower.contains("діють лише гпв") ||
                lower.contains("повернулися до гпв")

            if (isCancellation) {
                // Newest ГАВ notice says emergency outage was cancelled -> no active alert
                return null
            }

            val title = when {
                lower.contains("сгав") || lower.contains("спеціальн") ->
                    "Спеціальні графіки аварійних відключень (СГАВ)"
                else ->
                    "Застосовано графіки аварійних відключень (ГАВ)"
            }

            val excerpt = msg.text.lines()
                .filter { it.isNotBlank() }
                .take(3)
                .joinToString(" ")
                .take(220)

            return EmergencyAlert(
                isActive = true,
                title = title,
                message = excerpt,
                publishedDisplayUk = formatPostTimestamp(msg.publishedKyiv, today),
                postId = msg.id
            )
        }
        return null
    }

    private fun isEmergencyMention(text: String): Boolean {
        val lower = text.lowercase(UKRAINIAN_LOCALE)
        return Regex("\\b(гав|сгав)\\b").containsMatchIn(lower) ||
            lower.contains("графіки аварійних відключень") ||
            lower.contains("графік аварійних відключень") ||
            lower.contains("аварійних відключень") ||
            lower.contains("аварійні відключення") ||
            lower.contains("спеціальні графіки")
    }

    private fun detectGopAlert(
        rawMessagesNewestFirst: List<RawMessage>,
        nowKyiv: ZonedDateTime
    ): GopAlert? {
        return try {
            val today = nowKyiv.toLocalDate()
            for (msg in rawMessagesNewestFirst) {
                val lower = msg.text.lowercase(UKRAINIAN_LOCALE)
                val hasGopKeyword = GOP_MENTION_REGEX.containsMatchIn(lower)
                if (!hasGopKeyword) continue

                val hasActivationKeyword = GOP_ACTIVATION_REGEX.containsMatchIn(lower)
                if (!hasActivationKeyword) continue

                val targetDate = extractGopTargetDate(
                    lowerText = lower,
                    postTimeKyiv = msg.publishedKyiv,
                    nowKyiv = nowKyiv
                ) ?: today

                val timestampIso = msg.publishedKyiv
                    ?.toOffsetDateTime()
                    ?.toString()
                    ?.takeIf { it.isNotBlank() }
                    ?: nowKyiv.toOffsetDateTime().toString()

                return GopAlert(
                    isActive = true,
                    text = msg.text,
                    timestampIso = timestampIso,
                    targetDateIso = targetDate.toString(),
                    isDismissed = false
                )
            }
            null
        } catch (_: Throwable) {
            null
        }
    }

    private fun extractGopTargetDate(
        lowerText: String,
        postTimeKyiv: ZonedDateTime?,
        nowKyiv: ZonedDateTime
    ): LocalDate? {
        val today = nowKyiv.toLocalDate()
        val monthMatch = MONTH_DATE_REGEX.find(lowerText)
        if (monthMatch != null) {
            val day = monthMatch.groupValues[1].toIntOrNull()
            val month = UKRAINIAN_MONTHS[monthMatch.groupValues[2]]
            if (day != null && month != null) {
                val resolved = resolveClosestDate(day, month, today)
                if (resolved != null) return resolved
            }
        }
        return postTimeKyiv?.toLocalDate() ?: today
    }

    private fun formatDisplayDate(date: LocalDate): String =
        date.format(DISPLAY_DATE_FORMATTER)

    private fun formatPostTimestamp(postTimeKyiv: ZonedDateTime?, today: LocalDate): String {
        if (postTimeKyiv == null) return ""
        return if (postTimeKyiv.toLocalDate() == today) {
            "Сьогодні о ${postTimeKyiv.format(TIME_ONLY_FORMATTER)}"
        } else {
            postTimeKyiv.format(POST_TIME_FORMATTER)
        }
    }
}
