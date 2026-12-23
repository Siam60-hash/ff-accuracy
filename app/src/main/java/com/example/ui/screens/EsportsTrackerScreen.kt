package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Group
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.CompetitiveGoal
import com.example.data.EsportsRecord
import com.example.data.EsportsRecordType
import com.example.data.GoalCategory
import com.example.data.PlayerRole
import com.example.data.TeamMember
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.EsportsCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.SegmentedPillRow
import com.example.ui.components.StatTile
import com.example.ui.theme.DeepCarbon
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.IgniteOrange
import com.example.ui.theme.StrikeRed
import com.example.ui.theme.VictoryGreen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EsportsTrackerScreen(
    records: List<EsportsRecord>,
    team: List<TeamMember>,
    goals: List<CompetitiveGoal>,
    onAddRecord: (EsportsRecordType, String, String, Long, Long, Long, String) -> Unit,
    onDeleteRecord: (String) -> Unit,
    onAddMember: (String, PlayerRole, String, String) -> Unit,
    onDeleteMember: (String) -> Unit,
    onAddGoal: (String, GoalCategory, Long, Long, String) -> Unit,
    onUpdateGoal: (CompetitiveGoal, Long, Boolean) -> Unit,
    onDeleteGoal: (String) -> Unit
) {
    var subTab by remember { mutableIntStateOf(0) }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 4.dp)) {
            SegmentedPillRow(
                options = listOf("Matches", "Squad", "Goals"),
                selectedIndex = subTab,
                onSelect = { subTab = it },
                accentColor = StrikeRed,
                tagPrefix = "esports_tab"
            )
        }
        when (subTab) {
            0 -> MatchesTab(records, onAddRecord, onDeleteRecord)
            1 -> SquadTab(team, onAddMember, onDeleteMember)
            else -> GoalsTab(goals, onAddGoal, onUpdateGoal, onDeleteGoal)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MatchesTab(
    records: List<EsportsRecord>,
    onAddRecord: (EsportsRecordType, String, String, Long, Long, Long, String) -> Unit,
    onDeleteRecord: (String) -> Unit
) {
    var type by remember { mutableStateOf(EsportsRecordType.SCRIM) }
    var eventName by remember { mutableStateOf("") }
    var mapName by remember { mutableStateOf("Bermuda") }
    var placementStr by remember { mutableStateOf("1") }
    var killsStr by remember { mutableStateOf("0") }
    var dmgStr by remember { mutableStateOf("0") }
    var notes by remember { mutableStateOf("") }
    var typeExpanded by remember { mutableStateOf(false) }

    val booyahs = records.count { it.placement == 1L }
    val avgKills = if (records.isEmpty()) "--" else String.format("%.1f", records.map { it.kills }.average())
    val avgDmg = if (records.isEmpty()) "--" else "${records.map { it.damage }.average().toInt()}"

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeader("Esports Tracker", "Scrim records, tournament history & match notes", StrikeRed)
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatTile("Matches", "${records.size}", ElectricBlue, modifier = Modifier.weight(1f))
                StatTile("Booyahs", "$booyahs", VictoryGreen, modifier = Modifier.weight(1f))
                StatTile("Avg Kills", avgKills, StrikeRed, modifier = Modifier.weight(1f))
                StatTile("Avg Dmg", avgDmg, IgniteOrange, modifier = Modifier.weight(1f))
            }
        }
        item {
            EsportsCard(accentColor = StrikeRed) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("LOG SCRIM / TOURNAMENT", style = MaterialTheme.typography.titleMedium, color = StrikeRed)
                    ExposedDropdownMenuBox(expanded = typeExpanded, onExpandedChange = { typeExpanded = it }) {
                        OutlinedTextField(
                            value = type.label,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Match Type") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(typeExpanded) },
                            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                        )
                        ExposedDropdownMenu(expanded = typeExpanded, onDismissRequest = { typeExpanded = false }) {
                            EsportsRecordType.entries.forEach { t ->
                                DropdownMenuItem(text = { Text(t.label) }, onClick = { type = t; typeExpanded = false })
                            }
                        }
                    }
                    OutlinedTextField(
                        value = eventName,
                        onValueChange = { eventName = it.take(60) },
                        label = { Text("Event / Lobby Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("esports_event_input")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = mapName,
                            onValueChange = { mapName = it.take(30) },
                            label = { Text("Map") },
                            singleLine = true,
                            modifier = Modifier.weight(1.3f)
                        )
                        OutlinedTextField(
                            value = placementStr,
                            onValueChange = { placementStr = it.filter { c -> c.isDigit() }.take(2) },
                            label = { Text("#Rank") },
                            singleLine = true,
                            modifier = Modifier.weight(0.7f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = killsStr,
                            onValueChange = { killsStr = it.filter { c -> c.isDigit() }.take(2) },
                            label = { Text("Kills") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = dmgStr,
                            onValueChange = { dmgStr = it.filter { c -> c.isDigit() }.take(5) },
                            label = { Text("Damage") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it.take(500) },
                        label = { Text("Match review notes (rotations, calls, mistakes)") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2
                    )
                    Button(
                        onClick = {
                            if (eventName.isNotBlank()) {
                                onAddRecord(
                                    type,
                                    eventName,
                                    mapName,
                                    (placementStr.toLongOrNull() ?: 1L).coerceIn(1L, 25L),
                                    (killsStr.toLongOrNull() ?: 0L).coerceIn(0L, 60L),
                                    (dmgStr.toLongOrNull() ?: 0L).coerceIn(0L, 20000L),
                                    notes
                                )
                                eventName = ""
                                notes = ""
                            }
                        },
                        enabled = eventName.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = StrikeRed),
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("save_esports_record_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("LOG MATCH RECORD", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
        if (records.isEmpty()) {
            item {
                EmptyStatePanel(
                    icon = Icons.Default.EmojiEvents,
                    title = "No Competitive Records Yet",
                    message = "Log your scrim lobbies and tournament matches to track real placement, kills, and damage trends.",
                    accentColor = StrikeRed
                )
            }
        } else {
            items(records, key = { it.id }) { rec ->
                EsportsCard(accentColor = if (rec.placement == 1L) VictoryGreen else null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "${EsportsRecordType.safeValueOf(rec.recordType).label.uppercase()} · ${rec.mapName.uppercase()}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (rec.placement == 1L) VictoryGreen else IgniteOrange
                            )
                            Text(rec.eventName, style = MaterialTheme.typography.titleMedium, color = Color.White)
                            Text(
                                "#${rec.placement} Placement · ${rec.kills} Kills · ${rec.damage} Dmg",
                                style = MaterialTheme.typography.labelMedium,
                                color = ElectricBlue
                            )
                        }
                        IconButton(onClick = { onDeleteRecord(rec.id) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete record", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    if (rec.matchNotes.isNotBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(rec.matchNotes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SquadTab(
    team: List<TeamMember>,
    onAddMember: (String, PlayerRole, String, String) -> Unit,
    onDeleteMember: (String) -> Unit
) {
    var ign by remember { mutableStateOf("") }
    var role by remember { mutableStateOf(PlayerRole.RUSHER) }
    var device by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var expanded by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeader("Team Management", "Manage squad roles, devices & synergy notes", ElectricBlue)
        }
        item {
            EsportsCard(accentColor = ElectricBlue) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = ign,
                        onValueChange = { ign = it.take(30) },
                        label = { Text("Teammate IGN") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
                        OutlinedTextField(
                            value = role.label,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Squad Role") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
                            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                        )
                        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                            PlayerRole.entries.forEach { r ->
                                DropdownMenuItem(text = { Text(r.label) }, onClick = { role = r; expanded = false })
                            }
                        }
                    }
                    OutlinedTextField(
                        value = device,
                        onValueChange = { device = it.take(50) },
                        label = { Text("Device (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it.take(200) },
                        label = { Text("Callout / weapon notes") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            if (ign.isNotBlank()) {
                                onAddMember(ign, role, device, notes)
                                ign = ""
                                device = ""
                                notes = ""
                            }
                        },
                        enabled = ign.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                        modifier = Modifier.fillMaxWidth().height(50.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, tint = Color.Black)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("ADD TO ROSTER", color = Color.Black, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
        if (team.isEmpty()) {
            item {
                EmptyStatePanel(
                    icon = Icons.Default.Group,
                    title = "Roster Is Empty",
                    message = "Add your IGL, rushers, sniper, and support players to organize your competitive squad.",
                    accentColor = ElectricBlue
                )
            }
        } else {
            items(team, key = { it.id }) { m ->
                EsportsCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(m.ign, style = MaterialTheme.typography.titleMedium, color = Color.White)
                            Text(
                                "${PlayerRole.safeValueOf(m.role).label.uppercase()}${if (m.device.isNotBlank()) " · ${m.device}" else ""}",
                                style = MaterialTheme.typography.labelSmall,
                                color = ElectricBlue
                            )
                            if (m.notes.isNotBlank()) {
                                Text(m.notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        IconButton(onClick = { onDeleteMember(m.id) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Remove member", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GoalsTab(
    goals: List<CompetitiveGoal>,
    onAddGoal: (String, GoalCategory, Long, Long, String) -> Unit,
    onUpdateGoal: (CompetitiveGoal, Long, Boolean) -> Unit,
    onDeleteGoal: (String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(GoalCategory.AIM) }
    var targetStr by remember { mutableStateOf("100") }
    var unit by remember { mutableStateOf("pts") }
    var expanded by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeader("Competitive Goals", "Set measurable milestones for your climb", VictoryGreen)
        }
        item {
            EsportsCard(accentColor = VictoryGreen) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it.take(80) },
                        label = { Text("Goal (e.g. Reach 85% Flick Accuracy)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
                        OutlinedTextField(
                            value = category.label,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Category") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
                            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                        )
                        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                            GoalCategory.entries.forEach { c ->
                                DropdownMenuItem(text = { Text(c.label) }, onClick = { category = c; expanded = false })
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = targetStr,
                            onValueChange = { targetStr = it.filter { c -> c.isDigit() }.take(6) },
                            label = { Text("Target Value") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = unit,
                            onValueChange = { unit = it.take(20) },
                            label = { Text("Unit (%, kills, etc.)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Button(
                        onClick = {
                            if (title.isNotBlank()) {
                                onAddGoal(
                                    title,
                                    category,
                                    (targetStr.toLongOrNull() ?: 100L).coerceIn(1L, 100000L),
                                    0L,
                                    unit
                                )
                                title = ""
                            }
                        },
                        enabled = title.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = VictoryGreen),
                        modifier = Modifier.fillMaxWidth().height(50.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, tint = Color.Black)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("ADD GOAL", color = Color.Black, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
        if (goals.isEmpty()) {
            item {
                EmptyStatePanel(
                    icon = Icons.Default.Flag,
                    title = "No Competitive Goals Yet",
                    message = "Create your next rank, scrim, or aim milestone and track every step forward.",
                    accentColor = VictoryGreen
                )
            }
        } else {
            items(goals, key = { it.id }) { goal ->
                val progress = (goal.currentValue.toFloat() / goal.targetValue.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)
                EsportsCard(accentColor = if (goal.completed) VictoryGreen else IgniteOrange) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Checkbox(
                                checked = goal.completed,
                                onCheckedChange = { checked ->
                                    onUpdateGoal(goal, if (checked) goal.targetValue else goal.currentValue, checked)
                                },
                                colors = CheckboxDefaults.colors(checkedColor = VictoryGreen)
                            )
                            Column {
                                Text(goal.title, style = MaterialTheme.typography.titleMedium, color = Color.White)
                                Text(
                                    "${GoalCategory.safeValueOf(goal.category).label.uppercase()} · ${goal.currentValue}/${goal.targetValue} ${goal.unit}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (goal.completed) VictoryGreen else ElectricBlue
                                )
                            }
                        }
                        IconButton(onClick = { onDeleteGoal(goal.id) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete goal", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = if (goal.completed) VictoryGreen else IgniteOrange,
                        trackColor = DeepCarbon
                    )
                    if (!goal.completed) {
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedButton(
                            onClick = {
                                val step = (goal.targetValue / 10L).coerceAtLeast(1L)
                                val next = (goal.currentValue + step).coerceAtMost(goal.targetValue)
                                onUpdateGoal(goal, next, next >= goal.targetValue)
                            },
                            modifier = Modifier.height(48.dp)
                        ) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = VictoryGreen, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("+PROGRESS", color = VictoryGreen, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
    }
}
