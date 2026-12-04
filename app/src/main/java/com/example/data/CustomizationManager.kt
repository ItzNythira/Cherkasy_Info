package com.example.data

import android.content.Context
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

data class UiCustomizationState(
    val preset: StylePreset = StylePreset.EXPRESSIVE,
    val heroStyle: CardStyle = CardStyle.SOLID_TONAL,
    val timelineStyle: CardStyle = CardStyle.SOLID_TONAL,
    val alertStyle: CardStyle = CardStyle.SOLID_TONAL,
    val cornerRadius: CornerRadiusOption = CornerRadiusOption.ULTRA_ROUNDED
)

class CustomizationManager(private val context: Context) {

    companion object {
        private val KEY_PRESET = stringPreferencesKey("style_preset")
        private val KEY_HERO_STYLE = stringPreferencesKey("hero_style")
        private val KEY_TIMELINE_STYLE = stringPreferencesKey("timeline_style")
        private val KEY_ALERT_STYLE = stringPreferencesKey("alert_style")
        private val KEY_CORNER_RADIUS = stringPreferencesKey("corner_radius")

        fun stateForPreset(preset: StylePreset): UiCustomizationState {
            return when (preset) {
                StylePreset.EXPRESSIVE -> UiCustomizationState(
                    preset = StylePreset.EXPRESSIVE,
                    heroStyle = CardStyle.SOLID_TONAL,
                    timelineStyle = CardStyle.SOLID_TONAL,
                    alertStyle = CardStyle.SOLID_TONAL,
                    cornerRadius = CornerRadiusOption.ULTRA_ROUNDED
                )
                StylePreset.MONOCHROME -> UiCustomizationState(
                    preset = StylePreset.MONOCHROME,
                    heroStyle = CardStyle.OUTLINE,
                    timelineStyle = CardStyle.OUTLINE,
                    alertStyle = CardStyle.OUTLINE,
                    cornerRadius = CornerRadiusOption.ROUNDED
                )
                StylePreset.GRADIENT -> UiCustomizationState(
                    preset = StylePreset.GRADIENT,
                    heroStyle = CardStyle.GRADIENT,
                    timelineStyle = CardStyle.SOLID_TONAL,
                    alertStyle = CardStyle.SOLID_TONAL,
                    cornerRadius = CornerRadiusOption.ULTRA_ROUNDED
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

        UiCustomizationState(
            preset = preset,
            heroStyle = heroStyle,
            timelineStyle = timelineStyle,
            alertStyle = alertStyle,
            cornerRadius = cornerRadius
        )
    }

    suspend fun updatePreset(preset: StylePreset) {
        val target = stateForPreset(preset)
        saveState(target)
    }

    suspend fun updateCustomization(transform: (UiCustomizationState) -> UiCustomizationState) {
        context.customizationDataStore.edit { prefs ->
            val current = UiCustomizationState(
                preset = parseEnum(prefs[KEY_PRESET], StylePreset.EXPRESSIVE),
                heroStyle = parseEnum(prefs[KEY_HERO_STYLE], CardStyle.SOLID_TONAL),
                timelineStyle = parseEnum(prefs[KEY_TIMELINE_STYLE], CardStyle.SOLID_TONAL),
                alertStyle = parseEnum(prefs[KEY_ALERT_STYLE], CardStyle.SOLID_TONAL),
                cornerRadius = parseEnum(prefs[KEY_CORNER_RADIUS], CornerRadiusOption.ULTRA_ROUNDED)
            )
            val updated = transform(current)
            prefs[KEY_PRESET] = updated.preset.name
            prefs[KEY_HERO_STYLE] = updated.heroStyle.name
            prefs[KEY_TIMELINE_STYLE] = updated.timelineStyle.name
            prefs[KEY_ALERT_STYLE] = updated.alertStyle.name
            prefs[KEY_CORNER_RADIUS] = updated.cornerRadius.name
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
        }
    }

    private inline fun <reified T : Enum<T>> parseEnum(raw: String?, default: T): T {
        if (raw == null) return default
        return runCatching { enumValueOf<T>(raw) }.getOrDefault(default)
    }
}
