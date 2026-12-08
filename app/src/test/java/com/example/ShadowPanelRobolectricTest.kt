package com.example

import android.app.Application
import android.content.Intent
import android.provider.Settings
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.AppLanguage
import com.example.data.DrillType
import com.example.data.FingerLayout
import com.example.data.JsonSerializer
import com.example.data.SensitivityField
import com.example.data.ShadowRepository
import com.example.overlay.OverlayPermissionHelper
import com.example.overlay.OverlayService
import com.example.overlay.OverlayStateHolder
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowSettings

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ShadowPanelRobolectricTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun `overlay permission check and service start stop lifecycle`() {
        val app = ApplicationProvider.getApplicationContext<Application>()

        // 1. Permission denied initially
        ShadowSettings.setCanDrawOverlays(false)
        assertFalse(OverlayPermissionHelper.canDrawOverlays(app))
        assertFalse(OverlayPermissionHelper.startOverlayService(app))

        // 2. Permission granted -> Service starts and stops cleanly
        ShadowSettings.setCanDrawOverlays(true)
        assertTrue(OverlayPermissionHelper.canDrawOverlays(app))
        assertTrue(OverlayPermissionHelper.startOverlayService(app))

        val controller = Robolectric.buildService(
            OverlayService::class.java,
            Intent(app, OverlayService::class.java).apply {
                action = OverlayService.ACTION_START
            }
        ).create().startCommand(0, 0)

        assertTrue(OverlayStateHolder.isRunning.value)

        // Toggle expand / collapse
        controller.startCommand(0, 1)
        val stopIntent = Intent(app, OverlayService::class.java).apply {
            action = OverlayService.ACTION_STOP
        }
        Robolectric.buildService(OverlayService::class.java, stopIntent)
            .create()
            .startCommand(0, 2)

        assertFalse(OverlayStateHolder.isRunning.value)
        controller.destroy()
    }

    @Test
    fun `datastore persistence saves sensitivity, hud, training, and json roundtrip`() = runTest {
        val dataStoreFile = tempFolder.newFile("test_shadow_panel.preferences_pb")
        val testDataStore = PreferenceDataStoreFactory.create(
            scope = this,
            produceFile = { dataStoreFile }
        )
        val repo = ShadowRepository(testDataStore)

        // Initial defaults
        val initial = repo.stateFlow.first()
        assertEquals(3, initial.sensitivityProfiles.size)
        assertEquals(AppLanguage.AR, initial.language)

        // Update sensitivity field -> auto-saved
        repo.updateActiveSensitivityField(SensitivityField.GENERAL, 199)
        val afterUpdate = repo.stateFlow.first()
        assertEquals(199, afterUpdate.activeSensitivity.general)

        // Reset field back to factory preset default
        repo.resetActiveSensitivityField(SensitivityField.GENERAL)
        val afterReset = repo.stateFlow.first()
        assertEquals(192, afterReset.activeSensitivity.general)

        // Create, rename, and delete profile
        val created = repo.createSensitivityProfile("Sniper Demon")
        repo.renameSensitivityProfile(created.id, "Sniper V99")
        val renamed = repo.stateFlow.first().sensitivityProfiles.first { it.id == created.id }
        assertEquals("Sniper V99", renamed.name)
        assertTrue(repo.deleteSensitivityProfile(created.id))

        // Update HUD & Training
        repo.updateActiveHudPreset { it.copy(fingerLayout = FingerLayout.FOUR_FINGERS, fireButtonSize = 52) }
        repo.addTrainingRecord(
            com.example.data.TrainingRecord(
                drillType = DrillType.DRAG_SHOT,
                score = 840,
                accuracyPercent = 88,
                hits = 14,
                attempts = 16,
                durationSeconds = 30,
                avgReactionMs = 265
            )
        )

        val current = repo.stateFlow.first()
        assertEquals(FingerLayout.FOUR_FINGERS, current.activeHud.fingerLayout)
        assertEquals(52, current.activeHud.fireButtonSize)
        assertEquals(1, current.trainingHistory.size)

        // JSON Export -> Restore Defaults -> Import JSON Round-Trip
        val exportedJson = JsonSerializer.exportFullBackup(current)
        repo.restoreFactoryDefaults()
        val importResult = repo.importBackupJson(exportedJson)
        assertTrue(importResult.isSuccess)
        val restored = repo.stateFlow.first()
        assertEquals(52, restored.activeHud.fireButtonSize)

        // Reject malformed JSON
        assertTrue(repo.importBackupJson("{not_valid_json").isFailure)
    }

    @Test
    fun `ui navigation across all screens and language toggle works on compact screen`() {
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dashboard_screen").assertIsDisplayed()

        composeRule.onNodeWithTag("nav_sensitivity").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("sensitivity_screen").assertIsDisplayed()

        composeRule.onNodeWithTag("nav_training").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("training_screen").assertIsDisplayed()

        composeRule.onNodeWithTag("nav_hud").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("hud_screen").assertIsDisplayed()

        composeRule.onNodeWithTag("nav_profiles").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("profiles_screen").assertIsDisplayed()

        composeRule.onNodeWithTag("topbar_info_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("info_screen").assertIsDisplayed()

        composeRule.onNodeWithTag("topbar_lang_toggle").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("info_screen").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w840dp-h900dp")
    fun `tablet layout switches cleanly to NavigationRail`() {
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dashboard_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_sensitivity").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_sensitivity").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("sensitivity_screen").assertIsDisplayed()
    }
}
