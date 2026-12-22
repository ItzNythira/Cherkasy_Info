package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.CardStyle
import com.example.data.CornerRadiusOption
import com.example.data.HapticLevel
import com.example.data.UiCustomizationState
import com.example.data.computeDailyOutageSummary
import com.example.data.formatScheduleShareText
import com.example.data.resolveExtendedOffPalette
import com.example.data.resolveExtendedOnPalette
import com.example.data.resolveExtendedWarningPalette
import com.example.model.DaySchedule
import com.example.model.EmergencyAlert
import com.example.model.GopAlert
import com.example.model.OutageInterval
import com.example.model.PowerCountdownState
import com.example.model.formatCountdownHms
import com.example.model.formatDurationMinutesUk
import com.example.model.formatMinuteOfDay
import com.example.ui.theme.LocalPowerColors
import com.example.ui.theme.LocalUiExperience
import com.example.ui.theme.TimerDisplayStyle
import com.example.ui.theme.performConfiguredHaptic
import java.time.LocalDate
import kotlin.math.PI
import kotlin.math.sin

fun Modifier.expressiveClick(
    enabled: Boolean = true,
    enableHaptics: Boolean = true,
    onClick: () -> Unit
): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val isInteractionPressed by interactionSource.collectIsPressedAsState()
    var isTouchPressed by remember { mutableStateOf(false) }
    var handledInCurrentGesture by remember { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current
    val experience = LocalUiExperience.current
    val motion = experience.motion
    val currentOnClick by rememberUpdatedState(onClick)
    val currentEnableHaptics by rememberUpdatedState(enableHaptics)
    val currentHapticLevel by rememberUpdatedState(experience.state.hapticLevel)

    val fireClick: () -> Unit = {
        if (currentEnableHaptics) {
            performConfiguredHaptic(haptic, currentHapticLevel)
        }
        currentOnClick()
    }

    val scale by animateFloatAsState(
        targetValue = if ((isTouchPressed || isInteractionPressed) && enabled) motion.pressScale else 1f,
        animationSpec = motion.floatSpec(),
        label = "expressive_press_scale"
    )

    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .pointerInput(enabled) {
            if (!enabled) {
                isTouchPressed = false
                return@pointerInput
            }
            awaitEachGesture {
                val down = awaitFirstDown(
                    requireUnconsumed = false,
                    pass = PointerEventPass.Initial
                )
                handledInCurrentGesture = false
                isTouchPressed = true
                val downPosition = down.position
                val pointerId = down.id
                val touchSlop = viewConfiguration.touchSlop
                var dragged = false

                try {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Final)
                        val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                        if ((change.position - downPosition).getDistance() > touchSlop) {
                            dragged = true
                            isTouchPressed = false
                        }
                        if (!change.pressed) {
                            isTouchPressed = false
                            if (!dragged &&
                                !handledInCurrentGesture &&
                                (change.position - downPosition).getDistance() <= touchSlop
                            ) {
                                handledInCurrentGesture = true
                                fireClick()
                            }
                            break
                        }
                    }
                } finally {
                    isTouchPressed = false
                }
            }
        }
        .clickable(
            interactionSource = interactionSource,
            indication = LocalIndication.current,
            enabled = enabled,
            onClick = {
                if (!handledInCurrentGesture) {
                    handledInCurrentGesture = true
                    fireClick()
                }
            }
        )
}

class ExpressivePressController internal constructor(
    val interactionSource: MutableInteractionSource,
    private val haptic: HapticFeedback,
    enabled: Boolean,
    enableHaptics: Boolean,
    onClick: () -> Unit
) {
    internal var enabledState by mutableStateOf(enabled)
    internal var enableHapticsState by mutableStateOf(enableHaptics)
    internal var hapticLevelState by mutableStateOf(HapticLevel.LIGHT)
    internal var onClickState: () -> Unit = onClick
    internal var isTouchPressed by mutableStateOf(false)
    internal var handledInCurrentGesture by mutableStateOf(false)

    fun onPrimaryClick() {
        if (!enabledState || handledInCurrentGesture) return
        handledInCurrentGesture = true
        if (enableHapticsState) {
            performConfiguredHaptic(haptic, hapticLevelState)
        }
        onClickState()
    }

    internal fun onInertiaFallbackUp() {
        if (!enabledState || handledInCurrentGesture) return
        handledInCurrentGesture = true
        if (enableHapticsState) {
            performConfiguredHaptic(haptic, hapticLevelState)
        }
        onClickState()
    }
}

@Composable
fun rememberExpressivePressController(
    enabled: Boolean = true,
    enableHaptics: Boolean = true,
    onClick: () -> Unit
): ExpressivePressController {
    val interactionSource = remember { MutableInteractionSource() }
    val haptic = LocalHapticFeedback.current
    val hapticLevel = LocalUiExperience.current.state.hapticLevel
    val controller = remember(interactionSource, haptic) {
        ExpressivePressController(
            interactionSource = interactionSource,
            haptic = haptic,
            enabled = enabled,
            enableHaptics = enableHaptics,
            onClick = onClick
        )
    }
    controller.enabledState = enabled
    controller.enableHapticsState = enableHaptics
    controller.hapticLevelState = hapticLevel
    controller.onClickState = onClick
    return controller
}

fun Modifier.expressivePressFeedback(
    controller: ExpressivePressController
): Modifier = composed {
    val isInteractionPressed by controller.interactionSource.collectIsPressedAsState()
    val enabled = controller.enabledState
    val motion = LocalUiExperience.current.motion

    val scale by animateFloatAsState(
        targetValue = if ((controller.isTouchPressed || isInteractionPressed) && enabled) motion.pressScale else 1f,
        animationSpec = motion.floatSpec(),
        label = "expressive_component_press_scale"
    )

    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .pointerInput(controller, enabled) {
            if (!enabled) {
                controller.isTouchPressed = false
                return@pointerInput
            }
            awaitEachGesture {
                val down = awaitFirstDown(
                    requireUnconsumed = false,
                    pass = PointerEventPass.Initial
                )
                controller.handledInCurrentGesture = false
                controller.isTouchPressed = true
                val downPosition = down.position
                val pointerId = down.id
                val touchSlop = viewConfiguration.touchSlop
                var dragged = false

                try {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Final)
                        val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                        if ((change.position - downPosition).getDistance() > touchSlop) {
                            dragged = true
                            controller.isTouchPressed = false
                        }
                        if (!change.pressed) {
                            controller.isTouchPressed = false
                            if (!dragged &&
                                !controller.handledInCurrentGesture &&
                                (change.position - downPosition).getDistance() <= touchSlop
                            ) {
                                controller.onInertiaFallbackUp()
                            }
                            break
                        }
                    }
                } finally {
                    controller.isTouchPressed = false
                }
            }
        }
}

@Composable
fun EmergencyAlertBanner(
    alert: EmergencyAlert?,
    dismissedId: String?,
    onDismiss: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val visible = alert != null && alert.isActive && alert.postId != dismissedId
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(spring()) + expandVertically(spring()),
        exit = fadeOut(spring()) + shrinkVertically(spring()),
        modifier = modifier
    ) {
        if (alert != null) {
            val powerColors = LocalPowerColors.current
            var isExpanded by rememberSaveable(alert.postId) { mutableStateOf(false) }

            val bannerShape = RoundedCornerShape(24.dp)
            Surface(
                shape = bannerShape,
                color = powerColors.emergencyContainer,
                contentColor = powerColors.onEmergencyContainer,
                border = BorderStroke(
                    width = 1.dp,
                    color = powerColors.emergencyAccent.copy(alpha = 0.45f)
                ),
                tonalElevation = 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(bannerShape)
                    .expressiveClick { isExpanded = !isExpanded }
                    .animateContentSize(
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioLowBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    )
                    .testTag("emergency_alert_banner")
            ) {
                Row(
                    modifier = Modifier.padding(start = 16.dp, top = 14.dp, bottom = 14.dp, end = 8.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(powerColors.emergencyAccent.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = powerColors.emergencyAccent,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = alert.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        if (alert.publishedDisplayUk.isNotBlank()) {
                            Text(
                                text = alert.publishedDisplayUk,
                                style = MaterialTheme.typography.labelSmall,
                                color = powerColors.onEmergencyContainer.copy(alpha = 0.78f)
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = alert.message,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = if (isExpanded) Int.MAX_VALUE else 4,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = { onDismiss(alert.postId) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("dismiss_emergency_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.cd_dismiss_alert),
                            tint = powerColors.onEmergencyContainer
                        )
                    }
                }
            }
        }
    }
}

fun shouldShowGopBanner(gop: GopAlert?, currentLocalDate: LocalDate): Boolean {
    if (gop == null || !gop.isActive || gop.isDismissed) return false
    val targetDate = runCatching { LocalDate.parse(gop.targetDateIso) }.getOrNull() ?: return false
    return currentLocalDate == targetDate || currentLocalDate == targetDate.minusDays(1)
}

internal fun extractGopSnippet(text: String): String {
    val normalized = text.lines()
        .map { it.trim() }
        .filter { it.isNotBlank() }
        .joinToString(" ")
        .replace(Regex("\\s+"), " ")
        .trim()

    val dateTimeMatch = Regex(
        "(\\d{1,2}\\s+(?:січня|лютого|березня|квітня|травня|червня|липня|серпня|вересня|жовтня|листопада|грудня)" +
            "(?:\\s+з\\s+\\d{1,2}:\\d{2}\\s+до\\s+\\d{1,2}:\\d{2})?)",
        RegexOption.IGNORE_CASE
    ).find(normalized)

    return if (normalized.length <= 180) {
        normalized
    } else if (dateTimeMatch != null) {
        val prefix = dateTimeMatch.groupValues[1]
        val remaining = normalized.take(160).trimEnd()
        if (remaining.contains(prefix, ignoreCase = true)) {
            "$remaining…"
        } else {
            "$prefix — $remaining…"
        }
    } else {
        "${normalized.take(180).trimEnd()}…"
    }
}

@Composable
fun GopAlertBanner(
    gop: GopAlert?,
    currentLocalDate: LocalDate,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val visible = shouldShowGopBanner(gop, currentLocalDate)
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(spring()) + expandVertically(spring()),
        exit = fadeOut(spring()) + shrinkVertically(spring()),
        modifier = modifier
    ) {
        if (gop != null) {
            val containerColor = MaterialTheme.colorScheme.secondaryContainer
            val contentColor = MaterialTheme.colorScheme.onSecondaryContainer
            val accentColor = MaterialTheme.colorScheme.secondary
            var isExpanded by rememberSaveable(gop.timestampIso) { mutableStateOf(false) }

            val gopBannerShape = RoundedCornerShape(24.dp)
            Surface(
                shape = gopBannerShape,
                color = containerColor,
                contentColor = contentColor,
                border = BorderStroke(
                    width = 1.dp,
                    color = accentColor.copy(alpha = 0.35f)
                ),
                tonalElevation = 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(gopBannerShape)
                    .expressiveClick { isExpanded = !isExpanded }
                    .animateContentSize(
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioLowBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    )
                    .testTag("gop_alert_banner")
            ) {
                Row(
                    modifier = Modifier.padding(start = 16.dp, top = 14.dp, bottom = 14.dp, end = 8.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(accentColor.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = stringResource(R.string.gop_banner_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = accentColor.copy(alpha = 0.14f),
                            contentColor = contentColor
                        ) {
                            Text(
                                text = stringResource(R.string.gop_banner_badge),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                        val displayBody = if (isExpanded) {
                            gop.text.trim()
                        } else {
                            extractGopSnippet(gop.text)
                        }
                        if (displayBody.isNotBlank()) {
                            Text(
                                text = displayBody,
                                style = MaterialTheme.typography.bodySmall,
                                color = contentColor.copy(alpha = 0.9f),
                                maxLines = if (isExpanded) Int.MAX_VALUE else 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("dismiss_gop_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.cd_dismiss_gop),
                            tint = contentColor
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun OfflineCacheChip(
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        modifier = modifier.testTag("offline_cache_chip")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.WifiOff,
                contentDescription = null,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = stringResource(R.string.status_offline_cache),
                style = MaterialTheme.typography.labelSmall
            )
        }
    }
}

@Composable
fun NetworkErrorBanner(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.errorContainer,
        contentColor = MaterialTheme.colorScheme.onErrorContainer,
        modifier = modifier
            .fillMaxWidth()
            .testTag("network_error_banner")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.WifiOff,
                contentDescription = null,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.weight(1f)
            )
            val retryPressController = rememberExpressivePressController(onClick = onRetry)
            FilledTonalButton(
                onClick = retryPressController::onPrimaryClick,
                interactionSource = retryPressController.interactionSource,
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                ),
                modifier = Modifier
                    .expressivePressFeedback(retryPressController)
                    .minimumInteractiveComponentSize()
                    .testTag("retry_network_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = stringResource(R.string.action_retry),
                    style = MaterialTheme.typography.labelMedium
                )
            }
        }
    }
}

@Composable
fun HeroCountdownCard(
    state: PowerCountdownState,
    customization: UiCustomizationState = UiCustomizationState(),
    isAirAlertActive: Boolean = false,
    onClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val powerColors = LocalPowerColors.current
    val experience = LocalUiExperience.current
    val motion = experience.motion
    val density = experience.density
    val isDarkTheme = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val onPalette = resolveExtendedOnPalette(experience.state, isDarkTheme)
    val warningPalette = resolveExtendedWarningPalette(experience.state, isDarkTheme)
    val offPalette = resolveExtendedOffPalette(experience.state, isDarkTheme)
    val isPowerOn = state.isPowerOn
    val isImminentOutage = state is PowerCountdownState.PowerOnUpcomingOutage &&
        state.secondsRemaining in 0L..600L

    val activeStatePalette = when {
        isImminentOutage -> warningPalette
        isPowerOn -> onPalette
        else -> offPalette
    }

    val animatedCorner by animateDpAsState(
        targetValue = customization.cornerRadius.dp,
        animationSpec = motion.dpSpec(),
        label = "hero_corner_radius"
    )
    val cardShape = RoundedCornerShape(animatedCorner)

    val targetStartColor = when (customization.heroStyle) {
        CardStyle.SOLID_TONAL -> activeStatePalette.container
        CardStyle.OUTLINE -> MaterialTheme.colorScheme.surface
        CardStyle.GRADIENT -> activeStatePalette.container
    }

    val targetEndColor = when (customization.heroStyle) {
        CardStyle.SOLID_TONAL -> targetStartColor
        CardStyle.OUTLINE -> MaterialTheme.colorScheme.surface
        CardStyle.GRADIENT -> activeStatePalette.containerEnd
    }

    val targetContentColor = when (customization.heroStyle) {
        CardStyle.SOLID_TONAL -> activeStatePalette.onContainer
        CardStyle.OUTLINE -> MaterialTheme.colorScheme.onSurface
        CardStyle.GRADIENT -> activeStatePalette.onContainer
    }

    val targetAccentColor = activeStatePalette.accent
    val targetPillContentColor = activeStatePalette.onAccent

    val startColor by animateColorAsState(
        targetValue = targetStartColor,
        animationSpec = motion.colorSpec(),
        label = "hero_start_color"
    )
    val endColor by animateColorAsState(
        targetValue = targetEndColor,
        animationSpec = motion.colorSpec(),
        label = "hero_end_color"
    )
    val contentColor by animateColorAsState(
        targetValue = targetContentColor,
        animationSpec = motion.colorSpec(),
        label = "hero_content_color"
    )
    val accentColor by animateColorAsState(
        targetValue = targetAccentColor,
        animationSpec = motion.colorSpec(),
        label = "hero_accent_color"
    )
    val pillContentColor by animateColorAsState(
        targetValue = targetPillContentColor,
        animationSpec = motion.colorSpec(),
        label = "hero_pill_content_color"
    )

    val cardBorder = if (customization.heroStyle == CardStyle.OUTLINE) {
        val outlineBorderColor = if (isPowerOn) {
            accentColor
        } else {
            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
        }
        BorderStroke(1.5.dp, outlineBorderColor)
    } else {
        BorderStroke(1.dp, accentColor.copy(alpha = 0.28f))
    }

    val progressFraction = when (state) {
        is PowerCountdownState.PowerOnUpcomingOutage -> state.progress
        is PowerCountdownState.PowerOffUntilOn -> state.progress
        is PowerCountdownState.PowerOnNoMoreToday -> 1f
        is PowerCountdownState.NoScheduleAvailable -> 0f
    }
    val animatedProgress by animateFloatAsState(
        targetValue = progressFraction,
        animationSpec = motion.floatSpec(),
        label = "countdown_progress"
    )

    val timerTextStyle = TimerDisplayStyle.copy(
        fontSize = density.timerFontSize,
        lineHeight = density.timerLineHeight,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = (-1.5).sp,
        fontFeatureSettings = "tnum"
    )

    Card(
        shape = cardShape,
        border = cardBorder,
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        modifier = modifier
            .fillMaxWidth()
            .clip(cardShape)
            .expressiveClick(onClick = onClick)
            .animateContentSize(animationSpec = motion.sizeSpec())
            .testTag("hero_countdown_card_${state.queue}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(cardShape)
                .background(
                    brush = Brush.linearGradient(colors = listOf(startColor, endColor)),
                    shape = cardShape
                )
                .padding(density.cardPadding),
            verticalArrangement = Arrangement.spacedBy(density.itemSpacing)
        ) {
            // Top badge row: Contrasting queue rect-pill (14.dp) & circular live status pill (CircleShape)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (customization.heroStyle == CardStyle.OUTLINE) {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    } else {
                        accentColor.copy(alpha = 0.16f)
                    },
                    contentColor = contentColor,
                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.25f)),
                    modifier = Modifier.weight(1f, fill = false).padding(end = 8.dp)
                ) {
                    Text(
                        text = experience.state.displayNameFor(state.queue),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = accentColor,
                    contentColor = pillContentColor,
                    tonalElevation = 2.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = pillContentColor.copy(alpha = 0.2f),
                            modifier = Modifier.size(20.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (isPowerOn) Icons.Rounded.Bolt else Icons.Rounded.FlashOff,
                                    contentDescription = null,
                                    tint = pillContentColor,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }
                        Text(
                            text = if (isPowerOn) {
                                stringResource(R.string.status_power_on)
                            } else {
                                stringResource(R.string.status_power_off)
                            },
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Main countdown block
            when (state) {
                is PowerCountdownState.PowerOnUpcomingOutage -> {
                    val timeStr = formatMinuteOfDay(state.nextChangeMinute)
                    val targetLine = if (state.isTomorrow) {
                        "Вимкнуть завтра о $timeStr"
                    } else {
                        "Вимкнуть о $timeStr"
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "До вимкнення:",
                            style = MaterialTheme.typography.titleMedium,
                            color = contentColor.copy(alpha = 0.85f)
                        )
                        Text(
                            text = formatCountdownHms(state.secondsRemaining),
                            style = timerTextStyle,
                            color = contentColor,
                            modifier = Modifier.testTag("countdown_timer_${state.queue}")
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Schedule,
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = targetLine,
                                style = MaterialTheme.typography.titleMedium,
                                color = contentColor
                            )
                        }
                    }
                }

                is PowerCountdownState.PowerOffUntilOn -> {
                    val timeStr = formatMinuteOfDay(state.nextChangeMinute)
                    val targetLine = if (state.isTomorrow) {
                        "Увімкнуть завтра о $timeStr"
                    } else {
                        "Увімкнуть о $timeStr"
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "До увімкнення:",
                            style = MaterialTheme.typography.titleMedium,
                            color = contentColor.copy(alpha = 0.85f)
                        )
                        Text(
                            text = formatCountdownHms(state.secondsRemaining),
                            style = timerTextStyle,
                            color = contentColor,
                            modifier = Modifier.testTag("countdown_timer_${state.queue}")
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Schedule,
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = targetLine,
                                style = MaterialTheme.typography.titleMedium,
                                color = contentColor
                            )
                        }
                    }
                }

                is PowerCountdownState.PowerOnNoMoreToday -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(32.dp)
                        )
                        Text(
                            text = stringResource(R.string.no_more_outages_today),
                            style = MaterialTheme.typography.titleLarge,
                            color = contentColor
                        )
                    }
                }

                is PowerCountdownState.NoScheduleAvailable -> {
                    Text(
                        text = "Немає опублікованого графіка ГПВ на сьогодні",
                        style = MaterialTheme.typography.titleMedium,
                        color = contentColor.copy(alpha = 0.85f)
                    )
                }
            }

            // Expressive thick rounded linear progress indicator
            if (state is PowerCountdownState.PowerOnUpcomingOutage ||
                state is PowerCountdownState.PowerOffUntilOn
            ) {
                val targetWaveColor = if (
                    isPowerOn &&
                    !isImminentOutage &&
                    isAirAlertActive &&
                    customization.heroStyle != CardStyle.OUTLINE
                ) {
                    powerColors.emergencyAccent
                } else {
                    accentColor
                }
                val waveFillColor by animateColorAsState(
                    targetValue = targetWaveColor,
                    animationSpec = motion.colorSpec(),
                    label = "hero_wave_fill_color"
                )
                ExpressiveIntervalProgressBar(
                    progress = animatedProgress,
                    trackColor = contentColor.copy(alpha = 0.14f),
                    fillColor = waveFillColor,
                    animateWave = motion.animateWave
                )
            }
        }
    }
}

@Composable
fun ExpressiveIntervalProgressBar(
    progress: Float,
    trackColor: Color,
    fillColor: Color,
    animateWave: Boolean = true,
    modifier: Modifier = Modifier
) {
    val phase = if (animateWave) {
        val infiniteTransition = rememberInfiniteTransition(label = "wavy_progress_transition")
        val animatedPhase by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = (2 * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2000, easing = LinearEasing)
            ),
            label = "wavy_progress_phase"
        )
        animatedPhase
    } else {
        0f
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(18.dp)
    ) {
        val clamped = progress.coerceIn(0f, 1f)
        val centerY = size.height / 2f
        val strokePx = 4.dp.toPx()
        val halfStroke = strokePx / 2f
        val trackStrokePx = 3.5.dp.toPx()
        val startMargin = halfStroke
        val endMargin = (size.width - halfStroke).coerceAtLeast(startMargin)
        val activeWidth = size.width * clamped
        val gap = 5.dp.toPx()

        val maxSafeAmplitude = (centerY - halfStroke).coerceAtLeast(0f)
        val amplitude = 3.4.dp.toPx().coerceAtMost(maxSafeAmplitude)
        val wavelength = 20.dp.toPx()
        val isTinyActive = activeWidth <= strokePx * 1.6f

        val inactiveStartX = when {
            clamped <= 0f -> startMargin
            isTinyActive -> (activeWidth + gap).coerceAtLeast(strokePx + gap)
            else -> activeWidth + gap
        }.coerceAtMost(endMargin)

        // Smooth flat remaining track line
        if (clamped < 0.99f && inactiveStartX < endMargin) {
            drawLine(
                color = trackColor.copy(alpha = (trackColor.alpha * 1.4f).coerceAtMost(0.42f)),
                start = Offset(inactiveStartX, centerY),
                end = Offset(endMargin, centerY),
                strokeWidth = trackStrokePx,
                cap = StrokeCap.Round
            )
            // M3 Expressive end-stop indicator dot on remaining track
            drawCircle(
                color = fillColor.copy(alpha = 0.55f),
                radius = 2.dp.toPx(),
                center = Offset(endMargin, centerY)
            )
        }

        // Active elapsed portion: clean dot near 0%, full bounded sine wave thereafter
        if (clamped > 0f) {
            if (isTinyActive) {
                drawCircle(
                    color = fillColor,
                    radius = halfStroke,
                    center = Offset(halfStroke, centerY)
                )
            } else {
                val waveEndX = (activeWidth - halfStroke).coerceIn(startMargin, endMargin)
                val minY = (centerY - amplitude).coerceAtLeast(halfStroke)
                val maxY = (centerY + amplitude).coerceAtMost((size.height - halfStroke).coerceAtLeast(minY))

                val wavePath = Path()
                val stepPx = 2.dp.toPx().coerceAtLeast(1f)
                var x = startMargin
                var first = true
                while (x <= waveEndX) {
                    val angle = ((x - startMargin) / wavelength) * (2f * PI.toFloat()) + phase
                    val y = (centerY + sin(angle) * amplitude).coerceIn(minY, maxY)
                    if (first) {
                        wavePath.moveTo(x, y)
                        first = false
                    } else {
                        wavePath.lineTo(x, y)
                    }
                    x += stepPx
                }
                val finalAngle = ((waveEndX - startMargin) / wavelength) * (2f * PI.toFloat()) + phase
                val finalY = (centerY + sin(finalAngle) * amplitude).coerceIn(minY, maxY)
                if (first) {
                    wavePath.moveTo(startMargin, finalY)
                }
                wavePath.lineTo(waveEndX, finalY)

                drawPath(
                    path = wavePath,
                    color = fillColor,
                    style = Stroke(
                        width = strokePx,
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QueueScheduleDetailCard(
    queue: String,
    daySchedule: DaySchedule,
    currentMinuteOfDay: Int?,
    customization: UiCustomizationState = UiCustomizationState(),
    isAirAlertActive: Boolean = false,
    queueAlias: String? = null,
    onCopySchedule: ((String) -> Unit)? = null,
    onShareSchedule: ((String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val intervals = daySchedule.intervalsFor(queue)
    val summary = remember(intervals) { computeDailyOutageSummary(intervals) }
    val cleanAlias = queueAlias?.trim()?.takeIf { it.isNotEmpty() }
    val shareText = remember(queue, cleanAlias, daySchedule) {
        formatScheduleShareText(queue, cleanAlias, daySchedule)
    }
    val experience = LocalUiExperience.current
    val motion = experience.motion
    val density = experience.density
    val isDarkTheme = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val onPalette = resolveExtendedOnPalette(experience.state, isDarkTheme)
    val offPalette = resolveExtendedOffPalette(experience.state, isDarkTheme)
    val animatedCorner by animateDpAsState(
        targetValue = customization.cornerRadius.dp,
        animationSpec = motion.dpSpec(),
        label = "detail_card_corner"
    )

    val cardTitle = if (cleanAlias != null) {
        "Черга $queue • $cleanAlias"
    } else {
        "Черга $queue"
    }

    Surface(
        shape = RoundedCornerShape(animatedCorner),
        color = MaterialTheme.colorScheme.surfaceContainer,
        tonalElevation = 1.dp,
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(animationSpec = motion.sizeSpec())
            .testTag("schedule_detail_card_$queue")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(density.innerPadding),
            verticalArrangement = Arrangement.spacedBy(density.itemSpacing)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "$cardTitle · ${daySchedule.displayDateUk}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (summary.outageMinutes == 0) {
                            "Відключень не заплановано"
                        } else {
                            "Без світла: ${formatDurationMinutesUk(summary.outageMinutes)}"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (summary.outageMinutes == 0) {
                            onPalette.accent
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }

                if (onCopySchedule != null || onShareSchedule != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (onCopySchedule != null) {
                            IconButton(
                                onClick = { onCopySchedule(shareText) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("copy_schedule_button_$queue")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = stringResource(R.string.cd_copy_schedule),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        if (onShareSchedule != null) {
                            IconButton(
                                onClick = { onShareSchedule(shareText) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("share_schedule_button_$queue")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Share,
                                    contentDescription = stringResource(R.string.cd_share_schedule),
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                } else {
                    Surface(
                        shape = CircleShape,
                        color = if (summary.outageMinutes == 0) {
                            onPalette.container
                        } else {
                            MaterialTheme.colorScheme.secondaryContainer
                        }
                    ) {
                        Text(
                            text = if (summary.outageMinutes == 0) "0 год" else formatDurationMinutesUk(summary.outageMinutes),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (summary.outageMinutes == 0) {
                                onPalette.onContainer
                            } else {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            },
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            // Daily outage summary strip
            if (summary.outageCount == 0) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = onPalette.container.copy(alpha = 0.72f),
                    contentColor = onPalette.onContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("daily_summary_strip_$queue")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = onPalette.accent,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = stringResource(R.string.summary_all_day_on),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.8f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("daily_summary_strip_$queue")
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(CircleShape)
                                .background(offPalette.accent.copy(alpha = 0.25f))
                        ) {
                            if (summary.powerOnMinutes > 0) {
                                Box(
                                    modifier = Modifier
                                        .weight(summary.powerOnMinutes.toFloat())
                                        .fillMaxSize()
                                        .background(onPalette.accent)
                                )
                            }
                            if (summary.outageMinutes > 0) {
                                Box(
                                    modifier = Modifier
                                        .weight(summary.outageMinutes.toFloat())
                                        .fillMaxSize()
                                        .background(offPalette.accent)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Зі світлом: ${formatDurationMinutesUk(summary.powerOnMinutes)} (${summary.powerOnPercent}%)",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = onPalette.accent
                            )
                            Text(
                                text = "Без: ${formatDurationMinutesUk(summary.outageMinutes)} (${summary.outagePercent}%)",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = offPalette.accent
                            )
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.secondaryContainer
                            ) {
                                Text(
                                    text = "${summary.outageCount} відкл.",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                )
                            }
                            Surface(
                                shape = CircleShape,
                                color = offPalette.container.copy(alpha = 0.72f)
                            ) {
                                Text(
                                    text = "найдовше: ${formatDurationMinutesUk(summary.longestIntervalMinutes)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = offPalette.onContainer,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Visual 24-hour segmented bar
            Timeline24HourBar(
                intervals = intervals,
                currentMinuteOfDay = currentMinuteOfDay,
                customization = customization,
                isAirAlertActive = isAirAlertActive
            )

            // Grouped outage intervals container (M3 Expressive nested grouping)
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                tonalElevation = 0.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("schedule_intervals_group_$queue")
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(10.dp)
                ) {
                    if (intervals.isEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = onPalette.container.copy(alpha = 0.65f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = onPalette.accent,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Світло буде протягом усієї доби",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = onPalette.onContainer
                                )
                            }
                        }
                    } else {
                        intervals.forEach { interval ->
                            val isActiveNow = currentMinuteOfDay != null &&
                                currentMinuteOfDay >= interval.startMinute &&
                                currentMinuteOfDay < interval.endMinute

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isActiveNow) {
                                    offPalette.container
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerLow
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (isActiveNow) {
                                                        offPalette.accent
                                                    } else {
                                                        offPalette.accent.copy(alpha = 0.7f)
                                                    }
                                                )
                                        )
                                        Text(
                                            text = interval.formatRange(),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isActiveNow) {
                                                offPalette.onContainer
                                            } else {
                                                MaterialTheme.colorScheme.onSurface
                                            }
                                        )
                                        if (isActiveNow) {
                                            Text(
                                                text = "• зараз",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = offPalette.accent,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                    Text(
                                        text = interval.formatDurationUk(),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (isActiveNow) {
                                            offPalette.onContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

internal data class TimelineSegment(
    val startMinute: Int,
    val endMinute: Int,
    val isOutage: Boolean
)

internal fun buildTimelineSegments(intervals: List<OutageInterval>): List<TimelineSegment> {
    val mergedOutages = mutableListOf<Pair<Int, Int>>()
    intervals
        .map { it.startMinute.coerceIn(0, 1440) to it.endMinute.coerceIn(0, 1440) }
        .filter { (start, end) -> end > start }
        .sortedBy { it.first }
        .forEach { (start, end) ->
            val last = mergedOutages.lastOrNull()
            if (last != null && start <= last.second) {
                mergedOutages[mergedOutages.lastIndex] = last.first to maxOf(last.second, end)
            } else {
                mergedOutages.add(start to end)
            }
        }

    val segments = mutableListOf<TimelineSegment>()
    var cursor = 0
    for ((start, end) in mergedOutages) {
        if (start > cursor) {
            segments.add(TimelineSegment(cursor, start, isOutage = false))
        }
        segments.add(TimelineSegment(start, end, isOutage = true))
        cursor = end
    }
    if (cursor < 1440) {
        segments.add(TimelineSegment(cursor, 1440, isOutage = false))
    }
    return segments
}

@Composable
fun Timeline24HourBar(
    intervals: List<OutageInterval>,
    currentMinuteOfDay: Int?,
    customization: UiCustomizationState = UiCustomizationState(),
    isAirAlertActive: Boolean = false,
    modifier: Modifier = Modifier
) {
    val powerColors = LocalPowerColors.current
    val experience = LocalUiExperience.current
    val motion = experience.motion
    val isMonochrome = customization.timelineStyle == CardStyle.OUTLINE
    val isDarkSurface = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val onPalette = resolveExtendedOnPalette(experience.state, isDarkSurface)
    val offPalette = resolveExtendedOffPalette(experience.state, isDarkSurface)
    val onColor = onPalette.accent.copy(alpha = 0.85f)
    val offColor = offPalette.accent
    val monoDarkTrack = if (isDarkSurface) {
        MaterialTheme.colorScheme.surfaceContainerLowest
    } else {
        MaterialTheme.colorScheme.inverseSurface
    }
    val monoTrackStroke = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f)
    val monoOutageFill = if (isDarkSurface) {
        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.88f)
    } else {
        MaterialTheme.colorScheme.inverseOnSurface
    }
    val markerColor = MaterialTheme.colorScheme.onSurface
    val markerRingColor = MaterialTheme.colorScheme.surface
    val markerGlowDotColor = when {
        isMonochrome -> onPalette.accent
        isAirAlertActive -> powerColors.emergencyAccent
        else -> onPalette.accent
    }

    val containerCornerTarget = when (customization.cornerRadius) {
        CornerRadiusOption.ULTRA_ROUNDED -> 22.dp
        CornerRadiusOption.ROUNDED -> 16.dp
        CornerRadiusOption.COMPACT -> 10.dp
    }
    val animatedContainerCorner by animateDpAsState(
        targetValue = containerCornerTarget,
        animationSpec = motion.dpSpec(),
        label = "timeline_container_corner"
    )
    val containerShape = RoundedCornerShape(animatedContainerCorner)

    val capsuleCornerDp = when (customization.cornerRadius) {
        CornerRadiusOption.ULTRA_ROUNDED -> 8.dp
        CornerRadiusOption.ROUNDED -> 6.dp
        CornerRadiusOption.COMPACT -> 4.dp
    }
    val segments = buildTimelineSegments(intervals)

    Surface(
        shape = containerShape,
        color = if (isMonochrome) {
            MaterialTheme.colorScheme.surface
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.5f)
        },
        border = if (isMonochrome) {
            BorderStroke(1.5.dp, onPalette.accent)
        } else {
            null
        },
        modifier = modifier
            .fillMaxWidth()
            .testTag("timeline_24h_container")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(34.dp)
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val barTop = 9.dp.toPx()
                    val barHeight = 18.dp.toPx()
                    val capsuleCornerPx = capsuleCornerDp.toPx().coerceAtMost(barHeight / 2f)
                    val capsuleCorner = CornerRadius(capsuleCornerPx, capsuleCornerPx)
                    val halfGap = 1.5.dp.toPx()

                    segments.forEachIndexed { index, segment ->
                        val rawStart = (segment.startMinute / 1440f) * size.width
                        val rawEnd = (segment.endMinute / 1440f) * size.width
                        val left = if (index == 0) 0f else rawStart + halfGap
                        val right = if (index == segments.lastIndex) size.width else rawEnd - halfGap
                        val segWidth = (right - left).coerceAtLeast(3.dp.toPx())
                        val clampedLeft = left.coerceAtMost(size.width - segWidth)

                        if (isMonochrome) {
                            val fill = if (segment.isOutage) monoOutageFill else monoDarkTrack
                            drawRoundRect(
                                color = fill,
                                topLeft = Offset(clampedLeft, barTop),
                                size = Size(segWidth, barHeight),
                                cornerRadius = capsuleCorner
                            )
                            drawRoundRect(
                                color = monoTrackStroke,
                                topLeft = Offset(clampedLeft, barTop),
                                size = Size(segWidth, barHeight),
                                cornerRadius = capsuleCorner,
                                style = Stroke(width = 1.4.dp.toPx())
                            )
                        } else {
                            val fill = if (segment.isOutage) offColor else onColor
                            drawRoundRect(
                                color = fill,
                                topLeft = Offset(clampedLeft, barTop),
                                size = Size(segWidth, barHeight),
                                cornerRadius = capsuleCorner
                            )
                        }
                    }

                    // Subtle 6-hour tick markers below capsules (06, 12, 18)
                    val tickMinutes = listOf(360, 720, 1080)
                    tickMinutes.forEach { m ->
                        val x = (m / 1440f) * size.width
                        drawLine(
                            color = markerColor.copy(alpha = 0.25f),
                            start = Offset(x, barTop + barHeight + 2.dp.toPx()),
                            end = Offset(x, size.height),
                            strokeWidth = 1.2.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(3f, 3f), 0f)
                        )
                    }

                    // Distinct vertical pill current-time marker with glowing accent dot on top
                    if (currentMinuteOfDay != null) {
                        val markerX = ((currentMinuteOfDay.coerceIn(0, 1440)) / 1440f) * size.width
                        val pillWidth = 3.5.dp.toPx()
                        val haloWidth = 6.dp.toPx()
                        val dotCenter = Offset(markerX, 4.5.dp.toPx())

                        // Surface halo behind pill
                        drawRoundRect(
                            color = markerRingColor,
                            topLeft = Offset(markerX - haloWidth / 2f, 4.dp.toPx()),
                            size = Size(haloWidth, size.height - 5.dp.toPx()),
                            cornerRadius = CornerRadius(haloWidth / 2f, haloWidth / 2f)
                        )
                        // Vertical pill indicator
                        drawRoundRect(
                            color = markerColor,
                            topLeft = Offset(markerX - pillWidth / 2f, 5.dp.toPx()),
                            size = Size(pillWidth, size.height - 7.dp.toPx()),
                            cornerRadius = CornerRadius(pillWidth / 2f, pillWidth / 2f)
                        )
                        // Glowing accent dot on top
                        drawCircle(
                            color = markerGlowDotColor.copy(alpha = 0.30f),
                            radius = 6.5.dp.toPx(),
                            center = dotCenter
                        )
                        drawCircle(
                            color = markerGlowDotColor,
                            radius = 3.6.dp.toPx(),
                            center = dotCenter
                        )
                    }
                }
            }

            // Hour labels row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                listOf("00:00", "06:00", "12:00", "18:00", "24:00").forEach { label ->
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isMonochrome) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            }
        }
    }
}
