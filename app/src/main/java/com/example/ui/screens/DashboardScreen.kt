package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.DashboardCustomize
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.FfProRepository
import com.example.data.PlayerProfile
import com.example.data.PlayerRole
import com.example.data.RankTier
import com.example.data.TrainingMode
import com.example.data.TrainingSession
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.EsportsCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatTile
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.DeepCarbon
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.IgniteOrange
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.StrikeRed
import com.example.ui.theme.VictoryGreen
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun DashboardScreen(
    profile: PlayerProfile?,
    sessions: List<TrainingSession>,
    onUpdateProfile: (String, RankTier, PlayerRole, Long) -> Unit,
    onNavigateArena: () -> Unit,
    onNavigateLab: (Int) -> Unit,
    onNavigateCoach: (Int) -> Unit,
    onNavigateEsports: () -> Unit
) {
    var showEditDialog by remember { mutableStateOf(false) }

    val todayMinutes = remember(sessions) {
        val calNow = Calendar.getInstance()
        val yearNow = calNow.get(Calendar.YEAR)
        val dayNow = calNow.get(Calendar.DAY_OF_YEAR)
        val sec = sessions.sumOf { s ->
            if (s.createdAtMs <= 0L) return@sumOf 0L
            val c = Calendar.getInstance().apply { timeInMillis = s.createdAtMs }
            if (c.get(Calendar.YEAR) == yearNow && c.get(Calendar.DAY_OF_YEAR) == dayNow) s.durationSec else 0L
        }
        (sec / 60L).toInt()
    }
    val goalMinutes = (profile?.dailyGoalMinutes ?: 45L).toInt().coerceAtLeast(10)
    val dailyProgress = (todayMinutes.toFloat() / goalMinutes.toFloat()).coerceIn(0f, 1f)
    val realStreak = remember(sessions) { FfProRepository.computeStreakDays(sessions) }
    val avgAccuracy = remember(sessions) {
        if (sessions.isEmpty()) null else sessions.map { it.accuracyPct }.average().toInt()
    }
    val avgReaction = remember(sessions) {
        val rx = sessions.filter { it.avgReactionMs > 0L }
        if (rx.isEmpty()) null else rx.map { it.avgReactionMs }.average().toInt()
    }
    val xp = profile?.xp ?: 0L
    val level = profile?.level ?: 1L
    val xpInLevel = (xp % 250L).toFloat() / 250f

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Brand Header + Actions
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "FF_PRO",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "TRAIN SMART. AIM BETTER. PLAY PRO.",
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricBlue
                    )
                }
                IconButton(
                    onClick = { showEditDialog = true },
                    modifier = Modifier.testTag("edit_profile_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Edit Profile",
                        tint = ElectricBlue
                    )
                }
            }
        }

        // Hero Player Profile Card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, StrikeRed.copy(alpha = 0.45f)),
                color = DeepCarbon
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Image(
                        painter = painterResource(id = R.drawable.img_hero_arena),
                        contentDescription = "Arena header",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(176.dp),
                        contentScale = ContentScale.Crop,
                        alpha = 0.45f
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(176.dp)
                            .background(
                                Brush.verticalGradient(
                                    listOf(ObsidianBlack.copy(alpha = 0.25f), ObsidianBlack.copy(alpha = 0.92f))
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_player_avatar),
                                contentDescription = "Player avatar",
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(CircleShape)
                                    .background(ObsidianBlack),
                                contentScale = ContentScale.Crop
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = profile?.ign ?: "Operative",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    BadgePill(
                                        text = RankTier.safeValueOf(profile?.rankTier ?: "DIAMOND").label.uppercase(),
                                        color = IgniteOrange
                                    )
                                    BadgePill(
                                        text = PlayerRole.safeValueOf(profile?.role ?: "RUSHER").label.uppercase(),
                                        color = ElectricBlue
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = StrikeRed.copy(alpha = 0.18f),
                                border = BorderStroke(1.dp, StrikeRed.copy(alpha = 0.6f))
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text("LVL", style = MaterialTheme.typography.labelSmall, color = StrikeRed)
                                    Text(
                                        "$level",
                                        style = MaterialTheme.typography.titleLarge.copy(
                                            fontFamily = MaterialTheme.typography.labelMedium.fontFamily
                                        ),
                                        color = Color.White
                                    )
                                }
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "TRAINING XP",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "$xp XP  (${(xp % 250)}/250 to LVL ${level + 1})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ElectricBlue
                                )
                            }
                            LinearProgressIndicator(
                                progress = { xpInLevel },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = ElectricBlue,
                                trackColor = BorderHairline
                            )
                        }
                    }
                }
            }
        }

        // Daily Progress + Streak
        item {
            EsportsCard(accentColor = IgniteOrange) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "DAILY TRAINING PROGRESS",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "$todayMinutes / $goalMinutes MIN",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = MaterialTheme.typography.labelMedium.fontFamily
                            ),
                            color = IgniteOrange
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = StrikeRed.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, StrikeRed.copy(alpha = 0.45f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.LocalFireDepartment,
                                contentDescription = "Streak",
                                tint = IgniteOrange,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "$realStreak DAY STREAK",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                LinearProgressIndicator(
                    progress = { dailyProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(5.dp)),
                    color = if (dailyProgress >= 1f) VictoryGreen else IgniteOrange,
                    trackColor = DeepCarbon
                )
            }
        }

        // Real Performance Stats Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader("Performance Telemetry", "Computed from real saved sessions", ElectricBlue)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatTile(
                        label = "Sessions",
                        value = "${sessions.size}",
                        accentColor = ElectricBlue,
                        icon = Icons.Default.GpsFixed,
                        modifier = Modifier.weight(1f)
                    )
                    StatTile(
                        label = "Avg Acc",
                        value = if (avgAccuracy != null) "$avgAccuracy%" else "--",
                        accentColor = StrikeRed,
                        icon = Icons.Default.Speed,
                        modifier = Modifier.weight(1f)
                    )
                    StatTile(
                        label = "Avg React",
                        value = if (avgReaction != null) "${avgReaction}ms" else "--",
                        accentColor = IgniteOrange,
                        icon = Icons.Default.Timer,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Quick Module Launcher (All 9 Modules directly reachable!)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader("Training Modules", "Jump into any FF_PRO workstation", StrikeRed)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    ModuleShortcut("Aim Arena", StrikeRed, Icons.Default.GpsFixed, Modifier.weight(1f), "quick_arena", onNavigateArena)
                    ModuleShortcut("Sens Lab", IgniteOrange, Icons.Default.Tune, Modifier.weight(1f), "quick_sens") { onNavigateLab(0) }
                    ModuleShortcut("HUD Builder", ElectricBlue, Icons.Default.DashboardCustomize, Modifier.weight(1f), "quick_hud") { onNavigateLab(1) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    ModuleShortcut("Academy", VictoryGreen, Icons.Default.School, Modifier.weight(1f), "quick_academy") { onNavigateLab(2) }
                    ModuleShortcut("Device Lab", IgniteOrange, Icons.Default.Memory, Modifier.weight(1f), "quick_device") { onNavigateLab(3) }
                    ModuleShortcut("Analytics", ElectricBlue, Icons.Default.Analytics, Modifier.weight(1f), "quick_analytics") { onNavigateCoach(0) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    ModuleShortcut("AI Coach", ElectricBlue, Icons.Default.Psychology, Modifier.weight(1f), "quick_coach") { onNavigateCoach(1) }
                    ModuleShortcut("Esports", StrikeRed, Icons.Default.EmojiEvents, Modifier.weight(1f), "quick_esports", onNavigateEsports)
                }
            }
        }

        // Recent Sessions
        item {
            SectionHeader("Recent Sessions", "Your latest saved aim & academy runs", IgniteOrange)
        }
        if (sessions.isEmpty()) {
            item {
                EmptyStatePanel(
                    icon = Icons.Default.GpsFixed,
                    title = "No Sessions Recorded Yet",
                    message = "Complete a round in the Aim Arena or log a drill in the Training Academy. All stats shown here are 100% real.",
                    accentColor = StrikeRed
                )
            }
        } else {
            items(sessions.take(5), key = { it.id }) { session ->
                RecentSessionRow(session)
            }
        }
    }

    if (showEditDialog) {
        EditProfileDialog(
            initialIgn = profile?.ign ?: "Operative",
            initialRank = RankTier.safeValueOf(profile?.rankTier ?: RankTier.DIAMOND.name),
            initialRole = PlayerRole.safeValueOf(profile?.role ?: PlayerRole.RUSHER.name),
            initialGoal = (profile?.dailyGoalMinutes ?: 45L).toString(),
            onDismiss = { showEditDialog = false },
            onSave = { ign, rank, role, goal ->
                onUpdateProfile(ign, rank, role, goal)
                showEditDialog = false
            }
        )
    }
}

@Composable
private fun BadgePill(text: String, color: Color) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = color.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.5f))
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
        )
    }
}

@Composable
private fun ModuleShortcut(
    title: String,
    color: Color,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    tag: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .height(78.dp)
            .clickable(onClick = onClick)
            .testTag(tag),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, color.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(icon, contentDescription = title, tint = color, modifier = Modifier.size(24.dp))
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = title.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun RecentSessionRow(session: TrainingSession) {
    val dateStr = remember(session.createdAtMs) {
        if (session.createdAtMs > 0L) {
            SimpleDateFormat("MMM d · HH:mm", Locale.getDefault()).format(Date(session.createdAtMs))
        } else "Just now"
    }
    val modeLabel = TrainingMode.safeValueOf(session.mode).label
    EsportsCard(contentPadding = PaddingValues(14.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = session.drillName.ifBlank { modeLabel },
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "$modeLabel · ${session.difficulty} · $dateStr",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Column(horizontalAlignment = Alignment.End) {
                    Text("ACC", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("${session.accuracyPct}%", style = MaterialTheme.typography.labelMedium, color = ElectricBlue)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("PTS", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("${session.score}", style = MaterialTheme.typography.labelMedium, color = IgniteOrange)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditProfileDialog(
    initialIgn: String,
    initialRank: RankTier,
    initialRole: PlayerRole,
    initialGoal: String,
    onDismiss: () -> Unit,
    onSave: (String, RankTier, PlayerRole, Long) -> Unit
) {
    var ign by remember { mutableStateOf(initialIgn) }
    var rank by remember { mutableStateOf(initialRank) }
    var role by remember { mutableStateOf(initialRole) }
    var goal by remember { mutableStateOf(initialGoal) }
    var rankExpanded by remember { mutableStateOf(false) }
    var roleExpanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DeepCarbon,
        title = { Text("EDIT PLAYER PROFILE", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = ign,
                    onValueChange = { ign = it.take(30) },
                    label = { Text("In-Game Name (IGN)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                ExposedDropdownMenuBox(expanded = rankExpanded, onExpandedChange = { rankExpanded = it }) {
                    OutlinedTextField(
                        value = rank.label,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Rank Tier") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(rankExpanded) },
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = rankExpanded, onDismissRequest = { rankExpanded = false }) {
                        RankTier.entries.forEach { tier ->
                            DropdownMenuItem(
                                text = { Text(tier.label) },
                                onClick = {
                                    rank = tier
                                    rankExpanded = false
                                }
                            )
                        }
                    }
                }
                ExposedDropdownMenuBox(expanded = roleExpanded, onExpandedChange = { roleExpanded = it }) {
                    OutlinedTextField(
                        value = role.label,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Primary Role") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(roleExpanded) },
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = roleExpanded, onDismissRequest = { roleExpanded = false }) {
                        PlayerRole.entries.forEach { r ->
                            DropdownMenuItem(
                                text = { Text(r.label) },
                                onClick = {
                                    role = r
                                    roleExpanded = false
                                }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = goal,
                    onValueChange = { goal = it.filter { c -> c.isDigit() }.take(3) },
                    label = { Text("Daily Training Goal (min)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val goalMin = goal.toLongOrNull()?.coerceIn(10L, 360L) ?: 45L
                    onSave(ign.ifBlank { "Operative" }, rank, role, goalMin)
                },
                colors = ButtonDefaults.buttonColors(containerColor = StrikeRed)
            ) {
                Text("SAVE", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("CANCEL") }
        }
    )
}
