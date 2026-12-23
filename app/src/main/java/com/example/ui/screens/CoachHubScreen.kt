package com.example.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.data.AiCoachReport
import com.example.data.EsportsRecord
import com.example.data.PlayerProfile
import com.example.data.TrainingSession
import com.example.ui.components.SegmentedPillRow
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.IgniteOrange
import com.example.ui.viewmodel.AiCoachRunState

@Composable
fun CoachHubScreen(
    selectedTab: Int,
    onSelectTab: (Int) -> Unit,
    profile: PlayerProfile?,
    sessions: List<TrainingSession>,
    scrims: List<EsportsRecord>,
    aiRunState: AiCoachRunState,
    savedReports: List<AiCoachReport>,
    onAnalyze: (String, String, String, String) -> Unit,
    onDeleteReport: (String) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 4.dp)) {
            SegmentedPillRow(
                options = listOf("Analytics", "AI Coach"),
                selectedIndex = selectedTab,
                onSelect = onSelectTab,
                accentColor = if (selectedTab == 0) IgniteOrange else ElectricBlue,
                tagPrefix = "coach_tab"
            )
        }
        if (selectedTab == 0) {
            AnalyticsScreen(sessions = sessions)
        } else {
            AiCoachScreen(
                profile = profile,
                sessions = sessions,
                scrims = scrims,
                runState = aiRunState,
                savedReports = savedReports,
                onAnalyze = onAnalyze,
                onDeleteReport = onDeleteReport
            )
        }
    }
}
