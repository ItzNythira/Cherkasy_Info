package com.example.data

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.ALL_QUEUES
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.extendedPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "svitlo_experience_prefs"
)

const val EXT_DEFAULT_POWER_ON_HEX = "#2E7D32"
const val EXT_DEFAULT_POWER_WARNING_HEX = "#E65100"
const val EXT_DEFAULT_POWER_OFF_HEX = "#D32F2F"
const val EXT_CUSTOM_PALETTE_ID = "custom"
const val MAX_QUEUE_ALIAS_LENGTH = 20

enum class MotionProfile(val labelUk: String, val descriptionUk: String) {
    M3_EXPRESSIVE(
        labelUk = "M3E",
        descriptionUk = "Фірмова м'яка пружина Material 3 Expressive"
    ),
    BOUNCY(
        labelUk = "Пружиниста",
        descriptionUk = "Більш жвавий та енергійний відскок"
    ),
    SMOOTH(
        labelUk = "Плавна",
        descriptionUk = "Спокійне згасання без відскоку"
    ),
    MINIMAL(
        labelUk = "Мінімальна",
        descriptionUk = "Миттєві переходи без хвилі та стиснення"
    )
}

enum class CardDensity(val labelUk: String) {
    RELAXED("Простора"),
    STANDARD("Стандарт"),
    COMPACT("Компакт")
}

enum class HapticLevel(val labelUk: String) {
    OFF("Вимк."),
    LIGHT("Легкий"),
    STRONG("Виразний")
}

@Immutable
data class PowerPalettePreset(
    val id: String,
    val labelUk: String,
    val onHex: String,
    val warningHex: String,
    val offHex: String
)

val CURATED_POWER_PALETTES: List<PowerPalettePreset> = listOf(
    PowerPalettePreset(
        id = "emerald",
        labelUk = "Смарагд",
        onHex = "#2E7D32",
        warningHex = "#E65100",
        offHex = "#D32F2F"
    ),
    PowerPalettePreset(
        id = "dnipro",
        labelUk = "Дніпро",
        onHex = "#0277BD",
        warningHex = "#F57C00",
        offHex = "#C2185B"
    ),
    PowerPalettePreset(
        id = "cossack",
        labelUk = "Козацький",
        onHex = "#00897B",
        warningHex = "#FFB300",
        offHex = "#AD1457"
    ),
    PowerPalettePreset(
        id = "neon",
        labelUk = "Неон",
        onHex = "#00E5FF",
        warningHex = "#FFC400",
        offHex = "#FF1744"
    ),
    PowerPalettePreset(
        id = "lavender",
        labelUk = "Лаванда",
        onHex = "#7E57C2",
        warningHex = "#FFA726",
        offHex = "#D81B60"
    ),
    PowerPalettePreset(
        id = "graphite",
        labelUk = "Графіт",
        onHex = "#455A64",
        warningHex = "#EF6C00",
        offHex = "#8E2424"
    )
)

@Immutable
data class PowerStatePalette(
    val container: Color,
    val containerEnd: Color,
    val onContainer: Color,
    val accent: Color,
    val onAccent: Color
)

@Immutable
data class ExtendedUiState(
    val motionProfile: MotionProfile = MotionProfile.M3_EXPRESSIVE,
    val activePaletteId: String = "emerald",
    val powerOnHex: String = EXT_DEFAULT_POWER_ON_HEX,
    val powerWarningHex: String = EXT_DEFAULT_POWER_WARNING_HEX,
    val powerOffHex: String = EXT_DEFAULT_POWER_OFF_HEX,
    val cardDensity: CardDensity = CardDensity.STANDARD,
    val hapticLevel: HapticLevel = HapticLevel.LIGHT,
    val queueAliases: Map<String, String> = emptyMap()
) {
    fun aliasFor(queue: String): String? =
        queueAliases[queue]?.trim()?.takeIf { it.isNotEmpty() }

    fun displayNameFor(queue: String): String {
        val alias = aliasFor(queue)
        return if (alias != null) "Черга $queue • $alias" else "Черга $queue"
    }

    fun shortLabelFor(queue: String): String {
        val alias = aliasFor(queue)
        return alias ?: queue
    }
}

fun sanitizeQueueAlias(raw: String): String {
    return raw.replace(Regex("\\s+"), " ")
        .trim()
        .take(MAX_QUEUE_ALIAS_LENGTH)
}

fun resolveStatePalette(
    hex: String,
    defaultHex: String,
    isDarkTheme: Boolean,
    defaultDarkContainer: Color,
    defaultDarkContainerEnd: Color,
    defaultDarkOnContainer: Color,
    defaultDarkAccent: Color,
    defaultLightContainer: Color,
    defaultLightContainerEnd: Color,
    defaultLightOnContainer: Color,
    defaultLightAccent: Color
): PowerStatePalette {
    if (hex.equals(defaultHex, ignoreCase = true)) {
        return if (isDarkTheme) {
            PowerStatePalette(
                container = defaultDarkContainer,
                containerEnd = defaultDarkContainerEnd,
                onContainer = defaultDarkOnContainer,
                accent = defaultDarkAccent,
                onAccent = contrastColorFor(defaultDarkAccent)
            )
        } else {
            PowerStatePalette(
                container = defaultLightContainer,
                containerEnd = defaultLightContainerEnd,
                onContainer = defaultLightOnContainer,
                accent = defaultLightAccent,
                onAccent = contrastColorFor(defaultLightAccent)
            )
        }
    }

    val parsed = parseHexColorOrNull(hex)
        ?: parseHexColorOrNull(defaultHex)
        ?: if (isDarkTheme) defaultDarkAccent else defaultLightAccent

    val effectiveAccent = when {
        isDarkTheme && parsed.luminance() < 0.14f -> lerp(parsed, Color.White, 0.40f)
        !isDarkTheme && parsed.luminance() > 0.72f -> lerp(parsed, Color(0xFF111318), 0.30f)
        else -> parsed
    }

    return if (isDarkTheme) {
        val baseContainer = if (parsed.luminance() < 0.12f) {
            parsed
        } else {
            lerp(Color(0xFF12151B), parsed, 0.28f)
        }
        PowerStatePalette(
            container = baseContainer,
            containerEnd = lerp(Color(0xFF12151B), parsed, 0.42f),
            onContainer = lerp(Color(0xFFFFFFFF), effectiveAccent, 0.16f),
            accent = effectiveAccent,
            onAccent = contrastColorFor(effectiveAccent)
        )
    } else {
        PowerStatePalette(
            container = lerp(Color(0xFFF6F8FC), parsed, 0.18f),
            containerEnd = lerp(Color(0xFFF6F8FC), parsed, 0.09f),
            onContainer = lerp(Color(0xFF111318), effectiveAccent, 0.26f),
            accent = effectiveAccent,
            onAccent = contrastColorFor(effectiveAccent)
        )
    }
}

fun resolveExtendedOnPalette(state: ExtendedUiState, isDarkTheme: Boolean): PowerStatePalette {
    return resolveStatePalette(
        hex = state.powerOnHex,
        defaultHex = EXT_DEFAULT_POWER_ON_HEX,
        isDarkTheme = isDarkTheme,
        defaultDarkContainer = Color(0xFF143D29),
        defaultDarkContainerEnd = Color(0xFF223C1E),
        defaultDarkOnContainer = Color(0xFFC8F7DC),
        defaultDarkAccent = Color(0xFF66E89F),
        defaultLightContainer = Color(0xFFD4F5E2),
        defaultLightContainerEnd = Color(0xFFEBF9D6),
        defaultLightOnContainer = Color(0xFF07331B),
        defaultLightAccent = Color(0xFF2E7D32)
    )
}

fun resolveExtendedWarningPalette(state: ExtendedUiState, isDarkTheme: Boolean): PowerStatePalette {
    return resolveStatePalette(
        hex = state.powerWarningHex,
        defaultHex = EXT_DEFAULT_POWER_WARNING_HEX,
        isDarkTheme = isDarkTheme,
        defaultDarkContainer = Color(0xFF4A2E0B),
        defaultDarkContainerEnd = Color(0xFF6E3007),
        defaultDarkOnContainer = Color(0xFFFFE2BA),
        defaultDarkAccent = Color(0xFFFFB74D),
        defaultLightContainer = Color(0xFFFFE5B8),
        defaultLightContainerEnd = Color(0xFFFFF2DB),
        defaultLightOnContainer = Color(0xFF3E2200),
        defaultLightAccent = Color(0xFFE65100)
    )
}

fun resolveExtendedOffPalette(state: ExtendedUiState, isDarkTheme: Boolean): PowerStatePalette {
    return resolveStatePalette(
        hex = state.powerOffHex,
        defaultHex = EXT_DEFAULT_POWER_OFF_HEX,
        isDarkTheme = isDarkTheme,
        defaultDarkContainer = Color(0xFF4A1818),
        defaultDarkContainerEnd = Color(0xFF31191D),
        defaultDarkOnContainer = Color(0xFFFFDAD6),
        defaultDarkAccent = Color(0xFFFF857D),
        defaultLightContainer = Color(0xFFFFDAD6),
        defaultLightContainerEnd = Color(0xFFF9EBD8),
        defaultLightOnContainer = Color(0xFF4A100D),
        defaultLightAccent = Color(0xFFD32F2F)
    )
}

fun detectMatchingPaletteId(onHex: String, warningHex: String, offHex: String): String {
    return CURATED_POWER_PALETTES.firstOrNull { preset ->
        preset.onHex.equals(onHex, ignoreCase = true) &&
            preset.warningHex.equals(warningHex, ignoreCase = true) &&
            preset.offHex.equals(offHex, ignoreCase = true)
    }?.id ?: EXT_CUSTOM_PALETTE_ID
}

internal fun encodeQueueAliases(aliases: Map<String, String>): String {
    return aliases.entries
        .mapNotNull { (queue, label) ->
            val cleaned = sanitizeQueueAlias(label)
            if (queue in ALL_QUEUES && cleaned.isNotEmpty()) {
                "$queue=$cleaned"
            } else {
                null
            }
        }
        .joinToString("\n")
}

internal fun decodeQueueAliases(raw: String?): Map<String, String> {
    if (raw.isNullOrBlank()) return emptyMap()
    val result = linkedMapOf<String, String>()
    raw.lineSequence().forEach { line ->
        val sepIndex = line.indexOf('=')
        if (sepIndex > 0) {
            val queue = line.substring(0, sepIndex).trim()
            val cleaned = sanitizeQueueAlias(line.substring(sepIndex + 1))
            if (queue in ALL_QUEUES && cleaned.isNotEmpty()) {
                result[queue] = cleaned
            }
        }
    }
    return result.toMap()
}

class ExtendedPreferencesStore(private val context: Context) {

    companion object {
        private val KEY_MOTION_PROFILE = stringPreferencesKey("ext_motion_profile")
        private val KEY_ACTIVE_PALETTE_ID = stringPreferencesKey("ext_active_palette_id")
        private val KEY_POWER_ON_HEX = stringPreferencesKey("ext_power_on_hex")
        private val KEY_POWER_WARNING_HEX = stringPreferencesKey("ext_power_warning_hex")
        private val KEY_POWER_OFF_HEX = stringPreferencesKey("ext_power_off_hex")
        private val KEY_CARD_DENSITY = stringPreferencesKey("ext_card_density")
        private val KEY_HAPTIC_LEVEL = stringPreferencesKey("ext_haptic_level")
        private val KEY_QUEUE_ALIASES = stringPreferencesKey("ext_queue_aliases_json")
    }

    val stateFlow: Flow<ExtendedUiState> = context.extendedPreferencesDataStore.data.map { prefs ->
        readFromPrefs(prefs)
    }

    suspend fun updateMotionProfile(profile: MotionProfile) {
        editState { it.copy(motionProfile = profile) }
    }

    suspend fun updateCardDensity(density: CardDensity) {
        editState { it.copy(cardDensity = density) }
    }

    suspend fun updateHapticLevel(level: HapticLevel) {
        editState { it.copy(hapticLevel = level) }
    }

    suspend fun applyPalettePreset(preset: PowerPalettePreset) {
        editState { current ->
            current.copy(
                activePaletteId = preset.id,
                powerOnHex = normalizeHexColor(preset.onHex),
                powerWarningHex = normalizeHexColor(preset.warningHex),
                powerOffHex = normalizeHexColor(preset.offHex)
            )
        }
    }

    suspend fun updatePowerOnHex(hex: String) {
        val normalized = normalizeHexColor(hex)
        if (!isValidHexColor(normalized)) return
        editState { current ->
            current.copy(
                powerOnHex = normalized,
                activePaletteId = detectMatchingPaletteId(
                    onHex = normalized,
                    warningHex = current.powerWarningHex,
                    offHex = current.powerOffHex
                )
            )
        }
    }

    suspend fun updatePowerWarningHex(hex: String) {
        val normalized = normalizeHexColor(hex)
        if (!isValidHexColor(normalized)) return
        editState { current ->
            current.copy(
                powerWarningHex = normalized,
                activePaletteId = detectMatchingPaletteId(
                    onHex = current.powerOnHex,
                    warningHex = normalized,
                    offHex = current.powerOffHex
                )
            )
        }
    }

    suspend fun updatePowerOffHex(hex: String) {
        val normalized = normalizeHexColor(hex)
        if (!isValidHexColor(normalized)) return
        editState { current ->
            current.copy(
                powerOffHex = normalized,
                activePaletteId = detectMatchingPaletteId(
                    onHex = current.powerOnHex,
                    warningHex = current.powerWarningHex,
                    offHex = normalized
                )
            )
        }
    }

    suspend fun setQueueAlias(queue: String, rawAlias: String) {
        if (queue !in ALL_QUEUES) return
        val cleaned = sanitizeQueueAlias(rawAlias)
        editState { current ->
            val updated = current.queueAliases.toMutableMap()
            if (cleaned.isEmpty()) {
                updated.remove(queue)
            } else {
                updated[queue] = cleaned
            }
            current.copy(queueAliases = updated.toMap())
        }
    }

    suspend fun resetAppearanceDefaults() {
        editState { current ->
            ExtendedUiState(queueAliases = current.queueAliases)
        }
    }

    suspend fun resetAllDefaults() {
        context.extendedPreferencesDataStore.edit { prefs ->
            writeToPrefs(prefs, ExtendedUiState())
        }
    }

    private suspend fun editState(transform: (ExtendedUiState) -> ExtendedUiState) {
        context.extendedPreferencesDataStore.edit { prefs ->
            val current = readFromPrefs(prefs)
            writeToPrefs(prefs, transform(current))
        }
    }

    private fun readFromPrefs(prefs: Preferences): ExtendedUiState {
        val motion = parseEnum(prefs[KEY_MOTION_PROFILE], MotionProfile.M3_EXPRESSIVE)
        val density = parseEnum(prefs[KEY_CARD_DENSITY], CardDensity.STANDARD)
        val haptic = parseEnum(prefs[KEY_HAPTIC_LEVEL], HapticLevel.LIGHT)
        val onHex = validHexOrDefault(prefs[KEY_POWER_ON_HEX], EXT_DEFAULT_POWER_ON_HEX)
        val warningHex = validHexOrDefault(prefs[KEY_POWER_WARNING_HEX], EXT_DEFAULT_POWER_WARNING_HEX)
        val offHex = validHexOrDefault(prefs[KEY_POWER_OFF_HEX], EXT_DEFAULT_POWER_OFF_HEX)
        val savedPaletteId = prefs[KEY_ACTIVE_PALETTE_ID]
            ?: detectMatchingPaletteId(onHex, warningHex, offHex)
        val aliases = decodeQueueAliases(prefs[KEY_QUEUE_ALIASES])

        return ExtendedUiState(
            motionProfile = motion,
            activePaletteId = savedPaletteId,
            powerOnHex = onHex,
            powerWarningHex = warningHex,
            powerOffHex = offHex,
            cardDensity = density,
            hapticLevel = haptic,
            queueAliases = aliases
        )
    }

    private fun writeToPrefs(prefs: MutablePreferences, state: ExtendedUiState) {
        prefs[KEY_MOTION_PROFILE] = state.motionProfile.name
        prefs[KEY_ACTIVE_PALETTE_ID] = state.activePaletteId
        prefs[KEY_POWER_ON_HEX] = state.powerOnHex
        prefs[KEY_POWER_WARNING_HEX] = state.powerWarningHex
        prefs[KEY_POWER_OFF_HEX] = state.powerOffHex
        prefs[KEY_CARD_DENSITY] = state.cardDensity.name
        prefs[KEY_HAPTIC_LEVEL] = state.hapticLevel.name
        prefs[KEY_QUEUE_ALIASES] = encodeQueueAliases(state.queueAliases)
    }

    private fun validHexOrDefault(raw: String?, defaultHex: String): String {
        return if (raw != null && isValidHexColor(raw)) {
            normalizeHexColor(raw)
        } else {
            defaultHex
        }
    }

    private inline fun <reified T : Enum<T>> parseEnum(raw: String?, default: T): T {
        if (raw == null) return default
        return runCatching { enumValueOf<T>(raw) }.getOrDefault(default)
    }
}
