package com.example

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.AccentColorOption
import com.example.data.CardStyle
import com.example.data.CornerRadiusOption
import com.example.data.CustomizationManager
import com.example.data.StylePreset
import com.example.data.UiCustomizationState
import org.junit.Assert.assertEquals
import org.junit.Test

class CustomizationManagerTest {

    @Test
    fun defaultState_matchesExpressiveDefaults() {
        val state = UiCustomizationState()
        assertEquals(StylePreset.EXPRESSIVE, state.preset)
        assertEquals(CardStyle.SOLID_TONAL, state.heroStyle)
        assertEquals(CardStyle.SOLID_TONAL, state.timelineStyle)
        assertEquals(CardStyle.SOLID_TONAL, state.alertStyle)
        assertEquals(CornerRadiusOption.ULTRA_ROUNDED, state.cornerRadius)
        assertEquals(32.dp, state.cornerRadius.dp)
        assertEquals(AccentColorOption.SYSTEM_EMERALD, state.accentColor)
    }

    @Test
    fun stateForPreset_mapsEachPresetDeterministically() {
        val expressive = CustomizationManager.stateForPreset(StylePreset.EXPRESSIVE)
        assertEquals(StylePreset.EXPRESSIVE, expressive.preset)
        assertEquals(CardStyle.SOLID_TONAL, expressive.heroStyle)
        assertEquals(CardStyle.SOLID_TONAL, expressive.timelineStyle)
        assertEquals(CardStyle.SOLID_TONAL, expressive.alertStyle)
        assertEquals(CornerRadiusOption.ULTRA_ROUNDED, expressive.cornerRadius)
        assertEquals(AccentColorOption.SYSTEM_EMERALD, expressive.accentColor)

        val monochrome = CustomizationManager.stateForPreset(StylePreset.MONOCHROME)
        assertEquals(StylePreset.MONOCHROME, monochrome.preset)
        assertEquals(CardStyle.OUTLINE, monochrome.heroStyle)
        assertEquals(CardStyle.OUTLINE, monochrome.timelineStyle)
        assertEquals(CardStyle.OUTLINE, monochrome.alertStyle)
        assertEquals(CornerRadiusOption.ROUNDED, monochrome.cornerRadius)
        assertEquals(AccentColorOption.SYSTEM_EMERALD, monochrome.accentColor)

        val gradient = CustomizationManager.stateForPreset(StylePreset.GRADIENT)
        assertEquals(StylePreset.GRADIENT, gradient.preset)
        assertEquals(CardStyle.GRADIENT, gradient.heroStyle)
        assertEquals(CardStyle.SOLID_TONAL, gradient.timelineStyle)
        assertEquals(CardStyle.SOLID_TONAL, gradient.alertStyle)
        assertEquals(CornerRadiusOption.ULTRA_ROUNDED, gradient.cornerRadius)
        assertEquals(AccentColorOption.SYSTEM_EMERALD, gradient.accentColor)
    }

    @Test
    fun cornerRadiusOptions_haveExpectedDpValues() {
        assertEquals(32.dp, CornerRadiusOption.ULTRA_ROUNDED.dp)
        assertEquals(20.dp, CornerRadiusOption.ROUNDED.dp)
        assertEquals(12.dp, CornerRadiusOption.COMPACT.dp)
    }

    @Test
    fun accentColorOptions_haveExpectedPaletteHexValues() {
        assertEquals(Color(0xFF143D29), AccentColorOption.SYSTEM_EMERALD.darkColor)
        assertEquals(Color(0xFF2E7D32), AccentColorOption.SYSTEM_EMERALD.lightColor)
        assertEquals(Color(0xFF00838F), AccentColorOption.NEON_CYAN.darkColor)
        assertEquals(Color(0xFF00E5FF), AccentColorOption.NEON_CYAN.lightColor)
        assertEquals(Color(0xFFE65100), AccentColorOption.AMBER_WARM.darkColor)
        assertEquals(Color(0xFFFFB74D), AccentColorOption.AMBER_WARM.lightColor)
        assertEquals(Color(0xFF6A1B9A), AccentColorOption.VIOLET_AMETHYST.darkColor)
        assertEquals(Color(0xFFBA68C8), AccentColorOption.VIOLET_AMETHYST.lightColor)
    }
}
