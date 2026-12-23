package com.example.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.data.DeviceLog
import com.example.data.DifficultyLevel
import com.example.data.FingerMode
import com.example.data.FpsStability
import com.example.data.FpsTarget
import com.example.data.GraphicsSetting
import com.example.data.HudControlItem
import com.example.data.HudLayout
import com.example.data.PlayerProfile
import com.example.data.SensitivityProfile
import com.example.data.TrainingSession
import com.example.ui.components.SegmentedPillRow
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.IgniteOrange
import com.example.ui.theme.VictoryGreen

@Composable
fun LabHubScreen(
    selectedTab: Int,
    onSelectTab: (Int) -> Unit,
    profile: PlayerProfile?,
    sessions: List<TrainingSession>,
    sensProfiles: List<SensitivityProfile>,
    hudLayouts: List<HudLayout>,
    deviceLogs: List<DeviceLog>,
    onSaveSensProfile: (String?, String, String, Long, Long, Long, Long, Long, Long, String) -> Unit,
    onDeleteSensProfile: (String) -> Unit,
    onSaveHudLayout: (String?, String, FingerMode, String, List<HudControlItem>) -> Unit,
    onDeleteHudLayout: (String) -> Unit,
    onCompleteDrill: (String, DifficultyLevel, Long, Long, Long, Long, String) -> Unit,
    onSaveDeviceProfile: (String, Long, Long, GraphicsSetting, FpsTarget, List<String>) -> Unit,
    onAddDeviceLog: (String, Long, FpsStability, Boolean, Long) -> Unit,
    onDeleteDeviceLog: (String) -> Unit
) {
    val accent = when (selectedTab) {
        0 -> IgniteOrange
        1 -> ElectricBlue
        2 -> VictoryGreen
        else -> IgniteOrange
    }
    Column(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 4.dp)) {
            SegmentedPillRow(
                options = listOf("Sens", "HUD", "Academy", "Device"),
                selectedIndex = selectedTab,
                onSelect = onSelectTab,
                accentColor = accent,
                tagPrefix = "lab_tab"
            )
        }
        when (selectedTab) {
            0 -> SensitivityLabScreen(
                profiles = sensProfiles,
                onSaveProfile = onSaveSensProfile,
                onDeleteProfile = onDeleteSensProfile
            )
            1 -> HudBuilderScreen(
                layouts = hudLayouts,
                onSaveLayout = onSaveHudLayout,
                onDeleteLayout = onDeleteHudLayout
            )
            2 -> AcademyScreen(
                sessions = sessions,
                onCompleteDrill = onCompleteDrill
            )
            else -> DeviceOptimizationScreen(
                profile = profile,
                logs = deviceLogs,
                onSaveDeviceProfile = onSaveDeviceProfile,
                onAddLog = onAddDeviceLog,
                onDeleteLog = onDeleteDeviceLog
            )
        }
    }
}
