package com.example

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.AccentColorOption
import com.example.data.BackgroundMode
import com.example.data.CardStyle
import com.example.data.CornerRadiusOption
import com.example.data.CustomizationManager
import com.example.data.DARK_BACKGROUND_GRADIENT_PRESETS
import com.example.data.DEFAULT_BG_PRIMARY_HEX
import com.example.data.DEFAULT_BG_SECONDARY_HEX
import com.example.data.DEFAULT_CUSTOM_HEX_COLOR
import com.example.data.DEFAULT_POWER_OFF_HEX
import com.example.data.DEFAULT_POWER_ON_HEX
import com.example.data.DEFAULT_POWER_WARNING_HEX
import com.example.data.StylePreset
import com.example.data.UiCustomizationState
import com.example.data.contrastColorFor
import com.example.data.isValidHexColor
import com.example.data.normalizeHexColor
import com.example.data.resolveAccentColors
import com.example.data.resolveBackgroundPrimaryColor
import com.example.data.resolveBackgroundSecondaryColor
import com.example.data.resolvePowerOffColors
import com.example.data.resolvePowerOnColors
import com.example.data.resolvePowerWarningColors
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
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
        assertEquals(DEFAULT_CUSTOM_HEX_COLOR, state.customHexColor)
        assertEquals(BackgroundMode.SYSTEM, state.bgMode)
        assertEquals(DEFAULT_BG_PRIMARY_HEX, state.bgPrimaryHex)
        assertEquals(DEFAULT_BG_SECONDARY_HEX, state.bgSecondaryHex)
        assertEquals(DEFAULT_POWER_ON_HEX, state.powerOnColorHex)
        assertEquals(DEFAULT_POWER_WARNING_HEX, state.powerWarningColorHex)
        assertEquals(DEFAULT_POWER_OFF_HEX, state.powerOffColorHex)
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

    @Test
    fun hexHelpers_normalizeAndValidateCorrectly() {
        assertEquals("#AD1457", normalizeHexColor("ad1457"))
        assertEquals("#00E5FF", normalizeHexColor(" #00e5ffzz "))
        assertTrue(isValidHexColor("#1565C0"))
        assertFalse(isValidHexColor("#1565C"))
        assertFalse(isValidHexColor("1565C0"))
    }

    @Test
    fun resolveAccentColors_picksContrastingForegroundByLuminance() {
        val brightCyanState = UiCustomizationState(
            accentColor = AccentColorOption.CUSTOM,
            customHexColor = "#00E5FF"
        )
        val brightPalette = resolveAccentColors(brightCyanState, isDarkTheme = true)
        assertEquals(Color(0xFF00E5FF), brightPalette.accent)
        assertEquals(Color(0xFF111318), brightPalette.onAccent)

        val deepCrimsonState = UiCustomizationState(
            accentColor = AccentColorOption.CUSTOM,
            customHexColor = "#AD1457"
        )
        val darkPalette = resolveAccentColors(deepCrimsonState, isDarkTheme = false)
        assertEquals(Color(0xFFAD1457), darkPalette.accent)
        assertEquals(Color(0xFFFFFFFF), darkPalette.onAccent)
        assertEquals(Color(0xFF111318), contrastColorFor(Color(0xFFFFB74D)))
    }

    @Test
    fun backgroundPresetsAndResolvers_haveExpectedHexValues() {
        assertEquals(3, DARK_BACKGROUND_GRADIENT_PRESETS.size)
        val nightDnipro = DARK_BACKGROUND_GRADIENT_PRESETS[0]
        assertEquals("Нічний Дніпро", nightDnipro.labelUk)
        assertEquals("#0A1128", nightDnipro.primaryHex)
        assertEquals("#1C2541", nightDnipro.secondaryHex)

        val deepOnyx = DARK_BACKGROUND_GRADIENT_PRESETS[1]
        assertEquals("Глибокий Онікс", deepOnyx.labelUk)
        assertEquals("#101012", deepOnyx.primaryHex)
        assertEquals("#202024", deepOnyx.secondaryHex)

        val cossackSunset = DARK_BACKGROUND_GRADIENT_PRESETS[2]
        assertEquals("Козацький Захід", cossackSunset.labelUk)
        assertEquals("#280A15", cossackSunset.primaryHex)
        assertEquals("#120E16", cossackSunset.secondaryHex)

        val customState = UiCustomizationState(
            bgMode = BackgroundMode.GRADIENT,
            bgPrimaryHex = nightDnipro.primaryHex,
            bgSecondaryHex = nightDnipro.secondaryHex
        )
        assertEquals(Color(0xFF0A1128), resolveBackgroundPrimaryColor(customState))
        assertEquals(Color(0xFF1C2541), resolveBackgroundSecondaryColor(customState))

        val invalidFallbackState = UiCustomizationState(
            bgMode = BackgroundMode.SOLID,
            bgPrimaryHex = "INVALID",
            bgSecondaryHex = "BAD"
        )
        assertEquals(Color(0xFF121216), resolveBackgroundPrimaryColor(invalidFallbackState))
        assertEquals(Color(0xFF1E1F28), resolveBackgroundSecondaryColor(invalidFallbackState))
    }

    @Test
    fun powerStateColorResolvers_respectCustomHexAndFallbacks() {
        val defaultState = UiCustomizationState()
        val defaultOn = resolvePowerOnColors(defaultState, isDarkTheme = false)
        assertEquals(Color(0xFF2E7D32), defaultOn.accent)
        val defaultWarn = resolvePowerWarningColors(defaultState, isDarkTheme = true)
        assertEquals(Color(0xFFFFB74D), defaultWarn.accent)
        val defaultOff = resolvePowerOffColors(defaultState, isDarkTheme = false)
        assertEquals(Color(0xFFD32F2F), defaultOff.accent)

        val customState = UiCustomizationState(
            powerOnColorHex = "#00E5FF",
            powerWarningColorHex = "#BA68C8",
            powerOffColorHex = "#AD1457"
        )
        val customOn = resolvePowerOnColors(customState, isDarkTheme = true)
        assertEquals(Color(0xFF00E5FF), customOn.accent)
        assertEquals(Color(0xFF111318), customOn.onAccent)

        val customWarn = resolvePowerWarningColors(customState, isDarkTheme = false)
        assertEquals(Color(0xFFBA68C8), customWarn.accent)

        val customOff = resolvePowerOffColors(customState, isDarkTheme = false)
        assertEquals(Color(0xFFAD1457), customOff.accent)
        assertEquals(Color(0xFFFFFFFF), customOff.onAccent)

        val invalidState = UiCustomizationState(
            powerOnColorHex = "BAD",
            powerWarningColorHex = "NOPE",
            powerOffColorHex = "ERR"
        )
        assertEquals(Color(0xFF2E7D32), resolvePowerOnColors(invalidState, isDarkTheme = false).accent)
        assertEquals(Color(0xFFE65100), resolvePowerWarningColors(invalidState, isDarkTheme = false).accent)
        assertEquals(Color(0xFFD32F2F), resolvePowerOffColors(invalidState, isDarkTheme = false).accent)
    }
}
