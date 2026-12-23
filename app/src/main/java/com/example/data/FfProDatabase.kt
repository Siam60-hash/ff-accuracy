package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import kotlinx.coroutines.flow.Flow

@Dao
interface FfProDao {

    // Profile
    @Query("SELECT * FROM local_profile WHERE id = 'local_player' LIMIT 1")
    fun observeProfile(): Flow<PlayerProfile?>

    @Query("SELECT * FROM local_profile WHERE id = 'local_player' LIMIT 1")
    suspend fun getProfileOnce(): PlayerProfile?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: PlayerProfile)

    // Training Sessions
    @Query("SELECT * FROM training_sessions ORDER BY createdAtMs DESC")
    fun observeTrainingSessions(): Flow<List<TrainingSession>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTrainingSession(session: TrainingSession)

    // Sensitivity Profiles
    @Query("SELECT * FROM sensitivity_profiles ORDER BY updatedAtMs DESC")
    fun observeSensitivityProfiles(): Flow<List<SensitivityProfile>>

    @Query("SELECT * FROM sensitivity_profiles WHERE id = :id LIMIT 1")
    suspend fun getSensitivityProfileById(id: String): SensitivityProfile?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSensitivityProfile(profile: SensitivityProfile)

    @Query("DELETE FROM sensitivity_profiles WHERE id = :id")
    suspend fun deleteSensitivityProfile(id: String)

    // HUD Layouts
    @Query("SELECT * FROM hud_layouts ORDER BY updatedAtMs DESC")
    fun observeHudLayouts(): Flow<List<HudLayout>>

    @Query("SELECT * FROM hud_layouts WHERE id = :id LIMIT 1")
    suspend fun getHudLayoutById(id: String): HudLayout?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHudLayout(layout: HudLayout)

    @Query("DELETE FROM hud_layouts WHERE id = :id")
    suspend fun deleteHudLayout(id: String)

    // Device Logs
    @Query("SELECT * FROM device_logs ORDER BY createdAtMs DESC")
    fun observeDeviceLogs(): Flow<List<DeviceLog>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDeviceLog(log: DeviceLog)

    @Query("DELETE FROM device_logs WHERE id = :id")
    suspend fun deleteDeviceLog(id: String)

    // Esports Records
    @Query("SELECT * FROM esports_records ORDER BY createdAtMs DESC")
    fun observeEsportsRecords(): Flow<List<EsportsRecord>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEsportsRecord(record: EsportsRecord)

    @Query("DELETE FROM esports_records WHERE id = :id")
    suspend fun deleteEsportsRecord(id: String)

    // Team Roster
    @Query("SELECT * FROM team_members ORDER BY LOWER(ign) ASC")
    fun observeTeamMembers(): Flow<List<TeamMember>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTeamMember(member: TeamMember)

    @Query("DELETE FROM team_members WHERE id = :id")
    suspend fun deleteTeamMember(id: String)

    // Competitive Goals
    @Query("SELECT * FROM competitive_goals ORDER BY completed ASC, updatedAtMs DESC")
    fun observeCompetitiveGoals(): Flow<List<CompetitiveGoal>>

    @Query("SELECT * FROM competitive_goals WHERE id = :id LIMIT 1")
    suspend fun getCompetitiveGoalById(id: String): CompetitiveGoal?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCompetitiveGoal(goal: CompetitiveGoal)

    @Query("DELETE FROM competitive_goals WHERE id = :id")
    suspend fun deleteCompetitiveGoal(id: String)

    // AI Coach Reports
    @Query("SELECT * FROM ai_coach_reports ORDER BY createdAtMs DESC")
    fun observeAiCoachReports(): Flow<List<AiCoachReport>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAiCoachReport(report: AiCoachReport)

    @Query("DELETE FROM ai_coach_reports WHERE id = :id")
    suspend fun deleteAiCoachReport(id: String)
}

@Database(
    entities = [
        PlayerProfile::class,
        TrainingSession::class,
        SensitivityProfile::class,
        HudLayout::class,
        DeviceLog::class,
        EsportsRecord::class,
        TeamMember::class,
        CompetitiveGoal::class,
        AiCoachReport::class
    ],
    version = 1,
    exportSchema = false
)
@TypeConverters(RoomConverters::class)
abstract class FfProDatabase : RoomDatabase() {
    abstract fun dao(): FfProDao

    companion object {
        @Volatile
        private var INSTANCE: FfProDatabase? = null

        fun getInstance(context: Context): FfProDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    FfProDatabase::class.java,
                    "ff_pro_private.db"
                ).build().also { INSTANCE = it }
            }
    }
}
