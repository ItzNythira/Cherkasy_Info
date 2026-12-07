package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Newspaper
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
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
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.BackgroundMode
import com.example.data.PowerRepository
import com.example.data.ScheduleCalculator
import com.example.data.UiCustomizationState
import com.example.data.contrastColorFor
import com.example.data.resolveBackgroundPrimaryColor
import com.example.model.ALL_QUEUES
import com.example.model.ChannelPost
import com.example.model.DaySchedule
import com.example.model.KYIV_ZONE
import com.example.model.formatDurationMinutesUk
import com.example.ui.SvitloUiState
import com.example.ui.components.NetworkErrorBanner
import com.example.ui.components.OfflineCacheChip
import com.example.ui.components.expressiveClick
import com.example.ui.components.expressivePressFeedback
import com.example.ui.components.rememberExpressivePressController
import com.example.ui.theme.ExpressiveOnPowerOffContainerDark
import com.example.ui.theme.ExpressiveOnPowerOffContainerLight
import com.example.ui.theme.ExpressiveOnPowerOnContainerDark
import com.example.ui.theme.ExpressiveOnPowerOnContainerLight
import com.example.ui.theme.ExpressivePowerOffAccentDark
import com.example.ui.theme.ExpressivePowerOffAccentLight
import com.example.ui.theme.ExpressivePowerOffContainerDark
import com.example.ui.theme.ExpressivePowerOffContainerLight
import com.example.ui.theme.ExpressivePowerOnAccentDark
import com.example.ui.theme.ExpressivePowerOnAccentLight
import com.example.ui.theme.ExpressivePowerOnContainerDark
import com.example.ui.theme.ExpressivePowerOnContainerLight
import com.example.ui.theme.LocalPowerColors
import kotlinx.coroutines.delay
import java.time.ZonedDateTime

enum class OblastSubTab {
    ALL_QUEUES,
    CHANNEL_NEWS
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OblastScreen(
    uiState: SvitloUiState,
    onRefresh: () -> Unit,
    onOpenSettings: () -> Unit,
    onTogglePinQueue: (String) -> Unit,
    modifier: Modifier = Modifier,
    uiCustomization: UiCustomizationState = UiCustomizationState()
) {
    var activeSubTab by rememberSaveable { mutableStateOf(OblastSubTab.ALL_QUEUES) }
    var nowKyiv by remember { mutableStateOf(ZonedDateTime.now(KYIV_ZONE)) }

    LaunchedEffect(Unit) {
        while (true) {
            nowKyiv = ZonedDateTime.now(KYIV_ZONE)
            delay(15_000L)
        }
    }

    val context = LocalContext.current
    val isCustomBackground = uiCustomization.bgMode != BackgroundMode.SYSTEM
    val bgContrastColor = if (isCustomBackground) {
        contrastColorFor(resolveBackgroundPrimaryColor(uiCustomization))
    } else {
        MaterialTheme.colorScheme.onSurface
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
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.tab_region),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold
                        )
                        if (uiState.isOfflineFallback) {
                            OfflineCacheChip()
                        }
                    }
                },
                actions = {
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("oblast_settings_button")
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
                            .testTag("oblast_refresh_button")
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
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter
            ) {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 840.dp)
                ) {
                    val useTwoColumns = maxWidth >= 580.dp

                    LazyColumn(
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 8.dp,
                            bottom = 112.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("oblast_list")
                    ) {
                        // Sub-view Segmented Button
                        item(key = "oblast_segmented") {
                            val oblastSegmentedColors = if (isCustomBackground) {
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
                                    .testTag("oblast_segmented_row")
                            ) {
                                val allQueuesPressController = rememberExpressivePressController {
                                    activeSubTab = OblastSubTab.ALL_QUEUES
                                }
                                SegmentedButton(
                                    selected = activeSubTab == OblastSubTab.ALL_QUEUES,
                                    onClick = allQueuesPressController::onPrimaryClick,
                                    interactionSource = allQueuesPressController.interactionSource,
                                    colors = oblastSegmentedColors,
                                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                                    icon = {
                                        SegmentedButtonDefaults.Icon(
                                            active = activeSubTab == OblastSubTab.ALL_QUEUES
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.GridView,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    },
                                    modifier = Modifier
                                        .expressivePressFeedback(allQueuesPressController)
                                        .minimumInteractiveComponentSize()
                                        .testTag("subtab_all_queues")
                                ) {
                                    Text(stringResource(R.string.subtab_all_queues))
                                }

                                val newsPressController = rememberExpressivePressController {
                                    activeSubTab = OblastSubTab.CHANNEL_NEWS
                                }
                                SegmentedButton(
                                    selected = activeSubTab == OblastSubTab.CHANNEL_NEWS,
                                    onClick = newsPressController::onPrimaryClick,
                                    interactionSource = newsPressController.interactionSource,
                                    colors = oblastSegmentedColors,
                                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                                    icon = {
                                        SegmentedButtonDefaults.Icon(
                                            active = activeSubTab == OblastSubTab.CHANNEL_NEWS
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Newspaper,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    },
                                    modifier = Modifier
                                        .expressivePressFeedback(newsPressController)
                                        .minimumInteractiveComponentSize()
                                        .testTag("subtab_channel_news")
                                ) {
                                    Text(stringResource(R.string.subtab_channel_news))
                                }
                            }
                        }

                        if (uiState.errorMessage != null) {
                            item(key = "oblast_error") {
                                NetworkErrorBanner(
                                    message = uiState.errorMessage,
                                    onRetry = onRefresh
                                )
                            }
                        }

                        when (activeSubTab) {
                            OblastSubTab.ALL_QUEUES -> {
                                val todaySchedule = uiState.channelData?.todaySchedule
                                item(key = "all_queues_summary") {
                                    AllQueuesSummaryBanner(
                                        todaySchedule = todaySchedule,
                                        nowKyiv = nowKyiv
                                    )
                                }

                                item(key = "all_queues_grouped_container") {
                                    Surface(
                                        shape = RoundedCornerShape(24.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("oblast_queues_group_container")
                                    ) {
                                        Column(
                                            verticalArrangement = Arrangement.spacedBy(10.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(12.dp)
                                        ) {
                                            if (useTwoColumns) {
                                                val pairs = ALL_QUEUES.chunked(2)
                                                pairs.forEach { rowQueues ->
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                                    ) {
                                                        rowQueues.forEach { queue ->
                                                            QueueGridCard(
                                                                queue = queue,
                                                                todaySchedule = todaySchedule,
                                                                nowKyiv = nowKyiv,
                                                                isPinned = queue in uiState.selectedQueues,
                                                                onClick = { onTogglePinQueue(queue) },
                                                                modifier = Modifier.weight(1f)
                                                            )
                                                        }
                                                        if (rowQueues.size == 1) {
                                                            Spacer(modifier = Modifier.weight(1f))
                                                        }
                                                    }
                                                }
                                            } else {
                                                ALL_QUEUES.forEach { queue ->
                                                    QueueGridCard(
                                                        queue = queue,
                                                        todaySchedule = todaySchedule,
                                                        nowKyiv = nowKyiv,
                                                        isPinned = queue in uiState.selectedQueues,
                                                        onClick = { onTogglePinQueue(queue) }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            OblastSubTab.CHANNEL_NEWS -> {
                                item(key = "find_queue_button") {
                                    Surface(
                                        shape = RoundedCornerShape(20.dp),
                                        color = MaterialTheme.colorScheme.secondaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(20.dp))
                                            .expressiveClick { openExternalQueueLookup(context) }
                                            .minimumInteractiveComponentSize()
                                            .testTag("find_queue_address_button")
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 18.dp, vertical = 14.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Search,
                                                contentDescription = null,
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Text(
                                                text = stringResource(R.string.action_find_queue),
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }

                                val posts = uiState.channelData?.latestPosts.orEmpty()
                                if (posts.isEmpty()) {
                                    item(key = "empty_posts") {
                                        Surface(
                                            shape = RoundedCornerShape(24.dp),
                                            color = MaterialTheme.colorScheme.surfaceContainer,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = "Повідомлення з каналу @pat_cherkasyoblenergo поки не завантажено.",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(20.dp)
                                            )
                                        }
                                    }
                                } else {
                                    items(posts, key = { "post_${it.id}" }) { post ->
                                        ChannelPostCard(post = post)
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

@Composable
private fun AllQueuesSummaryBanner(
    todaySchedule: DaySchedule?,
    nowKyiv: ZonedDateTime
) {
    val powerColors = LocalPowerColors.current
    val onCount = ALL_QUEUES.count { queue ->
        ScheduleCalculator.isPowerCurrentlyOn(queue, todaySchedule, nowKyiv)
    }
    val offCount = ALL_QUEUES.size - onCount

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (todaySchedule != null) {
                        "Графік на ${todaySchedule.displayDateUk}"
                    } else {
                        "Графік на сьогодні очікується"
                    },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Натисніть на чергу, щоб закріпити на головній",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (todaySchedule != null) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatusCountPill(
                        count = onCount,
                        dotColor = powerColors.powerOnAccent,
                        label = "зі світлом"
                    )
                    StatusCountPill(
                        count = offCount,
                        dotColor = powerColors.powerOffAccent,
                        label = "без"
                    )
                }
            }
        }
    }
}

@Composable
private fun StatusCountPill(
    count: Int,
    dotColor: androidx.compose.ui.graphics.Color,
    label: String
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.surface
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Text(
                text = "$count $label",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun QueueGridCard(
    queue: String,
    todaySchedule: DaySchedule?,
    nowKyiv: ZonedDateTime,
    isPinned: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val powerColors = LocalPowerColors.current
    val isDarkTheme = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val isPowerOn = ScheduleCalculator.isPowerCurrentlyOn(queue, todaySchedule, nowKyiv)
    val intervals = todaySchedule?.intervalsFor(queue).orEmpty()
    val totalMinutes = todaySchedule?.totalOutageMinutesFor(queue) ?: 0

    val expressiveColorSpring = spring<Color>(
        dampingRatio = Spring.DampingRatioLowBouncy,
        stiffness = Spring.StiffnessMediumLow
    )

    val containerColor by animateColorAsState(
        targetValue = if (isPinned) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.52f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLowest
        },
        animationSpec = expressiveColorSpring,
        label = "queue_card_container"
    )
    val borderColor by animateColorAsState(
        targetValue = if (isPinned) {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
        } else {
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
        },
        animationSpec = expressiveColorSpring,
        label = "queue_card_border"
    )

    val cardShape = RoundedCornerShape(16.dp)

    Surface(
        shape = cardShape,
        color = containerColor,
        modifier = modifier
            .fillMaxWidth()
            .clip(cardShape)
            .border(if (isPinned) 1.5.dp else 1.dp, borderColor, cardShape)
            .expressiveClick(onClick = onClick)
            .animateContentSize(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
            .minimumInteractiveComponentSize()
            .testTag("oblast_queue_card_$queue")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = "Черга $queue",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    if (todaySchedule != null) {
                        val badgeContainer = when {
                            isPowerOn && isDarkTheme -> ExpressivePowerOnContainerDark
                            isPowerOn -> ExpressivePowerOnContainerLight
                            isDarkTheme -> ExpressivePowerOffContainerDark
                            else -> ExpressivePowerOffContainerLight
                        }
                        val badgeContent = when {
                            isPowerOn && isDarkTheme -> ExpressiveOnPowerOnContainerDark
                            isPowerOn -> ExpressiveOnPowerOnContainerLight
                            isDarkTheme -> ExpressiveOnPowerOffContainerDark
                            else -> ExpressiveOnPowerOffContainerLight
                        }
                        val badgeAccent = when {
                            isPowerOn && isDarkTheme -> ExpressivePowerOnAccentDark
                            isPowerOn -> ExpressivePowerOnAccentLight
                            isDarkTheme -> ExpressivePowerOffAccentDark
                            else -> ExpressivePowerOffAccentLight
                        }

                        Surface(
                            shape = CircleShape,
                            color = badgeContainer,
                            contentColor = badgeContent,
                            border = BorderStroke(1.dp, badgeAccent.copy(alpha = 0.35f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(badgeAccent)
                                )
                                Text(
                                    text = if (isPowerOn) "Світло є" else "Немає",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    } else {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        ) {
                            Text(
                                text = "Очікується",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (todaySchedule != null) {
                        Text(
                            text = if (totalMinutes == 0) "0 год" else formatDurationMinutesUk(totalMinutes),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(
                        imageVector = if (isPinned) Icons.Rounded.PushPin else Icons.Outlined.PushPin,
                        contentDescription = stringResource(R.string.cd_pin_queue),
                        tint = if (isPinned) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            if (todaySchedule == null) {
                Text(
                    text = "Очікується публікація графіка",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else if (intervals.isEmpty()) {
                Text(
                    text = "Сьогодні без запланованих відключень",
                    style = MaterialTheme.typography.bodySmall,
                    color = powerColors.powerOnAccent,
                    fontWeight = FontWeight.Medium
                )
            } else {
                Text(
                    text = intervals.joinToString("  •  ") { it.formatRange() },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
private fun ChannelPostCard(post: ChannelPost) {
    val powerColors = LocalPowerColors.current
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("channel_post_card_${post.id}")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = post.publishedDisplayUk.ifBlank { "@pat_cherkasyoblenergo" },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                if (post.isEmergencyNotice) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = powerColors.emergencyContainer,
                        contentColor = powerColors.onEmergencyContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WarningAmber,
                                contentDescription = null,
                                tint = powerColors.emergencyAccent,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "ГАВ / Важливо",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            Text(
                text = post.text,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

private fun openExternalQueueLookup(context: Context) {
    val uri = Uri.parse(PowerRepository.FIND_QUEUE_URL)
    runCatching {
        CustomTabsIntent.Builder()
            .setShowTitle(true)
            .build()
            .launchUrl(context, uri)
    }.onFailure {
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, uri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }
}
