package com.example.ui.components

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AccentColorOption
import com.example.data.AppSettings
import com.example.data.AppThemeMode
import com.example.data.BackgroundMode
import com.example.data.CardDensity
import com.example.data.CardStyle
import com.example.data.CornerRadiusOption
import com.example.data.ExtendedUiState
import com.example.data.HapticLevel
import com.example.data.MotionProfile
import com.example.data.PowerPalettePreset
import com.example.data.SettingsRepository
import com.example.data.StylePreset
import com.example.data.UiCustomizationState
import com.example.notifications.PowerNotificationScheduler
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsBottomSheet(
    settings: AppSettings,
    uiCustomization: UiCustomizationState,
    extendedUi: ExtendedUiState = ExtendedUiState(),
    selectedQueues: List<String> = emptyList(),
    onSelectTheme: (AppThemeMode) -> Unit,
    onSetAutoSyncEnabled: (Boolean) -> Unit = {},
    onSetAutoSyncIntervalMinutes: (Int) -> Unit = {},
    onSetNotificationsEnabled: (Boolean) -> Unit,
    onSetLeadMinutes: (Int) -> Unit,
    onUpdatePreset: (StylePreset) -> Unit,
    onUpdateAccentColor: (AccentColorOption) -> Unit = {},
    onUpdateCustomHexColor: (String) -> Unit = {},
    onUpdateBackgroundMode: (BackgroundMode) -> Unit = {},
    onUpdateBgPrimaryHex: (String) -> Unit = {},
    onUpdateBgSecondaryHex: (String) -> Unit = {},
    onApplyBackgroundGradientPreset: (String, String) -> Unit = { _, _ -> },
    onApplyPalettePreset: (PowerPalettePreset) -> Unit = {},
    onUpdateExtPowerOnHex: (String) -> Unit = {},
    onUpdateExtPowerWarningHex: (String) -> Unit = {},
    onUpdateExtPowerOffHex: (String) -> Unit = {},
    onUpdateMotionProfile: (MotionProfile) -> Unit = {},
    onUpdateCardDensity: (CardDensity) -> Unit = {},
    onUpdateHapticLevel: (HapticLevel) -> Unit = {},
    onSaveQueueAlias: (String, String) -> Unit = { _, _ -> },
    onUpdateCustomization: ((UiCustomizationState) -> UiCustomizationState) -> Unit,
    onResetCustomization: () -> Unit,
    onResetAllSettings: () -> Unit,
    onOpenSupport: () -> Unit,
    onOpenAbout: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val coroutineScope = rememberCoroutineScope()

    var permissionDeniedNote by remember { mutableStateOf(false) }
    var showResetAllDialog by remember { mutableStateOf(false) }
    var customMinutesText by remember(settings.notifyLeadMinutes) {
        mutableStateOf(settings.notifyLeadMinutes.toString())
    }
    var customInputError by remember { mutableStateOf<String?>(null) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            permissionDeniedNote = false
            onSetNotificationsEnabled(true)
        } else {
            permissionDeniedNote = true
            onSetNotificationsEnabled(false)
        }
    }

    LaunchedEffect(settings.notifyLeadMinutes) {
        customMinutesText = settings.notifyLeadMinutes.toString()
    }

    val dismissWithAnimation: () -> Unit = {
        coroutineScope.launch {
            sheetState.hide()
        }.invokeOnCompletion {
            if (!sheetState.isVisible) {
                onDismiss()
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        dragHandle = null,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.testTag("settings_bottom_sheet")
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(top = 16.dp, bottom = 24.dp)
        ) {
            // Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.Settings,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
                Text(
                    text = stringResource(R.string.settings_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                TextButton(
                    onClick = dismissWithAnimation,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("settings_close_button")
                ) {
                    Text(stringResource(R.string.action_close))
                }
            }

            // 1. Top Block: Background Auto-Sync ("Фонове оновлення даних")
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier
                    .fillMaxWidth()
                    .animateContentSize(
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioLowBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    )
                    .testTag("settings_auto_sync_section")
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(16.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Sync,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = stringResource(R.string.settings_auto_sync_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = stringResource(R.string.settings_auto_sync_toggle),
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = settings.autoSyncEnabled,
                            onCheckedChange = onSetAutoSyncEnabled,
                            modifier = Modifier.testTag("settings_auto_sync_switch")
                        )
                    }

                    AnimatedVisibility(visible = settings.autoSyncEnabled) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                            )

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Schedule,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.settings_auto_sync_interval_label),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                ) {
                                    Text(
                                        text = "${settings.autoSyncIntervalMinutes} хв",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier
                                            .padding(horizontal = 12.dp, vertical = 4.dp)
                                            .testTag("settings_auto_sync_interval_badge")
                                    )
                                }
                            }

                            Slider(
                                value = settings.autoSyncIntervalMinutes.coerceIn(5, 60).toFloat(),
                                onValueChange = { raw ->
                                    val snapped = ((raw / 5f).roundToInt() * 5).coerceIn(5, 60)
                                    if (snapped != settings.autoSyncIntervalMinutes) {
                                        onSetAutoSyncIntervalMinutes(snapped)
                                    }
                                },
                                valueRange = 5f..60f,
                                steps = 10,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("settings_auto_sync_slider")
                            )
                        }
                    }

                    Text(
                        text = stringResource(R.string.settings_auto_sync_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // 2. Local Push Notifications Section ("Сповіщення про світло")
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier
                    .fillMaxWidth()
                    .animateContentSize(
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioLowBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    )
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(16.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = stringResource(R.string.settings_notifications_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = stringResource(R.string.settings_notifications_toggle),
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = settings.notificationsEnabled,
                            onCheckedChange = { wantEnabled ->
                                if (wantEnabled) {
                                    if (PowerNotificationScheduler.hasNotificationPermission(context)) {
                                        permissionDeniedNote = false
                                        onSetNotificationsEnabled(true)
                                    } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        notificationPermissionLauncher.launch(
                                            Manifest.permission.POST_NOTIFICATIONS
                                        )
                                    } else {
                                        onSetNotificationsEnabled(true)
                                    }
                                } else {
                                    permissionDeniedNote = false
                                    onSetNotificationsEnabled(false)
                                }
                            },
                            modifier = Modifier.testTag("settings_notifications_switch")
                        )
                    }

                    if (permissionDeniedNote) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            contentColor = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = stringResource(R.string.settings_notifications_permission_denied),
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Schedule,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = stringResource(R.string.settings_notify_lead_label),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ) {
                            Text(
                                text = "${settings.notifyLeadMinutes} хв",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .padding(horizontal = 12.dp, vertical = 4.dp)
                                    .testTag("settings_lead_minutes_badge")
                            )
                        }
                    }

                    Slider(
                        value = settings.notifyLeadMinutes.coerceIn(5, 45).toFloat(),
                        onValueChange = { raw ->
                            val snapped = ((raw / 5f).roundToInt() * 5).coerceIn(5, 45)
                            if (snapped != settings.notifyLeadMinutes) {
                                onSetLeadMinutes(snapped)
                            }
                        },
                        valueRange = 5f..45f,
                        steps = 7,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_lead_slider")
                    )

                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = customMinutesText,
                            onValueChange = { input ->
                                customMinutesText = input.filter { it.isDigit() }.take(3)
                                customInputError = null
                            },
                            label = { Text("Власне значення (хв)") },
                            singleLine = true,
                            isError = customInputError != null,
                            supportingText = customInputError?.let { err -> { Text(err) } },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_custom_minutes_input")
                        )

                        val applyCustomMinutesController = rememberExpressivePressController {
                            val parsed = customMinutesText.toIntOrNull()
                            if (parsed == null ||
                                parsed < SettingsRepository.MIN_CUSTOM_LEAD_MINUTES ||
                                parsed > SettingsRepository.MAX_CUSTOM_LEAD_MINUTES
                            ) {
                                customInputError = "Від 1 до 120 хв"
                            } else {
                                customInputError = null
                                onSetLeadMinutes(parsed)
                            }
                        }
                        Button(
                            onClick = applyCustomMinutesController::onPrimaryClick,
                            interactionSource = applyCustomMinutesController.interactionSource,
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                            modifier = Modifier
                                .padding(top = 6.dp)
                                .expressivePressFeedback(applyCustomMinutesController)
                                .minimumInteractiveComponentSize()
                                .testTag("settings_apply_custom_minutes")
                        ) {
                            Text("ОК")
                        }
                    }

                    Text(
                        text = stringResource(R.string.settings_notifications_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // 3. Customization & Styles Section (with Theme at the top)
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier
                    .fillMaxWidth()
                    .animateContentSize(
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioLowBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    )
                    .testTag("settings_customization_section")
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(16.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Build,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = stringResource(R.string.settings_customization_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    // Theme selector moved to the top of Customization & Styles
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Palette,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = stringResource(R.string.settings_theme_title),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        val themeOptions = listOf(
                            AppThemeMode.SYSTEM to stringResource(R.string.theme_system),
                            AppThemeMode.LIGHT to stringResource(R.string.theme_light),
                            AppThemeMode.DARK to stringResource(R.string.theme_dark)
                        )

                        SingleChoiceSegmentedButtonRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("theme_segmented_row")
                        ) {
                            themeOptions.forEachIndexed { index, (mode, label) ->
                                val isSelected = settings.themeMode == mode
                                val activeBg by animateColorAsState(
                                    targetValue = if (isSelected) {
                                        MaterialTheme.colorScheme.secondaryContainer
                                    } else {
                                        Color.Transparent
                                    },
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioLowBouncy,
                                        stiffness = Spring.StiffnessMediumLow
                                    ),
                                    label = "theme_btn_bg_$index"
                                )
                                val themePressController = rememberExpressivePressController {
                                    onSelectTheme(mode)
                                }
                                SegmentedButton(
                                    selected = isSelected,
                                    onClick = themePressController::onPrimaryClick,
                                    interactionSource = themePressController.interactionSource,
                                    colors = SegmentedButtonDefaults.colors(
                                        activeContainerColor = activeBg
                                    ),
                                    shape = SegmentedButtonDefaults.itemShape(
                                        index = index,
                                        count = themeOptions.size
                                    ),
                                    modifier = Modifier
                                        .expressivePressFeedback(themePressController)
                                        .minimumInteractiveComponentSize()
                                        .testTag("theme_option_${mode.name.lowercase()}")
                                ) {
                                    Text(
                                        text = label,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                    )

                    // Background Interface ("Фон інтерфейсу") below Theme mode
                    BackgroundCustomizationSection(
                        uiCustomization = uiCustomization,
                        onSelectBackgroundMode = onUpdateBackgroundMode,
                        onUpdatePrimaryHex = onUpdateBgPrimaryHex,
                        onUpdateSecondaryHex = onUpdateBgSecondaryHex,
                        onApplyGradientPreset = onApplyBackgroundGradientPreset
                    )

                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                    )

                    val presetOptions = listOf(
                        StylePreset.EXPRESSIVE to stringResource(R.string.preset_expressive),
                        StylePreset.MONOCHROME to stringResource(R.string.preset_monochrome),
                        StylePreset.GRADIENT to stringResource(R.string.preset_gradient)
                    )
                    SingleChoiceSegmentedButtonRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("customization_preset_row")
                    ) {
                        presetOptions.forEachIndexed { index, (preset, label) ->
                            val isSelected = uiCustomization.preset == preset
                            val activeBg by animateColorAsState(
                                targetValue = if (isSelected) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    Color.Transparent
                                },
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioLowBouncy,
                                    stiffness = Spring.StiffnessMediumLow
                                ),
                                label = "preset_bg_$index"
                            )
                            val activeContent by animateColorAsState(
                                targetValue = if (isSelected) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioLowBouncy,
                                    stiffness = Spring.StiffnessMediumLow
                                ),
                                label = "preset_content_$index"
                            )
                            val presetPressController = rememberExpressivePressController {
                                onUpdatePreset(preset)
                            }
                            SegmentedButton(
                                selected = isSelected,
                                onClick = presetPressController::onPrimaryClick,
                                interactionSource = presetPressController.interactionSource,
                                colors = SegmentedButtonDefaults.colors(
                                    activeContainerColor = activeBg,
                                    activeContentColor = activeContent
                                ),
                                shape = SegmentedButtonDefaults.itemShape(
                                    index = index,
                                    count = presetOptions.size
                                ),
                                modifier = Modifier
                                    .expressivePressFeedback(presetPressController)
                                    .minimumInteractiveComponentSize()
                                    .testTag("preset_option_${preset.name.lowercase()}")
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                    )

                    // Granular: Головна картка
                    CustomizationOptionRow(
                        label = stringResource(R.string.customization_hero_label),
                        options = listOf(
                            CardStyle.SOLID_TONAL to stringResource(R.string.style_solid),
                            CardStyle.OUTLINE to stringResource(R.string.style_outline),
                            CardStyle.GRADIENT to stringResource(R.string.style_gradient)
                        ),
                        selected = uiCustomization.heroStyle,
                        tagPrefix = "hero_style",
                        onSelect = { style ->
                            onUpdateCustomization { it.copy(heroStyle = style) }
                        }
                    )

                    // Granular: Шкала 24 год
                    CustomizationOptionRow(
                        label = stringResource(R.string.customization_timeline_label),
                        options = listOf(
                            CardStyle.SOLID_TONAL to stringResource(R.string.style_colorful),
                            CardStyle.OUTLINE to stringResource(R.string.style_monochrome)
                        ),
                        selected = uiCustomization.timelineStyle,
                        tagPrefix = "timeline_style",
                        onSelect = { style ->
                            onUpdateCustomization { it.copy(timelineStyle = style) }
                        }
                    )

                    // Granular: Плашка тривоги
                    CustomizationOptionRow(
                        label = stringResource(R.string.customization_alert_label),
                        options = listOf(
                            CardStyle.SOLID_TONAL to stringResource(R.string.style_solid),
                            CardStyle.OUTLINE to stringResource(R.string.style_outline)
                        ),
                        selected = uiCustomization.alertStyle,
                        tagPrefix = "alert_style",
                        onSelect = { style ->
                            onUpdateCustomization { it.copy(alertStyle = style) }
                        }
                    )

                    // Granular: Форма кутів
                    CustomizationOptionRow(
                        label = stringResource(R.string.customization_corner_label),
                        options = listOf(
                            CornerRadiusOption.ULTRA_ROUNDED to stringResource(R.string.corner_32dp),
                            CornerRadiusOption.ROUNDED to stringResource(R.string.corner_20dp),
                            CornerRadiusOption.COMPACT to stringResource(R.string.corner_12dp)
                        ),
                        selected = uiCustomization.cornerRadius,
                        tagPrefix = "corner_radius",
                        onSelect = { corner ->
                            onUpdateCustomization { it.copy(cornerRadius = corner) }
                        }
                    )

                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                    )

                    CuratedPaletteAndPowerColorsSection(
                        extendedUi = extendedUi,
                        onApplyPalette = onApplyPalettePreset,
                        onUpdatePowerOnHex = onUpdateExtPowerOnHex,
                        onUpdatePowerWarningHex = onUpdateExtPowerWarningHex,
                        onUpdatePowerOffHex = onUpdateExtPowerOffHex
                    )

                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                    )

                    MotionProfileSection(
                        selectedProfile = extendedUi.motionProfile,
                        onSelectProfile = onUpdateMotionProfile
                    )

                    CardDensitySection(
                        selectedDensity = extendedUi.cardDensity,
                        onSelectDensity = onUpdateCardDensity
                    )

                    HapticLevelSection(
                        selectedLevel = extendedUi.hapticLevel,
                        onSelectLevel = onUpdateHapticLevel
                    )

                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                    )

                    QueueAliasesSettingsSection(
                        selectedQueues = selectedQueues,
                        aliases = extendedUi.queueAliases,
                        onSaveAlias = onSaveQueueAlias
                    )

                    val resetCustomizationShape = RoundedCornerShape(16.dp)
                    Surface(
                        shape = resetCustomizationShape,
                        color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.7f),
                        contentColor = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clip(resetCustomizationShape)
                            .expressiveClick(onClick = onResetCustomization)
                            .testTag("settings_reset_customization_button")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.action_reset_customization),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            // 4. Support Developer ("Пригостити розробника кавою") Action Card
            val actionCardShape = RoundedCornerShape(20.dp)
            Surface(
                shape = actionCardShape,
                color = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clip(actionCardShape)
                    .expressiveClick {
                        onDismiss()
                        onOpenSupport()
                    }
                    .testTag("settings_support_button")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocalCafe,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = stringResource(R.string.action_buy_coffee),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // 5. About App ("Про додаток") Action Card
            Surface(
                shape = actionCardShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.onSurface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clip(actionCardShape)
                    .expressiveClick {
                        onDismiss()
                        onOpenAbout()
                    }
                    .testTag("settings_open_about_button")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = stringResource(R.string.about_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // 6. Reset All Preferences ("Скинути всі налаштування") Action Card
            Surface(
                shape = actionCardShape,
                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.25f),
                contentColor = MaterialTheme.colorScheme.error,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.55f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clip(actionCardShape)
                    .expressiveClick { showResetAllDialog = true }
                    .testTag("settings_reset_all_button")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = stringResource(R.string.action_reset_all_settings),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }

    if (showResetAllDialog) {
        AlertDialog(
            onDismissRequest = { showResetAllDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
            },
            title = {
                Text(
                    text = stringResource(R.string.reset_all_dialog_title),
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.reset_all_dialog_body),
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showResetAllDialog = false
                        onResetAllSettings()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.testTag("reset_all_confirm_button")
                ) {
                    Text(stringResource(R.string.action_confirm_reset))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showResetAllDialog = false },
                    modifier = Modifier.testTag("reset_all_cancel_button")
                ) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
            modifier = Modifier.testTag("reset_all_confirmation_dialog")
        )
    }
}

@Composable
private fun <T : Enum<T>> CustomizationOptionRow(
    label: String,
    options: List<Pair<T, String>>,
    selected: T,
    tagPrefix: String,
    onSelect: (T) -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("${tagPrefix}_row")
        ) {
            options.forEachIndexed { index, (value, title) ->
                val isSelected = selected == value
                val activeBg by animateColorAsState(
                    targetValue = if (isSelected) {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        Color.Transparent
                    },
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioLowBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    ),
                    label = "${tagPrefix}_bg_$index"
                )
                val activeContent by animateColorAsState(
                    targetValue = if (isSelected) {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioLowBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    ),
                    label = "${tagPrefix}_content_$index"
                )
                val optionPressController = rememberExpressivePressController {
                    onSelect(value)
                }
                SegmentedButton(
                    selected = isSelected,
                    onClick = optionPressController::onPrimaryClick,
                    interactionSource = optionPressController.interactionSource,
                    colors = SegmentedButtonDefaults.colors(
                        activeContainerColor = activeBg,
                        activeContentColor = activeContent
                    ),
                    shape = SegmentedButtonDefaults.itemShape(
                        index = index,
                        count = options.size
                    ),
                    modifier = Modifier
                        .expressivePressFeedback(optionPressController)
                        .minimumInteractiveComponentSize()
                        .testTag("${tagPrefix}_${value.name.lowercase()}")
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
