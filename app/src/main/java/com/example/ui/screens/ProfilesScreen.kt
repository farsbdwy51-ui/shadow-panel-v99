package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.FolderCopy
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.HudPreset
import com.example.data.SensitivityProfile
import com.example.data.ShadowPanelState
import com.example.ui.AppStrings
import com.example.ui.components.NeonPrimaryButton
import com.example.ui.components.NeonSecondaryButton
import com.example.ui.components.NeonShadowCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.TextInputDialog
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.DemonCrimson
import com.example.ui.theme.DemonCrimsonBright
import com.example.ui.theme.EmberAmber
import com.example.ui.theme.EmeraldStatus
import com.example.ui.theme.ShadowCard
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun ProfilesScreen(
    state: ShadowPanelState,
    strings: AppStrings,
    onSelectSensitivity: (String) -> Unit,
    onCreateSensitivity: (String, SensitivityProfile?) -> Unit,
    onRenameSensitivity: (String, String) -> Unit,
    onDeleteSensitivity: (String) -> Unit,
    onSelectHud: (String) -> Unit,
    onCreateHud: (String, HudPreset?) -> Unit,
    onRenameHud: (String, String) -> Unit,
    onDeleteHud: (String) -> Unit,
    onCopyJson: (String) -> Unit,
    onShareJson: (String) -> Unit,
    onSaveJsonFile: () -> Unit,
    onPickJsonFile: () -> Unit,
    onImportJsonText: (String) -> Unit,
    onRestoreDefaults: () -> Unit,
    exportFullJsonProvider: () -> String,
    exportActiveJsonProvider: () -> String,
    modifier: Modifier = Modifier
) {
    var createSensDialog by remember { mutableStateOf<SensitivityProfile?>(null) }
    var showCreateSensBlank by remember { mutableStateOf(false) }
    var renameSensTarget by remember { mutableStateOf<SensitivityProfile?>(null) }

    var createHudDialog by remember { mutableStateOf<HudPreset?>(null) }
    var showCreateHudBlank by remember { mutableStateOf(false) }
    var renameHudTarget by remember { mutableStateOf<HudPreset?>(null) }

    var showImportJsonDialog by remember { mutableStateOf(false) }
    var showRestoreConfirm by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("profiles_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            SectionHeader(
                title = strings.profilesHeader,
                icon = Icons.Rounded.FolderCopy,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 760.dp)
            )
        }

        // JSON Import / Export Card
        item {
            NeonShadowCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 760.dp),
                highlighted = true
            ) {
                SectionHeader(title = strings.jsonBackupSection, icon = Icons.Rounded.FileUpload)
                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    NeonPrimaryButton(
                        text = strings.copyJson,
                        onClick = { onCopyJson(exportFullJsonProvider()) },
                        icon = Icons.Rounded.ContentCopy,
                        testTag = "copy_full_json_btn",
                        modifier = Modifier.weight(1f)
                    )
                    NeonSecondaryButton(
                        text = strings.shareJson,
                        onClick = { onShareJson(exportFullJsonProvider()) },
                        icon = Icons.Rounded.Share,
                        testTag = "share_json_btn",
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    NeonSecondaryButton(
                        text = strings.saveJsonFile,
                        onClick = onSaveJsonFile,
                        icon = Icons.Rounded.FileDownload,
                        testTag = "save_json_file_btn",
                        modifier = Modifier.weight(1f)
                    )
                    NeonSecondaryButton(
                        text = strings.exportActiveJson,
                        onClick = { onCopyJson(exportActiveJsonProvider()) },
                        icon = Icons.Rounded.ContentCopy,
                        testTag = "copy_active_json_btn",
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    NeonSecondaryButton(
                        text = strings.importFromText,
                        onClick = { showImportJsonDialog = true },
                        icon = Icons.Rounded.FileUpload,
                        testTag = "import_json_text_btn",
                        modifier = Modifier.weight(1f)
                    )
                    NeonSecondaryButton(
                        text = strings.importFromFile,
                        onClick = onPickJsonFile,
                        icon = Icons.Rounded.FolderCopy,
                        testTag = "import_json_file_btn",
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                NeonSecondaryButton(
                    text = strings.restoreDefaults,
                    onClick = { showRestoreConfirm = true },
                    icon = Icons.Rounded.RestartAlt,
                    borderColor = EmberAmber,
                    testTag = "restore_factory_defaults_btn",
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Sensitivity Profiles List
        item {
            SectionHeader(
                title = strings.sensitivityProfilesSection,
                icon = Icons.Rounded.Tune,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 760.dp),
                trailing = {
                    NeonSecondaryButton(
                        text = strings.createNew,
                        onClick = { showCreateSensBlank = true },
                        icon = Icons.Rounded.Add,
                        testTag = "profiles_new_sens_btn"
                    )
                }
            )
        }

        items(state.sensitivityProfiles, key = { "sens_${it.id}" }) { profile ->
            val isActive = profile.id == state.activeSensitivityId
            NeonShadowCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 760.dp),
                highlighted = isActive,
                onClick = { onSelectSensitivity(profile.id) },
                contentPadding = PaddingValues(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(profile.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            if (isActive) {
                                StatusPill(strings.activeTag, EmeraldStatus)
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "GEN ${profile.general} • RED ${profile.redDot} • 2X ${profile.scope2x} • 4X ${profile.scope4x} • DPI ${profile.dpiRecommendation}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                    Row {
                        IconButton(
                            onClick = { renameSensTarget = profile },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Rounded.DriveFileRenameOutline, strings.rename, tint = TextSecondary)
                        }
                        IconButton(
                            onClick = { createSensDialog = profile },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Rounded.ContentCopy, strings.duplicate, tint = TextSecondary)
                        }
                        if (state.sensitivityProfiles.size > 1) {
                            IconButton(
                                onClick = { onDeleteSensitivity(profile.id) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Rounded.DeleteOutline, strings.delete, tint = DemonCrimsonBright)
                            }
                        }
                    }
                }
            }
        }

        // HUD Presets List
        item {
            SectionHeader(
                title = strings.hudPresetsSection,
                icon = Icons.Rounded.Layers,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 760.dp),
                trailing = {
                    NeonSecondaryButton(
                        text = strings.createNew,
                        onClick = { showCreateHudBlank = true },
                        icon = Icons.Rounded.Add,
                        testTag = "profiles_new_hud_btn"
                    )
                }
            )
        }

        items(state.hudPresets, key = { "hud_${it.id}" }) { preset ->
            val isActive = preset.id == state.activeHudId
            NeonShadowCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 760.dp),
                highlighted = isActive,
                onClick = { onSelectHud(preset.id) },
                contentPadding = PaddingValues(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(preset.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            if (isActive) {
                                StatusPill(strings.activeTag, EmeraldStatus)
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${strings.fingerLayoutLabel(preset.fingerLayout)} • ${strings.fireButton} ${preset.fireButtonSize}% • ${strings.glooButton} ${preset.glooWallSize}%",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                    Row {
                        IconButton(
                            onClick = { renameHudTarget = preset },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Rounded.DriveFileRenameOutline, strings.rename, tint = TextSecondary)
                        }
                        IconButton(
                            onClick = { createHudDialog = preset },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Rounded.ContentCopy, strings.duplicate, tint = TextSecondary)
                        }
                        if (state.hudPresets.size > 1) {
                            IconButton(
                                onClick = { onDeleteHud(preset.id) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Rounded.DeleteOutline, strings.delete, tint = DemonCrimsonBright)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateSensBlank) {
        TextInputDialog(
            title = strings.createNew,
            initialValue = "",
            hint = strings.profileNameHint,
            confirmText = strings.save,
            cancelText = strings.cancel,
            onDismiss = { showCreateSensBlank = false },
            onConfirm = { name ->
                onCreateSensitivity(name, null)
                showCreateSensBlank = false
            }
        )
    }

    createSensDialog?.let { source ->
        TextInputDialog(
            title = strings.duplicate,
            initialValue = "${source.name} Copy",
            hint = strings.profileNameHint,
            confirmText = strings.save,
            cancelText = strings.cancel,
            onDismiss = { createSensDialog = null },
            onConfirm = { name ->
                onCreateSensitivity(name, source)
                createSensDialog = null
            }
        )
    }

    renameSensTarget?.let { target ->
        TextInputDialog(
            title = strings.rename,
            initialValue = target.name,
            hint = strings.profileNameHint,
            confirmText = strings.save,
            cancelText = strings.cancel,
            onDismiss = { renameSensTarget = null },
            onConfirm = { name ->
                onRenameSensitivity(target.id, name)
                renameSensTarget = null
            }
        )
    }

    if (showCreateHudBlank) {
        TextInputDialog(
            title = strings.createNew,
            initialValue = "",
            hint = strings.profileNameHint,
            confirmText = strings.save,
            cancelText = strings.cancel,
            onDismiss = { showCreateHudBlank = false },
            onConfirm = { name ->
                onCreateHud(name, null)
                showCreateHudBlank = false
            }
        )
    }

    createHudDialog?.let { source ->
        TextInputDialog(
            title = strings.duplicate,
            initialValue = "${source.name} Copy",
            hint = strings.profileNameHint,
            confirmText = strings.save,
            cancelText = strings.cancel,
            onDismiss = { createHudDialog = null },
            onConfirm = { name ->
                onCreateHud(name, source)
                createHudDialog = null
            }
        )
    }

    renameHudTarget?.let { target ->
        TextInputDialog(
            title = strings.rename,
            initialValue = target.name,
            hint = strings.profileNameHint,
            confirmText = strings.save,
            cancelText = strings.cancel,
            onDismiss = { renameHudTarget = null },
            onConfirm = { name ->
                onRenameHud(target.id, name)
                renameHudTarget = null
            }
        )
    }

    if (showImportJsonDialog) {
        var jsonInput by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showImportJsonDialog = false },
            containerColor = ShadowCard,
            title = { Text(strings.importFromText, color = TextPrimary) },
            text = {
                OutlinedTextField(
                    value = jsonInput,
                    onValueChange = { jsonInput = it },
                    label = { Text(strings.pasteJsonPrompt) },
                    minLines = 4,
                    maxLines = 8,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("import_json_text_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = DemonCrimson,
                        unfocusedBorderColor = BorderSubtle,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onImportJsonText(jsonInput)
                        showImportJsonDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DemonCrimson),
                    modifier = Modifier.testTag("confirm_import_json_btn")
                ) {
                    Text(strings.confirm)
                }
            },
            dismissButton = {
                TextButton(onClick = { showImportJsonDialog = false }) {
                    Text(strings.cancel, color = TextSecondary)
                }
            }
        )
    }

    if (showRestoreConfirm) {
        AlertDialog(
            onDismissRequest = { showRestoreConfirm = false },
            containerColor = ShadowCard,
            title = { Text(strings.restoreDefaults, color = TextPrimary) },
            text = { Text(strings.restoreDefaultsConfirm, color = TextSecondary) },
            confirmButton = {
                Button(
                    onClick = {
                        onRestoreDefaults()
                        showRestoreConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DemonCrimson)
                ) {
                    Text(strings.confirm)
                }
            },
            dismissButton = {
                TextButton(onClick = { showRestoreConfirm = false }) {
                    Text(strings.cancel, color = TextSecondary)
                }
            }
        )
    }
}
