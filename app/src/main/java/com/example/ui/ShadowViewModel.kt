package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppLanguage
import com.example.data.BackupImportResult
import com.example.data.DrillType
import com.example.data.FingerLayout
import com.example.data.HudPreset
import com.example.data.JsonSerializer
import com.example.data.ScreenPreset
import com.example.data.SensitivityField
import com.example.data.SensitivityProfile
import com.example.data.ShadowPanelState
import com.example.data.ShadowRepository
import com.example.data.TrainingRecord
import com.example.overlay.OverlayPermissionHelper
import com.example.overlay.OverlayStateHolder
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class PermissionStatus(
    val canDrawOverlays: Boolean = false,
    val hasNotificationPermission: Boolean = true
)

sealed interface UiFeedbackEvent {
    data class Toast(val message: String) : UiFeedbackEvent
    data class ShareJson(val json: String) : UiFeedbackEvent
}

class ShadowViewModel(
    application: Application,
    private val repository: ShadowRepository
) : AndroidViewModel(application) {

    @Suppress("unused")
    constructor(application: Application) : this(
        application,
        ShadowRepository.getInstance(application)
    )

    private val _permissions = MutableStateFlow(readPermissions())
    val permissions: StateFlow<PermissionStatus> = _permissions.asStateFlow()

    private val _feedback = MutableSharedFlow<UiFeedbackEvent>()
    val feedback = _feedback.asSharedFlow()

    val appState: StateFlow<ShadowPanelState> = repository.stateFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ShadowPanelState()
    )

    val isOverlayRunning: StateFlow<Boolean> = OverlayStateHolder.isRunning

    val strings: StateFlow<AppStrings> = appState
        .combine(_permissions) { state, _ -> stringsFor(state.language) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = ArabicStrings
        )

    fun refreshPermissions() {
        _permissions.value = readPermissions()
    }

    private fun readPermissions(): PermissionStatus {
        val ctx = getApplication<Application>()
        return PermissionStatus(
            canDrawOverlays = OverlayPermissionHelper.canDrawOverlays(ctx),
            hasNotificationPermission = OverlayPermissionHelper.hasNotificationPermission(ctx)
        )
    }

    fun toggleFloatingOverlay(): Boolean {
        val ctx = getApplication<Application>()
        refreshPermissions()
        return if (OverlayStateHolder.isRunning.value) {
            OverlayPermissionHelper.stopOverlayService(ctx)
            true
        } else {
            if (!OverlayPermissionHelper.canDrawOverlays(ctx)) {
                viewModelScope.launch {
                    _feedback.emit(UiFeedbackEvent.Toast(strings.value.overlayPermissionNeededMsg))
                }
                false
            } else {
                OverlayPermissionHelper.startOverlayService(ctx)
            }
        }
    }

    fun resetBubblePosition() {
        viewModelScope.launch {
            repository.resetOverlayPositions()
            OverlayPermissionHelper.resetOverlayPosition(getApplication())
        }
    }

    fun setOverlayOpacity(percent: Int) {
        viewModelScope.launch {
            repository.updateOverlayConfig { it.copy(opacityPercent = percent.coerceIn(45, 100)) }
        }
    }

    fun setCrosshairGuide(enabled: Boolean) {
        viewModelScope.launch {
            repository.updateOverlayConfig { it.copy(showCrosshairGuide = enabled) }
        }
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch {
            repository.setLanguage(language)
        }
    }

    // Sensitivity operations
    fun selectSensitivityProfile(id: String) {
        viewModelScope.launch { repository.selectSensitivityProfile(id) }
    }

    fun updateSensitivityField(field: SensitivityField, value: Int) {
        viewModelScope.launch { repository.updateActiveSensitivityField(field, value) }
    }

    fun resetSensitivityField(field: SensitivityField) {
        viewModelScope.launch { repository.resetActiveSensitivityField(field) }
    }

    fun resetActiveSensitivityProfile() {
        viewModelScope.launch { repository.resetActiveSensitivityProfile() }
    }

    fun createSensitivityProfile(name: String, basedOn: SensitivityProfile? = null) {
        viewModelScope.launch { repository.createSensitivityProfile(name, basedOn) }
    }

    fun renameSensitivityProfile(id: String, newName: String) {
        viewModelScope.launch { repository.renameSensitivityProfile(id, newName) }
    }

    fun deleteSensitivityProfile(id: String) {
        viewModelScope.launch {
            val deleted = repository.deleteSensitivityProfile(id)
            if (!deleted) {
                _feedback.emit(UiFeedbackEvent.Toast(strings.value.cannotDeleteLastMsg))
            }
        }
    }

    // HUD operations
    fun selectHudPreset(id: String) {
        viewModelScope.launch { repository.selectHudPreset(id) }
    }

    fun updateActiveHud(transform: (HudPreset) -> HudPreset) {
        viewModelScope.launch { repository.updateActiveHudPreset(transform) }
    }

    fun setHudFingerLayout(layout: FingerLayout) {
        updateActiveHud { it.copy(fingerLayout = layout) }
    }

    fun setHudScreenPreset(preset: ScreenPreset) {
        updateActiveHud { it.copy(screenPreset = preset) }
    }

    fun createHudPreset(name: String, basedOn: HudPreset? = null) {
        viewModelScope.launch { repository.createHudPreset(name, basedOn) }
    }

    fun renameHudPreset(id: String, newName: String) {
        viewModelScope.launch { repository.renameHudPreset(id, newName) }
    }

    fun deleteHudPreset(id: String) {
        viewModelScope.launch {
            val deleted = repository.deleteHudPreset(id)
            if (!deleted) {
                _feedback.emit(UiFeedbackEvent.Toast(strings.value.cannotDeleteLastMsg))
            }
        }
    }

    // Training operations
    fun recordTrainingSession(
        drillType: DrillType,
        score: Int,
        accuracyPercent: Int,
        hits: Int,
        attempts: Int,
        durationSeconds: Int,
        avgReactionMs: Int
    ) {
        viewModelScope.launch {
            repository.addTrainingRecord(
                TrainingRecord(
                    drillType = drillType,
                    score = score,
                    accuracyPercent = accuracyPercent,
                    hits = hits,
                    attempts = attempts,
                    durationSeconds = durationSeconds,
                    avgReactionMs = avgReactionMs
                )
            )
        }
    }

    fun clearTrainingHistory() {
        viewModelScope.launch { repository.clearTrainingHistory() }
    }

    // Backup & JSON
    fun buildFullBackupJson(): String = JsonSerializer.exportFullBackup(appState.value)

    fun buildActiveSensitivityJson(): String =
        JsonSerializer.exportSingleSensitivity(appState.value.activeSensitivity)

    fun importJson(rawJson: String) {
        viewModelScope.launch {
            val res: Result<BackupImportResult> = repository.importBackupJson(rawJson)
            if (res.isSuccess) {
                _feedback.emit(UiFeedbackEvent.Toast(strings.value.importSuccessMsg))
            } else {
                _feedback.emit(UiFeedbackEvent.Toast(strings.value.importErrorMsg))
            }
        }
    }

    fun restoreFactoryDefaults() {
        viewModelScope.launch {
            repository.restoreFactoryDefaults()
        }
    }
}
