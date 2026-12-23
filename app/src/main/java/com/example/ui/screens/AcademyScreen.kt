package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.DifficultyLevel
import com.example.data.TrainingMode
import com.example.data.TrainingSession
import com.example.ui.components.EsportsCard
import com.example.ui.components.SectionHeader
import com.example.ui.theme.DeepCarbon
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.IgniteOrange
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.StrikeRed
import com.example.ui.theme.VictoryGreen
import kotlinx.coroutines.delay

private data class AcademyDrill(
    val id: String,
    val title: String,
    val category: String,
    val targetDurationSec: Int,
    val difficulty: DifficultyLevel,
    val description: String,
    val isDailyChallenge: Boolean = false
)

private val academyDrills = listOf(
    AcademyDrill(
        "headshot_lock",
        "One-Tap Headshot Reset",
        "Headshot Drills",
        180,
        DifficultyLevel.PRO,
        "Practice cross-placement at head level, fire 1 shot, immediately switch weapon & reset sprint."
    ),
    AcademyDrill(
        "drag_headshot",
        "J-Curve Drag Headshot",
        "Drag-Headshot Practice",
        240,
        DifficultyLevel.PRO,
        "Execute clean upward J-drag motions on mid-range strafing targets with SMG/AR weapons."
    ),
    AcademyDrill(
        "close_range",
        "Close-Range Cover Peeks",
        "Close-Range Combat",
        180,
        DifficultyLevel.ESPORTS,
        "Shoulder-peek around corner, jump-shot M1887/MP40 burst, immediately retract behind cover."
    ),
    AcademyDrill(
        "movement",
        "Zig-Zag & Crouch-Sprint Flow",
        "Movement Training",
        150,
        DifficultyLevel.ROOKIE,
        "Chain sprint, quick directional camera turns, jump, and crouch-cancel smoothly to break enemy locks."
    ),
    AcademyDrill(
        "gloo_wall",
        "Crouch Gloo Wall Speed Drill",
        "Gloo Wall Practice",
        180,
        DifficultyLevel.ESPORTS,
        "Fire -> drag down -> tap crouch -> deploy gloo wall -> instantly swap back to primary in 1 fluid motion."
    ),
    AcademyDrill(
        "reaction_drill",
        "Third-Party Snap Awareness",
        "Reaction Training",
        120,
        DifficultyLevel.PRO,
        "Call out minimap cues and perform instant 180-degree camera flips toward threat angles."
    ),
    AcademyDrill(
        "daily_challenge",
        "Daily Challenge: 50 Clean Drags",
        "Daily Challenge",
        300,
        DifficultyLevel.PRO,
        "Log 50 disciplined drag-headshot attempts prioritizing head-level pre-aim over raw spam speed.",
        isDailyChallenge = true
    )
)

@Composable
fun AcademyScreen(
    sessions: List<TrainingSession>,
    onCompleteDrill: (
        drillName: String,
        difficulty: DifficultyLevel,
        score: Long,
        accuracyPct: Long,
        hits: Long,
        durationSec: Long,
        notes: String
    ) -> Unit
) {
    var activeDrill by remember { mutableStateOf<AcademyDrill?>(null) }
    var elapsedSec by remember { mutableIntStateOf(0) }
    var isRunning by remember { mutableStateOf(false) }
    var repCount by remember { mutableIntStateOf(0) }

    LaunchedEffect(activeDrill, isRunning) {
        if (activeDrill != null && isRunning) {
            while (isRunning) {
                delay(1000L)
                elapsedSec++
            }
        }
    }

    val completedNames = remember(sessions) {
        sessions.filter { it.mode == TrainingMode.ACADEMY_DRILL.name }.map { it.drillName }.toSet()
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Banner
        item {
            Surface(
                modifier = Modifier.fillMaxWidth().height(128.dp),
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.45f)),
                color = DeepCarbon
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Image(
                        painter = painterResource(id = R.drawable.img_academy_banner),
                        contentDescription = "Training Academy Banner",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop,
                        alpha = 0.6f
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(ObsidianBlack.copy(alpha = 0.92f), ObsidianBlack.copy(alpha = 0.35f))
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(16.dp)
                    ) {
                        Text("TRAINING ACADEMY", style = MaterialTheme.typography.headlineSmall, color = Color.White)
                        Text(
                            "Structured drills for headshots, drags, movement & gloo walls.",
                            style = MaterialTheme.typography.bodySmall,
                            color = ElectricBlue
                        )
                    }
                }
            }
        }

        // Active Drill Timer Panel
        activeDrill?.let { drill ->
            item {
                val mins = elapsedSec / 60
                val secs = elapsedSec % 60
                EsportsCard(accentColor = VictoryGreen) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("ACTIVE DRILL", style = MaterialTheme.typography.labelSmall, color = VictoryGreen)
                                Text(drill.title, style = MaterialTheme.typography.titleLarge, color = Color.White)
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = DeepCarbon,
                                border = BorderStroke(1.dp, VictoryGreen.copy(alpha = 0.5f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Default.Timer, contentDescription = null, tint = VictoryGreen, modifier = Modifier.size(16.dp))
                                    Text(
                                        String.format("%02d:%02d", mins, secs),
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontFamily = MaterialTheme.typography.labelMedium.fontFamily
                                        ),
                                        color = VictoryGreen
                                    )
                                }
                            }
                        }
                        Text(drill.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = { repCount++ },
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, tint = ElectricBlue)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("REPS: $repCount", color = ElectricBlue)
                            }
                            OutlinedButton(
                                onClick = { isRunning = !isRunning },
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Text(if (isRunning) "PAUSE" else "RESUME", color = IgniteOrange)
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = {
                                    val savedSec = elapsedSec.coerceAtLeast(15).toLong()
                                    val savedReps = repCount.coerceAtLeast(1).toLong()
                                    val score = savedReps * 25L + (savedSec / 10L) * 10L
                                    onCompleteDrill(
                                        drill.title,
                                        drill.difficulty,
                                        score,
                                        100L,
                                        savedReps,
                                        savedSec,
                                        "${drill.category} · $savedReps reps logged"
                                    )
                                    isRunning = false
                                    activeDrill = null
                                    elapsedSec = 0
                                    repCount = 0
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = VictoryGreen),
                                modifier = Modifier.weight(1f).height(50.dp).testTag("complete_drill_button")
                            ) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color.Black)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("LOG COMPLETE", color = Color.Black, style = MaterialTheme.typography.labelLarge)
                            }
                            OutlinedButton(
                                onClick = {
                                    isRunning = false
                                    activeDrill = null
                                    elapsedSec = 0
                                    repCount = 0
                                },
                                modifier = Modifier.height(50.dp)
                            ) {
                                Text("CANCEL", color = StrikeRed)
                            }
                        }
                    }
                }
            }
        }

        item {
            SectionHeader("Drill Curriculum", "Tap any drill to start a tracked timer", VictoryGreen)
        }

        items(academyDrills, key = { it.id }) { drill ->
            val accent = when {
                drill.isDailyChallenge -> IgniteOrange
                drill.difficulty == DifficultyLevel.ESPORTS -> StrikeRed
                else -> ElectricBlue
            }
            val doneBefore = drill.title in completedNames
            EsportsCard(accentColor = if (drill.isDailyChallenge) IgniteOrange else null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(drill.category.uppercase(), style = MaterialTheme.typography.labelSmall, color = accent)
                            if (doneBefore) {
                                Icon(
                                    Icons.Default.CheckCircle,
                                    contentDescription = "Previously completed",
                                    tint = VictoryGreen,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                        Text(drill.title, style = MaterialTheme.typography.titleMedium, color = Color.White)
                        Text(
                            "${drill.targetDurationSec / 60} min target · ${drill.difficulty.label}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Button(
                        onClick = {
                            activeDrill = drill
                            elapsedSec = 0
                            repCount = 0
                            isRunning = true
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = accent),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, tint = Color.Black, modifier = Modifier.size(18.dp))
                        Text("START", color = Color.Black, style = MaterialTheme.typography.labelLarge)
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(drill.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
