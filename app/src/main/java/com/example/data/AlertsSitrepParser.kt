package com.example.data

import com.example.model.AirAlertStatus
import com.example.model.AirTargetTelemetry
import com.example.model.AirTargetType
import com.example.model.UKRAINIAN_LOCALE

object AlertsSitrepParser {

    const val ACTIVE_SITREP_URL = "https://api.alerts.in.ua/v3/alerts/active.md"

    private val SECTION_3_HEADER_REGEX = Regex("^##\\s*3\\.\\s*CURRENT\\s+WARNING\\s+STATUS\\b", RegexOption.IGNORE_CASE)
    private val SECTION_4_HEADER_REGEX = Regex("^##\\s*4\\.\\s*THREAT\\s+ACTIVITY\\b", RegexOption.IGNORE_CASE)
    private val ANY_H2_HEADER_REGEX = Regex("^##\\s+\\S+")
    private val RED_WORD_REGEX = Regex("(\\[red\\b|(?<![a-zа-яіїєґ])red(?![a-zа-яіїєґ]))", RegexOption.IGNORE_CASE)
    private val YELLOW_WORD_REGEX = Regex("(\\[yellow\\b|(?<![a-zа-яіїєґ])yellow(?![a-zа-яіїєґ]))", RegexOption.IGNORE_CASE)
    private val RAION_TOKEN_REGEX = Regex(
        "([А-ЯІЇЄҐа-яіїєґ'’-]+(?:ський|зький|цький)|[A-Za-z'’-]+(?:skyi|kyi))(?:\\s+(?:район|р-н|raion))?",
        RegexOption.IGNORE_CASE
    )

    private val TIME_REGEX = Regex("\\b([01]?\\d|2[0-3]):([0-5]\\d)\\b")
    private val SPEED_REGEX = Regex("(~?\\s*\\d{2,4}(?:\\s*[-–]\\s*\\d{2,4})?\\s*(?:км/год|km/h))", RegexOption.IGNORE_CASE)
    private val ALTITUDE_REGEX = Regex(
        "(?:висота|alt(?:itude)?|h)\\s*[:≈~]?\\s*(\\d+(?:[.,]\\d+)?\\s*(?:м|км|m|km))",
        RegexOption.IGNORE_CASE
    )
    private val DIRECTION_REGEX = Regex(
        "(?:курс(?:ом)?\\s*(?:на|до|у\\s+бік)?|напрям(?:ок|ку)?\\s*(?:на|до)?|вектор(?:\\s+руху)?|у\\s+бік|heading|towards)\\s*[:\\-–]?\\s*([^,|;()\\n]{2,48})",
        RegexOption.IGNORE_CASE
    )

    private val CLEARANCE_WORDS = listOf(
        "відбій", "загроза минула", "all clear", "cleared", "не зафіксовано", "чисто"
    )

    private val EXPLICIT_MISSILE_REGEX = Regex(
        "(?:ракет[аиуою]?|крилат|баліст|ballistic|missile|кінджал|kinzhal|калібр|kalibr|іскандер|iskander|циркон|х-101|х-59|х-55|х-22|х-69)",
        RegexOption.IGNORE_CASE
    )

    private val LOCATION_ALIASES: List<Pair<Regex, String>> = listOf(
        Regex("cherkaska\\s+oblast|черкаськ(?:а|ої|ій)\\s+област[ьі]?", RegexOption.IGNORE_CASE) to "Черкаська область",
        Regex("черкас(?:и|ах|ам)|cherkasy", RegexOption.IGNORE_CASE) to "Черкаси",
        Regex("умань|уман[іь]|уманськ|uman", RegexOption.IGNORE_CASE) to "Умань",
        Regex("сміла|сміли|смілу|смілі|смілянськ|smila", RegexOption.IGNORE_CASE) to "Сміла",
        Regex("канів|канева|каневу|канові|канівськ|kaniv", RegexOption.IGNORE_CASE) to "Канів",
        Regex("звенигородк|звенигородськ|zvenyhorod", RegexOption.IGNORE_CASE) to "Звенигородка",
        Regex("тальн|talne|taln", RegexOption.IGNORE_CASE) to "Тальне",
        Regex("золотонош|золотоніськ|zolotonosh", RegexOption.IGNORE_CASE) to "Золотоноша",
        Regex("шпол|shpola", RegexOption.IGNORE_CASE) to "Шпола",
        Regex("корсун|korsun", RegexOption.IGNORE_CASE) to "Корсунь-Шевченківський",
        Regex("городищ|horodyshch", RegexOption.IGNORE_CASE) to "Городище",
        Regex("жашків|жашкова|zhashkiv", RegexOption.IGNORE_CASE) to "Жашків",
        Regex("христинів|khrystyniv", RegexOption.IGNORE_CASE) to "Христинівка",
        Regex("монастирищ|monastyryshch", RegexOption.IGNORE_CASE) to "Монастирище",
        Regex("кам['’]?янк|kamiank", RegexOption.IGNORE_CASE) to "Кам'янка",
        Regex("чигирин|chyhyryn", RegexOption.IGNORE_CASE) to "Чигирин",
        Regex("чорноба|chornoba", RegexOption.IGNORE_CASE) to "Чорнобай",
        Regex("драбів|drabiv", RegexOption.IGNORE_CASE) to "Драбів",
        Regex("лисянк|lysiank", RegexOption.IGNORE_CASE) to "Лисянка",
        Regex("маньків|mankiv", RegexOption.IGNORE_CASE) to "Маньківка",
        Regex("багачев|ватутін|bahachev|vatutin", RegexOption.IGNORE_CASE) to "Багачеве"
    )

    private val EN_TO_UK_RAION_MAP = mapOf(
        "cherkaskyi" to "Черкаський",
        "cherkasky" to "Черкаський",
        "umanskyi" to "Уманський",
        "umansky" to "Уманський",
        "zvenyhorodskyi" to "Звенигородський",
        "zvenyhorodsky" to "Звенигородський",
        "zolotoniskyi" to "Золотоніський",
        "zolotonisky" to "Золотоніський"
    )

    fun parseCherkasyAlertStatus(markdown: String): AirAlertStatus {
        if (markdown.isBlank()) return AirAlertStatus.Unknown

        val sectionLines = extractWarningStatusSectionLines(markdown)
            ?: return AirAlertStatus.Unknown

        val cherkasyLines = sectionLines.filter { line ->
            val trimmed = line.trim()
            val lower = trimmed.lowercase(UKRAINIAN_LOCALE)
            trimmed.startsWith("**Cherkaska oblast", ignoreCase = true) ||
                lower.contains("cherkaska oblast (черкаська область)") ||
                lower.contains("cherkaska") ||
                lower.contains("черкаська область") ||
                lower.contains("черкаськ")
        }

        if (cherkasyLines.isEmpty()) {
            return AirAlertStatus.Green
        }

        val combined = cherkasyLines.joinToString(" ")
        val raions = extractRaions(combined)

        return when {
            combined.contains("[red", ignoreCase = true) ||
                RED_WORD_REGEX.containsMatchIn(combined) ||
                combined.contains("🔴") -> {
                AirAlertStatus.Red(raions = raions)
            }
            combined.contains("[yellow", ignoreCase = true) ||
                YELLOW_WORD_REGEX.containsMatchIn(combined) ||
                combined.contains("🟡") -> {
                AirAlertStatus.Yellow(raions = raions)
            }
            else -> AirAlertStatus.Green
        }
    }

    fun parseCherkasyTargets(markdown: String): List<AirTargetTelemetry> {
        if (markdown.isBlank()) return emptyList()

        // Completely ignore Section 1 (SITUATION) and Section 2 (KEY DATA):
        // parse targets strictly from Section 4 (THREAT ACTIVITY).
        val threatLines = extractThreatActivitySectionLines(markdown) ?: return emptyList()
        val isCherkasyRedInSection3 = parseCherkasyAlertStatus(markdown) is AirAlertStatus.Red

        val results = mutableListOf<AirTargetTelemetry>()
        val seenSummaries = mutableSetOf<String>()

        for (rawLine in threatLines) {
            val line = rawLine.trim()
            if (line.isEmpty() || line.startsWith("#") || line.startsWith("---")) continue

            val lower = line.lowercase(UKRAINIAN_LOCALE)
            if (CLEARANCE_WORDS.any { lower.contains(it) }) continue

            val matchedLocations = LOCATION_ALIASES
                .filter { (regex, _) -> regex.containsMatchIn(line) }
                .map { it.second }
                .distinct()
            if (matchedLocations.isEmpty()) continue

            val detectedType = detectTargetType(
                lower = lower,
                allowMissile = isCherkasyRedInSection3 || EXPLICIT_MISSILE_REGEX.containsMatchIn(lower)
            ) ?: continue

            val cleanedSummary = line
                .removePrefix("-")
                .removePrefix("*")
                .removePrefix("•")
                .trim()
            if (!seenSummaries.add(cleanedSummary.lowercase(UKRAINIAN_LOCALE))) continue

            val timeUk = TIME_REGEX.find(line)?.value ?: "Зараз"
            val speedUk = SPEED_REGEX.find(line)?.groupValues?.get(1)?.trim()?.let { rawSpeed ->
                rawSpeed.replace("km/h", "км/год", ignoreCase = true)
                    .let { if (it.startsWith("~")) it else "~$it" }
            } ?: detectedType.defaultSpeedUk

            val rawDirection = DIRECTION_REGEX.find(line)?.groupValues?.get(1)?.trim()
                ?.trimEnd('.', ',', ';')
            val primaryLocation = matchedLocations.firstOrNull { it != "Черкаська область" }
                ?: matchedLocations.first()
            val directionUk = if (!rawDirection.isNullOrBlank()) {
                "Курс: $rawDirection"
            } else {
                "Напрямок: $primaryLocation"
            }

            val altitude = ALTITUDE_REGEX.find(line)?.groupValues?.get(1)?.trim()?.let { rawAlt ->
                rawAlt.replace("km", "км", ignoreCase = true)
                    .replace("m", "м", ignoreCase = true)
            }
            val locationLabel = matchedLocations.joinToString(", ")
            val regionAndAltitudeUk = if (altitude != null) {
                "$locationLabel • висота ~$altitude"
            } else {
                locationLabel
            }

            results.add(
                AirTargetTelemetry(
                    id = "target_${results.size}_${cleanedSummary.hashCode()}",
                    type = detectedType,
                    directionUk = directionUk,
                    speedUk = speedUk,
                    regionAndAltitudeUk = regionAndAltitudeUk,
                    timeUk = timeUk,
                    summary = cleanedSummary
                )
            )
        }

        return results
    }

    private fun detectTargetType(
        lower: String,
        allowMissile: Boolean
    ): AirTargetType? {
        return when {
            lower.contains("реактивн") ||
                lower.contains("jet uav") ||
                lower.contains("jet shahed") ||
                lower.contains("герань-3") -> AirTargetType.JET_UAV

            lower.contains("каб") ||
                lower.contains("kab") ||
                lower.contains("умпб") ||
                lower.contains("umpb") ||
                lower.contains("guided bomb") ||
                lower.contains("авіабомб") -> AirTargetType.KAB

            allowMissile && EXPLICIT_MISSILE_REGEX.containsMatchIn(lower) -> AirTargetType.MISSILE

            lower.contains("бпла") ||
                lower.contains("шахед") ||
                lower.contains("shahed") ||
                lower.contains("герань") ||
                lower.contains("geran") ||
                lower.contains("uav") ||
                lower.contains("drone") ||
                lower.contains("дрон") -> AirTargetType.SHAHEED_UAV

            else -> null
        }
    }

    internal fun extractWarningStatusSectionLines(markdown: String): List<String>? {
        return extractSectionLines(markdown) { trimmed ->
            SECTION_3_HEADER_REGEX.containsMatchIn(trimmed) ||
                trimmed.contains("CURRENT WARNING STATUS", ignoreCase = true)
        }
    }

    internal fun extractThreatActivitySectionLines(markdown: String): List<String>? {
        return extractSectionLines(markdown) { trimmed ->
            SECTION_4_HEADER_REGEX.containsMatchIn(trimmed) ||
                trimmed.contains("THREAT ACTIVITY", ignoreCase = true)
        }
    }

    private fun extractSectionLines(
        markdown: String,
        headerMatcher: (String) -> Boolean
    ): List<String>? {
        val lines = markdown.lines()
        val startIndex = lines.indexOfFirst { line -> headerMatcher(line.trim()) }
        if (startIndex < 0) return null

        val result = mutableListOf<String>()
        for (i in (startIndex + 1) until lines.size) {
            val trimmed = lines[i].trim()
            if (ANY_H2_HEADER_REGEX.containsMatchIn(trimmed)) break
            if (trimmed.isNotEmpty()) {
                result.add(trimmed)
            }
        }
        return result
    }

    internal fun extractRaions(lineText: String): String? {
        val found = linkedSetOf<String>()
        for (match in RAION_TOKEN_REGEX.findAll(lineText)) {
            val rawStem = match.groupValues[1].trim()
            val lowerStem = rawStem.lowercase(UKRAINIAN_LOCALE)
            if (lowerStem == "черкаська" || lowerStem == "cherkaska") continue

            val mapped = EN_TO_UK_RAION_MAP[lowerStem] ?: rawStem.replaceFirstChar {
                if (it.isLowerCase()) it.titlecase(UKRAINIAN_LOCALE) else it.toString()
            }
            found.add(mapped)
        }
        return found.takeIf { it.isNotEmpty() }?.joinToString(", ")
    }
}
