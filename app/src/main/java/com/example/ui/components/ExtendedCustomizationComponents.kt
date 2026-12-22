package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DensityMedium
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Label
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Vibration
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CURATED_POWER_PALETTES
import com.example.data.CardDensity
import com.example.data.EXT_DEFAULT_POWER_OFF_HEX
import com.example.data.EXT_DEFAULT_POWER_ON_HEX
import com.example.data.EXT_DEFAULT_POWER_WARNING_HEX
import com.example.data.ExtendedUiState
import com.example.data.HapticLevel
import com.example.data.MAX_QUEUE_ALIAS_LENGTH
import com.example.data.MotionProfile
import com.example.data.PowerPalettePreset
import com.example.data.contrastColorFor
import com.example.data.normalizeHexColor
import com.example.data.parseHexColorOrNull
import com.example.data.sanitizeQueueAlias
import com.example.ui.theme.LocalUiExperience

private enum class ExtendedPowerSlot(
    val tagSuffix: String,
    val labelRes: Int,
    val previewRes: Int,
    val defaultHex: String
) {
    ON(
        tagSuffix = "on",
        labelRes = R.string.power_color_state_on,
        previewRes = R.string.custom_color_preview_pill,
        defaultHex = EXT_DEFAULT_POWER_ON_HEX
    ),
    WARNING(
        tagSuffix = "warning",
        labelRes = R.string.power_color_state_warning,
        previewRes = R.string.power_color_preview_warning,
        defaultHex = EXT_DEFAULT_POWER_WARNING_HEX
    ),
    OFF(
        tagSuffix = "off",
        labelRes = R.string.power_color_state_off,
        previewRes = R.string.power_color_preview_off,
        defaultHex = EXT_DEFAULT_POWER_OFF_HEX
    )
}

private data class StateColorSwatch(val label: String, val hex: String)

private val EXT_ON_SWATCHES = listOf(
    StateColorSwatch("Смарагдовий", "#2E7D32"),
    StateColorSwatch("Дніпровський", "#0277BD"),
    StateColorSwatch("Бірюзовий", "#00897B"),
    StateColorSwatch("Неоновий ціан", "#00E5FF"),
    StateColorSwatch("Лавандовий", "#7E57C2")
)

private val EXT_WARNING_SWATCHES = listOf(
    StateColorSwatch("Насичений бурштин", "#E65100"),
    StateColorSwatch("Теплий бурштин", "#FFA726"),
    StateColorSwatch("Золотий", "#FFC400"),
    StateColorSwatch("Помаранчевий", "#F57C00"),
    StateColorSwatch("Аметист", "#BA68C8")
)

private val EXT_OFF_SWATCHES = listOf(
    StateColorSwatch("Червоний", "#D32F2F"),
    StateColorSwatch("Малиновий", "#AD1457"),
    StateColorSwatch("Яскравий рубін", "#FF1744"),
    StateColorSwatch("Фуксія", "#C2185B"),
    StateColorSwatch("Темний графіт", "#546E7A")
)

private val QUEUE_ALIAS_SUGGESTIONS = listOf("Дім", "Робота", "Батьки", "Дача")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CuratedPaletteAndPowerColorsSection(
    extendedUi: ExtendedUiState,
    onApplyPalette: (PowerPalettePreset) -> Unit,
    onUpdatePowerOnHex: (String) -> Unit,
    onUpdatePowerWarningHex: (String) -> Unit,
    onUpdatePowerOffHex: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val motion = LocalUiExperience.current.motion
    var selectedSlot by remember { mutableStateOf(ExtendedPowerSlot.ON) }
    var showCustomDialog by remember { mutableStateOf(false) }

    val activeHex = when (selectedSlot) {
        ExtendedPowerSlot.ON -> normalizeHexColor(extendedUi.powerOnHex)
        ExtendedPowerSlot.WARNING -> normalizeHexColor(extendedUi.powerWarningHex)
        ExtendedPowerSlot.OFF -> normalizeHexColor(extendedUi.powerOffHex)
    }
    val activeSwatches = when (selectedSlot) {
        ExtendedPowerSlot.ON -> EXT_ON_SWATCHES
        ExtendedPowerSlot.WARNING -> EXT_WARNING_SWATCHES
        ExtendedPowerSlot.OFF -> EXT_OFF_SWATCHES
    }
    val fallbackColor = parseHexColorOrNull(selectedSlot.defaultHex) ?: Color(0xFF2E7D32)
    val activeParsedColor = parseHexColorOrNull(activeHex) ?: fallbackColor

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("extended_palette_section")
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
                text = stringResource(R.string.customization_curated_palettes_title),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // 6 curated color themes
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            CURATED_POWER_PALETTES.forEach { preset ->
                val isSelected = extendedUi.activePaletteId == preset.id
                val onColor = parseHexColorOrNull(preset.onHex) ?: Color(0xFF2E7D32)
                val warnColor = parseHexColorOrNull(preset.warningHex) ?: Color(0xFFE65100)
                val offColor = parseHexColorOrNull(preset.offHex) ?: Color(0xFFD32F2F)
                val chipShape = RoundedCornerShape(14.dp)

                val bgColor by animateColorAsState(
                    targetValue = if (isSelected) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.78f)
                    },
                    animationSpec = motion.colorSpec(),
                    label = "curated_palette_bg_${preset.id}"
                )
                val borderColor by animateColorAsState(
                    targetValue = if (isSelected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                    },
                    animationSpec = motion.colorSpec(),
                    label = "curated_palette_border_${preset.id}"
                )

                Surface(
                    shape = chipShape,
                    color = bgColor,
                    border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, borderColor),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(chipShape)
                        .semantics {
                            this.role = Role.RadioButton
                            this.selected = isSelected
                        }
                        .expressiveClick { onApplyPalette(preset) }
                        .testTag("palette_preset_${preset.id}")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            listOf(onColor, warnColor, offColor).forEach { dot ->
                                Surface(
                                    shape = CircleShape,
                                    color = dot,
                                    modifier = Modifier.size(10.dp)
                                ) {}
                            }
                        }
                        Text(
                            text = preset.labelUk,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        // 3-state color override picker
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.customization_power_colors_title),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Surface(
                shape = CircleShape,
                color = activeParsedColor.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, activeParsedColor.copy(alpha = 0.45f))
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = activeParsedColor,
                        modifier = Modifier.size(10.dp)
                    ) {}
                    Text(
                        text = activeHex,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            ExtendedPowerSlot.entries.forEach { slot ->
                val isSelected = selectedSlot == slot
                val slotHex = when (slot) {
                    ExtendedPowerSlot.ON -> extendedUi.powerOnHex
                    ExtendedPowerSlot.WARNING -> extendedUi.powerWarningHex
                    ExtendedPowerSlot.OFF -> extendedUi.powerOffHex
                }
                val slotColor = parseHexColorOrNull(slotHex)
                    ?: parseHexColorOrNull(slot.defaultHex)
                    ?: MaterialTheme.colorScheme.primary
                val bgColor by animateColorAsState(
                    targetValue = if (isSelected) {
                        slotColor.copy(alpha = 0.18f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.72f)
                    },
                    animationSpec = motion.colorSpec(),
                    label = "ext_slot_bg_${slot.tagSuffix}"
                )
                val borderColor by animateColorAsState(
                    targetValue = if (isSelected) slotColor else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                    animationSpec = motion.colorSpec(),
                    label = "ext_slot_border_${slot.tagSuffix}"
                )

                Surface(
                    shape = CircleShape,
                    color = bgColor,
                    border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, borderColor),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .semantics {
                            this.role = Role.Tab
                            this.selected = isSelected
                        }
                        .expressiveClick { selectedSlot = slot }
                        .testTag("power_color_tab_${slot.tagSuffix}")
                ) {
                    Text(
                        text = stringResource(slot.labelRes),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                    )
                }
            }
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            activeSwatches.forEachIndexed { index, swatch ->
                val swatchColor = parseHexColorOrNull(swatch.hex) ?: fallbackColor
                val isSelected = activeHex.equals(swatch.hex, ignoreCase = true)
                val ringColor by animateColorAsState(
                    targetValue = if (isSelected) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                    },
                    animationSpec = motion.colorSpec(),
                    label = "ext_swatch_ring_$index"
                )
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .semantics {
                            this.role = Role.RadioButton
                            this.selected = isSelected
                            this.contentDescription = swatch.label
                        }
                        .expressiveClick {
                            when (selectedSlot) {
                                ExtendedPowerSlot.ON -> onUpdatePowerOnHex(swatch.hex)
                                ExtendedPowerSlot.WARNING -> onUpdatePowerWarningHex(swatch.hex)
                                ExtendedPowerSlot.OFF -> onUpdatePowerOffHex(swatch.hex)
                            }
                        }
                        .testTag("power_color_swatch_${selectedSlot.tagSuffix}_$index")
                ) {
                    Surface(
                        shape = CircleShape,
                        color = swatchColor,
                        border = BorderStroke(if (isSelected) 2.5.dp else 1.dp, ringColor),
                        modifier = Modifier.size(34.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = contrastColorFor(swatchColor),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }

            val isCustomHex = activeSwatches.none { it.hex.equals(activeHex, ignoreCase = true) }
            val customFill = if (isCustomHex) activeParsedColor else MaterialTheme.colorScheme.surfaceContainerHighest
            val customTint = if (isCustomHex) contrastColorFor(customFill) else MaterialTheme.colorScheme.onSurfaceVariant
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(CircleShape)
                    .semantics {
                        this.role = Role.Button
                        this.selected = isCustomHex
                        this.contentDescription = "Власний HEX-колір"
                    }
                    .expressiveClick { showCustomDialog = true }
                    .testTag("power_color_swatch_custom")
            ) {
                Surface(
                    shape = CircleShape,
                    color = customFill,
                    border = BorderStroke(
                        width = if (isCustomHex) 2.5.dp else 1.dp,
                        color = if (isCustomHex) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.75f)
                        }
                    ),
                    modifier = Modifier.size(34.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Palette,
                            contentDescription = stringResource(R.string.accent_custom),
                            tint = customTint,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }

    if (showCustomDialog) {
        val stateLabel = stringResource(selectedSlot.labelRes)
        val previewLabel = stringResource(selectedSlot.previewRes)
        CustomAccentColorDialog(
            initialHex = activeHex,
            titleText = "${stringResource(R.string.custom_color_dialog_title)} ($stateLabel)",
            previewPillText = previewLabel,
            onDismiss = { showCustomDialog = false },
            onApply = { validHex ->
                showCustomDialog = false
                when (selectedSlot) {
                    ExtendedPowerSlot.ON -> onUpdatePowerOnHex(validHex)
                    ExtendedPowerSlot.WARNING -> onUpdatePowerWarningHex(validHex)
                    ExtendedPowerSlot.OFF -> onUpdatePowerOffHex(validHex)
                }
            }
        )
    }
}

@Composable
fun MotionProfileSection(
    selectedProfile: MotionProfile,
    onSelectProfile: (MotionProfile) -> Unit,
    modifier: Modifier = Modifier
) {
    val motion = LocalUiExperience.current.motion
    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("motion_profile_section")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Animation,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = stringResource(R.string.customization_motion_title),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("motion_profile_row")
        ) {
            val profiles = MotionProfile.entries
            profiles.forEachIndexed { index, profile ->
                val isSelected = selectedProfile == profile
                val activeBg by animateColorAsState(
                    targetValue = if (isSelected) {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        Color.Transparent
                    },
                    animationSpec = motion.colorSpec(),
                    label = "motion_bg_${profile.name}"
                )
                val pressController = rememberExpressivePressController {
                    onSelectProfile(profile)
                }
                SegmentedButton(
                    selected = isSelected,
                    onClick = pressController::onPrimaryClick,
                    interactionSource = pressController.interactionSource,
                    colors = SegmentedButtonDefaults.colors(activeContainerColor = activeBg),
                    shape = SegmentedButtonDefaults.itemShape(index = index, count = profiles.size),
                    modifier = Modifier
                        .expressivePressFeedback(pressController)
                        .minimumInteractiveComponentSize()
                        .testTag("motion_option_${profile.name.lowercase()}")
                ) {
                    Text(
                        text = profile.labelUk,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Text(
            text = selectedProfile.descriptionUk,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun CardDensitySection(
    selectedDensity: CardDensity,
    onSelectDensity: (CardDensity) -> Unit,
    modifier: Modifier = Modifier
) {
    val motion = LocalUiExperience.current.motion
    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("card_density_section")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.DensityMedium,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = stringResource(R.string.customization_density_title),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("card_density_row")
        ) {
            val options = CardDensity.entries
            options.forEachIndexed { index, density ->
                val isSelected = selectedDensity == density
                val activeBg by animateColorAsState(
                    targetValue = if (isSelected) {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        Color.Transparent
                    },
                    animationSpec = motion.colorSpec(),
                    label = "density_bg_${density.name}"
                )
                val pressController = rememberExpressivePressController {
                    onSelectDensity(density)
                }
                SegmentedButton(
                    selected = isSelected,
                    onClick = pressController::onPrimaryClick,
                    interactionSource = pressController.interactionSource,
                    colors = SegmentedButtonDefaults.colors(activeContainerColor = activeBg),
                    shape = SegmentedButtonDefaults.itemShape(index = index, count = options.size),
                    modifier = Modifier
                        .expressivePressFeedback(pressController)
                        .minimumInteractiveComponentSize()
                        .testTag("density_option_${density.name.lowercase()}")
                ) {
                    Text(
                        text = density.labelUk,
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

@Composable
fun HapticLevelSection(
    selectedLevel: HapticLevel,
    onSelectLevel: (HapticLevel) -> Unit,
    modifier: Modifier = Modifier
) {
    val motion = LocalUiExperience.current.motion
    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("haptic_level_section")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Vibration,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = stringResource(R.string.customization_haptics_title),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("haptic_level_row")
        ) {
            val options = HapticLevel.entries
            options.forEachIndexed { index, level ->
                val isSelected = selectedLevel == level
                val activeBg by animateColorAsState(
                    targetValue = if (isSelected) {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        Color.Transparent
                    },
                    animationSpec = motion.colorSpec(),
                    label = "haptic_bg_${level.name}"
                )
                val pressController = rememberExpressivePressController {
                    onSelectLevel(level)
                }
                SegmentedButton(
                    selected = isSelected,
                    onClick = pressController::onPrimaryClick,
                    interactionSource = pressController.interactionSource,
                    colors = SegmentedButtonDefaults.colors(activeContainerColor = activeBg),
                    shape = SegmentedButtonDefaults.itemShape(index = index, count = options.size),
                    modifier = Modifier
                        .expressivePressFeedback(pressController)
                        .minimumInteractiveComponentSize()
                        .testTag("haptic_option_${level.name.lowercase()}")
                ) {
                    Text(
                        text = level.labelUk,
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QueueAliasesSettingsSection(
    selectedQueues: List<String>,
    aliases: Map<String, String>,
    onSaveAlias: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    var editingQueue by remember { mutableStateOf<String?>(null) }
    val displayQueues = remember(selectedQueues, aliases) {
        (selectedQueues + aliases.keys).distinct().sorted()
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("queue_aliases_section")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Label,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = stringResource(R.string.settings_queue_aliases_title),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (displayQueues.isEmpty()) {
            Text(
                text = stringResource(R.string.settings_queue_aliases_empty),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                displayQueues.forEach { queue ->
                    val alias = aliases[queue]?.trim()?.takeIf { it.isNotEmpty() }
                    val chipShape = RoundedCornerShape(14.dp)
                    Surface(
                        shape = chipShape,
                        color = if (alias != null) {
                            MaterialTheme.colorScheme.secondaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.78f)
                        },
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (alias != null) {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                            } else {
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                            }
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(chipShape)
                            .expressiveClick { editingQueue = queue }
                            .testTag("settings_alias_chip_$queue")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = if (alias != null) "$queue • $alias" else "Черга $queue",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = stringResource(R.string.cd_edit_queue_alias),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    val targetQueue = editingQueue
    if (targetQueue != null) {
        EditQueueAliasDialog(
            queue = targetQueue,
            initialAlias = aliases[targetQueue].orEmpty(),
            onDismiss = { editingQueue = null },
            onSave = { newAlias ->
                editingQueue = null
                onSaveAlias(targetQueue, newAlias)
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EditQueueAliasDialog(
    queue: String,
    initialAlias: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var text by remember(queue, initialAlias) {
        mutableStateOf(sanitizeQueueAlias(initialAlias))
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Rounded.Label,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                text = "Назва для черги $queue",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = text,
                    onValueChange = { raw ->
                        text = raw.take(MAX_QUEUE_ALIAS_LENGTH)
                    },
                    label = { Text(stringResource(R.string.queue_alias_input_label)) },
                    placeholder = { Text(stringResource(R.string.queue_alias_input_placeholder)) },
                    singleLine = true,
                    supportingText = {
                        Text("${text.length}/$MAX_QUEUE_ALIAS_LENGTH")
                    },
                    trailingIcon = if (text.isNotEmpty()) {
                        {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(CircleShape)
                                    .expressiveClick { text = "" }
                                    .testTag("queue_alias_clear_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = stringResource(R.string.action_clear),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    } else {
                        null
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("queue_alias_input")
                )

                Text(
                    text = stringResource(R.string.queue_alias_suggestions_label),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    QUEUE_ALIAS_SUGGESTIONS.forEach { suggestion ->
                        val isSelected = text.trim().equals(suggestion, ignoreCase = true)
                        Surface(
                            shape = CircleShape,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.secondaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHighest
                            },
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                                }
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .expressiveClick { text = suggestion }
                                .testTag("queue_alias_suggestion_$suggestion")
                        ) {
                            Text(
                                text = suggestion,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(sanitizeQueueAlias(text)) },
                modifier = Modifier.testTag("queue_alias_save_button")
            ) {
                Text(stringResource(R.string.action_apply))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("queue_alias_cancel_button")
            ) {
                Text(stringResource(R.string.action_cancel))
            }
        },
        modifier = Modifier.testTag("edit_queue_alias_dialog")
    )
}
