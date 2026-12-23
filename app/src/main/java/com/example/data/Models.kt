package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverter
import org.json.JSONArray
import org.json.JSONObject

enum class RankTier(val label: String) {
    BRONZE("Bronze"),
    SILVER("Silver"),
    GOLD("Gold"),
    PLATINUM("Platinum"),
    DIAMOND("Diamond"),
    HEROIC("Heroic"),
    MASTER("Master"),
    GRANDMASTER("Grandmaster");

    companion object {
        fun safeValueOf(raw: String): RankTier =
            entries.firstOrNull { it.name == raw } ?: BRONZE
    }
}

enum class PlayerRole(val label: String) {
    RUSHER("Rusher"),
    SNIPER("Sniper"),
    IGL("IGL"),
    SUPPORT("Support"),
    FLANKER("Flanker");

    companion object {
        fun safeValueOf(raw: String): PlayerRole =
            entries.firstOrNull { it.name == raw } ?: RUSHER
    }
}

enum class TrainingMode(val label: String) {
    FLICK("Flick Aim"),
    MOVING("Moving Target"),
    REACTION("Reaction Time"),
    PRECISION("Precision"),
    ACADEMY_DRILL("Academy Drill");

    companion object {
        fun safeValueOf(raw: String): TrainingMode =
            entries.firstOrNull { it.name == raw } ?: FLICK
    }
}

enum class DifficultyLevel(val label: String) {
    ROOKIE("Rookie"),
    PRO("Pro"),
    ESPORTS("Esports");

    companion object {
        fun safeValueOf(raw: String): DifficultyLevel =
            entries.firstOrNull { it.name == raw } ?: PRO
    }
}

enum class FingerMode(val label: String) {
    TWO_FINGER("2-Finger"),
    THREE_FINGER("3-Finger"),
    FOUR_FINGER("4-Finger");

    companion object {
        fun safeValueOf(raw: String): FingerMode =
            entries.firstOrNull { it.name == raw } ?: TWO_FINGER
    }
}

enum class GraphicsSetting(val label: String) {
    SMOOTH("Smooth"),
    STANDARD("Standard"),
    ULTRA("Ultra"),
    MAX("Max");

    companion object {
        fun safeValueOf(raw: String): GraphicsSetting =
            entries.firstOrNull { it.name == raw } ?: SMOOTH
    }
}

enum class FpsTarget(val label: String) {
    NORMAL("Normal"),
    HIGH_FPS("High FPS");

    companion object {
        fun safeValueOf(raw: String): FpsTarget =
            entries.firstOrNull { it.name == raw } ?: HIGH_FPS
    }
}

enum class FpsStability(val label: String) {
    LOCKED("Locked"),
    MINOR_DROPS("Minor Drops"),
    SEVERE_DROPS("Severe Drops"),
    FREEZING("Freezing");

    companion object {
        fun safeValueOf(raw: String): FpsStability =
            entries.firstOrNull { it.name == raw } ?: LOCKED
    }
}

enum class EsportsRecordType(val label: String) {
    SCRIM("Scrim"),
    TOURNAMENT("Tournament");

    companion object {
        fun safeValueOf(raw: String): EsportsRecordType =
            entries.firstOrNull { it.name == raw } ?: SCRIM
    }
}

enum class GoalCategory(val label: String) {
    AIM("Aim"),
    MOVEMENT("Movement"),
    SCRIMS("Scrims"),
    RANK("Rank"),
    CONSISTENCY("Consistency");

    companion object {
        fun safeValueOf(raw: String): GoalCategory =
            entries.firstOrNull { it.name == raw } ?: AIM
    }
}

class RoomConverters {
    @TypeConverter
    fun fromStringList(list: List<String>): String {
        val arr = JSONArray()
        list.forEach { arr.put(it) }
        return arr.toString()
    }

    @TypeConverter
    fun toStringList(raw: String): List<String> {
        if (raw.isBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { arr.optString(it) }
        } catch (_: Exception) {
            emptyList()
        }
    }
}

@Entity(tableName = "local_profile")
data class PlayerProfile(
    @PrimaryKey val id: String = "local_player",
    val ign: String = "Operative",
    val rankTier: String = RankTier.DIAMOND.name,
    val role: String = PlayerRole.RUSHER.name,
    val dailyGoalMinutes: Long = 45L,
    val streakDays: Long = 0L,
    val xp: Long = 0L,
    val level: Long = 1L,
    val deviceName: String = "",
    val deviceRamGb: Long = 6L,
    val deviceRefreshHz: Long = 90L,
    val deviceGraphics: String = GraphicsSetting.SMOOTH.name,
    val deviceFpsTarget: String = FpsTarget.HIGH_FPS.name,
    val deviceCheckState: List<String> = emptyList(),
    val createdAtMs: Long = System.currentTimeMillis(),
    val updatedAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "training_sessions")
data class TrainingSession(
    @PrimaryKey val id: String,
    val mode: String = TrainingMode.FLICK.name,
    val drillName: String = "",
    val difficulty: String = DifficultyLevel.PRO.name,
    val score: Long = 0L,
    val accuracyPct: Long = 0L,
    val avgReactionMs: Long = 0L,
    val hits: Long = 0L,
    val misses: Long = 0L,
    val durationSec: Long = 30L,
    val notes: String = "",
    val createdAtMs: Long = System.currentTimeMillis(),
    val updatedAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "sensitivity_profiles")
data class SensitivityProfile(
    @PrimaryKey val id: String,
    val name: String = "",
    val weaponFocus: String = "",
    val general: Long = 100L,
    val redDot: Long = 90L,
    val scope2x: Long = 80L,
    val scope4x: Long = 70L,
    val sniper: Long = 50L,
    val freeLook: Long = 70L,
    val notes: String = "",
    val createdAtMs: Long = System.currentTimeMillis(),
    val updatedAtMs: Long = System.currentTimeMillis()
)

data class HudControlItem(
    val id: String = "",
    val label: String = "",
    val x: Float = 0.5f,
    val y: Float = 0.5f,
    val scale: Float = 1.0f
)

@Entity(tableName = "hud_layouts")
data class HudLayout(
    @PrimaryKey val id: String,
    val name: String = "",
    val fingerMode: String = FingerMode.TWO_FINGER.name,
    val notes: String = "",
    val controlsJson: String = "[]",
    val createdAtMs: Long = System.currentTimeMillis(),
    val updatedAtMs: Long = System.currentTimeMillis()
) {
    fun parsedControls(): List<HudControlItem> = try {
        val arr = JSONArray(controlsJson)
        (0 until arr.length()).map { idx ->
            val obj = arr.optJSONObject(idx) ?: JSONObject()
            HudControlItem(
                id = obj.optString("id", "btn_$idx"),
                label = obj.optString("label", "BTN"),
                x = obj.optDouble("x", 0.5).toFloat().coerceIn(0.05f, 0.95f),
                y = obj.optDouble("y", 0.5).toFloat().coerceIn(0.08f, 0.92f),
                scale = obj.optDouble("scale", 1.0).toFloat().coerceIn(0.6f, 1.8f)
            )
        }
    } catch (_: Exception) {
        emptyList()
    }
}

@Entity(tableName = "device_logs")
data class DeviceLog(
    @PrimaryKey val id: String,
    val sessionNote: String = "",
    val tempCelsius: Long = 38L,
    val fpsStability: String = FpsStability.LOCKED.name,
    val touchLag: Boolean = false,
    val batteryDropPct: Long = 10L,
    val createdAtMs: Long = System.currentTimeMillis(),
    val updatedAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "esports_records")
data class EsportsRecord(
    @PrimaryKey val id: String,
    val recordType: String = EsportsRecordType.SCRIM.name,
    val eventName: String = "",
    val mapName: String = "Bermuda",
    val placement: Long = 1L,
    val kills: Long = 0L,
    val damage: Long = 0L,
    val matchNotes: String = "",
    val createdAtMs: Long = System.currentTimeMillis(),
    val updatedAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "team_members")
data class TeamMember(
    @PrimaryKey val id: String,
    val ign: String = "",
    val role: String = PlayerRole.RUSHER.name,
    val device: String = "",
    val notes: String = "",
    val createdAtMs: Long = System.currentTimeMillis(),
    val updatedAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "competitive_goals")
data class CompetitiveGoal(
    @PrimaryKey val id: String,
    val title: String = "",
    val category: String = GoalCategory.AIM.name,
    val targetValue: Long = 100L,
    val currentValue: Long = 0L,
    val unit: String = "",
    val completed: Boolean = false,
    val createdAtMs: Long = System.currentTimeMillis(),
    val updatedAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "ai_coach_reports")
data class AiCoachReport(
    @PrimaryKey val id: String,
    val summary: String = "",
    val focusArea: String = "",
    val weaknesses: List<String> = emptyList(),
    val trainingPlan: List<String> = emptyList(),
    val actionableTips: List<String> = emptyList(),
    val inputSnapshot: String = "",
    val createdAtMs: Long = System.currentTimeMillis(),
    val updatedAtMs: Long = System.currentTimeMillis()
)
