package com.example.data

import org.json.JSONArray
import org.json.JSONObject

data class BackupImportResult(
    val sensitivityProfiles: List<SensitivityProfile>,
    val hudPresets: List<HudPreset>,
    val trainingHistory: List<TrainingRecord>
)

object JsonSerializer {
    private const val SCHEMA_VERSION = 1

    fun encodeSensitivityList(profiles: List<SensitivityProfile>): String {
        val arr = JSONArray()
        profiles.forEach { arr.put(encodeSensitivity(it)) }
        return arr.toString()
    }

    fun decodeSensitivityList(json: String?): List<SensitivityProfile> {
        if (json.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(json)
            buildList {
                for (i in 0 until arr.length()) {
                    add(decodeSensitivity(arr.getJSONObject(i)))
                }
            }
        }.getOrDefault(emptyList())
    }

    fun encodeHudList(presets: List<HudPreset>): String {
        val arr = JSONArray()
        presets.forEach { arr.put(encodeHud(it)) }
        return arr.toString()
    }

    fun decodeHudList(json: String?): List<HudPreset> {
        if (json.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(json)
            buildList {
                for (i in 0 until arr.length()) {
                    add(decodeHud(arr.getJSONObject(i)))
                }
            }
        }.getOrDefault(emptyList())
    }

    fun encodeTrainingList(records: List<TrainingRecord>): String {
        val arr = JSONArray()
        records.forEach { arr.put(encodeTraining(it)) }
        return arr.toString()
    }

    fun decodeTrainingList(json: String?): List<TrainingRecord> {
        if (json.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(json)
            buildList {
                for (i in 0 until arr.length()) {
                    add(decodeTraining(arr.getJSONObject(i)))
                }
            }
        }.getOrDefault(emptyList())
    }

    fun exportFullBackup(state: ShadowPanelState): String {
        val root = JSONObject().apply {
            put("app", "SHADOW_PANEL_V99")
            put("edition", "SHADOW_DEMON_EDITION")
            put("schemaVersion", SCHEMA_VERSION)
            put("exportedAt", System.currentTimeMillis())
            put("activeSensitivityId", state.activeSensitivityId)
            put("activeHudId", state.activeHudId)
            put("sensitivityProfiles", JSONArray().apply {
                state.sensitivityProfiles.forEach { put(encodeSensitivity(it)) }
            })
            put("hudPresets", JSONArray().apply {
                state.hudPresets.forEach { put(encodeHud(it)) }
            })
            put("trainingHistory", JSONArray().apply {
                state.trainingHistory.forEach { put(encodeTraining(it)) }
            })
        }
        return root.toString(2)
    }

    fun exportSingleSensitivity(profile: SensitivityProfile): String {
        val root = JSONObject().apply {
            put("app", "SHADOW_PANEL_V99")
            put("schemaVersion", SCHEMA_VERSION)
            put("sensitivityProfiles", JSONArray().put(encodeSensitivity(profile)))
        }
        return root.toString(2)
    }

    fun parseBackupJson(rawJson: String): Result<BackupImportResult> = runCatching {
        val trimmed = rawJson.trim()
        require(trimmed.isNotEmpty()) { "Empty JSON input" }

        if (trimmed.startsWith("[")) {
            val arr = JSONArray(trimmed)
            val list = buildList {
                for (i in 0 until arr.length()) {
                    add(decodeSensitivity(arr.getJSONObject(i)))
                }
            }
            require(list.isNotEmpty()) { "No profiles found in JSON array" }
            return@runCatching BackupImportResult(list, emptyList(), emptyList())
        }

        val obj = JSONObject(trimmed)
        // Support full backup or single profile object
        if (obj.has("sensitivityProfiles") || obj.has("hudPresets")) {
            val sens = mutableListOf<SensitivityProfile>()
            if (obj.has("sensitivityProfiles")) {
                val arr = obj.getJSONArray("sensitivityProfiles")
                for (i in 0 until arr.length()) {
                    sens.add(decodeSensitivity(arr.getJSONObject(i)))
                }
            }
            val huds = mutableListOf<HudPreset>()
            if (obj.has("hudPresets")) {
                val arr = obj.getJSONArray("hudPresets")
                for (i in 0 until arr.length()) {
                    huds.add(decodeHud(arr.getJSONObject(i)))
                }
            }
            val training = mutableListOf<TrainingRecord>()
            if (obj.has("trainingHistory")) {
                val arr = obj.getJSONArray("trainingHistory")
                for (i in 0 until arr.length()) {
                    training.add(decodeTraining(arr.getJSONObject(i)))
                }
            }
            require(sens.isNotEmpty() || huds.isNotEmpty()) {
                "Backup JSON contains no sensitivity or HUD profiles"
            }
            BackupImportResult(sens, huds, training)
        } else if (obj.has("general") && obj.has("redDot")) {
            BackupImportResult(listOf(decodeSensitivity(obj)), emptyList(), emptyList())
        } else {
            throw IllegalArgumentException("Unrecognized Shadow Panel JSON format")
        }
    }

    private fun encodeSensitivity(p: SensitivityProfile): JSONObject = JSONObject().apply {
        put("id", p.id)
        put("name", p.name)
        put("general", p.general)
        put("redDot", p.redDot)
        put("scope2x", p.scope2x)
        put("scope4x", p.scope4x)
        put("sniperScope", p.sniperScope)
        put("freeLook", p.freeLook)
        put("dpiRecommendation", p.dpiRecommendation)
        put("notes", p.notes)
        put("updatedAt", p.updatedAt)
        put("isFactoryPreset", p.isFactoryPreset)
    }

    private fun decodeSensitivity(obj: JSONObject): SensitivityProfile {
        val rawName = obj.optString("name", "Imported Profile").trim().ifEmpty { "Imported Profile" }
        return SensitivityProfile(
            id = obj.optString("id").ifBlank { java.util.UUID.randomUUID().toString() },
            name = rawName.take(40),
            general = obj.optInt("general", 180).coerceIn(0, 200),
            redDot = obj.optInt("redDot", 170).coerceIn(0, 200),
            scope2x = obj.optInt("scope2x", 155).coerceIn(0, 200),
            scope4x = obj.optInt("scope4x", 145).coerceIn(0, 200),
            sniperScope = obj.optInt("sniperScope", 120).coerceIn(0, 200),
            freeLook = obj.optInt("freeLook", 140).coerceIn(0, 200),
            dpiRecommendation = obj.optInt("dpiRecommendation", 480).coerceIn(360, 800),
            notes = obj.optString("notes", "").take(120),
            updatedAt = obj.optLong("updatedAt", System.currentTimeMillis()),
            isFactoryPreset = obj.optBoolean("isFactoryPreset", false)
        )
    }

    private fun encodeHud(h: HudPreset): JSONObject = JSONObject().apply {
        put("id", h.id)
        put("name", h.name)
        put("fingerLayout", h.fingerLayout.id)
        put("screenPreset", h.screenPreset.id)
        put("fireButtonSize", h.fireButtonSize)
        put("jumpButtonSize", h.jumpButtonSize)
        put("crouchButtonSize", h.crouchButtonSize)
        put("glooWallSize", h.glooWallSize)
        put("scopeButtonSize", h.scopeButtonSize)
        put("opacityPercent", h.opacityPercent)
        put("firePosX", h.firePosX.toDouble())
        put("firePosY", h.firePosY.toDouble())
        put("glooPosX", h.glooPosX.toDouble())
        put("glooPosY", h.glooPosY.toDouble())
        put("notes", h.notes)
    }

    private fun decodeHud(obj: JSONObject): HudPreset {
        val rawName = obj.optString("name", "Imported HUD").trim().ifEmpty { "Imported HUD" }
        return HudPreset(
            id = obj.optString("id").ifBlank { java.util.UUID.randomUUID().toString() },
            name = rawName.take(40),
            fingerLayout = FingerLayout.fromId(obj.optString("fingerLayout")),
            screenPreset = ScreenPreset.fromId(obj.optString("screenPreset")),
            fireButtonSize = obj.optInt("fireButtonSize", 56).coerceIn(30, 100),
            jumpButtonSize = obj.optInt("jumpButtonSize", 52).coerceIn(30, 100),
            crouchButtonSize = obj.optInt("crouchButtonSize", 50).coerceIn(30, 100),
            glooWallSize = obj.optInt("glooWallSize", 60).coerceIn(30, 100),
            scopeButtonSize = obj.optInt("scopeButtonSize", 48).coerceIn(30, 100),
            opacityPercent = obj.optInt("opacityPercent", 70).coerceIn(20, 100),
            firePosX = obj.optDouble("firePosX", 0.84).toFloat().coerceIn(0.1f, 0.92f),
            firePosY = obj.optDouble("firePosY", 0.70).toFloat().coerceIn(0.15f, 0.90f),
            glooPosX = obj.optDouble("glooPosX", 0.14).toFloat().coerceIn(0.08f, 0.90f),
            glooPosY = obj.optDouble("glooPosY", 0.70).toFloat().coerceIn(0.15f, 0.90f),
            notes = obj.optString("notes", "").take(140)
        )
    }

    private fun encodeTraining(r: TrainingRecord): JSONObject = JSONObject().apply {
        put("id", r.id)
        put("drillType", r.drillType.id)
        put("score", r.score)
        put("accuracyPercent", r.accuracyPercent)
        put("hits", r.hits)
        put("attempts", r.attempts)
        put("durationSeconds", r.durationSeconds)
        put("avgReactionMs", r.avgReactionMs)
        put("timestamp", r.timestamp)
    }

    private fun decodeTraining(obj: JSONObject): TrainingRecord = TrainingRecord(
        id = obj.optString("id").ifBlank { java.util.UUID.randomUUID().toString() },
        drillType = DrillType.fromId(obj.optString("drillType")),
        score = obj.optInt("score", 0).coerceAtLeast(0),
        accuracyPercent = obj.optInt("accuracyPercent", 0).coerceIn(0, 100),
        hits = obj.optInt("hits", 0).coerceAtLeast(0),
        attempts = obj.optInt("attempts", 0).coerceAtLeast(0),
        durationSeconds = obj.optInt("durationSeconds", 30).coerceIn(5, 300),
        avgReactionMs = obj.optInt("avgReactionMs", 0).coerceAtLeast(0),
        timestamp = obj.optLong("timestamp", System.currentTimeMillis())
    )
}
