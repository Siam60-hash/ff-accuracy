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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.example.data.AiCoachReport
import com.example.data.EsportsRecord
import com.example.data.PlayerProfile
import com.example.data.TrainingSession
import com.example.ui.components.DisclaimerBanner
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.EsportsCard
import com.example.ui.components.SectionHeader
import com.example.ui.theme.DeepCarbon
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.IgniteOrange
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.StrikeRed
import com.example.ui.theme.VictoryGreen
import com.example.ui.viewmodel.AiCoachRunState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AiCoachScreen(
    profile: PlayerProfile?,
    sessions: List<TrainingSession>,
    scrims: List<EsportsRecord>,
    runState: AiCoachRunState,
    savedReports: List<AiCoachReport>,
    onAnalyze: (String, String, String, String) -> Unit,
    onDeleteReport: (String) -> Unit
) {
    var kdInput by remember { mutableStateOf("") }
    var headshotInput by remember { mutableStateOf("") }
    var damageInput by remember { mutableStateOf("") }
    var notesInput by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Banner
        item {
            Surface(
                modifier = Modifier.fillMaxWidth().height(126.dp),
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.55f)),
                color = DeepCarbon
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Image(
                        painter = painterResource(id = R.drawable.img_ai_coach_banner),
                        contentDescription = "AI Coach Telemetry Banner",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop,
                        alpha = 0.65f
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(ObsidianBlack.copy(alpha = 0.9f), ObsidianBlack.copy(alpha = 0.3f))
                                )
                            )
                    )
                    Column(
                        modifier = Modifier.align(Alignment.CenterStart).padding(16.dp)
                    ) {
                        Text("FF_PRO AI COACH", style = MaterialTheme.typography.headlineSmall, color = Color.White)
                        Text(
                            "Real esports diagnostics from your logged & entered stats.",
                            style = MaterialTheme.typography.bodySmall,
                            color = ElectricBlue
                        )
                    }
                }
            }
        }

        item {
            DisclaimerBanner(
                "Transparency: AI Coach analyzes only your in-app FF_PRO telemetry and the stats you enter below. It never accesses live Free Fire gameplay or hidden game data."
            )
        }

        // Player-Entered Stats Form
        item {
            EsportsCard(accentColor = ElectricBlue) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("ENTER MATCH STATS (OPTIONAL)", style = MaterialTheme.typography.titleMedium, color = ElectricBlue)
                    Text(
                        "Included automatically: ${sessions.size} training sessions, ${scrims.size} scrims/tourneys, rank (${profile?.rankTier ?: "N/A"}), role (${profile?.role ?: "N/A"}).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = kdInput,
                            onValueChange = { kdInput = it.take(8) },
                            label = { Text("BR K/D") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = headshotInput,
                            onValueChange = { headshotInput = it.filter { c -> c.isDigit() || c == '.' }.take(6) },
                            label = { Text("HS %") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = damageInput,
                            onValueChange = { damageInput = it.filter { c -> c.isDigit() }.take(6) },
                            label = { Text("Avg Dmg") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedTextField(
                        value = notesInput,
                        onValueChange = { notesInput = it.take(300) },
                        label = { Text("Struggles or goal (e.g. losing close MP40 fights)") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2
                    )
                    Button(
                        onClick = { onAnalyze(kdInput, headshotInput, damageInput, notesInput) },
                        enabled = runState !is AiCoachRunState.Analyzing,
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("run_ai_coach_button")
                    ) {
                        if (runState is AiCoachRunState.Analyzing) {
                            CircularProgressIndicator(
                                color = Color.Black,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("ANALYZING TELEMETRY...", color = Color.Black, style = MaterialTheme.typography.labelLarge)
                        } else {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = Color.Black)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("ANALYZE MY STATS", color = Color.Black, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }

        // Live Analysis Output
        when (runState) {
            is AiCoachRunState.Error -> {
                item {
                    EsportsCard(accentColor = StrikeRed) {
                        Text("COACH ERROR", style = MaterialTheme.typography.titleMedium, color = StrikeRed)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(runState.message, style = MaterialTheme.typography.bodyMedium, color = Color.White)
                    }
                }
            }
            is AiCoachRunState.Success -> {
                item {
                    CoachReportCard(
                        focusArea = runState.result.focusArea,
                        summary = runState.result.summary,
                        weaknesses = runState.result.weaknesses,
                        trainingPlan = runState.result.trainingPlan,
                        actionableTips = runState.result.actionableTips,
                        badge = "LATEST REPORT · SAVED"
                    )
                }
            }
            else -> {}
        }

        // Saved Reports History
        item {
            SectionHeader("Past Coaching Reports", "Saved privately on this device", IgniteOrange)
        }
        if (savedReports.isEmpty()) {
            item {
                EmptyStatePanel(
                    icon = Icons.Default.Psychology,
                    title = "No Saved Coach Reports",
                    message = "Enter your current match stats or log a few training runs, then tap Analyze My Stats for a personalized plan.",
                    accentColor = ElectricBlue
                )
            }
        } else {
            items(savedReports, key = { it.id }) { report ->
                val dateStr = if (report.createdAtMs > 0L) {
                    SimpleDateFormat("MMM d · HH:mm", Locale.getDefault()).format(Date(report.createdAtMs))
                } else "Saved"
                CoachReportCard(
                    focusArea = report.focusArea,
                    summary = report.summary,
                    weaknesses = report.weaknesses,
                    trainingPlan = report.trainingPlan,
                    actionableTips = report.actionableTips,
                    badge = dateStr,
                    onDelete = { onDeleteReport(report.id) }
                )
            }
        }
    }
}

@Composable
private fun CoachReportCard(
    focusArea: String,
    summary: String,
    weaknesses: List<String>,
    trainingPlan: List<String>,
    actionableTips: List<String>,
    badge: String,
    onDelete: (() -> Unit)? = null
) {
    EsportsCard(accentColor = VictoryGreen) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(badge.uppercase(), style = MaterialTheme.typography.labelSmall, color = VictoryGreen)
                Text(focusArea, style = MaterialTheme.typography.titleLarge, color = Color.White)
            }
            if (onDelete != null) {
                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete report", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(summary, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)

        if (weaknesses.isNotEmpty()) {
            Spacer(modifier = Modifier.height(10.dp))
            Text("WEAKNESSES IDENTIFIED", style = MaterialTheme.typography.labelSmall, color = StrikeRed)
            weaknesses.forEach { w ->
                Text("• $w", style = MaterialTheme.typography.bodySmall, color = Color.White)
            }
        }
        if (trainingPlan.isNotEmpty()) {
            Spacer(modifier = Modifier.height(10.dp))
            Text("PERSONALIZED TRAINING PLAN", style = MaterialTheme.typography.labelSmall, color = ElectricBlue)
            trainingPlan.forEachIndexed { idx, step ->
                Text("${idx + 1}. $step", style = MaterialTheme.typography.bodySmall, color = Color.White)
            }
        }
        if (actionableTips.isNotEmpty()) {
            Spacer(modifier = Modifier.height(10.dp))
            Text("ACTIONABLE TIPS", style = MaterialTheme.typography.labelSmall, color = IgniteOrange)
            actionableTips.forEach { t ->
                Text("▸ $t", style = MaterialTheme.typography.bodySmall, color = Color.White)
            }
        }
    }
}
