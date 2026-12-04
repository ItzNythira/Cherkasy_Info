package com.example.model

data class WarningChannelConfig(
    val username: String,
    val displayName: String,
    val isEnabled: Boolean = true,
    val isDefault: Boolean = false
)

val DEFAULT_WARNING_CHANNELS: List<WarningChannelConfig> = listOf(
    WarningChannelConfig(
        username = "kpszsu",
        displayName = "@kpszsu",
        isEnabled = true,
        isDefault = true
    ),
    WarningChannelConfig(
        username = "truexacherkasi",
        displayName = "Труха Черкаси",
        isEnabled = true,
        isDefault = true
    ),
    WarningChannelConfig(
        username = "tvoi_cherkasy",
        displayName = "Твої Черкаси",
        isEnabled = true,
        isDefault = true
    ),
    WarningChannelConfig(
        username = "suspilnecherkasy",
        displayName = "Суспільне Черкаси",
        isEnabled = true,
        isDefault = true
    )
)

sealed interface AirAlertStatus {
    data object Unknown : AirAlertStatus

    data object Green : AirAlertStatus

    data class Yellow(
        val raions: String? = null
    ) : AirAlertStatus

    data class Red(
        val raions: String? = null
    ) : AirAlertStatus
}

data class WarningPost(
    val id: String,
    val channelUsername: String,
    val channelBadge: String,
    val publishedAtEpochMillis: Long,
    val publishedDisplayUk: String,
    val text: String,
    val isThreatRelevant: Boolean
)

enum class AirTargetType(val badgeUk: String, val defaultSpeedUk: String) {
    SHAHEED_UAV("БпЛА (Shahed)", "~185 км/год (орієнт.)"),
    JET_UAV("Реактивний БпЛА", "~450 км/год (орієнт.)"),
    MISSILE("Ракета", "~850 км/год (орієнт.)"),
    KAB("КАБ", "~650 км/год (орієнт.)")
}

data class AirTargetTelemetry(
    val id: String,
    val type: AirTargetType,
    val directionUk: String,
    val speedUk: String,
    val regionAndAltitudeUk: String,
    val timeUk: String,
    val summary: String
)

data class WarningFeedData(
    val airAlertStatus: AirAlertStatus,
    val posts: List<WarningPost>,
    val sitrepMarkdown: String? = null,
    val targets: List<AirTargetTelemetry> = emptyList(),
    val fetchedAtMillis: Long
)
