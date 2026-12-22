package com.example.ui.screens

import android.content.Intent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.NightlightRound
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.BackgroundMode
import com.example.data.MotionProfile
import com.example.data.ScheduleCalculator
import com.example.data.UiCustomizationState
import com.example.data.contrastColorFor
import com.example.data.resolveBackgroundPrimaryColor
import com.example.model.AirAlertStatus
import com.example.model.KYIV_ZONE
import com.example.model.ScheduleDay
import com.example.ui.SvitloUiState
import com.example.ui.components.AirAlertStatusPill
import com.example.ui.components.CompactQueueDropdownButton
import com.example.ui.components.EmergencyAlertBanner
import com.example.ui.components.GopAlertBanner
import com.example.ui.components.HeroCountdownCard
import com.example.ui.components.NetworkErrorBanner
import com.example.ui.components.OfflineCacheChip
import com.example.ui.components.QueueScheduleDetailCard
import com.example.ui.components.QueueSelectorBottomSheet
import com.example.ui.components.expressivePressFeedback
import com.example.ui.components.rememberExpressivePressController
import com.example.ui.theme.LocalUiExperience
import kotlinx.coroutines.delay
import java.time.ZonedDateTime

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SvitloHomeScreen(
    uiState: SvitloUiState,
    airAlertStatus: AirAlertStatus,
    uiCustomization: UiCustomizationState = UiCustomizationState(),
    onRefresh: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenWarningsTab: () -> Unit,
    onToggleQueue: (String) -> Unit,
    onSaveQueueAlias: (String, String) -> Unit = { _, _ -> },
    onShowMessage: (String) -> Unit = {},
    onSelectDay: (ScheduleDay) -> Unit,
    onDismissEmergency: (String) -> Unit,
    onDismissGop: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val experience = LocalUiExperience.current
    val motion = experience.motion
    val density = experience.density
    val copiedMessage = stringResource(R.string.schedule_copied_snackbar)
    val shareChooserTitle = stringResource(R.string.share_schedule_chooser_title)

    // Tick every second for live countdown timers and current-time timeline marker
    var nowKyiv by remember { mutableStateOf(ZonedDateTime.now(KYIV_ZONE)) }
    LaunchedEffect(Unit) {
        while (true) {
            nowKyiv = ZonedDateTime.now(KYIV_ZONE)
            delay(1_000L)
        }
    }

    val currentMinuteOfDay = nowKyiv.hour * 60 + nowKyiv.minute
    val isAirAlertActive = airAlertStatus is AirAlertStatus.Red ||
        airAlertStatus is AirAlertStatus.Yellow
    var showQueueSelectorSheet by rememberSaveable { mutableStateOf(false) }

    val isCustomBackground = uiCustomization.bgMode != BackgroundMode.SYSTEM
    val bgContrastColor = if (isCustomBackground) {
        contrastColorFor(resolveBackgroundPrimaryColor(uiCustomization))
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val bgSecondaryContrastColor = if (isCustomBackground) {
        bgContrastColor.copy(alpha = 0.78f)
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = if (isCustomBackground) Color.Transparent else MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.systemBars.only(
            WindowInsetsSides.Top + WindowInsetsSides.Horizontal
        ),
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = if (isCustomBackground) Color.Transparent else MaterialTheme.colorScheme.surface,
                    titleContentColor = bgContrastColor,
                    actionIconContentColor = bgContrastColor
                ),
                title = {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.topbar_title_svitlo),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (uiState.isOfflineFallback) {
                                OfflineCacheChip()
                            }
                        }
                        Text(
                            text = uiState.lastSyncLabel ?: "Черкасиобленерго",
                            style = MaterialTheme.typography.bodySmall,
                            color = bgSecondaryContrastColor,
                            modifier = Modifier.testTag("last_sync_subtitle")
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Settings,
                            contentDescription = stringResource(R.string.cd_settings)
                        )
                    }
                    IconButton(
                        onClick = onRefresh,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("refresh_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = stringResource(R.string.cd_refresh)
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        PullToRefreshBox(
            isRefreshing = uiState.isRefreshing,
            onRefresh = onRefresh,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (uiState.isInitialLoading) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier.padding(24.dp)
                    ) {
                        CircularProgressIndicator(
                            strokeWidth = 5.dp,
                            modifier = Modifier
                                .size(52.dp)
                                .testTag("initial_loading_indicator")
                        )
                        Text(
                            text = stringResource(R.string.loading_schedule),
                            style = MaterialTheme.typography.titleMedium,
                            color = bgSecondaryContrastColor
                        )
                    }
                }
            } else {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    LazyColumn(
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 8.dp,
                            bottom = 112.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(density.sectionSpacing),
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 720.dp)
                            .testTag("svitlo_home_list")
                    ) {
                        // Emergency Outage Alert Banner (ГАВ)
                        item(key = "emergency_banner") {
                            EmergencyAlertBanner(
                                alert = uiState.channelData?.emergencyAlert,
                                dismissedId = uiState.dismissedEmergencyPostId,
                                onDismiss = onDismissEmergency
                            )
                        }

                        // GOP Alert Banner (ГОП — промисловість та бізнес)
                        item(key = "gop_banner") {
                            GopAlertBanner(
                                gop = uiState.gopAlert,
                                currentLocalDate = nowKyiv.toLocalDate(),
                                onDismiss = onDismissGop
                            )
                        }

                        // Network Error Banner (shows while keeping cached data visible)
                        if (uiState.errorMessage != null) {
                            item(key = "error_banner") {
                                NetworkErrorBanner(
                                    message = uiState.errorMessage,
                                    onRetry = onRefresh
                                )
                            }
                        }

                        // Smart Compact Queue Selector Dropdown Button
                        item(key = "queue_selector") {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 2.dp)
                                    .testTag("queue_selector_row")
                            ) {
                                Text(
                                    text = "Ваші черги",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = bgSecondaryContrastColor,
                                    modifier = Modifier.padding(end = 12.dp)
                                )
                                CompactQueueDropdownButton(
                                    selectedQueues = uiState.selectedQueues,
                                    onClick = { showQueueSelectorSheet = true }
                                )
                            }
                        }

                        // Empty queue selection state
                        if (uiState.selectedQueues.isEmpty()) {
                            item(key = "empty_queues_card") {
                                EmptyQueuesPromptCard(cornerRadius = uiCustomization.cornerRadius.dp)
                            }
                            item(key = "air_alert_pill") {
                                AirAlertStatusPill(
                                    status = airAlertStatus,
                                    nowEpochMillis = nowKyiv.toInstant().toEpochMilli(),
                                    onClick = onOpenWarningsTab,
                                    isRefreshing = uiState.isRefreshing,
                                    customization = uiCustomization
                                )
                            }
                        } else {
                            // Hero Countdown Cards (one per selected queue)
                            items(
                                items = uiState.selectedQueues,
                                key = { "hero_$it" }
                            ) { queue ->
                                val countdownState = ScheduleCalculator.computeCountdown(
                                    queue = queue,
                                    todaySchedule = uiState.channelData?.todaySchedule,
                                    tomorrowSchedule = uiState.channelData?.tomorrowSchedule,
                                    nowKyiv = nowKyiv
                                )
                                HeroCountdownCard(
                                    state = countdownState,
                                    customization = uiCustomization,
                                    isAirAlertActive = isAirAlertActive,
                                    onClick = { showQueueSelectorSheet = true }
                                )
                            }

                            // Air Alert Status Pill directly below Hero countdown card(s)
                            item(key = "air_alert_pill") {
                                AirAlertStatusPill(
                                    status = airAlertStatus,
                                    nowEpochMillis = nowKyiv.toInstant().toEpochMilli(),
                                    onClick = onOpenWarningsTab,
                                    isRefreshing = uiState.isRefreshing,
                                    customization = uiCustomization
                                )
                            }

                            // Day Toggle (Сьогодні | Завтра)
                            item(key = "day_toggle") {
                                val todayLabel = uiState.channelData?.todaySchedule?.displayDateUk
                                    ?.let { "Сьогодні ($it)" }
                                    ?: stringResource(R.string.day_today)
                                val tomorrowLabel = uiState.channelData?.tomorrowSchedule?.displayDateUk
                                    ?.let { "Завтра ($it)" }
                                    ?: stringResource(R.string.day_tomorrow)

                                val daySegmentedColors = if (isCustomBackground) {
                                    SegmentedButtonDefaults.colors(
                                        inactiveContainerColor = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.78f),
                                        inactiveContentColor = MaterialTheme.colorScheme.onSurface
                                    )
                                } else {
                                    SegmentedButtonDefaults.colors()
                                }

                                SingleChoiceSegmentedButtonRow(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("day_segmented_row")
                                ) {
                                    val todayPressController = rememberExpressivePressController {
                                        onSelectDay(ScheduleDay.TODAY)
                                    }
                                    SegmentedButton(
                                        selected = uiState.selectedDay == ScheduleDay.TODAY,
                                        onClick = todayPressController::onPrimaryClick,
                                        interactionSource = todayPressController.interactionSource,
                                        colors = daySegmentedColors,
                                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                                        icon = {
                                            SegmentedButtonDefaults.Icon(
                                                active = uiState.selectedDay == ScheduleDay.TODAY
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.WbSunny,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        },
                                        modifier = Modifier
                                            .expressivePressFeedback(todayPressController)
                                            .minimumInteractiveComponentSize()
                                            .testTag("day_tab_today")
                                    ) {
                                        Text(
                                            text = todayLabel,
                                            maxLines = 1
                                        )
                                    }

                                    val tomorrowPressController = rememberExpressivePressController {
                                        onSelectDay(ScheduleDay.TOMORROW)
                                    }
                                    SegmentedButton(
                                        selected = uiState.selectedDay == ScheduleDay.TOMORROW,
                                        onClick = tomorrowPressController::onPrimaryClick,
                                        interactionSource = tomorrowPressController.interactionSource,
                                        colors = daySegmentedColors,
                                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                                        icon = {
                                            SegmentedButtonDefaults.Icon(
                                                active = uiState.selectedDay == ScheduleDay.TOMORROW
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.NightlightRound,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        },
                                        modifier = Modifier
                                            .expressivePressFeedback(tomorrowPressController)
                                            .minimumInteractiveComponentSize()
                                            .testTag("day_tab_tomorrow")
                                    ) {
                                        Text(
                                            text = tomorrowLabel,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }

                            item(key = "day_schedule_content") {
                                AnimatedContent(
                                    targetState = uiState.selectedDay,
                                    transitionSpec = {
                                        if (motion.profile == MotionProfile.MINIMAL) {
                                            fadeIn(animationSpec = tween(motion.fadeDurationMs)) togetherWith
                                                fadeOut(animationSpec = tween(motion.fadeDurationMs))
                                        } else {
                                            val isForward =
                                                targetState == ScheduleDay.TOMORROW &&
                                                    initialState == ScheduleDay.TODAY
                                            val enter = slideInHorizontally(
                                                animationSpec = motion.slideOffsetSpec()
                                            ) { width -> if (isForward) width / 4 else -width / 4 } +
                                                fadeIn(animationSpec = tween(motion.fadeDurationMs))
                                            val exit = slideOutHorizontally(
                                                animationSpec = motion.slideOffsetSpec()
                                            ) { width -> if (isForward) -width / 4 else width / 4 } +
                                                fadeOut(animationSpec = tween((motion.fadeDurationMs * 0.8f).toInt().coerceAtLeast(60)))
                                            enter togetherWith exit
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .animateContentSize(animationSpec = motion.sizeSpec()),
                                    label = "day_schedule_morph"
                                ) { day ->
                                    val activeSchedule = when (day) {
                                        ScheduleDay.TODAY -> uiState.channelData?.todaySchedule
                                        ScheduleDay.TOMORROW -> uiState.channelData?.tomorrowSchedule
                                    }

                                    if (activeSchedule == null) {
                                        val message = if (day == ScheduleDay.TOMORROW) {
                                            stringResource(R.string.tomorrow_not_published)
                                        } else {
                                            "Графік на сьогодні ще не знайдено у каналі @pat_cherkasyoblenergo"
                                        }
                                        MissingScheduleCard(
                                            message = message,
                                            cornerRadius = uiCustomization.cornerRadius.dp
                                        )
                                    } else {
                                        Column(
                                            verticalArrangement = Arrangement.spacedBy(density.sectionSpacing),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .animateContentSize(animationSpec = motion.sizeSpec())
                                        ) {
                                            uiState.selectedQueues.forEach { queue ->
                                                QueueScheduleDetailCard(
                                                    queue = queue,
                                                    daySchedule = activeSchedule,
                                                    currentMinuteOfDay = if (day == ScheduleDay.TODAY) {
                                                        currentMinuteOfDay
                                                    } else {
                                                        null
                                                    },
                                                    customization = uiCustomization,
                                                    isAirAlertActive = isAirAlertActive,
                                                    queueAlias = experience.state.aliasFor(queue),
                                                    onCopySchedule = { text ->
                                                        clipboardManager.setText(AnnotatedString(text))
                                                        onShowMessage(copiedMessage)
                                                    },
                                                    onShareSchedule = { text ->
                                                        runCatching {
                                                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                                                type = "text/plain"
                                                                putExtra(Intent.EXTRA_TEXT, text)
                                                            }
                                                            context.startActivity(
                                                                Intent.createChooser(sendIntent, shareChooserTitle)
                                                            )
                                                        }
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
        }
    }

    if (showQueueSelectorSheet) {
        QueueSelectorBottomSheet(
            selectedQueues = uiState.selectedQueues,
            onToggleQueue = onToggleQueue,
            onSaveAlias = onSaveQueueAlias,
            onDismiss = { showQueueSelectorSheet = false }
        )
    }
}

@Composable
private fun EmptyQueuesPromptCard(cornerRadius: Dp = 26.dp) {
    Surface(
        shape = RoundedCornerShape(cornerRadius),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_cherkasy_horizon),
                contentDescription = stringResource(R.string.cd_horizon_art),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .clip(RoundedCornerShape(18.dp))
            )
            Icon(
                imageVector = Icons.Rounded.Bolt,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(30.dp)
            )
            Text(
                text = stringResource(R.string.empty_queues_hint),
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun MissingScheduleCard(
    message: String,
    cornerRadius: Dp = 26.dp
) {
    Surface(
        shape = RoundedCornerShape(cornerRadius),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("missing_schedule_card")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_cherkasy_horizon),
                contentDescription = stringResource(R.string.cd_horizon_art),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(132.dp)
                    .clip(RoundedCornerShape(18.dp))
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.CalendarToday,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = message,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
        }
    }
}
