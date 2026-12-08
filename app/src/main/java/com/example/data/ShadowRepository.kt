package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException
import java.util.UUID

private val Context.shadowDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "shadow_panel_v99_prefs"
)

class ShadowRepository(
    private val dataStore: DataStore<Preferences>
) {
    private object Keys {
        val LANGUAGE = stringPreferencesKey("app_language")
        val SENSITIVITY_PROFILES = stringPreferencesKey("sensitivity_profiles_json")
        val ACTIVE_SENSITIVITY_ID = stringPreferencesKey("active_sensitivity_id")
        val HUD_PRESETS = stringPreferencesKey("hud_presets_json")
        val ACTIVE_HUD_ID = stringPreferencesKey("active_hud_id")
        val TRAINING_HISTORY = stringPreferencesKey("training_history_json")
        val BUBBLE_X = intPreferencesKey("overlay_bubble_x")
        val BUBBLE_Y = intPreferencesKey("overlay_bubble_y")
        val PANEL_X = intPreferencesKey("overlay_panel_x")
        val PANEL_Y = intPreferencesKey("overlay_panel_y")
        val OVERLAY_OPACITY = intPreferencesKey("overlay_opacity_percent")
        val SHOW_CROSSHAIR_GUIDE = booleanPreferencesKey("overlay_show_crosshair")
    }

    val stateFlow: Flow<ShadowPanelState> = dataStore.data
        .catch { exception ->
            if (exception is IOException) emit(emptyPreferences()) else throw exception
        }
        .map { prefs ->
            val profiles = JsonSerializer.decodeSensitivityList(prefs[Keys.SENSITIVITY_PROFILES])
                .ifEmpty { DefaultPresets.sensitivityProfiles() }
            val activeSensId = prefs[Keys.ACTIVE_SENSITIVITY_ID]
                ?.takeIf { id -> profiles.any { it.id == id } }
                ?: profiles.first().id

            val huds = JsonSerializer.decodeHudList(prefs[Keys.HUD_PRESETS])
                .ifEmpty { DefaultPresets.hudPresets() }
            val activeHudId = prefs[Keys.ACTIVE_HUD_ID]
                ?.takeIf { id -> huds.any { it.id == id } }
                ?: huds.first().id

            val history = JsonSerializer.decodeTrainingList(prefs[Keys.TRAINING_HISTORY])

            ShadowPanelState(
                language = AppLanguage.fromCode(prefs[Keys.LANGUAGE]),
                sensitivityProfiles = profiles,
                activeSensitivityId = activeSensId,
                hudPresets = huds,
                activeHudId = activeHudId,
                trainingHistory = history,
                overlayConfig = OverlayConfig(
                    bubbleX = prefs[Keys.BUBBLE_X] ?: 24,
                    bubbleY = prefs[Keys.BUBBLE_Y] ?: 260,
                    panelX = prefs[Keys.PANEL_X] ?: 40,
                    panelY = prefs[Keys.PANEL_Y] ?: 180,
                    opacityPercent = (prefs[Keys.OVERLAY_OPACITY] ?: 92).coerceIn(45, 100),
                    showCrosshairGuide = prefs[Keys.SHOW_CROSSHAIR_GUIDE] ?: false
                )
            )
        }

    suspend fun setLanguage(language: AppLanguage) {
        dataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun selectSensitivityProfile(profileId: String) {
        dataStore.edit { prefs ->
            val list = currentSensitivityProfiles(prefs)
            if (list.any { it.id == profileId }) {
                prefs[Keys.ACTIVE_SENSITIVITY_ID] = profileId
            }
        }
    }

    suspend fun updateActiveSensitivityField(field: SensitivityField, value: Int) {
        dataStore.edit { prefs ->
            val list = currentSensitivityProfiles(prefs).toMutableList()
            val activeId = prefs[Keys.ACTIVE_SENSITIVITY_ID] ?: list.first().id
            val idx = list.indexOfFirst { it.id == activeId }.takeIf { it >= 0 } ?: 0
            list[idx] = list[idx].withField(field, value)
            prefs[Keys.SENSITIVITY_PROFILES] = JsonSerializer.encodeSensitivityList(list)
            prefs[Keys.ACTIVE_SENSITIVITY_ID] = list[idx].id
        }
    }

    suspend fun resetActiveSensitivityField(field: SensitivityField) {
        dataStore.edit { prefs ->
            val list = currentSensitivityProfiles(prefs).toMutableList()
            val activeId = prefs[Keys.ACTIVE_SENSITIVITY_ID] ?: list.first().id
            val idx = list.indexOfFirst { it.id == activeId }.takeIf { it >= 0 } ?: 0
            val current = list[idx]
            val factory = DefaultPresets.factoryDefaultFor(current.id)
                ?: DefaultPresets.sensitivityProfiles().first()
            list[idx] = current.withField(field, factory.valueFor(field))
            prefs[Keys.SENSITIVITY_PROFILES] = JsonSerializer.encodeSensitivityList(list)
        }
    }

    suspend fun resetActiveSensitivityProfile() {
        dataStore.edit { prefs ->
            val list = currentSensitivityProfiles(prefs).toMutableList()
            val activeId = prefs[Keys.ACTIVE_SENSITIVITY_ID] ?: list.first().id
            val idx = list.indexOfFirst { it.id == activeId }.takeIf { it >= 0 } ?: 0
            val current = list[idx]
            val factory = DefaultPresets.factoryDefaultFor(current.id)
                ?: DefaultPresets.sensitivityProfiles().first()
            list[idx] = factory.copy(
                id = current.id,
                name = current.name,
                updatedAt = System.currentTimeMillis(),
                isFactoryPreset = current.isFactoryPreset
            )
            prefs[Keys.SENSITIVITY_PROFILES] = JsonSerializer.encodeSensitivityList(list)
        }
    }

    suspend fun createSensitivityProfile(name: String, basedOn: SensitivityProfile? = null): SensitivityProfile {
        val cleanName = name.trim().ifEmpty { "Custom Demon" }.take(40)
        val template = basedOn ?: DefaultPresets.sensitivityProfiles().first()
        val created = template.copy(
            id = UUID.randomUUID().toString(),
            name = cleanName,
            updatedAt = System.currentTimeMillis(),
            isFactoryPreset = false
        )
        dataStore.edit { prefs ->
            val list = currentSensitivityProfiles(prefs) + created
            prefs[Keys.SENSITIVITY_PROFILES] = JsonSerializer.encodeSensitivityList(list)
            prefs[Keys.ACTIVE_SENSITIVITY_ID] = created.id
        }
        return created
    }

    suspend fun renameSensitivityProfile(profileId: String, newName: String) {
        val cleanName = newName.trim().ifEmpty { return }.take(40)
        dataStore.edit { prefs ->
            val list = currentSensitivityProfiles(prefs).map {
                if (it.id == profileId) it.copy(name = cleanName, updatedAt = System.currentTimeMillis()) else it
            }
            prefs[Keys.SENSITIVITY_PROFILES] = JsonSerializer.encodeSensitivityList(list)
        }
    }

    suspend fun deleteSensitivityProfile(profileId: String): Boolean {
        var deleted = false
        dataStore.edit { prefs ->
            val list = currentSensitivityProfiles(prefs)
            if (list.size <= 1) return@edit
            val remaining = list.filterNot { it.id == profileId }
            if (remaining.size < list.size) {
                deleted = true
                prefs[Keys.SENSITIVITY_PROFILES] = JsonSerializer.encodeSensitivityList(remaining)
                if (prefs[Keys.ACTIVE_SENSITIVITY_ID] == profileId) {
                    prefs[Keys.ACTIVE_SENSITIVITY_ID] = remaining.first().id
                }
            }
        }
        return deleted
    }

    suspend fun selectHudPreset(hudId: String) {
        dataStore.edit { prefs ->
            val list = currentHudPresets(prefs)
            if (list.any { it.id == hudId }) {
                prefs[Keys.ACTIVE_HUD_ID] = hudId
            }
        }
    }

    suspend fun updateActiveHudPreset(transform: (HudPreset) -> HudPreset) {
        dataStore.edit { prefs ->
            val list = currentHudPresets(prefs).toMutableList()
            val activeId = prefs[Keys.ACTIVE_HUD_ID] ?: list.first().id
            val idx = list.indexOfFirst { it.id == activeId }.takeIf { it >= 0 } ?: 0
            list[idx] = transform(list[idx])
            prefs[Keys.HUD_PRESETS] = JsonSerializer.encodeHudList(list)
            prefs[Keys.ACTIVE_HUD_ID] = list[idx].id
        }
    }

    suspend fun createHudPreset(name: String, basedOn: HudPreset? = null): HudPreset {
        val cleanName = name.trim().ifEmpty { "Custom HUD" }.take(40)
        val template = basedOn ?: DefaultPresets.hudPresets().first()
        val created = template.copy(
            id = UUID.randomUUID().toString(),
            name = cleanName
        )
        dataStore.edit { prefs ->
            val list = currentHudPresets(prefs) + created
            prefs[Keys.HUD_PRESETS] = JsonSerializer.encodeHudList(list)
            prefs[Keys.ACTIVE_HUD_ID] = created.id
        }
        return created
    }

    suspend fun renameHudPreset(hudId: String, newName: String) {
        val cleanName = newName.trim().ifEmpty { return }.take(40)
        dataStore.edit { prefs ->
            val list = currentHudPresets(prefs).map {
                if (it.id == hudId) it.copy(name = cleanName) else it
            }
            prefs[Keys.HUD_PRESETS] = JsonSerializer.encodeHudList(list)
        }
    }

    suspend fun deleteHudPreset(hudId: String): Boolean {
        var deleted = false
        dataStore.edit { prefs ->
            val list = currentHudPresets(prefs)
            if (list.size <= 1) return@edit
            val remaining = list.filterNot { it.id == hudId }
            if (remaining.size < list.size) {
                deleted = true
                prefs[Keys.HUD_PRESETS] = JsonSerializer.encodeHudList(remaining)
                if (prefs[Keys.ACTIVE_HUD_ID] == hudId) {
                    prefs[Keys.ACTIVE_HUD_ID] = remaining.first().id
                }
            }
        }
        return deleted
    }

    suspend fun addTrainingRecord(record: TrainingRecord) {
        dataStore.edit { prefs ->
            val existing = JsonSerializer.decodeTrainingList(prefs[Keys.TRAINING_HISTORY])
            val updated = (listOf(record) + existing).take(50)
            prefs[Keys.TRAINING_HISTORY] = JsonSerializer.encodeTrainingList(updated)
        }
    }

    suspend fun clearTrainingHistory() {
        dataStore.edit { prefs ->
            prefs[Keys.TRAINING_HISTORY] = "[]"
        }
    }

    suspend fun updateOverlayConfig(transform: (OverlayConfig) -> OverlayConfig) {
        dataStore.edit { prefs ->
            val current = OverlayConfig(
                bubbleX = prefs[Keys.BUBBLE_X] ?: 24,
                bubbleY = prefs[Keys.BUBBLE_Y] ?: 260,
                panelX = prefs[Keys.PANEL_X] ?: 40,
                panelY = prefs[Keys.PANEL_Y] ?: 180,
                opacityPercent = (prefs[Keys.OVERLAY_OPACITY] ?: 92).coerceIn(45, 100),
                showCrosshairGuide = prefs[Keys.SHOW_CROSSHAIR_GUIDE] ?: false
            )
            val next = transform(current)
            prefs[Keys.BUBBLE_X] = next.bubbleX
            prefs[Keys.BUBBLE_Y] = next.bubbleY
            prefs[Keys.PANEL_X] = next.panelX
            prefs[Keys.PANEL_Y] = next.panelY
            prefs[Keys.OVERLAY_OPACITY] = next.opacityPercent.coerceIn(45, 100)
            prefs[Keys.SHOW_CROSSHAIR_GUIDE] = next.showCrosshairGuide
        }
    }

    suspend fun resetOverlayPositions() {
        updateOverlayConfig {
            it.copy(bubbleX = 24, bubbleY = 260, panelX = 40, panelY = 180)
        }
    }

    suspend fun exportFullBackupJson(): String {
        val current = stateFlow.first()
        return JsonSerializer.exportFullBackup(current)
    }

    suspend fun importBackupJson(rawJson: String): Result<BackupImportResult> {
        val parsed = JsonSerializer.parseBackupJson(rawJson)
        parsed.onSuccess { result ->
            dataStore.edit { prefs ->
                if (result.sensitivityProfiles.isNotEmpty()) {
                    val existing = currentSensitivityProfiles(prefs).toMutableList()
                    result.sensitivityProfiles.forEach { imported ->
                        val sameIdx = existing.indexOfFirst { it.id == imported.id }
                        if (sameIdx >= 0) {
                            existing[sameIdx] = imported
                        } else {
                            existing.add(imported)
                        }
                    }
                    prefs[Keys.SENSITIVITY_PROFILES] = JsonSerializer.encodeSensitivityList(existing)
                    prefs[Keys.ACTIVE_SENSITIVITY_ID] = result.sensitivityProfiles.first().id
                }
                if (result.hudPresets.isNotEmpty()) {
                    val existingHud = currentHudPresets(prefs).toMutableList()
                    result.hudPresets.forEach { imported ->
                        val sameIdx = existingHud.indexOfFirst { it.id == imported.id }
                        if (sameIdx >= 0) {
                            existingHud[sameIdx] = imported
                        } else {
                            existingHud.add(imported)
                        }
                    }
                    prefs[Keys.HUD_PRESETS] = JsonSerializer.encodeHudList(existingHud)
                    prefs[Keys.ACTIVE_HUD_ID] = result.hudPresets.first().id
                }
                if (result.trainingHistory.isNotEmpty()) {
                    val existingRecords = JsonSerializer.decodeTrainingList(prefs[Keys.TRAINING_HISTORY])
                    val merged = (result.trainingHistory + existingRecords)
                        .distinctBy { it.id }
                        .sortedByDescending { it.timestamp }
                        .take(50)
                    prefs[Keys.TRAINING_HISTORY] = JsonSerializer.encodeTrainingList(merged)
                }
            }
        }
        return parsed
    }

    suspend fun restoreFactoryDefaults() {
        val defaultSens = DefaultPresets.sensitivityProfiles()
        val defaultHud = DefaultPresets.hudPresets()
        dataStore.edit { prefs ->
            prefs[Keys.SENSITIVITY_PROFILES] = JsonSerializer.encodeSensitivityList(defaultSens)
            prefs[Keys.ACTIVE_SENSITIVITY_ID] = defaultSens.first().id
            prefs[Keys.HUD_PRESETS] = JsonSerializer.encodeHudList(defaultHud)
            prefs[Keys.ACTIVE_HUD_ID] = defaultHud.first().id
            prefs[Keys.BUBBLE_X] = 24
            prefs[Keys.BUBBLE_Y] = 260
            prefs[Keys.PANEL_X] = 40
            prefs[Keys.PANEL_Y] = 180
            prefs[Keys.OVERLAY_OPACITY] = 92
            prefs[Keys.SHOW_CROSSHAIR_GUIDE] = false
        }
    }

    private fun currentSensitivityProfiles(prefs: Preferences): List<SensitivityProfile> =
        JsonSerializer.decodeSensitivityList(prefs[Keys.SENSITIVITY_PROFILES])
            .ifEmpty { DefaultPresets.sensitivityProfiles() }

    private fun currentHudPresets(prefs: Preferences): List<HudPreset> =
        JsonSerializer.decodeHudList(prefs[Keys.HUD_PRESETS])
            .ifEmpty { DefaultPresets.hudPresets() }

    companion object {
        @Volatile
        private var INSTANCE: ShadowRepository? = null

        fun getInstance(context: Context): ShadowRepository =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: ShadowRepository(context.applicationContext.shadowDataStore).also {
                    INSTANCE = it
                }
            }
    }
}
