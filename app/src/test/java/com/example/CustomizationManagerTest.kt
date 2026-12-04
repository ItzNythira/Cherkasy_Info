package com.example

import androidx.compose.ui.unit.dp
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
    }

    @Test
    fun stateForPreset_mapsEachPresetDeterministically() {
        val expressive = CustomizationManager.stateForPreset(StylePreset.EXPRESSIVE)
        assertEquals(StylePreset.EXPRESSIVE, expressive.preset)
        assertEquals(CardStyle.SOLID_TONAL, expressive.heroStyle)
        assertEquals(CardStyle.SOLID_TONAL, expressive.timelineStyle)
        assertEquals(CardStyle.SOLID_TONAL, expressive.alertStyle)
        assertEquals(CornerRadiusOption.ULTRA_ROUNDED, expressive.cornerRadius)

        val monochrome = CustomizationManager.stateForPreset(StylePreset.MONOCHROME)
        assertEquals(StylePreset.MONOCHROME, monochrome.preset)
        assertEquals(CardStyle.OUTLINE, monochrome.heroStyle)
        assertEquals(CardStyle.OUTLINE, monochrome.timelineStyle)
        assertEquals(CardStyle.OUTLINE, monochrome.alertStyle)
        assertEquals(CornerRadiusOption.ROUNDED, monochrome.cornerRadius)

        val gradient = CustomizationManager.stateForPreset(StylePreset.GRADIENT)
        assertEquals(StylePreset.GRADIENT, gradient.preset)
        assertEquals(CardStyle.GRADIENT, gradient.heroStyle)
        assertEquals(CardStyle.SOLID_TONAL, gradient.timelineStyle)
        assertEquals(CardStyle.SOLID_TONAL, gradient.alertStyle)
        assertEquals(CornerRadiusOption.ULTRA_ROUNDED, gradient.cornerRadius)
    }

    @Test
    fun cornerRadiusOptions_haveExpectedDpValues() {
        assertEquals(32.dp, CornerRadiusOption.ULTRA_ROUNDED.dp)
        assertEquals(20.dp, CornerRadiusOption.ROUNDED.dp)
        assertEquals(12.dp, CornerRadiusOption.COMPACT.dp)
    }
}
