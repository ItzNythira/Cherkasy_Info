package com.example.data

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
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
    );

    fun chipColor(isDarkTheme: Boolean): Color = when (this) {
        SYSTEM_EMERALD -> if (isDarkTheme) Color(0xFF2E7D32) else lightColor
        NEON_CYAN -> if (isDarkTheme) lightColor else darkColor
        AMBER_WARM -> if (isDarkTheme) lightColor else darkColor
        VIOLET_AMETHYST -> if (isDarkTheme) lightColor else darkColor
    }

    fun resolvePalette(isDarkTheme: Boolean): AccentPaletteColors = when (this) {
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
    }
}

@Immutable
data class AccentPaletteColors(
    val container: Color,
    val containerEnd: Color,
    val onContainer: Color,
    val accent: Color
)

data class UiCustomizationState(
    val preset: StylePreset = StylePreset.EXPRESSIVE,
    val heroStyle: CardStyle = CardStyle.SOLID_TONAL,
    val timelineStyle: CardStyle = CardStyle.SOLID_TONAL,
    val alertStyle: CardStyle = CardStyle.SOLID_TONAL,
    val cornerRadius: CornerRadiusOption = CornerRadiusOption.ULTRA_ROUNDED,
    val accentColor: AccentColorOption = AccentColorOption.SYSTEM_EMERALD
)

class CustomizationManager(private val context: Context) {

    companion object {
        private val KEY_PRESET = stringPreferencesKey("style_preset")
        private val KEY_HERO_STYLE = stringPreferencesKey("hero_style")
        private val KEY_TIMELINE_STYLE = stringPreferencesKey("timeline_style")
        private val KEY_ALERT_STYLE = stringPreferencesKey("alert_style")
        private val KEY_CORNER_RADIUS = stringPreferencesKey("corner_radius")
        private val KEY_ACCENT_COLOR = stringPreferencesKey("accent_color")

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
        val preset = parseEnum(prefs[KEY_PRESET], StylePreset.EXPRESSIVE)
        val heroStyle = parseEnum(prefs[KEY_HERO_STYLE], CardStyle.SOLID_TONAL)
        val timelineStyle = parseEnum(prefs[KEY_TIMELINE_STYLE], CardStyle.SOLID_TONAL)
        val alertStyle = parseEnum(prefs[KEY_ALERT_STYLE], CardStyle.SOLID_TONAL)
        val cornerRadius = parseEnum(prefs[KEY_CORNER_RADIUS], CornerRadiusOption.ULTRA_ROUNDED)
        val accentColor = parseEnum(prefs[KEY_ACCENT_COLOR], AccentColorOption.SYSTEM_EMERALD)

        UiCustomizationState(
            preset = preset,
            heroStyle = heroStyle,
            timelineStyle = timelineStyle,
            alertStyle = alertStyle,
            cornerRadius = cornerRadius,
            accentColor = accentColor
        )
    }

    suspend fun updatePreset(preset: StylePreset) {
        updateCustomization { current ->
            stateForPreset(preset).copy(accentColor = current.accentColor)
        }
    }

    suspend fun updateAccentColor(accentColor: AccentColorOption) {
        updateCustomization { current ->
            current.copy(accentColor = accentColor)
        }
    }

    suspend fun updateCustomization(transform: (UiCustomizationState) -> UiCustomizationState) {
        context.customizationDataStore.edit { prefs ->
            val current = UiCustomizationState(
                preset = parseEnum(prefs[KEY_PRESET], StylePreset.EXPRESSIVE),
                heroStyle = parseEnum(prefs[KEY_HERO_STYLE], CardStyle.SOLID_TONAL),
                timelineStyle = parseEnum(prefs[KEY_TIMELINE_STYLE], CardStyle.SOLID_TONAL),
                alertStyle = parseEnum(prefs[KEY_ALERT_STYLE], CardStyle.SOLID_TONAL),
                cornerRadius = parseEnum(prefs[KEY_CORNER_RADIUS], CornerRadiusOption.ULTRA_ROUNDED),
                accentColor = parseEnum(prefs[KEY_ACCENT_COLOR], AccentColorOption.SYSTEM_EMERALD)
            )
            val updated = transform(current)
            prefs[KEY_PRESET] = updated.preset.name
            prefs[KEY_HERO_STYLE] = updated.heroStyle.name
            prefs[KEY_TIMELINE_STYLE] = updated.timelineStyle.name
            prefs[KEY_ALERT_STYLE] = updated.alertStyle.name
            prefs[KEY_CORNER_RADIUS] = updated.cornerRadius.name
            prefs[KEY_ACCENT_COLOR] = updated.accentColor.name
        }
    }

    suspend fun resetToDefaults() {
        saveState(UiCustomizationState())
    }

    private suspend fun saveState(state: UiCustomizationState) {
        context.customizationDataStore.edit { prefs ->
            prefs[KEY_PRESET] = state.preset.name
            prefs[KEY_HERO_STYLE] = state.heroStyle.name
            prefs[KEY_TIMELINE_STYLE] = state.timelineStyle.name
            prefs[KEY_ALERT_STYLE] = state.alertStyle.name
            prefs[KEY_CORNER_RADIUS] = state.cornerRadius.name
            prefs[KEY_ACCENT_COLOR] = state.accentColor.name
        }
    }

    private inline fun <reified T : Enum<T>> parseEnum(raw: String?, default: T): T {
        if (raw == null) return default
        return runCatching { enumValueOf<T>(raw) }.getOrDefault(default)
    }
}
