package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.UiState
import com.example.data.AiCoachReport
import com.example.data.AiCoachService
import com.example.data.CoachAnalysisResult
import com.example.data.EsportsRecord
import com.example.data.FfProRepository
import com.example.data.PlayerProfile
import com.example.data.TrainingSession
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface AiCoachRunState {
    data object Idle : AiCoachRunState
    data object Analyzing : AiCoachRunState
    data class Success(val result: CoachAnalysisResult) : AiCoachRunState
    data class Error(val message: String) : AiCoachRunState
}

class AiCoachViewModel(
    private val repository: FfProRepository,
    private val aiCoachService: AiCoachService
) : ViewModel() {

    private val _analysisState = MutableStateFlow<AiCoachRunState>(AiCoachRunState.Idle)
    val analysisState: StateFlow<AiCoachRunState> = _analysisState.asStateFlow()

    val savedReportsState: StateFlow<UiState<List<AiCoachReport>>> =
        repository.observeAiCoachReports()
            .map<List<AiCoachReport>, UiState<List<AiCoachReport>>> { UiState.Success(it) }
            .catch { error ->
                if (error is CancellationException) throw error
                Log.w(TAG, "Error observing AI coach reports", error)
                emit(UiState.Error(error.message ?: "Failed to load saved coach reports"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    fun runAnalysis(
        profile: PlayerProfile?,
        sessions: List<TrainingSession>,
        scrims: List<EsportsRecord>,
        enteredKd: String,
        enteredHeadshotPct: String,
        enteredAvgDamage: String,
        enteredNotes: String
    ) {
        val avgAcc = if (sessions.isNotEmpty()) sessions.map { it.accuracyPct }.average().toInt() else null
        val rxSessions = sessions.filter { it.avgReactionMs > 0L }
        val avgRx = if (rxSessions.isNotEmpty()) rxSessions.map { it.avgReactionMs }.average().toInt() else null
        val totalMin = (sessions.sumOf { it.durationSec } / 60L)
        val avgScrimKills = if (scrims.isNotEmpty()) String.format("%.1f", scrims.map { it.kills }.average()) else null
        val avgScrimDmg = if (scrims.isNotEmpty()) scrims.map { it.damage }.average().toInt() else null

        val snapshotLines = buildList {
            add("IGN: ${profile?.ign ?: "Operative"} | Rank: ${profile?.rankTier ?: "N/A"} | Role: ${profile?.role ?: "N/A"}")
            if (!profile?.deviceName.isNullOrBlank()) {
                add("Device: ${profile?.deviceName} (${profile?.deviceRamGb}GB RAM, ${profile?.deviceRefreshHz}Hz)")
            }
            add("In-app sessions logged: ${sessions.size} (${totalMin} min total)")
            if (avgAcc != null) add("In-app aim accuracy avg: $avgAcc%")
            if (avgRx != null) add("In-app reaction time avg: ${avgRx}ms")
            if (scrims.isNotEmpty()) add("Logged scrims/tourneys: ${scrims.size} (avg kills: $avgScrimKills, avg dmg: $avgScrimDmg)")
            if (enteredKd.isNotBlank()) add("Player-entered K/D: $enteredKd")
            if (enteredHeadshotPct.isNotBlank()) add("Player-entered Headshot %: $enteredHeadshotPct%")
            if (enteredAvgDamage.isNotBlank()) add("Player-entered Avg Damage: $enteredAvgDamage")
            if (enteredNotes.isNotBlank()) add("Player note: $enteredNotes")
        }
        val snapshot = snapshotLines.joinToString("\n")

        val prompt = """
            Analyze the following Free Fire player telemetry and player-entered statistics.
            Remember: ONLY use what is explicitly listed below. Do not pretend to inspect live Free Fire gameplay.
            Provide a concise diagnosis, specific weaknesses, a concrete drill training plan, and actionable tips.

            $snapshot
        """.trimIndent()

        viewModelScope.launch {
            _analysisState.value = AiCoachRunState.Analyzing
            try {
                val result = aiCoachService.analyzePlayerStats(prompt, snapshot)
                _analysisState.value = AiCoachRunState.Success(result)
                repository.saveAiCoachReport(
                    summary = result.summary,
                    focusArea = result.focusArea,
                    weaknesses = result.weaknesses,
                    trainingPlan = result.trainingPlan,
                    actionableTips = result.actionableTips,
                    inputSnapshot = result.inputSnapshot
                )
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI Coach analysis timed out", e)
                _analysisState.value = AiCoachRunState.Error(
                    "AI Coach timed out while analyzing your stats. Please try again."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI Coach analysis failed", e)
                _analysisState.value = AiCoachRunState.Error(
                    e.localizedMessage ?: "AI Coach failed to analyze stats. Check network/App Check."
                )
            }
        }
    }

    fun deleteReport(id: String) {
        viewModelScope.launch {
            repository.deleteAiCoachReport(id)
        }
    }

    private companion object {
        const val TAG = "AiCoachVM"
    }
}
