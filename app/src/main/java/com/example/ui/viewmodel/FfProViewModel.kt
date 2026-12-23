package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.UiState
import com.example.data.CompetitiveGoal
import com.example.data.DeviceLog
import com.example.data.DifficultyLevel
import com.example.data.EsportsRecord
import com.example.data.EsportsRecordType
import com.example.data.FfProRepository
import com.example.data.FingerMode
import com.example.data.FpsStability
import com.example.data.FpsTarget
import com.example.data.GoalCategory
import com.example.data.GraphicsSetting
import com.example.data.HudControlItem
import com.example.data.HudLayout
import com.example.data.PlayerProfile
import com.example.data.PlayerRole
import com.example.data.RankTier
import com.example.data.SensitivityProfile
import com.example.data.TeamMember
import com.example.data.TrainingMode
import com.example.data.TrainingSession
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class FfProViewModel(
    private val repository: FfProRepository
) : ViewModel() {

    private val _toastMessage = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val toastMessage: SharedFlow<String> = _toastMessage.asSharedFlow()

    init {
        viewModelScope.launch {
            repository.ensureProfileExists()
                .onFailure { emitToast(it.localizedMessage ?: "Failed to initialize local profile.") }
        }
    }

    private fun <T> Flow<T>.toUiStateFlow(label: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                if (error is CancellationException) throw error
                Log.w(TAG, "Error observing $label", error)
                emit(UiState.Error(error.message ?: "Failed to load $label"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = UiState.Loading
            )

    val profileState: StateFlow<UiState<PlayerProfile?>> =
        repository.observeProfile().toUiStateFlow("profile")

    val sessionsState: StateFlow<UiState<List<TrainingSession>>> =
        repository.observeTrainingSessions().toUiStateFlow("training sessions")

    val sensitivityState: StateFlow<UiState<List<SensitivityProfile>>> =
        repository.observeSensitivityProfiles().toUiStateFlow("sensitivity profiles")

    val hudLayoutsState: StateFlow<UiState<List<HudLayout>>> =
        repository.observeHudLayouts().toUiStateFlow("HUD layouts")

    val deviceLogsState: StateFlow<UiState<List<DeviceLog>>> =
        repository.observeDeviceLogs().toUiStateFlow("device logs")

    val esportsRecordsState: StateFlow<UiState<List<EsportsRecord>>> =
        repository.observeEsportsRecords().toUiStateFlow("esports records")

    val teamMembersState: StateFlow<UiState<List<TeamMember>>> =
        repository.observeTeamMembers().toUiStateFlow("team roster")

    val goalsState: StateFlow<UiState<List<CompetitiveGoal>>> =
        repository.observeCompetitiveGoals().toUiStateFlow("competitive goals")

    private fun emitToast(message: String) {
        _toastMessage.tryEmit(message)
    }

    private fun currentProfileOrNull(): PlayerProfile? =
        (profileState.value as? UiState.Success)?.data

    private fun currentSessionsOrEmpty(): List<TrainingSession> =
        (sessionsState.value as? UiState.Success)?.data.orEmpty()

    fun updateProfile(
        ign: String,
        rankTier: RankTier,
        role: PlayerRole,
        dailyGoalMinutes: Long
    ) {
        viewModelScope.launch {
            repository.updateProfile(ign, rankTier, role, dailyGoalMinutes)
                .onSuccess { emitToast("Profile saved privately on device.") }
                .onFailure { emitToast(it.localizedMessage ?: "Failed to update profile.") }
        }
    }

    fun updateDeviceProfile(
        deviceName: String,
        ramGb: Long,
        refreshHz: Long,
        graphics: GraphicsSetting,
        fpsTarget: FpsTarget,
        checkState: List<String>
    ) {
        viewModelScope.launch {
            repository.updateDeviceProfile(
                deviceName = deviceName,
                ramGb = ramGb,
                refreshHz = refreshHz,
                graphics = graphics,
                fpsTarget = fpsTarget,
                checkState = checkState
            )
                .onSuccess { emitToast("Device profile saved.") }
                .onFailure { emitToast(it.localizedMessage ?: "Failed to save device settings.") }
        }
    }

    fun saveTrainingSession(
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
        onDone: (() -> Unit)? = null
    ) {
        viewModelScope.launch {
            repository.saveTrainingSession(
                mode = mode,
                drillName = drillName,
                difficulty = difficulty,
                score = score,
                accuracyPct = accuracyPct,
                avgReactionMs = avgReactionMs,
                hits = hits,
                misses = misses,
                durationSec = durationSec,
                notes = notes,
                existingSessions = currentSessionsOrEmpty(),
                currentProfile = currentProfileOrNull()
            )
                .onSuccess {
                    emitToast("Session saved! XP awarded.")
                    onDone?.invoke()
                }
                .onFailure {
                    emitToast(it.localizedMessage ?: "Failed to save training session.")
                }
        }
    }

    fun saveSensitivityProfile(
        id: String?,
        name: String,
        weaponFocus: String,
        general: Long,
        redDot: Long,
        scope2x: Long,
        scope4x: Long,
        sniper: Long,
        freeLook: Long,
        notes: String,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.saveSensitivityProfile(
                id, name, weaponFocus, general, redDot, scope2x, scope4x, sniper, freeLook, notes
            )
                .onSuccess {
                    emitToast(if (id == null) "Sensitivity profile saved." else "Sensitivity profile updated.")
                    onDone()
                }
                .onFailure { emitToast(it.localizedMessage ?: "Could not save profile.") }
        }
    }

    fun deleteSensitivityProfile(id: String) {
        viewModelScope.launch {
            repository.deleteSensitivityProfile(id)
                .onSuccess { emitToast("Sensitivity profile deleted.") }
                .onFailure { emitToast(it.localizedMessage ?: "Delete failed.") }
        }
    }

    fun saveHudLayout(
        id: String?,
        name: String,
        fingerMode: FingerMode,
        notes: String,
        controls: List<HudControlItem>,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.saveHudLayout(id, name, fingerMode, notes, controls)
                .onSuccess {
                    emitToast(if (id == null) "HUD layout saved." else "HUD layout updated.")
                    onDone()
                }
                .onFailure { emitToast(it.localizedMessage ?: "Could not save HUD layout.") }
        }
    }

    fun deleteHudLayout(id: String) {
        viewModelScope.launch {
            repository.deleteHudLayout(id)
                .onSuccess { emitToast("HUD layout deleted.") }
                .onFailure { emitToast(it.localizedMessage ?: "Delete failed.") }
        }
    }

    fun addDeviceLog(
        sessionNote: String,
        tempCelsius: Long,
        fpsStability: FpsStability,
        touchLag: Boolean,
        batteryDropPct: Long,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.addDeviceLog(sessionNote, tempCelsius, fpsStability, touchLag, batteryDropPct)
                .onSuccess {
                    emitToast("Device performance log saved.")
                    onDone()
                }
                .onFailure { emitToast(it.localizedMessage ?: "Could not save device log.") }
        }
    }

    fun deleteDeviceLog(id: String) {
        viewModelScope.launch {
            repository.deleteDeviceLog(id)
                .onSuccess { emitToast("Device log removed.") }
                .onFailure { emitToast(it.localizedMessage ?: "Delete failed.") }
        }
    }

    fun addEsportsRecord(
        recordType: EsportsRecordType,
        eventName: String,
        mapName: String,
        placement: Long,
        kills: Long,
        damage: Long,
        matchNotes: String,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.addEsportsRecord(recordType, eventName, mapName, placement, kills, damage, matchNotes)
                .onSuccess {
                    emitToast("${recordType.label} record logged.")
                    onDone()
                }
                .onFailure { emitToast(it.localizedMessage ?: "Could not save match record.") }
        }
    }

    fun deleteEsportsRecord(id: String) {
        viewModelScope.launch {
            repository.deleteEsportsRecord(id)
                .onSuccess { emitToast("Match record deleted.") }
                .onFailure { emitToast(it.localizedMessage ?: "Delete failed.") }
        }
    }

    fun addTeamMember(
        ign: String,
        role: PlayerRole,
        device: String,
        notes: String,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.addTeamMember(ign, role, device, notes)
                .onSuccess {
                    emitToast("Squad member added.")
                    onDone()
                }
                .onFailure { emitToast(it.localizedMessage ?: "Could not add teammate.") }
        }
    }

    fun deleteTeamMember(id: String) {
        viewModelScope.launch {
            repository.deleteTeamMember(id)
                .onSuccess { emitToast("Teammate removed.") }
                .onFailure { emitToast(it.localizedMessage ?: "Delete failed.") }
        }
    }

    fun addCompetitiveGoal(
        title: String,
        category: GoalCategory,
        targetValue: Long,
        currentValue: Long,
        unit: String,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.addCompetitiveGoal(title, category, targetValue, currentValue, unit)
                .onSuccess {
                    emitToast("Competitive goal created.")
                    onDone()
                }
                .onFailure { emitToast(it.localizedMessage ?: "Could not create goal.") }
        }
    }

    fun updateGoalProgress(goal: CompetitiveGoal, newValue: Long, completed: Boolean) {
        viewModelScope.launch {
            repository.updateGoalProgress(goal.id, newValue, completed)
                .onSuccess { emitToast(if (completed) "Goal completed!" else "Goal updated.") }
                .onFailure { emitToast(it.localizedMessage ?: "Could not update goal.") }
        }
    }

    fun deleteGoal(id: String) {
        viewModelScope.launch {
            repository.deleteGoal(id)
                .onSuccess { emitToast("Goal deleted.") }
                .onFailure { emitToast(it.localizedMessage ?: "Delete failed.") }
        }
    }

    private companion object {
        const val TAG = "FfProVM"
        const val STOP_TIMEOUT_MS = 5000L
    }
}
