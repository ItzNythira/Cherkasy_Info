package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Gradient
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.BackgroundMode
import com.example.data.DARK_BACKGROUND_GRADIENT_PRESETS
import com.example.data.UiCustomizationState
import com.example.data.contrastColorFor
import com.example.data.isValidHexColor
import com.example.data.normalizeHexColor
import com.example.data.parseHexColorOrNull
import com.example.data.resolveBackgroundPrimaryColor
import com.example.data.resolveBackgroundSecondaryColor

private enum class EditingBgColorSlot {
    PRIMARY,
    SECONDARY
}

private data class BackgroundQuickSwatch(
    val label: String,
    val hex: String
)

private val BACKGROUND_QUICK_SWATCHES = listOf(
    BackgroundQuickSwatch(label = "Опівнічний онікс", hex = "#121216"),
    BackgroundQuickSwatch(label = "Нічний синій", hex = "#0A1128"),
    BackgroundQuickSwatch(label = "Сталевий графіт", hex = "#1C2541"),
    BackgroundQuickSwatch(label = "Бордова ніч", hex = "#280A15")
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BackgroundCustomizationSection(
    uiCustomization: UiCustomizationState,
    onSelectBackgroundMode: (BackgroundMode) -> Unit,
    onUpdatePrimaryHex: (String) -> Unit,
    onUpdateSecondaryHex: (String) -> Unit,
    onApplyGradientPreset: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    var editingSlot by remember { mutableStateOf<EditingBgColorSlot?>(null) }

    val primaryColor = resolveBackgroundPrimaryColor(uiCustomization)
    val secondaryColor = resolveBackgroundSecondaryColor(uiCustomization)

    val modeOptions = listOf(
        BackgroundMode.SYSTEM to stringResource(R.string.bg_mode_system),
        BackgroundMode.SOLID to stringResource(R.string.bg_mode_solid),
        BackgroundMode.GRADIENT to stringResource(R.string.bg_mode_gradient)
    )

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("background_customization_section")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Gradient,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = stringResource(R.string.customization_background_title),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("background_mode_segmented_row")
        ) {
            modeOptions.forEachIndexed { index, (mode, label) ->
                val isSelected = uiCustomization.bgMode == mode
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
                    label = "bg_mode_btn_bg_$index"
                )
                SegmentedButton(
                    selected = isSelected,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelectBackgroundMode(mode)
                    },
                    colors = SegmentedButtonDefaults.colors(
                        activeContainerColor = activeBg
                    ),
                    shape = SegmentedButtonDefaults.itemShape(
                        index = index,
                        count = modeOptions.size
                    ),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("bg_mode_option_${mode.name.lowercase()}")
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

        AnimatedVisibility(
            visible = uiCustomization.bgMode != BackgroundMode.SYSTEM,
            enter = fadeIn(spring()) + expandVertically(spring()),
            exit = fadeOut(spring()) + shrinkVertically(spring())
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    BackgroundColorChip(
                        label = stringResource(R.string.bg_color_primary_label),
                        hex = uiCustomization.bgPrimaryHex,
                        color = primaryColor,
                        testTag = "bg_color_primary_chip",
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            editingSlot = EditingBgColorSlot.PRIMARY
                        },
                        modifier = Modifier.weight(1f)
                    )

                    if (uiCustomization.bgMode == BackgroundMode.GRADIENT) {
                        BackgroundColorChip(
                            label = stringResource(R.string.bg_color_secondary_label),
                            hex = uiCustomization.bgSecondaryHex,
                            color = secondaryColor,
                            testTag = "bg_color_secondary_chip",
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                editingSlot = EditingBgColorSlot.SECONDARY
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(R.string.bg_gradient_presets_label),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        DARK_BACKGROUND_GRADIENT_PRESETS.forEach { preset ->
                            val presetPrimary = parseHexColorOrNull(preset.primaryHex) ?: Color(0xFF0A1128)
                            val presetSecondary = parseHexColorOrNull(preset.secondaryHex) ?: Color(0xFF1C2541)
                            val isPresetSelected =
                                uiCustomization.bgMode == BackgroundMode.GRADIENT &&
                                    uiCustomization.bgPrimaryHex.equals(preset.primaryHex, ignoreCase = true) &&
                                    uiCustomization.bgSecondaryHex.equals(preset.secondaryHex, ignoreCase = true)

                            val chipShape = RoundedCornerShape(50)
                            Surface(
                                shape = chipShape,
                                color = if (isPresetSelected) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerHighest
                                },
                                contentColor = if (isPresetSelected) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                border = BorderStroke(
                                    width = if (isPresetSelected) 1.5.dp else 1.dp,
                                    color = if (isPresetSelected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                                    }
                                ),
                                modifier = Modifier
                                    .clip(chipShape)
                                    .minimumInteractiveComponentSize()
                                    .expressiveClick {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onApplyGradientPreset(preset.primaryHex, preset.secondaryHex)
                                    }
                                    .testTag("bg_gradient_preset_${preset.id}")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(20.dp)
                                            .clip(CircleShape)
                                            .background(
                                                Brush.verticalGradient(
                                                    colors = listOf(presetPrimary, presetSecondary)
                                                )
                                            )
                                    ) {
                                        if (isPresetSelected) {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(12.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = preset.labelUk,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (isPresetSelected) FontWeight.Bold else FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val activeSlot = editingSlot
    if (activeSlot != null) {
        val initialHex = if (activeSlot == EditingBgColorSlot.PRIMARY) {
            uiCustomization.bgPrimaryHex
        } else {
            uiCustomization.bgSecondaryHex
        }
        val companionColor = if (activeSlot == EditingBgColorSlot.PRIMARY) {
            secondaryColor
        } else {
            primaryColor
        }
        BackgroundHexColorDialog(
            title = if (activeSlot == EditingBgColorSlot.PRIMARY) {
                "${stringResource(R.string.bg_color_dialog_title)} • ${stringResource(R.string.bg_color_primary_label)}"
            } else {
                "${stringResource(R.string.bg_color_dialog_title)} • ${stringResource(R.string.bg_color_secondary_label)}"
            },
            initialHex = initialHex,
            isGradientPreview = uiCustomization.bgMode == BackgroundMode.GRADIENT,
            isPrimarySlot = activeSlot == EditingBgColorSlot.PRIMARY,
            companionGradientColor = companionColor,
            onDismiss = { editingSlot = null },
            onApply = { validHex ->
                editingSlot = null
                if (activeSlot == EditingBgColorSlot.PRIMARY) {
                    onUpdatePrimaryHex(validHex)
                } else {
                    onUpdateSecondaryHex(validHex)
                }
            }
        )
    }
}

@Composable
private fun BackgroundColorChip(
    label: String,
    hex: String,
    color: Color,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val chipShape = RoundedCornerShape(16.dp)
    Surface(
        shape = chipShape,
        color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
        modifier = modifier
            .clip(chipShape)
            .minimumInteractiveComponentSize()
            .expressiveClick(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = color,
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.size(28.dp)
            ) {}
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = hex,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
            Icon(
                imageVector = Icons.Rounded.Palette,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BackgroundHexColorDialog(
    title: String,
    initialHex: String,
    isGradientPreview: Boolean,
    isPrimarySlot: Boolean,
    companionGradientColor: Color,
    onDismiss: () -> Unit,
    onApply: (String) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    var hexInput by remember(initialHex) {
        mutableStateOf(normalizeHexColor(initialHex))
    }
    val parsedColor = parseHexColorOrNull(hexInput)
    val isValid = parsedColor != null
    val previewColor = parsedColor ?: Color(0xFF121216)

    val previewBrush = if (isGradientPreview) {
        val top = if (isPrimarySlot) previewColor else companionGradientColor
        val bottom = if (isPrimarySlot) companionGradientColor else previewColor
        Brush.verticalGradient(colors = listOf(top, bottom))
    } else {
        Brush.verticalGradient(colors = listOf(previewColor, previewColor))
    }
    val previewContrast = contrastColorFor(
        if (isGradientPreview && !isPrimarySlot) companionGradientColor else previewColor
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Rounded.Gradient,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                text = title,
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
                    placeholder = { Text("#121216") },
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
                            color = previewColor,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.size(24.dp)
                        ) {}
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bg_custom_hex_input")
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
                    BACKGROUND_QUICK_SWATCHES.forEach { swatch ->
                        val swatchColor = parseHexColorOrNull(swatch.hex) ?: Color(0xFF121216)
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
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                                }
                            ),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .expressiveClick {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    hexInput = swatch.hex
                                }
                                .testTag("bg_quick_swatch_${swatch.hex.removePrefix("#").lowercase()}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = swatchColor,
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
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
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(64.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(previewBrush)
                            .testTag("bg_color_preview_box")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Bolt,
                                contentDescription = null,
                                tint = previewContrast,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.bg_color_preview_sample),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = previewContrast
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (isValid) {
                        onApply(normalizeHexColor(hexInput))
                    }
                },
                enabled = isValid,
                modifier = Modifier.testTag("bg_custom_color_apply_button")
            ) {
                Text(stringResource(R.string.action_apply))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("bg_custom_color_cancel_button")
            ) {
                Text(stringResource(R.string.action_cancel))
            }
        },
        modifier = Modifier.testTag("bg_custom_color_dialog")
    )
}
