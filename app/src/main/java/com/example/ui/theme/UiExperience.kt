package com.example.ui.theme

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CardDensity
import com.example.data.ExtendedUiState
import com.example.data.HapticLevel
import com.example.data.MotionProfile

@Immutable
data class DensityTokens(
    val cardPadding: Dp,
    val innerPadding: Dp,
    val sectionSpacing: Dp,
    val itemSpacing: Dp,
    val timerFontSize: TextUnit,
    val timerLineHeight: TextUnit
)

fun densityTokensFor(density: CardDensity): DensityTokens = when (density) {
    CardDensity.RELAXED -> DensityTokens(
        cardPadding = 26.dp,
        innerPadding = 20.dp,
        sectionSpacing = 20.dp,
        itemSpacing = 14.dp,
        timerFontSize = 56.sp,
        timerLineHeight = 62.sp
    )
    CardDensity.STANDARD -> DensityTokens(
        cardPadding = 22.dp,
        innerPadding = 18.dp,
        sectionSpacing = 16.dp,
        itemSpacing = 12.dp,
        timerFontSize = 51.sp,
        timerLineHeight = 56.sp
    )
    CardDensity.COMPACT -> DensityTokens(
        cardPadding = 14.dp,
        innerPadding = 12.dp,
        sectionSpacing = 10.dp,
        itemSpacing = 8.dp,
        timerFontSize = 42.sp,
        timerLineHeight = 46.sp
    )
}

@Immutable
data class MotionSpecs(
    val profile: MotionProfile,
    val pressScale: Float,
    val animateWave: Boolean,
    val fadeDurationMs: Int
) {
    fun floatSpec(): AnimationSpec<Float> = when (profile) {
        MotionProfile.M3_EXPRESSIVE -> spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMediumLow
        )
        MotionProfile.BOUNCY -> spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        )
        MotionProfile.SMOOTH -> spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessLow
        )
        MotionProfile.MINIMAL -> snap()
    }

    fun dpSpec(): AnimationSpec<Dp> = when (profile) {
        MotionProfile.M3_EXPRESSIVE -> spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMediumLow
        )
        MotionProfile.BOUNCY -> spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        )
        MotionProfile.SMOOTH -> spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessLow
        )
        MotionProfile.MINIMAL -> snap()
    }

    fun colorSpec(): AnimationSpec<Color> = when (profile) {
        MotionProfile.M3_EXPRESSIVE -> spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMediumLow
        )
        MotionProfile.BOUNCY -> spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        )
        MotionProfile.SMOOTH -> tween(durationMillis = 280)
        MotionProfile.MINIMAL -> tween(durationMillis = 80)
    }

    fun sizeSpec(): FiniteAnimationSpec<androidx.compose.ui.unit.IntSize> = when (profile) {
        MotionProfile.M3_EXPRESSIVE -> spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMediumLow
        )
        MotionProfile.BOUNCY -> spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        )
        MotionProfile.SMOOTH -> spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        )
        MotionProfile.MINIMAL -> tween(durationMillis = 90)
    }

    fun slideOffsetSpec(): FiniteAnimationSpec<IntOffset> = when (profile) {
        MotionProfile.M3_EXPRESSIVE -> spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMediumLow
        )
        MotionProfile.BOUNCY -> spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        )
        MotionProfile.SMOOTH -> tween(durationMillis = 260)
        MotionProfile.MINIMAL -> tween(durationMillis = 80)
    }
}

fun motionSpecsFor(profile: MotionProfile): MotionSpecs = when (profile) {
    MotionProfile.M3_EXPRESSIVE -> MotionSpecs(
        profile = profile,
        pressScale = 0.97f,
        animateWave = true,
        fadeDurationMs = 180
    )
    MotionProfile.BOUNCY -> MotionSpecs(
        profile = profile,
        pressScale = 0.94f,
        animateWave = true,
        fadeDurationMs = 190
    )
    MotionProfile.SMOOTH -> MotionSpecs(
        profile = profile,
        pressScale = 0.985f,
        animateWave = true,
        fadeDurationMs = 260
    )
    MotionProfile.MINIMAL -> MotionSpecs(
        profile = profile,
        pressScale = 1f,
        animateWave = false,
        fadeDurationMs = 80
    )
}

fun performConfiguredHaptic(haptic: HapticFeedback, level: HapticLevel) {
    when (level) {
        HapticLevel.OFF -> Unit
        HapticLevel.LIGHT -> haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        HapticLevel.STRONG -> haptic.performHapticFeedback(HapticFeedbackType.LongPress)
    }
}

@Immutable
data class UiExperienceConfig(
    val state: ExtendedUiState = ExtendedUiState(),
    val motion: MotionSpecs = motionSpecsFor(MotionProfile.M3_EXPRESSIVE),
    val density: DensityTokens = densityTokensFor(CardDensity.STANDARD)
)

fun buildUiExperience(state: ExtendedUiState): UiExperienceConfig = UiExperienceConfig(
    state = state,
    motion = motionSpecsFor(state.motionProfile),
    density = densityTokensFor(state.cardDensity)
)

val LocalUiExperience = staticCompositionLocalOf { UiExperienceConfig() }
