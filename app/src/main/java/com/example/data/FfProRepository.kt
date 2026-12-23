package com.example.data

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar
import java.util.UUID

class FfProRepository(private val dao: FfProDao) {

    fun observeProfile(): Flow<PlayerProfile?> = dao.observeProfile()
    fun observeTrainingSessions(): Flow<List<TrainingSession>> = dao.observeTrainingSessions()
    fun observeSensitivityProfiles(): Flow<List<SensitivityProfile>> = dao.observeSensitivityProfiles()
    fun observeHudLayouts(): Flow<List<HudLayout>> = dao.observeHudLayouts()
    fun observeDeviceLogs(): Flow<List<DeviceLog>> = dao.observeDeviceLogs()
    fun observeEsportsRecords(): Flow<List<EsportsRecord>> = dao.observeEsportsRecords()
    fun observeTeamMembers(): Flow<List<TeamMember>> = dao.observeTeamMembers()
    fun observeCompetitiveGoals(): Flow<List<CompetitiveGoal>> = dao.observeCompetitiveGoals()
    fun observeAiCoachReports(): Flow<List<AiCoachReport>> = dao.observeAiCoachReports()

    suspend fun ensureProfileExists(defaultIgn: String = "Operative"): Result<Unit> = runSafe {
        if (dao.getProfileOnce() == null) {
            val now = System.currentTimeMillis()
            dao.upsertProfile(
                PlayerProfile(
                    id = "local_player",
                    ign = defaultIgn.trim().take(30).ifBlank { "Operative" },
                    rankTier = RankTier.DIAMOND.name,
                    role = PlayerRole.RUSHER.name,
                    dailyGoalMinutes = 45L,
                    streakDays = 0L,
                    xp = 0L,
                    level = 1L,
                    createdAtMs = now,
                    updatedAtMs = now
                )
            )
        }
    }

    suspend fun updateProfile(
        ign: String,
        rankTier: RankTier,
        role: PlayerRole,
        dailyGoalMinutes: Long
    ): Result<Unit> = runSafe {
        val current = dao.getProfileOnce() ?: PlayerProfile()
        val safeIgn = ign.trim().take(30)
        require(safeIgn.isNotEmpty()) { "IGN cannot be empty." }
        dao.upsertProfile(
            current.copy(
                ign = safeIgn,
                rankTier = rankTier.name,
                role = role.name,
                dailyGoalMinutes = dailyGoalMinutes.coerceIn(10L, 360L),
                updatedAtMs = System.currentTimeMillis()
            )
        )
    }

    suspend fun updateDeviceProfile(
        deviceName: String,
        ramGb: Long,
        refreshHz: Long,
        graphics: GraphicsSetting,
        fpsTarget: FpsTarget,
        checkState: List<String>
    ): Result<Unit> = runSafe {
        val current = dao.getProfileOnce() ?: PlayerProfile()
        dao.upsertProfile(
            current.copy(
                deviceName = deviceName.trim().take(60),
                deviceRamGb = ramGb.coerceIn(1L, 32L),
                deviceRefreshHz = refreshHz.coerceIn(30L, 240L),
                deviceGraphics = graphics.name,
                deviceFpsTarget = fpsTarget.name,
                deviceCheckState = checkState.take(20),
                updatedAtMs = System.currentTimeMillis()
            )
        )
    }

    suspend fun saveTrainingSession(
        mode: TrainingMode,
        drillName: String,
        difficulty: DifficultyLevel,
        score: Long,
        accuracyPct: Long,
        avgReactionMs: Long,
        hits: Long,
        misses: Long,
        durationSec: Long,
        notes: String = "",
        existingSessions: List<TrainingSession> = emptyList(),
        currentProfile: PlayerProfile? = null
    ): Result<Unit> = runSafe {
        val now = System.currentTimeMillis()
        val safeName = drillName.trim().take(60).ifBlank { mode.label }
        dao.upsertTrainingSession(
            TrainingSession(
                id = UUID.randomUUID().toString(),
                mode = mode.name,
                drillName = safeName,
                difficulty = difficulty.name,
                score = score.coerceIn(0L, 100000L),
                accuracyPct = accuracyPct.coerceIn(0L, 100L),
                avgReactionMs = avgReactionMs.coerceIn(0L, 10000L),
                hits = hits.coerceIn(0L, 5000L),
                misses = misses.coerceIn(0L, 5000L),
                durationSec = durationSec.coerceIn(1L, 14400L),
                notes = notes.trim().take(300),
                createdAtMs = now,
                updatedAtMs = now
            )
        )

        val xpEarned = when (difficulty) {
            DifficultyLevel.ROOKIE -> 30L
            DifficultyLevel.PRO -> 50L
            DifficultyLevel.ESPORTS -> 80L
        } + (accuracyPct / 5L)

        val profile = dao.getProfileOnce() ?: currentProfile ?: PlayerProfile()
        val newXp = (profile.xp + xpEarned).coerceIn(0L, 10000000L)
        val newLevel = (1L + newXp / 250L).coerceIn(1L, 500L)
        val newStreak = computeStreakDays(existingSessions, includeToday = true)

        dao.upsertProfile(
            profile.copy(
                xp = newXp,
                level = newLevel,
                streakDays = newStreak.coerceIn(0L, 3650L),
                updatedAtMs = now
            )
        )
    }

    suspend fun saveSensitivityProfile(
        id: String?,
        name: String,
        weaponFocus: String,
        general: Long,
        redDot: Long,
        scope2x: Long,
        scope4x: Long,
        sniper: Long,
        freeLook: Long,
        notes: String
    ): Result<Unit> = runSafe {
        val safeName = name.trim().take(40)
        require(safeName.isNotEmpty()) { "Profile name is required." }
        val now = System.currentTimeMillis()
        val existing = if (!id.isNullOrBlank()) dao.getSensitivityProfileById(id) else null
        dao.upsertSensitivityProfile(
            SensitivityProfile(
                id = existing?.id ?: id?.takeIf { it.isNotBlank() } ?: UUID.randomUUID().toString(),
                name = safeName,
                weaponFocus = weaponFocus.trim().take(40),
                general = general.coerceIn(0L, 200L),
                redDot = redDot.coerceIn(0L, 200L),
                scope2x = scope2x.coerceIn(0L, 200L),
                scope4x = scope4x.coerceIn(0L, 200L),
                sniper = sniper.coerceIn(0L, 200L),
                freeLook = freeLook.coerceIn(0L, 200L),
                notes = notes.trim().take(300),
                createdAtMs = existing?.createdAtMs ?: now,
                updatedAtMs = now
            )
        )
    }

    suspend fun deleteSensitivityProfile(id: String): Result<Unit> = runSafe {
        dao.deleteSensitivityProfile(id)
    }

    suspend fun saveHudLayout(
        id: String?,
        name: String,
        fingerMode: FingerMode,
        notes: String,
        controls: List<HudControlItem>
    ): Result<Unit> = runSafe {
        val safeName = name.trim().take(40)
        require(safeName.isNotEmpty()) { "Layout name is required." }
        val now = System.currentTimeMillis()
        val existing = if (!id.isNullOrBlank()) dao.getHudLayoutById(id) else null
        val arr = JSONArray()
        controls.take(16).forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id.take(24))
                    put("label", item.label.take(16))
                    put("x", item.x.toDouble().coerceIn(0.0, 1.0))
                    put("y", item.y.toDouble().coerceIn(0.0, 1.0))
                    put("scale", item.scale.toDouble().coerceIn(0.5, 2.0))
                }
            )
        }
        dao.upsertHudLayout(
            HudLayout(
                id = existing?.id ?: id?.takeIf { it.isNotBlank() } ?: UUID.randomUUID().toString(),
                name = safeName,
                fingerMode = fingerMode.name,
                notes = notes.trim().take(400),
                controlsJson = arr.toString(),
                createdAtMs = existing?.createdAtMs ?: now,
                updatedAtMs = now
            )
        )
    }

    suspend fun deleteHudLayout(id: String): Result<Unit> = runSafe {
        dao.deleteHudLayout(id)
    }

    suspend fun addDeviceLog(
        sessionNote: String,
        tempCelsius: Long,
        fpsStability: FpsStability,
        touchLag: Boolean,
        batteryDropPct: Long
    ): Result<Unit> = runSafe {
        val safeNote = sessionNote.trim().take(200)
        require(safeNote.isNotEmpty()) { "Session note is required." }
        val now = System.currentTimeMillis()
        dao.upsertDeviceLog(
            DeviceLog(
                id = UUID.randomUUID().toString(),
                sessionNote = safeNote,
                tempCelsius = tempCelsius.coerceIn(15L, 80L),
                fpsStability = fpsStability.name,
                touchLag = touchLag,
                batteryDropPct = batteryDropPct.coerceIn(0L, 100L),
                createdAtMs = now,
                updatedAtMs = now
            )
        )
    }

    suspend fun deleteDeviceLog(id: String): Result<Unit> = runSafe {
        dao.deleteDeviceLog(id)
    }

    suspend fun addEsportsRecord(
        recordType: EsportsRecordType,
        eventName: String,
        mapName: String,
        placement: Long,
        kills: Long,
        damage: Long,
        matchNotes: String
    ): Result<Unit> = runSafe {
        val safeEvent = eventName.trim().take(60)
        require(safeEvent.isNotEmpty()) { "Event name is required." }
        val now = System.currentTimeMillis()
        dao.upsertEsportsRecord(
            EsportsRecord(
                id = UUID.randomUUID().toString(),
                recordType = recordType.name,
                eventName = safeEvent,
                mapName = mapName.trim().take(30).ifBlank { "Bermuda" },
                placement = placement.coerceIn(1L, 25L),
                kills = kills.coerceIn(0L, 60L),
                damage = damage.coerceIn(0L, 20000L),
                matchNotes = matchNotes.trim().take(500),
                createdAtMs = now,
                updatedAtMs = now
            )
        )
    }

    suspend fun deleteEsportsRecord(id: String): Result<Unit> = runSafe {
        dao.deleteEsportsRecord(id)
    }

    suspend fun addTeamMember(
        ign: String,
        role: PlayerRole,
        device: String,
        notes: String
    ): Result<Unit> = runSafe {
        val safeIgn = ign.trim().take(30)
        require(safeIgn.isNotEmpty()) { "Player IGN is required." }
        val now = System.currentTimeMillis()
        dao.upsertTeamMember(
            TeamMember(
                id = UUID.randomUUID().toString(),
                ign = safeIgn,
                role = role.name,
                device = device.trim().take(50),
                notes = notes.trim().take(200),
                createdAtMs = now,
                updatedAtMs = now
            )
        )
    }

    suspend fun deleteTeamMember(id: String): Result<Unit> = runSafe {
        dao.deleteTeamMember(id)
    }

    suspend fun addCompetitiveGoal(
        title: String,
        category: GoalCategory,
        targetValue: Long,
        currentValue: Long,
        unit: String
    ): Result<Unit> = runSafe {
        val safeTitle = title.trim().take(80)
        require(safeTitle.isNotEmpty()) { "Goal title is required." }
        val safeTarget = targetValue.coerceIn(1L, 100000L)
        val safeCurrent = currentValue.coerceIn(0L, 100000L)
        val now = System.currentTimeMillis()
        dao.upsertCompetitiveGoal(
            CompetitiveGoal(
                id = UUID.randomUUID().toString(),
                title = safeTitle,
                category = category.name,
                targetValue = safeTarget,
                currentValue = safeCurrent,
                unit = unit.trim().take(20),
                completed = safeCurrent >= safeTarget,
                createdAtMs = now,
                updatedAtMs = now
            )
        )
    }

    suspend fun updateGoalProgress(
        goalId: String,
        currentValue: Long,
        completed: Boolean
    ): Result<Unit> = runSafe {
        val existing = dao.getCompetitiveGoalById(goalId) ?: return@runSafe
        dao.upsertCompetitiveGoal(
            existing.copy(
                currentValue = currentValue.coerceIn(0L, 100000L),
                completed = completed,
                updatedAtMs = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteGoal(id: String): Result<Unit> = runSafe {
        dao.deleteCompetitiveGoal(id)
    }

    suspend fun saveAiCoachReport(
        summary: String,
        focusArea: String,
        weaknesses: List<String>,
        trainingPlan: List<String>,
        actionableTips: List<String>,
        inputSnapshot: String
    ): Result<Unit> = runSafe {
        val now = System.currentTimeMillis()
        dao.upsertAiCoachReport(
            AiCoachReport(
                id = UUID.randomUUID().toString(),
                summary = summary.trim().take(1200).ifBlank { "Coaching analysis" },
                focusArea = focusArea.trim().take(80).ifBlank { "General Aim" },
                weaknesses = weaknesses.take(10).map { it.take(200) },
                trainingPlan = trainingPlan.take(12).map { it.take(250) },
                actionableTips = actionableTips.take(12).map { it.take(250) },
                inputSnapshot = inputSnapshot.take(1000),
                createdAtMs = now,
                updatedAtMs = now
            )
        )
    }

    suspend fun deleteAiCoachReport(id: String): Result<Unit> = runSafe {
        dao.deleteAiCoachReport(id)
    }

    private suspend fun runSafe(block: suspend () -> Unit): Result<Unit> = try {
        block()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    companion object {
        fun computeStreakDays(sessions: List<TrainingSession>, includeToday: Boolean = false): Long {
            val dayKeys = mutableSetOf<Int>()
            val cal = Calendar.getInstance()
            sessions.forEach { s ->
                if (s.createdAtMs <= 0L) return@forEach
                cal.timeInMillis = s.createdAtMs
                dayKeys.add(cal.get(Calendar.YEAR) * 1000 + cal.get(Calendar.DAY_OF_YEAR))
            }
            cal.timeInMillis = System.currentTimeMillis()
            if (includeToday) {
                dayKeys.add(cal.get(Calendar.YEAR) * 1000 + cal.get(Calendar.DAY_OF_YEAR))
            }
            if (dayKeys.isEmpty()) return 0L
            var streak = 0L
            while (true) {
                val key = cal.get(Calendar.YEAR) * 1000 + cal.get(Calendar.DAY_OF_YEAR)
                if (key in dayKeys) {
                    streak++
                    cal.add(Calendar.DAY_OF_YEAR, -1)
                } else if (streak == 0L && !includeToday) {
                    cal.add(Calendar.DAY_OF_YEAR, -1)
                    val yKey = cal.get(Calendar.YEAR) * 1000 + cal.get(Calendar.DAY_OF_YEAR)
                    if (yKey in dayKeys) {
                        streak++
                        cal.add(Calendar.DAY_OF_YEAR, -1)
                    } else {
                        break
                    }
                } else {
                    break
                }
            }
            return streak
        }
    }
}
