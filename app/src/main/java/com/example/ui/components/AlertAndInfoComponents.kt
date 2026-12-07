package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.BuildConfig
import com.example.R
import com.example.data.AccentColorOption
import com.example.data.CardStyle
import com.example.data.DEFAULT_CUSTOM_HEX_COLOR
import com.example.data.UiCustomizationState
import com.example.data.contrastColorFor
import com.example.data.isValidHexColor
import com.example.data.normalizeHexColor
import com.example.data.parseHexColorOrNull
import com.example.data.resolveAccentColors
import com.example.model.AirAlertStatus
import com.example.ui.theme.LocalPowerColors
import kotlinx.coroutines.launch

@Composable
fun AirAlertStatusPill(
    status: AirAlertStatus,
    nowEpochMillis: Long,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isRefreshing: Boolean = false,
    customization: UiCustomizationState = UiCustomizationState()
) {
    val powerColors = LocalPowerColors.current
    val isDarkTheme = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val accentPalette = resolveAccentColors(customization, isDarkTheme)
    val isOutlineMode = customization.alertStyle == CardStyle.OUTLINE

    val targetContainerColor = if (isOutlineMode) {
        MaterialTheme.colorScheme.surface
    } else {
        when (status) {
            is AirAlertStatus.Unknown -> MaterialTheme.colorScheme.surfaceContainerHigh
            is AirAlertStatus.Green -> accentPalette.container.copy(alpha = 0.78f)
            is AirAlertStatus.Yellow -> powerColors.emergencyContainer
            is AirAlertStatus.Red -> powerColors.powerOffContainer
        }
    }
    val targetContentColor = if (isOutlineMode) {
        MaterialTheme.colorScheme.onSurface
    } else {
        when (status) {
            is AirAlertStatus.Unknown -> MaterialTheme.colorScheme.onSurfaceVariant
            is AirAlertStatus.Green -> accentPalette.onContainer
            is AirAlertStatus.Yellow -> powerColors.onEmergencyContainer
            is AirAlertStatus.Red -> powerColors.onPowerOffContainer
        }
    }
    val targetAccentColor = when (status) {
        is AirAlertStatus.Unknown -> MaterialTheme.colorScheme.outline
        is AirAlertStatus.Green -> accentPalette.accent
        is AirAlertStatus.Yellow -> powerColors.emergencyAccent
        is AirAlertStatus.Red -> powerColors.powerOffAccent
    }

    val expressiveColorSpring = spring<Color>(
        dampingRatio = Spring.DampingRatioLowBouncy,
        stiffness = Spring.StiffnessMediumLow
    )
    val expressiveDpSpring = spring<Dp>(
        dampingRatio = Spring.DampingRatioLowBouncy,
        stiffness = Spring.StiffnessMediumLow
    )

    val containerColor by animateColorAsState(
        targetValue = targetContainerColor,
        animationSpec = expressiveColorSpring,
        label = "alert_pill_container"
    )
    val contentColor by animateColorAsState(
        targetValue = targetContentColor,
        animationSpec = expressiveColorSpring,
        label = "alert_pill_content"
    )
    val accentColor by animateColorAsState(
        targetValue = targetAccentColor,
        animationSpec = expressiveColorSpring,
        label = "alert_pill_accent"
    )
    val animatedCorner by animateDpAsState(
        targetValue = customization.cornerRadius.dp.coerceAtMost(28.dp),
        animationSpec = expressiveDpSpring,
        label = "alert_pill_corner"
    )
    val pillShape = RoundedCornerShape(animatedCorner)

    val icon = when (status) {
        is AirAlertStatus.Unknown -> Icons.AutoMirrored.Rounded.HelpOutline
        is AirAlertStatus.Green -> Icons.Rounded.CheckCircle
        is AirAlertStatus.Yellow -> Icons.Rounded.Radar
        is AirAlertStatus.Red -> Icons.Rounded.NotificationsActive
    }

    val titleText = when (status) {
        is AirAlertStatus.Unknown -> stringResource(R.string.air_alert_unknown)
        is AirAlertStatus.Green -> stringResource(R.string.air_alert_green)
        is AirAlertStatus.Yellow -> stringResource(R.string.air_alert_yellow)
        is AirAlertStatus.Red -> stringResource(R.string.air_alert_red)
    }

    val durationSuffix = when (status) {
        is AirAlertStatus.Unknown -> {
            if (isRefreshing) "Оновлюється…" else "Немає підтверджених даних"
        }
        is AirAlertStatus.Red -> {
            status.raions?.takeIf { it.isNotBlank() }?.let { "Райони: $it" }
        }
        is AirAlertStatus.Yellow -> {
            status.raions?.takeIf { it.isNotBlank() }?.let { "Райони: $it" }
        }
        is AirAlertStatus.Green -> null
    }

    val borderStroke = if (isOutlineMode) {
        if (status is AirAlertStatus.Green) {
            BorderStroke(1.5.dp, accentColor)
        } else {
            BorderStroke(1.5.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
        }
    } else {
        BorderStroke(1.dp, accentColor.copy(alpha = 0.35f))
    }

    Surface(
        shape = pillShape,
        color = containerColor,
        contentColor = contentColor,
        border = borderStroke,
        modifier = modifier
            .fillMaxWidth()
            .clip(pillShape)
            .expressiveClick(onClick = onClick)
            .animateContentSize(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
            .minimumInteractiveComponentSize()
            .testTag("air_alert_status_pill")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = accentColor.copy(alpha = 0.18f),
                modifier = Modifier.size(34.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = titleText,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                if (durationSuffix != null) {
                    Text(
                        text = durationSuffix,
                        style = MaterialTheme.typography.labelMedium,
                        color = contentColor.copy(alpha = 0.85f)
                    )
                }
            }

            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = stringResource(R.string.cd_open_warnings),
                tint = contentColor.copy(alpha = 0.75f),
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

private const val MONOBANK_JAR_URL = "https://send.monobank.ua/jar/4uEAjpzikd"
private const val GITHUB_PROJECT_URL = "https://github.com/ItzNythira/Cherkasy_Info"

@Composable
fun AboutAppDialog(
    onDismiss: () -> Unit
) {
    val context = LocalContext.current

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 500.dp)
                .heightIn(max = 680.dp)
                .testTag("about_app_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp)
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
                        modifier = Modifier.size(46.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Bolt,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }

                    Column(
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.tertiaryContainer,
                                contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                            ) {
                                Text(
                                    text = stringResource(R.string.about_version_badge),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier
                                        .padding(horizontal = 9.dp, vertical = 3.dp)
                                        .testTag("about_version_text")
                                )
                            }
                        }
                        Text(
                            text = stringResource(R.string.about_author),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.about_license),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = stringResource(R.string.about_credits),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                    modifier = Modifier.padding(vertical = 12.dp)
                )

                // Scrollable Body
                Column(
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .testTag("about_scroll_content")
                ) {
                    AboutSection(
                        title = stringResource(R.string.about_section_app_title),
                        body = stringResource(R.string.about_section_app_body)
                    )
                    AboutSection(
                        title = stringResource(R.string.about_section_accuracy_title),
                        body = stringResource(R.string.about_section_accuracy_body)
                    )
                    AboutSection(
                        title = stringResource(R.string.about_section_air_disclaimer_title),
                        body = stringResource(R.string.about_section_air_disclaimer_body)
                    )
                    AboutSection(
                        title = stringResource(R.string.about_section_beta_title),
                        body = stringResource(R.string.about_section_beta_body)
                    )
                    AboutSection(
                        title = stringResource(R.string.about_section_support_title),
                        body = stringResource(R.string.about_section_support_body)
                    )
                    AboutSection(
                        title = stringResource(R.string.about_license),
                        body = stringResource(R.string.about_section_license_body)
                    )
                }

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                    modifier = Modifier.padding(vertical = 12.dp)
                )

                // Support Developer CTA
                val coffeeButtonShape = RoundedCornerShape(20.dp)
                Surface(
                    shape = coffeeButtonShape,
                    color = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(coffeeButtonShape)
                        .expressiveClick { openExternalUrl(context, MONOBANK_JAR_URL) }
                        .minimumInteractiveComponentSize()
                        .testTag("about_buy_coffee_button")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 13.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocalCafe,
                            contentDescription = null,
                            modifier = Modifier.size(19.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.action_buy_coffee),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Action Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val githubPressController = rememberExpressivePressController {
                        openExternalUrl(context, GITHUB_PROJECT_URL)
                    }
                    OutlinedButton(
                        onClick = githubPressController::onPrimaryClick,
                        interactionSource = githubPressController.interactionSource,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .expressivePressFeedback(githubPressController)
                            .minimumInteractiveComponentSize()
                            .testTag("about_github_button")
                    ) {
                        Text(
                            text = stringResource(R.string.action_project_github),
                            style = MaterialTheme.typography.labelLarge
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("about_close_button")
                    ) {
                        Text(
                            text = stringResource(R.string.action_close),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AboutSection(
    title: String,
    body: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = body,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SupportDeveloperBottomSheet(
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val coroutineScope = rememberCoroutineScope()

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
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.testTag("support_bottom_sheet")
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp)
                .padding(bottom = 24.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(46.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.LocalCafe,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
                Text(
                    text = stringResource(R.string.support_sheet_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Text(
                text = stringResource(R.string.about_section_support_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            val supportDonateShape = RoundedCornerShape(20.dp)
            Surface(
                shape = supportDonateShape,
                color = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(supportDonateShape)
                    .expressiveClick { openExternalUrl(context, MONOBANK_JAR_URL) }
                    .minimumInteractiveComponentSize()
                    .testTag("support_donate_button")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocalCafe,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.action_buy_coffee),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            TextButton(
                onClick = dismissWithAnimation,
                modifier = Modifier
                    .align(Alignment.End)
                    .minimumInteractiveComponentSize()
                    .testTag("support_close_button")
            ) {
                Text(
                    text = stringResource(R.string.action_close),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Composable
fun AccentColorPickerRow(
    selectedAccent: AccentColorOption,
    customHexColor: String = DEFAULT_CUSTOM_HEX_COLOR,
    onSelectAccent: (AccentColorOption) -> Unit,
    onUpdateCustomHex: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val isDarkTheme = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    var showCustomDialog by remember { mutableStateOf(false) }

    val presetOptions = AccentColorOption.entries.filter { it != AccentColorOption.CUSTOM }
    val activeChipColor = selectedAccent.chipColor(isDarkTheme, customHexColor)

    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("accent_color_picker_row")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.customization_accent_label),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = if (selectedAccent == AccentColorOption.CUSTOM) {
                    "${selectedAccent.labelUk} ($customHexColor)"
                } else {
                    selectedAccent.labelUk
                },
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = activeChipColor
            )
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            presetOptions.forEach { option ->
                val isSelected = option == selectedAccent
                val chipFill = option.chipColor(isDarkTheme, customHexColor)
                val checkmarkTint = if (chipFill.luminance() > 0.45f) {
                    Color.Black
                } else {
                    Color.White
                }
                val ringColor by animateColorAsState(
                    targetValue = if (isSelected) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                    },
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioLowBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    ),
                    label = "accent_ring_${option.name}"
                )
                val ringWidth by animateDpAsState(
                    targetValue = if (isSelected) 2.5.dp else 1.dp,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioLowBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    ),
                    label = "accent_ring_width_${option.name}"
                )

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .semantics {
                            this.role = Role.RadioButton
                            this.selected = isSelected
                            this.contentDescription = option.labelUk
                        }
                        .expressiveClick {
                            onSelectAccent(option)
                        }
                        .testTag("accent_chip_${option.name.lowercase()}")
                ) {
                    Surface(
                        shape = CircleShape,
                        color = chipFill,
                        border = BorderStroke(ringWidth, ringColor),
                        tonalElevation = if (isSelected) 4.dp else 0.dp,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            androidx.compose.animation.AnimatedVisibility(
                                visible = isSelected,
                                enter = fadeIn(spring()) + scaleIn(spring()),
                                exit = fadeOut(spring()) + scaleOut(spring())
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = checkmarkTint,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            // 5th chip: Custom HEX / Palette Color Picker
            val isCustomSelected = selectedAccent == AccentColorOption.CUSTOM
            val customParsed = parseHexColorOrNull(customHexColor) ?: AccentColorOption.CUSTOM.darkColor
            val customChipFill = if (isCustomSelected) {
                customParsed
            } else {
                MaterialTheme.colorScheme.surfaceContainerHighest
            }
            val customIconTint = if (isCustomSelected) {
                contrastColorFor(customChipFill)
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            }
            val customRingColor by animateColorAsState(
                targetValue = if (isCustomSelected) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.75f)
                },
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMediumLow
                ),
                label = "accent_ring_custom"
            )
            val customRingWidth by animateDpAsState(
                targetValue = if (isCustomSelected) 2.5.dp else 1.dp,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMediumLow
                ),
                label = "accent_ring_width_custom"
            )

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(CircleShape)
                    .semantics {
                        this.role = Role.Button
                        this.selected = isCustomSelected
                        this.contentDescription = AccentColorOption.CUSTOM.labelUk
                    }
                    .expressiveClick {
                        showCustomDialog = true
                    }
                    .testTag("accent_chip_custom")
            ) {
                Surface(
                    shape = CircleShape,
                    color = customChipFill,
                    border = BorderStroke(customRingWidth, customRingColor),
                    tonalElevation = if (isCustomSelected) 4.dp else 0.dp,
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Palette,
                            contentDescription = stringResource(R.string.accent_custom),
                            tint = customIconTint,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }

    if (showCustomDialog) {
        CustomAccentColorDialog(
            initialHex = customHexColor,
            onDismiss = { showCustomDialog = false },
            onApply = { validHex ->
                showCustomDialog = false
                onUpdateCustomHex(validHex)
            }
        )
    }
}

private data class QuickColorSwatch(
    val label: String,
    val hex: String
)

private val QUICK_COLOR_SWATCHES = listOf(
    QuickColorSwatch(label = "Козацький малиновий", hex = "#AD1457"),
    QuickColorSwatch(label = "Дніпровський блакитний", hex = "#1565C0"),
    QuickColorSwatch(label = "Електро-циан", hex = "#00E5FF"),
    QuickColorSwatch(label = "Теплий бурштин", hex = "#FFB74D")
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CustomAccentColorDialog(
    initialHex: String,
    onDismiss: () -> Unit,
    onApply: (String) -> Unit
) {
    var hexInput by remember(initialHex) {
        mutableStateOf(normalizeHexColor(initialHex))
    }
    val parsedColor = parseHexColorOrNull(hexInput)
    val isValid = parsedColor != null
    val previewBackground = parsedColor ?: Color(0xFF1565C0)
    val previewForeground = contrastColorFor(previewBackground)

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Rounded.Palette,
                contentDescription = null,
                tint = previewBackground
            )
        },
        title = {
            Text(
                text = stringResource(R.string.custom_color_dialog_title),
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = hexInput,
                    onValueChange = { raw ->
                        hexInput = normalizeHexColor(raw)
                    },
                    label = { Text(stringResource(R.string.custom_color_hex_label)) },
                    placeholder = { Text("#1565C0") },
                    singleLine = true,
                    isError = !isValid,
                    supportingText = if (!isValid) {
                        { Text(stringResource(R.string.custom_color_hex_error)) }
                    } else {
                        null
                    },
                    trailingIcon = {
                        Surface(
                            shape = CircleShape,
                            color = previewBackground,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.size(24.dp)
                        ) {}
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_hex_input")
                )

                Text(
                    text = stringResource(R.string.custom_color_presets_label),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    QUICK_COLOR_SWATCHES.forEach { swatch ->
                        val swatchColor = parseHexColorOrNull(swatch.hex) ?: Color(0xFF1565C0)
                        val isSwatchSelected = hexInput.equals(swatch.hex, ignoreCase = true)
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (isSwatchSelected) {
                                MaterialTheme.colorScheme.secondaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHighest
                            },
                            border = BorderStroke(
                                width = if (isSwatchSelected) 1.5.dp else 1.dp,
                                color = if (isSwatchSelected) {
                                    swatchColor
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                                }
                            ),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .expressiveClick {
                                    hexInput = swatch.hex
                                }
                                .testTag("quick_swatch_${swatch.hex.removePrefix("#").lowercase()}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = swatchColor,
                                    modifier = Modifier.size(16.dp)
                                ) {}
                                Text(
                                    text = swatch.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (isSwatchSelected) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(R.string.custom_color_preview_label),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Surface(
                        shape = CircleShape,
                        color = previewBackground,
                        contentColor = previewForeground,
                        tonalElevation = 2.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("custom_color_preview_pill")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Bolt,
                                contentDescription = null,
                                tint = previewForeground,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.custom_color_preview_pill),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = previewForeground
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            val applyController = rememberExpressivePressController(enabled = isValid) {
                if (isValid) {
                    onApply(normalizeHexColor(hexInput))
                }
            }
            Button(
                onClick = applyController::onPrimaryClick,
                interactionSource = applyController.interactionSource,
                enabled = isValid,
                modifier = Modifier
                    .expressivePressFeedback(applyController)
                    .testTag("custom_color_apply_button")
            ) {
                Text(stringResource(R.string.action_apply))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("custom_color_cancel_button")
            ) {
                Text(stringResource(R.string.action_cancel))
            }
        },
        modifier = Modifier.testTag("custom_accent_color_dialog")
    )
}

private fun openExternalUrl(context: Context, url: String) {
    runCatching {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}
