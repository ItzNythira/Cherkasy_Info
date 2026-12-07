package com.example.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.BackgroundMode
import com.example.data.resolveBackgroundPrimaryColor
import com.example.data.resolveBackgroundSecondaryColor
import com.example.ui.components.AboutAppDialog
import com.example.ui.components.SettingsBottomSheet
import com.example.ui.components.SupportDeveloperBottomSheet
import com.example.ui.screens.MapScreen
import com.example.ui.screens.OblastScreen
import com.example.ui.screens.SvitloHomeScreen
import com.example.ui.screens.WarningsScreen
import kotlinx.coroutines.launch

enum class AppTab {
    SVITLO,
    OBLAST,
    WARNINGS,
    MAP
}

@Composable
fun MainScreen(
    viewModel: SvitloViewModel,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val warningsUiState by viewModel.warningsUiState.collectAsStateWithLifecycle()
    val settingsState by viewModel.settingsState.collectAsStateWithLifecycle()
    val uiCustomization by viewModel.uiCustomization.collectAsStateWithLifecycle()
    var currentTab by rememberSaveable { mutableStateOf(AppTab.SVITLO) }
    var showSettingsSheet by rememberSaveable { mutableStateOf(false) }
    var showAboutDialog by rememberSaveable { mutableStateOf(false) }
    var showSupportSheet by rememberSaveable { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    val onPinToggleFromOblast: (String) -> Unit = { queue ->
        val wasPinned = queue in uiState.selectedQueues
        viewModel.toggleQueue(queue)
        coroutineScope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            val message = if (wasPinned) {
                "Чергу $queue прибрано з головної"
            } else {
                "Чергу $queue закріплено на головній"
            }
            snackbarHostState.showSnackbar(
                message = message,
                duration = SnackbarDuration.Short
            )
        }
    }

    val isCustomBackground = uiCustomization.bgMode != BackgroundMode.SYSTEM
    val bgPrimaryColor = remember(uiCustomization.bgPrimaryHex) {
        resolveBackgroundPrimaryColor(uiCustomization)
    }
    val bgSecondaryColor = remember(uiCustomization.bgSecondaryHex) {
        resolveBackgroundSecondaryColor(uiCustomization)
    }
    val rootBackgroundModifier = when (uiCustomization.bgMode) {
        BackgroundMode.SYSTEM -> Modifier.background(MaterialTheme.colorScheme.background)
        BackgroundMode.SOLID -> Modifier.background(bgPrimaryColor)
        BackgroundMode.GRADIENT -> Modifier.background(
            Brush.verticalGradient(colors = listOf(bgPrimaryColor, bgSecondaryColor))
        )
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .then(rootBackgroundModifier)
            .testTag("app_root_container")
    ) {
        val useNavigationRail = maxWidth >= 700.dp

        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useNavigationRail) {
                    Surface(
                        color = Color.Transparent,
                        tonalElevation = 0.dp,
                        shadowElevation = 0.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        FloatingPillNavigationBar(
                            currentTab = currentTab,
                            isCustomBackground = isCustomBackground,
                            onSelectTab = { currentTab = it }
                        )
                    }
                }
            }
        ) { _ ->
            Row(
                modifier = Modifier.fillMaxSize()
            ) {
                if (useNavigationRail) {
                    NavigationRail(
                        containerColor = if (isCustomBackground) {
                            MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.88f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainer
                        },
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(
                                WindowInsets.systemBars.only(
                                    WindowInsetsSides.Vertical + WindowInsetsSides.Start
                                )
                            )
                            .testTag("side_navigation_rail")
                    ) {
                        NavigationRailItem(
                            selected = currentTab == AppTab.SVITLO,
                            onClick = { currentTab = AppTab.SVITLO },
                            icon = {
                                Icon(
                                    imageVector = Icons.Rounded.Bolt,
                                    contentDescription = null
                                )
                            },
                            label = { Text(stringResource(R.string.tab_light)) },
                            modifier = Modifier.testTag("nav_rail_svitlo")
                        )
                        NavigationRailItem(
                            selected = currentTab == AppTab.OBLAST,
                            onClick = { currentTab = AppTab.OBLAST },
                            icon = {
                                Icon(
                                    imageVector = Icons.Rounded.GridView,
                                    contentDescription = null
                                )
                            },
                            label = { Text(stringResource(R.string.tab_region)) },
                            modifier = Modifier.testTag("nav_rail_oblast")
                        )
                        NavigationRailItem(
                            selected = currentTab == AppTab.WARNINGS,
                            onClick = { currentTab = AppTab.WARNINGS },
                            icon = {
                                Icon(
                                    imageVector = Icons.Rounded.WarningAmber,
                                    contentDescription = null
                                )
                            },
                            label = { Text(stringResource(R.string.tab_warnings_short)) },
                            modifier = Modifier.testTag("nav_rail_warnings")
                        )
                        NavigationRailItem(
                            selected = currentTab == AppTab.MAP,
                            onClick = { currentTab = AppTab.MAP },
                            icon = {
                                Icon(
                                    imageVector = Icons.Rounded.Map,
                                    contentDescription = null
                                )
                            },
                            label = { Text(stringResource(R.string.tab_map)) },
                            modifier = Modifier.testTag("nav_rail_map")
                        )
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    when (currentTab) {
                        AppTab.SVITLO -> SvitloHomeScreen(
                            uiState = uiState,
                            airAlertStatus = warningsUiState.airAlertStatus,
                            uiCustomization = uiCustomization,
                            onRefresh = { viewModel.refresh(isUserTriggered = true) },
                            onOpenSettings = { showSettingsSheet = true },
                            onOpenWarningsTab = { currentTab = AppTab.WARNINGS },
                            onToggleQueue = viewModel::toggleQueue,
                            onSelectDay = viewModel::selectDay,
                            onDismissEmergency = viewModel::dismissEmergencyAlert,
                            onDismissGop = viewModel::dismissGopAlert
                        )

                        AppTab.OBLAST -> OblastScreen(
                            uiState = uiState,
                            uiCustomization = uiCustomization,
                            onRefresh = { viewModel.refresh(isUserTriggered = true) },
                            onOpenSettings = { showSettingsSheet = true },
                            onTogglePinQueue = onPinToggleFromOblast
                        )

                        AppTab.WARNINGS -> WarningsScreen(
                            uiState = warningsUiState,
                            uiCustomization = uiCustomization,
                            onRefresh = { viewModel.refreshWarnings(isUserTriggered = true) },
                            onOpenSettings = { showSettingsSheet = true },
                            onToggleImportantOnly = viewModel::toggleImportantOnlyFilter,
                            onToggleChannel = viewModel::toggleWarningChannel,
                            onAddCustomChannel = viewModel::addCustomWarningChannel,
                            onRemoveCustomChannel = viewModel::removeCustomWarningChannel
                        )

                        AppTab.MAP -> MapScreen(
                            onOpenSettings = { showSettingsSheet = true }
                        )
                    }
                }
            }
        }
    }

    if (showSettingsSheet) {
        SettingsBottomSheet(
            settings = settingsState,
            uiCustomization = uiCustomization,
            onSelectTheme = viewModel::setThemeMode,
            onSetAutoSyncEnabled = viewModel::setAutoSyncEnabled,
            onSetAutoSyncIntervalMinutes = viewModel::setAutoSyncIntervalMinutes,
            onSetNotificationsEnabled = viewModel::setNotificationsEnabled,
            onSetLeadMinutes = viewModel::setNotifyLeadMinutes,
            onUpdatePreset = viewModel::updatePreset,
            onUpdateAccentColor = viewModel::updateAccentColor,
            onUpdateCustomHexColor = viewModel::updateCustomHexColor,
            onUpdateBackgroundMode = viewModel::updateBackgroundMode,
            onUpdateBgPrimaryHex = viewModel::updateBgPrimaryHex,
            onUpdateBgSecondaryHex = viewModel::updateBgSecondaryHex,
            onApplyBackgroundGradientPreset = viewModel::applyBackgroundGradientPreset,
            onUpdateCustomization = viewModel::updateCustomization,
            onResetCustomization = viewModel::resetUiCustomization,
            onResetAllSettings = viewModel::resetAllPreferences,
            onOpenSupport = { showSupportSheet = true },
            onOpenAbout = { showAboutDialog = true },
            onDismiss = { showSettingsSheet = false }
        )
    }

    if (showAboutDialog) {
        AboutAppDialog(onDismiss = { showAboutDialog = false })
    }

    if (showSupportSheet) {
        SupportDeveloperBottomSheet(onDismiss = { showSupportSheet = false })
    }
}

@Composable
private fun FloatingPillNavigationBar(
    currentTab: AppTab,
    isCustomBackground: Boolean,
    onSelectTab: (AppTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(32.dp),
            color = if (isCustomBackground) {
                MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.90f)
            } else {
                MaterialTheme.colorScheme.surfaceContainerHigh
            },
            tonalElevation = 4.dp,
            shadowElevation = 8.dp,
            border = BorderStroke(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .testTag("bottom_navigation_bar")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FloatingPillNavItem(
                    selected = currentTab == AppTab.SVITLO,
                    icon = Icons.Rounded.Bolt,
                    label = stringResource(R.string.tab_light),
                    testTag = "nav_tab_svitlo",
                    onClick = { onSelectTab(AppTab.SVITLO) }
                )
                FloatingPillNavItem(
                    selected = currentTab == AppTab.OBLAST,
                    icon = Icons.Rounded.GridView,
                    label = stringResource(R.string.tab_region),
                    testTag = "nav_tab_oblast",
                    onClick = { onSelectTab(AppTab.OBLAST) }
                )
                FloatingPillNavItem(
                    selected = currentTab == AppTab.WARNINGS,
                    icon = Icons.Rounded.WarningAmber,
                    label = stringResource(R.string.tab_warnings_short),
                    testTag = "nav_tab_warnings",
                    onClick = { onSelectTab(AppTab.WARNINGS) }
                )
                FloatingPillNavItem(
                    selected = currentTab == AppTab.MAP,
                    icon = Icons.Rounded.Map,
                    label = stringResource(R.string.tab_map),
                    testTag = "nav_tab_map",
                    onClick = { onSelectTab(AppTab.MAP) }
                )
            }
        }
    }
}

@Composable
private fun RowScope.FloatingPillNavItem(
    selected: Boolean,
    icon: ImageVector,
    label: String,
    testTag: String,
    onClick: () -> Unit
) {
    val pillBackground by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            Color.Transparent
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "floating_nav_bg_$testTag"
    )
    val itemContentColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.onSecondaryContainer
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "floating_nav_content_$testTag"
    )

    Surface(
        shape = RoundedCornerShape(26.dp),
        color = pillBackground,
        contentColor = itemContentColor,
        modifier = Modifier
            .weight(1f)
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(26.dp))
            .semantics {
                this.role = Role.Tab
                this.selected = selected
            }
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp),
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = itemContentColor,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = itemContentColor,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
