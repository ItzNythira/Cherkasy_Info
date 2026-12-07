package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FilterAlt
import androidx.compose.material.icons.rounded.Newspaper
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.BackgroundMode
import com.example.data.CardStyle
import com.example.data.StylePreset
import com.example.data.UiCustomizationState
import com.example.data.contrastColorFor
import com.example.data.resolveBackgroundPrimaryColor
import com.example.model.AirAlertStatus
import com.example.model.WarningChannelConfig
import com.example.model.WarningPost
import com.example.ui.WarningsUiState
import com.example.ui.components.AirAlertStatusPill
import com.example.ui.components.NetworkErrorBanner
import com.example.ui.components.OfflineCacheChip
import com.example.ui.components.WarningHighlighter
import com.example.ui.components.expressiveClick
import com.example.ui.components.expressivePressFeedback
import com.example.ui.components.rememberExpressivePressController
import com.example.ui.theme.LocalPowerColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

enum class WarningsSubTab {
    CHANNEL_NEWS,
    ALERTS_SITREP
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WarningsScreen(
    uiState: WarningsUiState,
    uiCustomization: UiCustomizationState = UiCustomizationState(),
    onRefresh: () -> Unit,
    onOpenSettings: () -> Unit,
    onToggleImportantOnly: () -> Unit,
    onToggleChannel: (String) -> Unit,
    onAddCustomChannel: suspend (String) -> Boolean,
    onRemoveCustomChannel: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var activeSubTab by rememberSaveable { mutableStateOf(WarningsSubTab.CHANNEL_NEWS) }
    var showChannelsDialog by rememberSaveable { mutableStateOf(false) }
    var nowEpochMillis by remember { mutableStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        while (true) {
            nowEpochMillis = System.currentTimeMillis()
            delay(15_000L)
        }
    }

    val displayedPosts = remember(uiState.posts, uiState.importantOnlyFilter) {
        if (uiState.importantOnlyFilter) {
            uiState.posts.filter { it.isThreatRelevant }
        } else {
            uiState.posts
        }
    }

    val enabledCount = uiState.channels.count { it.isEnabled }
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
                                text = stringResource(R.string.tab_warnings),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold
                            )
                            if (uiState.isOfflineFallback) {
                                OfflineCacheChip()
                            }
                        }
                        Text(
                            text = uiState.lastSyncLabel ?: "Моніторинг загроз • Черкащина",
                            style = MaterialTheme.typography.bodySmall,
                            color = bgSecondaryContrastColor
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("warnings_settings_button")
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
                            .testTag("warnings_refresh_button")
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
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        CircularProgressIndicator(
                            strokeWidth = 5.dp,
                            modifier = Modifier.size(48.dp)
                        )
                        Text(
                            text = "Оновлення моніторингу…",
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
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 800.dp)
                            .testTag("warnings_feed_list")
                    ) {
                        item(key = "warnings_subtab_segmented") {
                            val warningsSegmentedColors = if (isCustomBackground) {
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
                                    .testTag("warnings_segmented_row")
                            ) {
                                val channelsTabController = rememberExpressivePressController {
                                    activeSubTab = WarningsSubTab.CHANNEL_NEWS
                                }
                                SegmentedButton(
                                    selected = activeSubTab == WarningsSubTab.CHANNEL_NEWS,
                                    onClick = channelsTabController::onPrimaryClick,
                                    interactionSource = channelsTabController.interactionSource,
                                    colors = warningsSegmentedColors,
                                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                                    icon = {
                                        SegmentedButtonDefaults.Icon(
                                            active = activeSubTab == WarningsSubTab.CHANNEL_NEWS
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Newspaper,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    },
                                    modifier = Modifier
                                        .expressivePressFeedback(channelsTabController)
                                        .minimumInteractiveComponentSize()
                                        .testTag("subtab_warning_channels")
                                ) {
                                    Text(
                                        text = stringResource(R.string.subtab_warning_channels),
                                        maxLines = 1
                                    )
                                }

                                val sitrepTabController = rememberExpressivePressController {
                                    activeSubTab = WarningsSubTab.ALERTS_SITREP
                                }
                                SegmentedButton(
                                    selected = activeSubTab == WarningsSubTab.ALERTS_SITREP,
                                    onClick = sitrepTabController::onPrimaryClick,
                                    interactionSource = sitrepTabController.interactionSource,
                                    colors = warningsSegmentedColors,
                                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                                    icon = {
                                        SegmentedButtonDefaults.Icon(
                                            active = activeSubTab == WarningsSubTab.ALERTS_SITREP
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Description,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    },
                                    modifier = Modifier
                                        .expressivePressFeedback(sitrepTabController)
                                        .minimumInteractiveComponentSize()
                                        .testTag("subtab_alerts_sitrep")
                                ) {
                                    Text(
                                        text = stringResource(R.string.subtab_alerts_sitrep),
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        item(key = "warnings_status_card") {
                            AirAlertStatusPill(
                                status = uiState.airAlertStatus,
                                nowEpochMillis = nowEpochMillis,
                                onClick = onRefresh,
                                isRefreshing = uiState.isRefreshing,
                                customization = uiCustomization
                            )
                        }

                        if (uiState.errorMessage != null) {
                            item(key = "warnings_error_banner") {
                                NetworkErrorBanner(
                                    message = uiState.errorMessage,
                                    onRetry = onRefresh
                                )
                            }
                        }

                        when (activeSubTab) {
                            WarningsSubTab.CHANNEL_NEWS -> {
                                item(key = "warnings_filter_row") {
                                    LazyRow(
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        item(key = "important_only_chip") {
                                            val importantChipController = rememberExpressivePressController(
                                                onClick = onToggleImportantOnly
                                            )
                                            FilterChip(
                                                selected = uiState.importantOnlyFilter,
                                                onClick = importantChipController::onPrimaryClick,
                                                interactionSource = importantChipController.interactionSource,
                                                label = {
                                                    Text(
                                                        text = stringResource(R.string.filter_important_only),
                                                        style = MaterialTheme.typography.labelLarge
                                                    )
                                                },
                                                leadingIcon = {
                                                    Icon(
                                                        imageVector = if (uiState.importantOnlyFilter) {
                                                            Icons.Rounded.Check
                                                        } else {
                                                            Icons.Rounded.FilterAlt
                                                        },
                                                        contentDescription = null,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                },
                                                shape = RoundedCornerShape(16.dp),
                                                colors = FilterChipDefaults.filterChipColors(
                                                    containerColor = if (isCustomBackground) {
                                                        MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.80f)
                                                    } else {
                                                        Color.Unspecified
                                                    },
                                                    labelColor = if (isCustomBackground) {
                                                        MaterialTheme.colorScheme.onSurface
                                                    } else {
                                                        Color.Unspecified
                                                    },
                                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                                ),
                                                modifier = Modifier
                                                    .expressivePressFeedback(importantChipController)
                                                    .minimumInteractiveComponentSize()
                                                    .testTag("filter_important_only_chip")
                                            )
                                        }

                                        item(key = "channels_chip") {
                                            val channelsChipController = rememberExpressivePressController {
                                                showChannelsDialog = true
                                            }
                                            FilterChip(
                                                selected = false,
                                                onClick = channelsChipController::onPrimaryClick,
                                                interactionSource = channelsChipController.interactionSource,
                                                label = {
                                                    Text(
                                                        text = "Канали ($enabledCount)",
                                                        style = MaterialTheme.typography.labelLarge
                                                    )
                                                },
                                                leadingIcon = {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Tune,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                },
                                                shape = RoundedCornerShape(16.dp),
                                                colors = if (isCustomBackground) {
                                                    FilterChipDefaults.filterChipColors(
                                                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.80f),
                                                        labelColor = MaterialTheme.colorScheme.onSurface,
                                                        iconColor = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                } else {
                                                    FilterChipDefaults.filterChipColors()
                                                },
                                                modifier = Modifier
                                                    .expressivePressFeedback(channelsChipController)
                                                    .minimumInteractiveComponentSize()
                                                    .testTag("channels_settings_chip")
                                            )
                                        }
                                    }
                                }

                                if (displayedPosts.isEmpty()) {
                                    item(key = "warnings_empty") {
                                        Surface(
                                            shape = RoundedCornerShape(24.dp),
                                            color = MaterialTheme.colorScheme.surfaceContainer,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = if (uiState.importantOnlyFilter) {
                                                    "Серед останніх повідомлень немає загроз або новин про Черкащину."
                                                } else if (enabledCount == 0) {
                                                    "Увімкніть хоча б один канал у налаштуваннях «Канали»."
                                                } else {
                                                    "Повідомлень із каналів моніторингу поки немає."
                                                },
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(20.dp)
                                            )
                                        }
                                    }
                                } else {
                                    items(
                                        items = displayedPosts,
                                        key = { it.id }
                                    ) { post ->
                                        WarningPostCard(
                                            post = post,
                                            uiCustomization = uiCustomization
                                        )
                                    }
                                }
                            }

                            WarningsSubTab.ALERTS_SITREP -> {
                                item(key = "alerts_sitrep_explanatory_note") {
                                    val isMonochrome = uiCustomization.preset == StylePreset.MONOCHROME ||
                                        uiCustomization.alertStyle == CardStyle.OUTLINE
                                    Surface(
                                        shape = RoundedCornerShape(18.dp),
                                        color = if (isMonochrome) {
                                            Color.Transparent
                                        } else {
                                            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
                                        },
                                        contentColor = if (isMonochrome) {
                                            MaterialTheme.colorScheme.onSurface
                                        } else {
                                            MaterialTheme.colorScheme.onSecondaryContainer
                                        },
                                        border = if (isMonochrome) {
                                            BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f))
                                        } else {
                                            null
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("alerts_sitrep_note")
                                    ) {
                                        Text(
                                            text = stringResource(R.string.alerts_sitrep_explanatory_note),
                                            style = MaterialTheme.typography.bodySmall,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                        )
                                    }
                                }
                                item(key = "alerts_sitrep_card") {
                                    AlertsSitrepCard(
                                        sitrepMarkdown = uiState.sitrepMarkdown,
                                        uiCustomization = uiCustomization
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showChannelsDialog) {
        WarningChannelsDialog(
            channels = uiState.channels,
            onToggleChannel = onToggleChannel,
            onAddCustomChannel = onAddCustomChannel,
            onRemoveCustomChannel = onRemoveCustomChannel,
            onDismiss = { showChannelsDialog = false }
        )
    }
}

@Composable
private fun WarningPostCard(
    post: WarningPost,
    uiCustomization: UiCustomizationState = UiCustomizationState()
) {
    val powerColors = LocalPowerColors.current
    var isExpanded by rememberSaveable(post.id, post.isThreatRelevant) {
        mutableStateOf(post.isThreatRelevant)
    }

    val isMonochrome = uiCustomization.preset == StylePreset.MONOCHROME ||
        uiCustomization.alertStyle == CardStyle.OUTLINE

    val targetContainerColor = when {
        isMonochrome -> Color.Transparent
        post.isThreatRelevant -> MaterialTheme.colorScheme.surfaceContainerHigh
        else -> MaterialTheme.colorScheme.surfaceContainerLow
    }
    val containerColor by animateColorAsState(
        targetValue = targetContainerColor,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "warning_post_container"
    )
    val borderStroke = if (isMonochrome) {
        BorderStroke(1.5.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f))
    } else {
        null
    }

    val highlightedBody = remember(
        post.text,
        powerColors.powerOffAccent,
        powerColors.emergencyAccent,
        powerColors.powerOnAccent
    ) {
        WarningHighlighter.buildHighlightedText(
            text = post.text,
            criticalColor = powerColors.powerOffAccent,
            airThreatColor = powerColors.emergencyAccent,
            clearColor = powerColors.powerOnAccent
        )
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = containerColor,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = borderStroke,
        tonalElevation = if (!isMonochrome && post.isThreatRelevant) 2.dp else 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
            .testTag("warning_post_card_${post.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = when {
                        isMonochrome -> MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.35f)
                        post.isThreatRelevant -> MaterialTheme.colorScheme.primaryContainer
                        else -> MaterialTheme.colorScheme.secondaryContainer
                    },
                    contentColor = when {
                        isMonochrome -> MaterialTheme.colorScheme.onSurface
                        post.isThreatRelevant -> MaterialTheme.colorScheme.onPrimaryContainer
                        else -> MaterialTheme.colorScheme.onSecondaryContainer
                    },
                    border = if (isMonochrome) {
                        BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f))
                    } else {
                        null
                    }
                ) {
                    Text(
                        text = post.channelBadge,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }

                if (post.publishedDisplayUk.isNotBlank()) {
                    Text(
                        text = post.publishedDisplayUk,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (isExpanded) {
                Text(
                    text = highlightedBody,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            } else {
                Text(
                    text = post.text.replace('\n', ' '),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (!post.isThreatRelevant) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (isMonochrome) {
                            Color.Transparent
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.7f)
                        },
                        contentColor = if (isMonochrome) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                        border = if (isMonochrome) {
                            BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                        } else {
                            null
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .expressiveClick { isExpanded = !isExpanded }
                            .testTag("toggle_expand_post_${post.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = if (isExpanded) {
                                    stringResource(R.string.action_collapse)
                                } else {
                                    stringResource(R.string.action_expand)
                                },
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                            Icon(
                                imageVector = if (isExpanded) {
                                    Icons.Rounded.ExpandLess
                                } else {
                                    Icons.Rounded.ExpandMore
                                },
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WarningChannelsDialog(
    channels: List<WarningChannelConfig>,
    onToggleChannel: (String) -> Unit,
    onAddCustomChannel: suspend (String) -> Boolean,
    onRemoveCustomChannel: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var customInput by remember { mutableStateOf("") }
    var inputError by remember { mutableStateOf<String?>(null) }
    val coroutineScope = rememberCoroutineScope()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Канали моніторингу",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                channels.forEach { channel ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = channel.displayName,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "@${channel.username}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (!channel.isDefault) {
                                IconButton(
                                    onClick = { onRemoveCustomChannel(channel.username) },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Видалити канал",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                            Switch(
                                checked = channel.isEnabled,
                                onCheckedChange = { onToggleChannel(channel.username) }
                            )
                        }
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                Text(
                    text = "Додати Telegram-канал",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = customInput,
                        onValueChange = {
                            customInput = it
                            inputError = null
                        },
                        placeholder = { Text("напр. soniah_hub") },
                        singleLine = true,
                        isError = inputError != null,
                        supportingText = inputError?.let { err -> { Text(err) } },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("custom_channel_input")
                    )
                    val addChannelController = rememberExpressivePressController {
                        coroutineScope.launch {
                            val added = onAddCustomChannel(customInput)
                            if (added) {
                                customInput = ""
                                inputError = null
                            } else {
                                inputError = "Введіть коректне @ім'я"
                            }
                        }
                    }
                    Button(
                        onClick = addChannelController::onPrimaryClick,
                        interactionSource = addChannelController.interactionSource,
                        shape = RoundedCornerShape(16.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
                        modifier = Modifier
                            .padding(top = 4.dp)
                            .expressivePressFeedback(addChannelController)
                            .minimumInteractiveComponentSize()
                            .testTag("add_custom_channel_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Додати"
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Text(stringResource(R.string.action_close))
            }
        },
        modifier = Modifier.testTag("channels_settings_dialog")
    )
}

@Composable
private fun AlertsSitrepCard(
    sitrepMarkdown: String?,
    uiCustomization: UiCustomizationState = UiCustomizationState()
) {
    val powerColors = LocalPowerColors.current
    val primaryColor = MaterialTheme.colorScheme.primary
    val isMonochrome = uiCustomization.preset == StylePreset.MONOCHROME ||
        uiCustomization.alertStyle == CardStyle.OUTLINE

    val containerColor by animateColorAsState(
        targetValue = if (isMonochrome) {
            Color.Transparent
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "sitrep_card_container"
    )

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = containerColor,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = if (isMonochrome) {
            BorderStroke(1.5.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f))
        } else {
            null
        },
        tonalElevation = if (isMonochrome) 0.dp else 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("alerts_sitrep_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Зведення Alerts.in.ua (active.md)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                ) {
                    Text(
                        text = "SITREP",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            if (sitrepMarkdown.isNullOrBlank()) {
                Text(
                    text = "Дані з api.alerts.in.ua ще не завантажено. Потягніть вниз для оновлення.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                val highlighted = remember(
                    sitrepMarkdown,
                    primaryColor,
                    powerColors.powerOffAccent,
                    powerColors.emergencyAccent,
                    powerColors.powerOnAccent
                ) {
                    WarningHighlighter.buildSitrepHighlightedText(
                        text = sitrepMarkdown.trim(),
                        locationColor = primaryColor,
                        severeThreatColor = powerColors.powerOffAccent,
                        amberThreatColor = powerColors.emergencyAccent,
                        clearColor = powerColors.powerOnAccent
                    )
                }

                Text(
                    text = highlighted,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.testTag("alerts_sitrep_text")
                )
            }
        }
    }
}

