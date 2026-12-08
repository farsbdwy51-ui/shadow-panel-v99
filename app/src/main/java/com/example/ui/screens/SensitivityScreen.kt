package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.SensitivityField
import com.example.data.ShadowPanelState
import com.example.ui.AppStrings
import com.example.ui.components.DisclaimerBanner
import com.example.ui.components.MonoValueBadge
import com.example.ui.components.NeonSecondaryButton
import com.example.ui.components.NeonShadowCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.TextInputDialog
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.DemonCrimson
import com.example.ui.theme.DemonCrimsonBright
import com.example.ui.theme.DemonCrimsonSubtle
import com.example.ui.theme.EmeraldStatus
import com.example.ui.theme.ShadowCardElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun SensitivityScreen(
    state: ShadowPanelState,
    strings: AppStrings,
    onSelectProfile: (String) -> Unit,
    onCreateProfile: (String) -> Unit,
    onUpdateField: (SensitivityField, Int) -> Unit,
    onResetField: (SensitivityField) -> Unit,
    onResetAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showCreateDialog by remember { mutableStateOf(false) }
    val active = state.activeSensitivity

    val mainFields = remember {
        listOf(
            SensitivityField.GENERAL,
            SensitivityField.RED_DOT,
            SensitivityField.SCOPE_2X,
            SensitivityField.SCOPE_4X,
            SensitivityField.SNIPER_SCOPE,
            SensitivityField.FREE_LOOK
        )
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("sensitivity_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 760.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SectionHeader(
                    title = strings.sensitivityHeader,
                    icon = Icons.Rounded.Tune,
                    trailing = {
                        StatusPill(label = strings.autoSavedBadge, accentColor = EmeraldStatus)
                    }
                )
                DisclaimerBanner(
                    text = strings.sensitivityDisclaimer,
                    icon = Icons.Rounded.Info
                )
            }
        }

        // Preset selector + Create / Reset All
        item {
            NeonShadowCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 760.dp),
                highlighted = true
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = strings.activeProfileLabel,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NeonSecondaryButton(
                            text = strings.newProfile,
                            onClick = { showCreateDialog = true },
                            icon = Icons.Rounded.Add,
                            testTag = "create_sens_profile_btn"
                        )
                        NeonSecondaryButton(
                            text = strings.resetAll,
                            onClick = onResetAll,
                            icon = Icons.Rounded.RestartAlt,
                            testTag = "reset_all_sens_btn"
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(state.sensitivityProfiles, key = { it.id }) { profile ->
                        val selected = profile.id == active.id
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectProfile(profile.id) },
                            label = {
                                Text(
                                    text = profile.name,
                                    style = MaterialTheme.typography.labelLarge
                                )
                            },
                            leadingIcon = if (selected) {
                                {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            } else null,
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = DemonCrimsonSubtle,
                                selectedLabelColor = TextPrimary,
                                selectedLeadingIconColor = DemonCrimsonBright,
                                containerColor = ShadowCardElevated,
                                labelColor = TextSecondary
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = BorderSubtle,
                                selectedBorderColor = DemonCrimson
                            ),
                            modifier = Modifier.testTag("sens_chip_${profile.id}")
                        )
                    }
                }
            }
        }

        // Individual Sensitivity Sliders
        items(mainFields, key = { it.name }) { field ->
            val currentValue = active.valueFor(field)
            SensitivitySliderCard(
                label = strings.fieldLabel(field),
                value = currentValue,
                min = field.min,
                max = field.max,
                resetText = strings.resetField,
                onValueChange = { onUpdateField(field, it) },
                onReset = { onResetField(field) },
                testTagPrefix = "sens_${field.name.lowercase()}"
            )
        }

        // DPI Reference Guide Card
        item {
            val dpiVal = active.valueFor(SensitivityField.DPI)
            NeonShadowCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 760.dp)
            ) {
                SensitivitySliderContent(
                    label = strings.dpiGuideLabel,
                    value = dpiVal,
                    min = SensitivityField.DPI.min,
                    max = SensitivityField.DPI.max,
                    resetText = strings.resetField,
                    onValueChange = { onUpdateField(SensitivityField.DPI, it) },
                    onReset = { onResetField(SensitivityField.DPI) },
                    testTagPrefix = "sens_dpi"
                )
                Text(
                    text = strings.dpiHint,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
        }
    }

    if (showCreateDialog) {
        TextInputDialog(
            title = strings.newProfile,
            initialValue = "",
            hint = strings.profileNameHint,
            confirmText = strings.save,
            cancelText = strings.cancel,
            onDismiss = { showCreateDialog = false },
            onConfirm = { name ->
                onCreateProfile(name)
                showCreateDialog = false
            }
        )
    }
}

@Composable
private fun SensitivitySliderCard(
    label: String,
    value: Int,
    min: Int,
    max: Int,
    resetText: String,
    onValueChange: (Int) -> Unit,
    onReset: () -> Unit,
    testTagPrefix: String
) {
    NeonShadowCard(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 760.dp)
    ) {
        SensitivitySliderContent(
            label = label,
            value = value,
            min = min,
            max = max,
            resetText = resetText,
            onValueChange = onValueChange,
            onReset = onReset,
            testTagPrefix = testTagPrefix
        )
    }
}

@Composable
private fun SensitivitySliderContent(
    label: String,
    value: Int,
    min: Int,
    max: Int,
    resetText: String,
    onValueChange: (Int) -> Unit,
    onReset: () -> Unit,
    testTagPrefix: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary,
            modifier = Modifier.weight(1f)
        )
        MonoValueBadge(
            value = value.toString(),
            modifier = Modifier.testTag("${testTagPrefix}_value")
        )
        Spacer(modifier = Modifier.width(6.dp))
        IconButton(
            onClick = onReset,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("${testTagPrefix}_reset"),
            colors = IconButtonDefaults.iconButtonColors(
                containerColor = ShadowCardElevated,
                contentColor = TextSecondary
            )
        ) {
            Icon(
                imageVector = Icons.Rounded.RestartAlt,
                contentDescription = resetText,
                modifier = Modifier.size(18.dp)
            )
        }
    }

    Spacer(modifier = Modifier.height(4.dp))

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = { onValueChange((value - 1).coerceIn(min, max)) },
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("${testTagPrefix}_minus"),
            colors = IconButtonDefaults.iconButtonColors(
                containerColor = ShadowCardElevated,
                contentColor = TextPrimary
            )
        ) {
            Icon(Icons.Rounded.Remove, contentDescription = "-1", modifier = Modifier.size(18.dp))
        }

        Slider(
            value = value.toFloat(),
            onValueChange = { onValueChange(it.toInt().coerceIn(min, max)) },
            valueRange = min.toFloat()..max.toFloat(),
            colors = SliderDefaults.colors(
                thumbColor = DemonCrimsonBright,
                activeTrackColor = DemonCrimson,
                inactiveTrackColor = ShadowCardElevated
            ),
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 6.dp)
                .testTag("${testTagPrefix}_slider")
        )

        IconButton(
            onClick = { onValueChange((value + 1).coerceIn(min, max)) },
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("${testTagPrefix}_plus"),
            colors = IconButtonDefaults.iconButtonColors(
                containerColor = DemonCrimsonSubtle,
                contentColor = DemonCrimsonBright
            )
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "+1", modifier = Modifier.size(18.dp))
        }
    }
}
