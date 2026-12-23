package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.core.UiState
import com.example.core.configureAppCheck
import com.example.data.AiCoachService
import com.example.data.FfProDatabase
import com.example.data.FfProRepository
import com.example.data.TrainingMode
import com.example.ui.components.TacticalGridBackground
import com.example.ui.screens.AimArenaScreen
import com.example.ui.screens.CoachHubScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.EsportsTrackerScreen
import com.example.ui.screens.LabHubScreen
import com.example.ui.theme.DeepCarbon
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.FfProTheme
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.StrikeRed
import com.example.ui.theme.TacticalSlate
import com.example.ui.viewmodel.AiCoachViewModel
import com.example.ui.viewmodel.FfProViewModel

private data class NavTab(
    val label: String,
    val icon: ImageVector,
    val accent: Color,
    val tag: String
)

private val primaryTabs = listOf(
    NavTab("Dash", Icons.Default.Dashboard, StrikeRed, "nav_dash"),
    NavTab("Arena", Icons.Default.GpsFixed, StrikeRed, "nav_arena"),
    NavTab("Lab", Icons.Default.Tune, ElectricBlue, "nav_lab"),
    NavTab("Coach", Icons.Default.Psychology, ElectricBlue, "nav_coach"),
    NavTab("Esports", Icons.Default.EmojiEvents, StrikeRed, "nav_esports")
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure App Check with launch intent before any UI or Firebase AI operations
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        setContent {
            FfProTheme {
                FfProAppShell()
            }
        }
    }
}

@Composable
private fun FfProAppShell() {
    val mainViewModel: FfProViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val dao = FfProDatabase.getInstance(app).dao()
                FfProViewModel(repository = FfProRepository(dao))
            }
        }
    )

    val aiViewModel: AiCoachViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val dao = FfProDatabase.getInstance(app).dao()
                AiCoachViewModel(
                    repository = FfProRepository(dao),
                    aiCoachService = AiCoachService()
                )
            }
        }
    )

    val profileState by mainViewModel.profileState.collectAsStateWithLifecycle()
    val sessionsState by mainViewModel.sessionsState.collectAsStateWithLifecycle()
    val sensState by mainViewModel.sensitivityState.collectAsStateWithLifecycle()
    val hudState by mainViewModel.hudLayoutsState.collectAsStateWithLifecycle()
    val deviceLogsState by mainViewModel.deviceLogsState.collectAsStateWithLifecycle()
    val esportsState by mainViewModel.esportsRecordsState.collectAsStateWithLifecycle()
    val teamState by mainViewModel.teamMembersState.collectAsStateWithLifecycle()
    val goalsState by mainViewModel.goalsState.collectAsStateWithLifecycle()
    val aiRunState by aiViewModel.analysisState.collectAsStateWithLifecycle()
    val aiReportsState by aiViewModel.savedReportsState.collectAsStateWithLifecycle()

    val profile = (profileState as? UiState.Success)?.data
    val sessions = (sessionsState as? UiState.Success)?.data.orEmpty()
    val sensProfiles = (sensState as? UiState.Success)?.data.orEmpty()
    val hudLayouts = (hudState as? UiState.Success)?.data.orEmpty()
    val deviceLogs = (deviceLogsState as? UiState.Success)?.data.orEmpty()
    val esportsRecords = (esportsState as? UiState.Success)?.data.orEmpty()
    val teamMembers = (teamState as? UiState.Success)?.data.orEmpty()
    val goals = (goalsState as? UiState.Success)?.data.orEmpty()
    val savedReports = (aiReportsState as? UiState.Success)?.data.orEmpty()

    var selectedTab by remember { mutableIntStateOf(0) }
    var labSubTab by remember { mutableIntStateOf(0) }
    var coachSubTab by remember { mutableIntStateOf(0) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(Unit) {
        mainViewModel.toastMessage.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    if (selectedTab != 0) {
        BackHandler { selectedTab = 0 }
    }

    val activeAccent = primaryTabs[selectedTab].accent

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 840.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = ObsidianBlack,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = {
                SnackbarHost(snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = TacticalSlate,
                        contentColor = Color.White
                    )
                }
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = DeepCarbon,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        primaryTabs.forEachIndexed { idx, tab ->
                            NavigationBarItem(
                                selected = selectedTab == idx,
                                onClick = { selectedTab = idx },
                                icon = {
                                    Icon(
                                        imageVector = tab.icon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = {
                                    Text(
                                        text = tab.label.uppercase(),
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = tab.accent,
                                    selectedTextColor = tab.accent,
                                    indicatorColor = tab.accent.copy(alpha = 0.16f),
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier.testTag(tab.tag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                TacticalGridBackground(
                    modifier = Modifier.fillMaxSize(),
                    accent = activeAccent
                )
                Row(modifier = Modifier.fillMaxSize()) {
                    if (useRail) {
                        NavigationRail(
                            containerColor = DeepCarbon,
                            modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                        ) {
                            primaryTabs.forEachIndexed { idx, tab ->
                                NavigationRailItem(
                                    selected = selectedTab == idx,
                                    onClick = { selectedTab = idx },
                                    icon = { Icon(tab.icon, contentDescription = tab.label) },
                                    label = { Text(tab.label.uppercase(), style = MaterialTheme.typography.labelSmall) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = tab.accent,
                                        selectedTextColor = tab.accent,
                                        indicatorColor = tab.accent.copy(alpha = 0.16f)
                                    ),
                                    modifier = Modifier.testTag(tab.tag)
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                        when (selectedTab) {
                            0 -> DashboardScreen(
                                profile = profile,
                                sessions = sessions,
                                onUpdateProfile = mainViewModel::updateProfile,
                                onNavigateArena = { selectedTab = 1 },
                                onNavigateLab = { sub ->
                                    labSubTab = sub
                                    selectedTab = 2
                                },
                                onNavigateCoach = { sub ->
                                    coachSubTab = sub
                                    selectedTab = 3
                                },
                                onNavigateEsports = { selectedTab = 4 }
                            )
                            1 -> AimArenaScreen(
                                sessions = sessions,
                                onSaveSession = { mode, drillName, diff, score, acc, rx, hits, misses, dur ->
                                    mainViewModel.saveTrainingSession(
                                        mode = mode,
                                        drillName = drillName,
                                        difficulty = diff,
                                        score = score,
                                        accuracyPct = acc,
                                        avgReactionMs = rx,
                                        hits = hits,
                                        misses = misses,
                                        durationSec = dur
                                    )
                                }
                            )
                            2 -> LabHubScreen(
                                selectedTab = labSubTab,
                                onSelectTab = { labSubTab = it },
                                profile = profile,
                                sessions = sessions,
                                sensProfiles = sensProfiles,
                                hudLayouts = hudLayouts,
                                deviceLogs = deviceLogs,
                                onSaveSensProfile = { id, n, wf, g, rd, s2, s4, sn, fl, notes ->
                                    mainViewModel.saveSensitivityProfile(id, n, wf, g, rd, s2, s4, sn, fl, notes)
                                },
                                onDeleteSensProfile = mainViewModel::deleteSensitivityProfile,
                                onSaveHudLayout = { id, n, fm, notes, ctrls ->
                                    mainViewModel.saveHudLayout(id, n, fm, notes, ctrls)
                                },
                                onDeleteHudLayout = mainViewModel::deleteHudLayout,
                                onCompleteDrill = { name, diff, score, acc, hits, dur, notes ->
                                    mainViewModel.saveTrainingSession(
                                        mode = TrainingMode.ACADEMY_DRILL,
                                        drillName = name,
                                        difficulty = diff,
                                        score = score,
                                        accuracyPct = acc,
                                        avgReactionMs = 0L,
                                        hits = hits,
                                        misses = 0L,
                                        durationSec = dur,
                                        notes = notes
                                    )
                                },
                                onSaveDeviceProfile = mainViewModel::updateDeviceProfile,
                                onAddDeviceLog = { note, temp, stab, lag, batt ->
                                    mainViewModel.addDeviceLog(note, temp, stab, lag, batt)
                                },
                                onDeleteDeviceLog = mainViewModel::deleteDeviceLog
                            )
                            3 -> CoachHubScreen(
                                selectedTab = coachSubTab,
                                onSelectTab = { coachSubTab = it },
                                profile = profile,
                                sessions = sessions,
                                scrims = esportsRecords,
                                aiRunState = aiRunState,
                                savedReports = savedReports,
                                onAnalyze = { kd, hs, dmg, notes ->
                                    aiViewModel.runAnalysis(
                                        profile = profile,
                                        sessions = sessions,
                                        scrims = esportsRecords,
                                        enteredKd = kd,
                                        enteredHeadshotPct = hs,
                                        enteredAvgDamage = dmg,
                                        enteredNotes = notes
                                    )
                                },
                                onDeleteReport = aiViewModel::deleteReport
                            )
                            else -> EsportsTrackerScreen(
                                records = esportsRecords,
                                team = teamMembers,
                                goals = goals,
                                onAddRecord = { type, ev, map, pl, kills, dmg, notes ->
                                    mainViewModel.addEsportsRecord(type, ev, map, pl, kills, dmg, notes)
                                },
                                onDeleteRecord = mainViewModel::deleteEsportsRecord,
                                onAddMember = { ign, role, dev, notes ->
                                    mainViewModel.addTeamMember(ign, role, dev, notes)
                                },
                                onDeleteMember = mainViewModel::deleteTeamMember,
                                onAddGoal = { title, cat, tgt, cur, unit ->
                                    mainViewModel.addCompetitiveGoal(title, cat, tgt, cur, unit)
                                },
                                onUpdateGoal = mainViewModel::updateGoalProgress,
                                onDeleteGoal = mainViewModel::deleteGoal
                            )
                        }
                    }
                }
            }
        }
    }
}
