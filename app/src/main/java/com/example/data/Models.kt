package com.example.data

import java.util.UUID

enum class AppLanguage(val code: String) {
    AR("ar"),
    EN("en");

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code == code } ?: AR
    }
}

enum class SensitivityField(val min: Int = 0, val max: Int = 200) {
    GENERAL(0, 200),
    RED_DOT(0, 200),
    SCOPE_2X(0, 200),
    SCOPE_4X(0, 200),
    SNIPER_SCOPE(0, 200),
    FREE_LOOK(0, 200),
    DPI(360, 800)
}

data class SensitivityProfile(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val general: Int = 188,
    val redDot: Int = 176,
    val scope2x: Int = 164,
    val scope4x: Int = 152,
    val sniperScope: Int = 128,
    val freeLook: Int = 145,
    val dpiRecommendation: Int = 480,
    val notes: String = "",
    val updatedAt: Long = System.currentTimeMillis(),
    val isFactoryPreset: Boolean = false
) {
    fun valueFor(field: SensitivityField): Int = when (field) {
        SensitivityField.GENERAL -> general
        SensitivityField.RED_DOT -> redDot
        SensitivityField.SCOPE_2X -> scope2x
        SensitivityField.SCOPE_4X -> scope4x
        SensitivityField.SNIPER_SCOPE -> sniperScope
        SensitivityField.FREE_LOOK -> freeLook
        SensitivityField.DPI -> dpiRecommendation
    }

    fun withField(field: SensitivityField, rawValue: Int): SensitivityProfile {
        val clamped = rawValue.coerceIn(field.min, field.max)
        return when (field) {
            SensitivityField.GENERAL -> copy(general = clamped, updatedAt = System.currentTimeMillis())
            SensitivityField.RED_DOT -> copy(redDot = clamped, updatedAt = System.currentTimeMillis())
            SensitivityField.SCOPE_2X -> copy(scope2x = clamped, updatedAt = System.currentTimeMillis())
            SensitivityField.SCOPE_4X -> copy(scope4x = clamped, updatedAt = System.currentTimeMillis())
            SensitivityField.SNIPER_SCOPE -> copy(sniperScope = clamped, updatedAt = System.currentTimeMillis())
            SensitivityField.FREE_LOOK -> copy(freeLook = clamped, updatedAt = System.currentTimeMillis())
            SensitivityField.DPI -> copy(dpiRecommendation = clamped, updatedAt = System.currentTimeMillis())
        }
    }
}

enum class FingerLayout(val id: String) {
    TWO_FINGERS("2_fingers"),
    THREE_FINGERS("3_fingers"),
    FOUR_FINGERS("4_fingers");

    companion object {
        fun fromId(id: String?): FingerLayout =
            entries.firstOrNull { it.id == id } ?: THREE_FINGERS
    }
}

enum class ScreenPreset(val id: String, val aspectRatio: Float) {
    COMPACT_PHONE("compact", 18.5f / 9f),
    STANDARD_PHONE("standard", 20f / 9f),
    LARGE_PHONE("large", 21f / 9f),
    TABLET("tablet", 16f / 10f);

    companion object {
        fun fromId(id: String?): ScreenPreset =
            entries.firstOrNull { it.id == id } ?: STANDARD_PHONE
    }
}

data class HudPreset(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val fingerLayout: FingerLayout = FingerLayout.THREE_FINGERS,
    val screenPreset: ScreenPreset = ScreenPreset.STANDARD_PHONE,
    val fireButtonSize: Int = 58,
    val jumpButtonSize: Int = 52,
    val crouchButtonSize: Int = 50,
    val glooWallSize: Int = 62,
    val scopeButtonSize: Int = 48,
    val opacityPercent: Int = 70,
    val firePosX: Float = 0.84f,
    val firePosY: Float = 0.70f,
    val glooPosX: Float = 0.14f,
    val glooPosY: Float = 0.72f,
    val notes: String = ""
)

enum class DrillType(val id: String) {
    DRAG_SHOT("drag_shot"),
    TARGET_TRACKING("target_tracking");

    companion object {
        fun fromId(id: String?): DrillType =
            entries.firstOrNull { it.id == id } ?: DRAG_SHOT
    }
}

data class TrainingRecord(
    val id: String = UUID.randomUUID().toString(),
    val drillType: DrillType,
    val score: Int,
    val accuracyPercent: Int,
    val hits: Int,
    val attempts: Int,
    val durationSeconds: Int,
    val avgReactionMs: Int,
    val timestamp: Long = System.currentTimeMillis()
)

data class OverlayConfig(
    val bubbleX: Int = 24,
    val bubbleY: Int = 260,
    val panelX: Int = 40,
    val panelY: Int = 180,
    val opacityPercent: Int = 92,
    val showCrosshairGuide: Boolean = false
)

data class ShadowPanelState(
    val language: AppLanguage = AppLanguage.AR,
    val sensitivityProfiles: List<SensitivityProfile> = DefaultPresets.sensitivityProfiles(),
    val activeSensitivityId: String = DefaultPresets.DEFAULT_SENSITIVITY_ID,
    val hudPresets: List<HudPreset> = DefaultPresets.hudPresets(),
    val activeHudId: String = DefaultPresets.DEFAULT_HUD_ID,
    val trainingHistory: List<TrainingRecord> = emptyList(),
    val overlayConfig: OverlayConfig = OverlayConfig()
) {
    val activeSensitivity: SensitivityProfile
        get() = sensitivityProfiles.firstOrNull { it.id == activeSensitivityId }
            ?: sensitivityProfiles.first()

    val activeHud: HudPreset
        get() = hudPresets.firstOrNull { it.id == activeHudId }
            ?: hudPresets.first()
}

object DefaultPresets {
    const val DEFAULT_SENSITIVITY_ID = "preset_demon_rusher_v99"
    const val PRESET_PRECISION_ID = "preset_precision_onetap"
    const val PRESET_BALANCED_ID = "preset_balanced_pro"

    const val DEFAULT_HUD_ID = "hud_3finger_demon"
    const val HUD_2FINGER_ID = "hud_2finger_classic"
    const val HUD_4FINGER_ID = "hud_4finger_claw"

    fun sensitivityProfiles(): List<SensitivityProfile> = listOf(
        SensitivityProfile(
            id = DEFAULT_SENSITIVITY_ID,
            name = "Demon Rusher V99",
            general = 192,
            redDot = 184,
            scope2x = 170,
            scope4x = 158,
            sniperScope = 132,
            freeLook = 155,
            dpiRecommendation = 520,
            notes = "Fast close-range drag & SMG flick guide",
            isFactoryPreset = true
        ),
        SensitivityProfile(
            id = PRESET_PRECISION_ID,
            name = "Precision One-Tap",
            general = 178,
            redDot = 172,
            scope2x = 155,
            scope4x = 142,
            sniperScope = 115,
            freeLook = 140,
            dpiRecommendation = 440,
            notes = "Controlled headshot drag for Desert Eagle & M1887",
            isFactoryPreset = true
        ),
        SensitivityProfile(
            id = PRESET_BALANCED_ID,
            name = "Balanced Pro",
            general = 165,
            redDot = 158,
            scope2x = 146,
            scope4x = 135,
            sniperScope = 110,
            freeLook = 130,
            dpiRecommendation = 411,
            notes = "Stable all-range AR & ranked tournament reference",
            isFactoryPreset = true
        )
    )

    fun factoryDefaultFor(id: String): SensitivityProfile? =
        sensitivityProfiles().firstOrNull { it.id == id }

    fun hudPresets(): List<HudPreset> = listOf(
        HudPreset(
            id = DEFAULT_HUD_ID,
            name = "Demon 3-Finger Rush",
            fingerLayout = FingerLayout.THREE_FINGERS,
            screenPreset = ScreenPreset.STANDARD_PHONE,
            fireButtonSize = 54,
            jumpButtonSize = 56,
            crouchButtonSize = 52,
            glooWallSize = 66,
            scopeButtonSize = 48,
            opacityPercent = 65,
            firePosX = 0.84f,
            firePosY = 0.68f,
            glooPosX = 0.14f,
            glooPosY = 0.30f,
            notes = "Left index triggers Gloo Wall & Jump for fast crouch-wall combos"
        ),
        HudPreset(
            id = HUD_2FINGER_ID,
            name = "Classic 2-Finger Thumb",
            fingerLayout = FingerLayout.TWO_FINGERS,
            screenPreset = ScreenPreset.STANDARD_PHONE,
            fireButtonSize = 62,
            jumpButtonSize = 50,
            crouchButtonSize = 48,
            glooWallSize = 58,
            scopeButtonSize = 46,
            opacityPercent = 75,
            firePosX = 0.85f,
            firePosY = 0.72f,
            glooPosX = 0.14f,
            glooPosY = 0.72f,
            notes = "Ergonomic thumb-only spacing for casual & compact phones"
        ),
        HudPreset(
            id = HUD_4FINGER_ID,
            name = "Apex 4-Finger Claw",
            fingerLayout = FingerLayout.FOUR_FINGERS,
            screenPreset = ScreenPreset.LARGE_PHONE,
            fireButtonSize = 48,
            jumpButtonSize = 54,
            crouchButtonSize = 54,
            glooWallSize = 64,
            scopeButtonSize = 52,
            opacityPercent = 55,
            firePosX = 0.86f,
            firePosY = 0.64f,
            glooPosX = 0.15f,
            glooPosY = 0.25f,
            notes = "Full claw separation for simultaneous scope, crouch, and fast gloo"
        )
    )
}
