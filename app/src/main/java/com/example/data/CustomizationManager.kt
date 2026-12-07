package com.example.data

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.customizationDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "svitlo_customization_prefs"
)

const val DEFAULT_CUSTOM_HEX_COLOR = "#1565C0"
const val DEFAULT_BG_PRIMARY_HEX = "#121216"
const val DEFAULT_BG_SECONDARY_HEX = "#1E1F28"
const val DEFAULT_POWER_ON_HEX = "#2E7D32"
const val DEFAULT_POWER_WARNING_HEX = "#E65100"
const val DEFAULT_POWER_OFF_HEX = "#D32F2F"
private val HEX_COLOR_REGEX = Regex("^#[0-9A-Fa-f]{6}$")

fun contrastColorFor(background: Color): Color {
    return if (background.luminance() > 0.5f) {
        Color(0xFF111318)
    } else {
        Color(0xFFFFFFFF)
    }
}

fun normalizeHexColor(raw: String): String {
    val cleaned = raw.trim()
        .removePrefix("#")
        .uppercase()
        .filter { it in '0'..'9' || it in 'A'..'F' }
        .take(6)
    return "#$cleaned"
}

fun isValidHexColor(raw: String): Boolean {
    return raw.trim().matches(HEX_COLOR_REGEX)
}

fun parseHexColorOrNull(raw: String): Color? {
    if (!isValidHexColor(raw)) return null
    val rgb = raw.trim().removePrefix("#").toLongOrNull(16) ?: return null
    return Color(rgb or 0xFF000000L)
}

enum class StylePreset {
    EXPRESSIVE,
    MONOCHROME,
    GRADIENT
}

enum class CardStyle {
    SOLID_TONAL,
    OUTLINE,
    GRADIENT
}

enum class CornerRadiusOption(val dp: Dp) {
    ULTRA_ROUNDED(32.dp),
    ROUNDED(20.dp),
    COMPACT(12.dp)
}

enum class BackgroundMode(val labelUk: String) {
    SYSTEM("Системний"),
    SOLID("Однотонний"),
    GRADIENT("Градієнт")
}

@Immutable
data class BackgroundGradientPreset(
    val id: String,
    val labelUk: String,
    val primaryHex: String,
    val secondaryHex: String
)

val DARK_BACKGROUND_GRADIENT_PRESETS = listOf(
    BackgroundGradientPreset(
        id = "night_dnipro",
        labelUk = "Нічний Дніпро",
        primaryHex = "#0A1128",
        secondaryHex = "#1C2541"
    ),
    BackgroundGradientPreset(
        id = "deep_onyx",
        labelUk = "Глибокий Онікс",
        primaryHex = "#101012",
        secondaryHex = "#202024"
    ),
    BackgroundGradientPreset(
        id = "cossack_sunset",
        labelUk = "Козацький Захід",
        primaryHex = "#280A15",
        secondaryHex = "#120E16"
    )
)

enum class AccentColorOption(
    val darkColor: Color,
    val lightColor: Color,
    val labelUk: String
) {
    SYSTEM_EMERALD(
        darkColor = Color(0xFF143D29),
        lightColor = Color(0xFF2E7D32),
        labelUk = "Смарагдовий"
    ),
    NEON_CYAN(
        darkColor = Color(0xFF00838F),
        lightColor = Color(0xFF00E5FF),
        labelUk = "Неоновий ціан"
    ),
    AMBER_WARM(
        darkColor = Color(0xFFE65100),
        lightColor = Color(0xFFFFB74D),
        labelUk = "Теплий бурштин"
    ),
    VIOLET_AMETHYST(
        darkColor = Color(0xFF6A1B9A),
        lightColor = Color(0xFFBA68C8),
        labelUk = "Аметистовий"
    ),
    CUSTOM(
        darkColor = Color(0xFF1565C0),
        lightColor = Color(0xFF1565C0),
        labelUk = "Власний колір"
    );

    fun chipColor(
        isDarkTheme: Boolean,
        customHexColor: String = DEFAULT_CUSTOM_HEX_COLOR
    ): Color = when (this) {
        SYSTEM_EMERALD -> if (isDarkTheme) Color(0xFF2E7D32) else lightColor
        NEON_CYAN -> if (isDarkTheme) lightColor else darkColor
        AMBER_WARM -> if (isDarkTheme) lightColor else darkColor
        VIOLET_AMETHYST -> if (isDarkTheme) lightColor else darkColor
        CUSTOM -> parseHexColorOrNull(customHexColor) ?: darkColor
    }

    fun resolvePalette(
        isDarkTheme: Boolean,
        customHexColor: String = DEFAULT_CUSTOM_HEX_COLOR
    ): AccentPaletteColors = when (this) {
        SYSTEM_EMERALD -> if (isDarkTheme) {
            AccentPaletteColors(
                container = darkColor,
                containerEnd = Color(0xFF223C1E),
                onContainer = Color(0xFFC8F7DC),
                accent = Color(0xFF66E89F)
            )
        } else {
            AccentPaletteColors(
                container = Color(0xFFD4F5E2),
                containerEnd = Color(0xFFEBF9D6),
                onContainer = Color(0xFF07331B),
                accent = lightColor
            )
        }
        NEON_CYAN -> if (isDarkTheme) {
            AccentPaletteColors(
                container = Color(0xFF093B42),
                containerEnd = Color(0xFF005B66),
                onContainer = Color(0xFFD2FAFF),
                accent = lightColor
            )
        } else {
            AccentPaletteColors(
                container = Color(0xFFD2F7FC),
                containerEnd = Color(0xFFE4FBFF),
                onContainer = Color(0xFF00363D),
                accent = darkColor
            )
        }
        AMBER_WARM -> if (isDarkTheme) {
            AccentPaletteColors(
                container = Color(0xFF4A2005),
                containerEnd = Color(0xFF6E3007),
                onContainer = Color(0xFFFFE4C2),
                accent = lightColor
            )
        } else {
            AccentPaletteColors(
                container = Color(0xFFFFE7C4),
                containerEnd = Color(0xFFFFF2DB),
                onContainer = Color(0xFF451900),
                accent = darkColor
            )
        }
        VIOLET_AMETHYST -> if (isDarkTheme) {
            AccentPaletteColors(
                container = Color(0xFF35104E),
                containerEnd = Color(0xFF4F1773),
                onContainer = Color(0xFFF3D9FF),
                accent = lightColor
            )
        } else {
            AccentPaletteColors(
                container = Color(0xFFF3DAF9),
                containerEnd = Color(0xFFFAF0FC),
                onContainer = Color(0xFF31074A),
                accent = darkColor
            )
        }
        CUSTOM -> {
            val parsed = parseHexColorOrNull(customHexColor) ?: Color(0xFF1565C0)
            if (isDarkTheme) {
                AccentPaletteColors(
                    container = lerp(Color(0xFF12151B), parsed, 0.26f),
                    containerEnd = lerp(Color(0xFF12151B), parsed, 0.38f),
                    onContainer = lerp(Color(0xFFFFFFFF), parsed, 0.14f),
                    accent = parsed,
                    onAccent = contrastColorFor(parsed)
                )
            } else {
                AccentPaletteColors(
                    container = lerp(Color(0xFFF6F8FC), parsed, 0.18f),
                    containerEnd = lerp(Color(0xFFF6F8FC), parsed, 0.10f),
                    onContainer = lerp(Color(0xFF111318), parsed, 0.28f),
                    accent = parsed,
                    onAccent = contrastColorFor(parsed)
                )
            }
        }
    }
}

@Immutable
data class AccentPaletteColors(
    val container: Color,
    val containerEnd: Color,
    val onContainer: Color,
    val accent: Color,
    val onAccent: Color = contrastColorFor(accent)
)

fun resolveAccentColors(
    state: UiCustomizationState,
    isDarkTheme: Boolean
): AccentPaletteColors {
    return state.accentColor.resolvePalette(
        isDarkTheme = isDarkTheme,
        customHexColor = state.customHexColor
    )
}

private fun resolvePaletteFromHex(
    hex: String,
    fallbackColor: Color,
    isDarkTheme: Boolean
): AccentPaletteColors {
    val parsed = parseHexColorOrNull(hex) ?: fallbackColor
    val effectiveAccent = if (isDarkTheme && parsed.luminance() < 0.12f) {
        lerp(parsed, Color.White, 0.38f)
    } else {
        parsed
    }
    return if (isDarkTheme) {
        AccentPaletteColors(
            container = if (parsed.luminance() < 0.12f) {
                parsed
            } else {
                lerp(Color(0xFF12151B), parsed, 0.28f)
            },
            containerEnd = lerp(Color(0xFF12151B), parsed, 0.42f),
            onContainer = lerp(Color(0xFFFFFFFF), effectiveAccent, 0.16f),
            accent = effectiveAccent,
            onAccent = contrastColorFor(effectiveAccent)
        )
    } else {
        AccentPaletteColors(
            container = lerp(Color(0xFFF6F8FC), parsed, 0.20f),
            containerEnd = lerp(Color(0xFFF6F8FC), parsed, 0.10f),
            onContainer = lerp(Color(0xFF111318), parsed, 0.30f),
            accent = parsed,
            onAccent = contrastColorFor(parsed)
        )
    }
}

fun resolvePowerOnColors(
    state: UiCustomizationState,
    isDarkTheme: Boolean
): AccentPaletteColors {
    if (state.powerOnColorHex.equals(DEFAULT_POWER_ON_HEX, ignoreCase = true)) {
        return resolveAccentColors(state, isDarkTheme)
    }
    return resolvePaletteFromHex(
        hex = state.powerOnColorHex,
        fallbackColor = if (isDarkTheme) Color(0xFF143D29) else Color(0xFF2E7D32),
        isDarkTheme = isDarkTheme
    )
}

fun resolvePowerWarningColors(
    state: UiCustomizationState,
    isDarkTheme: Boolean
): AccentPaletteColors {
    if (state.powerWarningColorHex.equals(DEFAULT_POWER_WARNING_HEX, ignoreCase = true)) {
        return if (isDarkTheme) {
            AccentPaletteColors(
                container = Color(0xFF4A2E0B),
                containerEnd = Color(0xFF6E3007),
                onContainer = Color(0xFFFFE2BA),
                accent = Color(0xFFFFB74D),
                onAccent = Color(0xFF111318)
            )
        } else {
            AccentPaletteColors(
                container = Color(0xFFFFE5B8),
                containerEnd = Color(0xFFFFF2DB),
                onContainer = Color(0xFF3E2200),
                accent = Color(0xFFE65100),
                onAccent = Color(0xFFFFFFFF)
            )
        }
    }
    return resolvePaletteFromHex(
        hex = state.powerWarningColorHex,
        fallbackColor = if (isDarkTheme) Color(0xFFFFB74D) else Color(0xFFE65100),
        isDarkTheme = isDarkTheme
    )
}

fun resolvePowerOffColors(
    state: UiCustomizationState,
    isDarkTheme: Boolean
): AccentPaletteColors {
    if (state.powerOffColorHex.equals(DEFAULT_POWER_OFF_HEX, ignoreCase = true)) {
        return if (isDarkTheme) {
            AccentPaletteColors(
                container = Color(0xFF4A1818),
                containerEnd = Color(0xFF31191D),
                onContainer = Color(0xFFFFDAD6),
                accent = Color(0xFFFF857D),
                onAccent = Color(0xFF111318)
            )
        } else {
            AccentPaletteColors(
                container = Color(0xFFFFDAD6),
                containerEnd = Color(0xFFF9EBD8),
                onContainer = Color(0xFF4A100D),
                accent = Color(0xFFD32F2F),
                onAccent = Color(0xFFFFFFFF)
            )
        }
    }
    return resolvePaletteFromHex(
        hex = state.powerOffColorHex,
        fallbackColor = if (isDarkTheme) Color(0xFF4A1818) else Color(0xFFD32F2F),
        isDarkTheme = isDarkTheme
    )
}

data class UiCustomizationState(
    val preset: StylePreset = StylePreset.EXPRESSIVE,
    val heroStyle: CardStyle = CardStyle.SOLID_TONAL,
    val timelineStyle: CardStyle = CardStyle.SOLID_TONAL,
    val alertStyle: CardStyle = CardStyle.SOLID_TONAL,
    val cornerRadius: CornerRadiusOption = CornerRadiusOption.ULTRA_ROUNDED,
    val accentColor: AccentColorOption = AccentColorOption.SYSTEM_EMERALD,
    val customHexColor: String = DEFAULT_CUSTOM_HEX_COLOR,
    val bgMode: BackgroundMode = BackgroundMode.SYSTEM,
    val bgPrimaryHex: String = DEFAULT_BG_PRIMARY_HEX,
    val bgSecondaryHex: String = DEFAULT_BG_SECONDARY_HEX,
    val powerOnColorHex: String = DEFAULT_POWER_ON_HEX,
    val powerWarningColorHex: String = DEFAULT_POWER_WARNING_HEX,
    val powerOffColorHex: String = DEFAULT_POWER_OFF_HEX
)

fun resolveBackgroundPrimaryColor(state: UiCustomizationState): Color {
    return parseHexColorOrNull(state.bgPrimaryHex) ?: Color(0xFF121216)
}

fun resolveBackgroundSecondaryColor(state: UiCustomizationState): Color {
    return parseHexColorOrNull(state.bgSecondaryHex) ?: Color(0xFF1E1F28)
}

class CustomizationManager(private val context: Context) {

    companion object {
        private val KEY_PRESET = stringPreferencesKey("style_preset")
        private val KEY_HERO_STYLE = stringPreferencesKey("hero_style")
        private val KEY_TIMELINE_STYLE = stringPreferencesKey("timeline_style")
        private val KEY_ALERT_STYLE = stringPreferencesKey("alert_style")
        private val KEY_CORNER_RADIUS = stringPreferencesKey("corner_radius")
        private val KEY_ACCENT_COLOR = stringPreferencesKey("accent_color")
        private val KEY_CUSTOM_HEX_COLOR = stringPreferencesKey("custom_hex_color")
        private val KEY_BG_MODE = stringPreferencesKey("bg_mode")
        private val KEY_BG_PRIMARY_HEX = stringPreferencesKey("bg_primary_hex")
        private val KEY_BG_SECONDARY_HEX = stringPreferencesKey("bg_secondary_hex")
        private val KEY_POWER_ON_COLOR_HEX = stringPreferencesKey("power_on_color_hex")
        private val KEY_POWER_WARNING_COLOR_HEX = stringPreferencesKey("power_warning_color_hex")
        private val KEY_POWER_OFF_COLOR_HEX = stringPreferencesKey("power_off_color_hex")

        fun stateForPreset(preset: StylePreset): UiCustomizationState {
            return when (preset) {
                StylePreset.EXPRESSIVE -> UiCustomizationState(
                    preset = StylePreset.EXPRESSIVE,
                    heroStyle = CardStyle.SOLID_TONAL,
                    timelineStyle = CardStyle.SOLID_TONAL,
                    alertStyle = CardStyle.SOLID_TONAL,
                    cornerRadius = CornerRadiusOption.ULTRA_ROUNDED,
                    accentColor = AccentColorOption.SYSTEM_EMERALD
                )
                StylePreset.MONOCHROME -> UiCustomizationState(
                    preset = StylePreset.MONOCHROME,
                    heroStyle = CardStyle.OUTLINE,
                    timelineStyle = CardStyle.OUTLINE,
                    alertStyle = CardStyle.OUTLINE,
                    cornerRadius = CornerRadiusOption.ROUNDED,
                    accentColor = AccentColorOption.SYSTEM_EMERALD
                )
                StylePreset.GRADIENT -> UiCustomizationState(
                    preset = StylePreset.GRADIENT,
                    heroStyle = CardStyle.GRADIENT,
                    timelineStyle = CardStyle.SOLID_TONAL,
                    alertStyle = CardStyle.SOLID_TONAL,
                    cornerRadius = CornerRadiusOption.ULTRA_ROUNDED,
                    accentColor = AccentColorOption.SYSTEM_EMERALD
                )
            }
        }
    }

    val customizationFlow: Flow<UiCustomizationState> = context.customizationDataStore.data.map { prefs ->
        readStateFromPrefs(prefs)
    }

    suspend fun updatePreset(preset: StylePreset) {
        updateCustomization { current ->
            stateForPreset(preset).copy(
                accentColor = current.accentColor,
                customHexColor = current.customHexColor,
                bgMode = current.bgMode,
                bgPrimaryHex = current.bgPrimaryHex,
                bgSecondaryHex = current.bgSecondaryHex,
                powerOnColorHex = current.powerOnColorHex,
                powerWarningColorHex = current.powerWarningColorHex,
                powerOffColorHex = current.powerOffColorHex
            )
        }
    }

    suspend fun updateAccentColor(accentColor: AccentColorOption) {
        updateCustomization { current ->
            current.copy(accentColor = accentColor)
        }
    }

    suspend fun updateCustomHexColor(hex: String) {
        val normalized = normalizeHexColor(hex)
        if (!isValidHexColor(normalized)) return
        updateCustomization { current ->
            current.copy(
                accentColor = AccentColorOption.CUSTOM,
                customHexColor = normalized
            )
        }
    }

    suspend fun updateBackgroundMode(mode: BackgroundMode) {
        updateCustomization { current ->
            current.copy(bgMode = mode)
        }
    }

    suspend fun updateBgPrimaryHex(hex: String) {
        val normalized = normalizeHexColor(hex)
        if (!isValidHexColor(normalized)) return
        updateCustomization { current ->
            current.copy(bgPrimaryHex = normalized)
        }
    }

    suspend fun updateBgSecondaryHex(hex: String) {
        val normalized = normalizeHexColor(hex)
        if (!isValidHexColor(normalized)) return
        updateCustomization { current ->
            current.copy(bgSecondaryHex = normalized)
        }
    }

    suspend fun applyBackgroundGradientPreset(primaryHex: String, secondaryHex: String) {
        val normalizedPrimary = normalizeHexColor(primaryHex)
        val normalizedSecondary = normalizeHexColor(secondaryHex)
        if (!isValidHexColor(normalizedPrimary) || !isValidHexColor(normalizedSecondary)) return
        updateCustomization { current ->
            current.copy(
                bgMode = BackgroundMode.GRADIENT,
                bgPrimaryHex = normalizedPrimary,
                bgSecondaryHex = normalizedSecondary
            )
        }
    }

    suspend fun updatePowerOnColorHex(hex: String) {
        val normalized = normalizeHexColor(hex)
        if (!isValidHexColor(normalized)) return
        updateCustomization { current ->
            current.copy(
                powerOnColorHex = normalized,
                accentColor = AccentColorOption.SYSTEM_EMERALD
            )
        }
    }

    suspend fun updatePowerWarningColorHex(hex: String) {
        val normalized = normalizeHexColor(hex)
        if (!isValidHexColor(normalized)) return
        updateCustomization { current ->
            current.copy(powerWarningColorHex = normalized)
        }
    }

    suspend fun updatePowerOffColorHex(hex: String) {
        val normalized = normalizeHexColor(hex)
        if (!isValidHexColor(normalized)) return
        updateCustomization { current ->
            current.copy(powerOffColorHex = normalized)
        }
    }

    suspend fun updateCustomization(transform: (UiCustomizationState) -> UiCustomizationState) {
        context.customizationDataStore.edit { prefs ->
            val current = readStateFromPrefs(prefs)
            val updated = transform(current)
            writeStateToPrefs(prefs, updated)
        }
    }

    suspend fun resetToDefaults() {
        saveState(UiCustomizationState())
    }

    private suspend fun saveState(state: UiCustomizationState) {
        context.customizationDataStore.edit { prefs ->
            writeStateToPrefs(prefs, state)
        }
    }

    private fun readStateFromPrefs(prefs: Preferences): UiCustomizationState {
        val preset = parseEnum(prefs[KEY_PRESET], StylePreset.EXPRESSIVE)
        val heroStyle = parseEnum(prefs[KEY_HERO_STYLE], CardStyle.SOLID_TONAL)
        val timelineStyle = parseEnum(prefs[KEY_TIMELINE_STYLE], CardStyle.SOLID_TONAL)
        val alertStyle = parseEnum(prefs[KEY_ALERT_STYLE], CardStyle.SOLID_TONAL)
        val cornerRadius = parseEnum(prefs[KEY_CORNER_RADIUS], CornerRadiusOption.ULTRA_ROUNDED)
        val accentColor = parseEnum(prefs[KEY_ACCENT_COLOR], AccentColorOption.SYSTEM_EMERALD)
        val rawHex = prefs[KEY_CUSTOM_HEX_COLOR]
        val customHexColor = if (rawHex != null && isValidHexColor(rawHex)) {
            normalizeHexColor(rawHex)
        } else {
            DEFAULT_CUSTOM_HEX_COLOR
        }
        val bgMode = parseEnum(prefs[KEY_BG_MODE], BackgroundMode.SYSTEM)
        val rawBgPrimary = prefs[KEY_BG_PRIMARY_HEX]
        val bgPrimaryHex = if (rawBgPrimary != null && isValidHexColor(rawBgPrimary)) {
            normalizeHexColor(rawBgPrimary)
        } else {
            DEFAULT_BG_PRIMARY_HEX
        }
        val rawBgSecondary = prefs[KEY_BG_SECONDARY_HEX]
        val bgSecondaryHex = if (rawBgSecondary != null && isValidHexColor(rawBgSecondary)) {
            normalizeHexColor(rawBgSecondary)
        } else {
            DEFAULT_BG_SECONDARY_HEX
        }

        val rawPowerOn = prefs[KEY_POWER_ON_COLOR_HEX]
        val powerOnColorHex = if (rawPowerOn != null && isValidHexColor(rawPowerOn)) {
            normalizeHexColor(rawPowerOn)
        } else {
            DEFAULT_POWER_ON_HEX
        }
        val rawPowerWarning = prefs[KEY_POWER_WARNING_COLOR_HEX]
        val powerWarningColorHex = if (rawPowerWarning != null && isValidHexColor(rawPowerWarning)) {
            normalizeHexColor(rawPowerWarning)
        } else {
            DEFAULT_POWER_WARNING_HEX
        }
        val rawPowerOff = prefs[KEY_POWER_OFF_COLOR_HEX]
        val powerOffColorHex = if (rawPowerOff != null && isValidHexColor(rawPowerOff)) {
            normalizeHexColor(rawPowerOff)
        } else {
            DEFAULT_POWER_OFF_HEX
        }

        return UiCustomizationState(
            preset = preset,
            heroStyle = heroStyle,
            timelineStyle = timelineStyle,
            alertStyle = alertStyle,
            cornerRadius = cornerRadius,
            accentColor = accentColor,
            customHexColor = customHexColor,
            bgMode = bgMode,
            bgPrimaryHex = bgPrimaryHex,
            bgSecondaryHex = bgSecondaryHex,
            powerOnColorHex = powerOnColorHex,
            powerWarningColorHex = powerWarningColorHex,
            powerOffColorHex = powerOffColorHex
        )
    }

    private fun writeStateToPrefs(
        prefs: androidx.datastore.preferences.core.MutablePreferences,
        state: UiCustomizationState
    ) {
        prefs[KEY_PRESET] = state.preset.name
        prefs[KEY_HERO_STYLE] = state.heroStyle.name
        prefs[KEY_TIMELINE_STYLE] = state.timelineStyle.name
        prefs[KEY_ALERT_STYLE] = state.alertStyle.name
        prefs[KEY_CORNER_RADIUS] = state.cornerRadius.name
        prefs[KEY_ACCENT_COLOR] = state.accentColor.name
        prefs[KEY_CUSTOM_HEX_COLOR] = state.customHexColor
        prefs[KEY_BG_MODE] = state.bgMode.name
        prefs[KEY_BG_PRIMARY_HEX] = state.bgPrimaryHex
        prefs[KEY_BG_SECONDARY_HEX] = state.bgSecondaryHex
        prefs[KEY_POWER_ON_COLOR_HEX] = state.powerOnColorHex
        prefs[KEY_POWER_WARNING_COLOR_HEX] = state.powerWarningColorHex
        prefs[KEY_POWER_OFF_COLOR_HEX] = state.powerOffColorHex
    }

    private inline fun <reified T : Enum<T>> parseEnum(raw: String?, default: T): T {
        if (raw == null) return default
        return runCatching { enumValueOf<T>(raw) }.getOrDefault(default)
    }
}
