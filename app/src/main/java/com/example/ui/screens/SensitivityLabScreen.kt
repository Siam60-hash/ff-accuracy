package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.SensitivityProfile
import com.example.ui.components.DisclaimerBanner
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.EsportsCard
import com.example.ui.components.SectionHeader
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.DeepCarbon
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.IgniteOrange
import com.example.ui.theme.StrikeRed
import kotlin.math.roundToInt

@Composable
fun SensitivityLabScreen(
    profiles: List<SensitivityProfile>,
    onSaveProfile: (
        id: String?,
        name: String,
        weaponFocus: String,
        general: Long,
        redDot: Long,
        scope2x: Long,
        scope4x: Long,
        sniper: Long,
        freeLook: Long,
        notes: String
    ) -> Unit,
    onDeleteProfile: (String) -> Unit
) {
    var editingId by remember { mutableStateOf<String?>(null) }
    var name by remember { mutableStateOf("") }
    var weaponFocus by remember { mutableStateOf("MP40 / M1887 / Desert Eagle") }
    var notes by remember { mutableStateOf("") }

    var general by remember { mutableFloatStateOf(165f) }
    var redDot by remember { mutableFloatStateOf(130f) }
    var scope2x by remember { mutableFloatStateOf(110f) }
    var scope4x by remember { mutableFloatStateOf(95f) }
    var sniper by remember { mutableFloatStateOf(65f) }
    var freeLook by remember { mutableFloatStateOf(100f) }

    var compareA by remember { mutableStateOf<SensitivityProfile?>(null) }
    var compareB by remember { mutableStateOf<SensitivityProfile?>(null) }

    fun loadIntoEditor(p: SensitivityProfile) {
        editingId = p.id
        name = p.name
        weaponFocus = p.weaponFocus
        notes = p.notes
        general = p.general.toFloat()
        redDot = p.redDot.toFloat()
        scope2x = p.scope2x.toFloat()
        scope4x = p.scope4x.toFloat()
        sniper = p.sniper.toFloat()
        freeLook = p.freeLook.toFloat()
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeader(
                title = "Sensitivity Lab",
                subtitle = "Tune, save & compare custom Free Fire sensitivity values (0–200)",
                accentColor = IgniteOrange
            )
        }

        item {
            DisclaimerBanner(
                "FF_PRO stores your personal reference profiles only. It never modifies Free Fire or changes in-game sensitivity automatically."
            )
        }

        // Editor Card
        item {
            EsportsCard(accentColor = IgniteOrange) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (editingId == null) "NEW PROFILE" else "EDITING PROFILE",
                            style = MaterialTheme.typography.titleMedium,
                            color = IgniteOrange
                        )
                        if (editingId != null) {
                            Text(
                                text = "RESET",
                                style = MaterialTheme.typography.labelSmall,
                                color = ElectricBlue,
                                modifier = Modifier.clickable {
                                    editingId = null
                                    name = ""
                                    notes = ""
                                }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it.take(40) },
                        label = { Text("Profile Name (e.g. Rush 90Hz)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("sens_name_input")
                    )
                    OutlinedTextField(
                        value = weaponFocus,
                        onValueChange = { weaponFocus = it.take(40) },
                        label = { Text("Weapon Focus") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    SensSlider("General", general, StrikeRed) { general = it }
                    SensSlider("Red Dot", redDot, IgniteOrange) { redDot = it }
                    SensSlider("2X Scope", scope2x, ElectricBlue) { scope2x = it }
                    SensSlider("4X Scope", scope4x, ElectricBlue) { scope4x = it }
                    SensSlider("Sniper Scope", sniper, IgniteOrange) { sniper = it }
                    SensSlider("Free Look", freeLook, StrikeRed) { freeLook = it }

                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it.take(300) },
                        label = { Text("DPI / Drag notes (optional)") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2
                    )

                    Button(
                        onClick = {
                            if (name.isNotBlank()) {
                                onSaveProfile(
                                    editingId,
                                    name,
                                    weaponFocus,
                                    general.roundToInt().toLong(),
                                    redDot.roundToInt().toLong(),
                                    scope2x.roundToInt().toLong(),
                                    scope4x.roundToInt().toLong(),
                                    sniper.roundToInt().toLong(),
                                    freeLook.roundToInt().toLong(),
                                    notes
                                )
                                editingId = null
                                name = ""
                                notes = ""
                            }
                        },
                        enabled = name.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = IgniteOrange),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("save_sens_button")
                    ) {
                        Icon(Icons.Default.Save, contentDescription = null, tint = Color.Black)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (editingId == null) "SAVE PROFILE" else "UPDATE PROFILE",
                            color = Color.Black,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }

        // Side-by-Side Profile Comparison
        if (compareA != null && compareB != null) {
            item {
                val a = compareA!!
                val b = compareB!!
                EsportsCard(accentColor = ElectricBlue) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Default.CompareArrows, contentDescription = "Compare", tint = ElectricBlue)
                            Text("COMPARING PROFILES", style = MaterialTheme.typography.titleMedium, color = ElectricBlue)
                        }
                        Text(
                            text = "CLEAR",
                            style = MaterialTheme.typography.labelSmall,
                            color = StrikeRed,
                            modifier = Modifier.clickable {
                                compareA = null
                                compareB = null
                            }
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("A: ${a.name}", style = MaterialTheme.typography.labelSmall, color = StrikeRed)
                        Text("B: ${b.name}", style = MaterialTheme.typography.labelSmall, color = ElectricBlue)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    CompareBarRow("General", a.general, b.general)
                    CompareBarRow("Red Dot", a.redDot, b.redDot)
                    CompareBarRow("2X Scope", a.scope2x, b.scope2x)
                    CompareBarRow("4X Scope", a.scope4x, b.scope4x)
                    CompareBarRow("Sniper", a.sniper, b.sniper)
                    CompareBarRow("Free Look", a.freeLook, b.freeLook)
                }
            }
        }

        // Saved Profiles
        item {
            SectionHeader("Saved Profiles", "Tap two profiles with Compare to inspect deltas", ElectricBlue)
        }
        if (profiles.isEmpty()) {
            item {
                EmptyStatePanel(
                    icon = Icons.Default.Tune,
                    title = "No Sensitivity Profiles Yet",
                    message = "Dial in your sliders above and save your first custom profile to compare configurations side by side.",
                    accentColor = IgniteOrange
                )
            }
        } else {
            items(profiles, key = { it.id }) { profile ->
                val isA = compareA?.id == profile.id
                val isB = compareB?.id == profile.id
                EsportsCard(
                    accentColor = when {
                        isA -> StrikeRed
                        isB -> ElectricBlue
                        else -> null
                    },
                    onClick = { loadIntoEditor(profile) }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(profile.name, style = MaterialTheme.typography.titleMedium, color = Color.White)
                            if (profile.weaponFocus.isNotBlank()) {
                                Text(profile.weaponFocus, style = MaterialTheme.typography.bodySmall, color = IgniteOrange)
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = when {
                                    isA -> StrikeRed.copy(alpha = 0.25f)
                                    isB -> ElectricBlue.copy(alpha = 0.25f)
                                    else -> DeepCarbon
                                },
                                border = BorderStroke(
                                    1.dp,
                                    when {
                                        isA -> StrikeRed
                                        isB -> ElectricBlue
                                        else -> BorderHairline
                                    }
                                ),
                                modifier = Modifier
                                    .clickable {
                                        when {
                                            isA -> compareA = null
                                            isB -> compareB = null
                                            compareA == null -> compareA = profile
                                            else -> compareB = profile
                                        }
                                    }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = when {
                                        isA -> "CMP A"
                                        isB -> "CMP B"
                                        else -> "COMPARE"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White
                                )
                            }
                            IconButton(onClick = { onDeleteProfile(profile.id) }) {
                                Icon(
                                    Icons.Default.Delete,
                                    contentDescription = "Delete profile",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        MiniSensBadge("GEN", profile.general)
                        MiniSensBadge("RD", profile.redDot)
                        MiniSensBadge("2X", profile.scope2x)
                        MiniSensBadge("4X", profile.scope4x)
                        MiniSensBadge("AWM", profile.sniper)
                        MiniSensBadge("FL", profile.freeLook)
                    }
                    if (profile.notes.isNotBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(profile.notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun SensSlider(label: String, value: Float, color: Color, onChange: (Float) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
            Text(
                "${value.roundToInt()}",
                style = MaterialTheme.typography.labelMedium,
                color = color,
                fontWeight = FontWeight.Bold
            )
        }
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = 0f..200f,
            colors = SliderDefaults.colors(
                thumbColor = color,
                activeTrackColor = color,
                inactiveTrackColor = BorderHairline
            )
        )
    }
}

@Composable
private fun MiniSensBadge(label: String, value: Long) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text("$value", style = MaterialTheme.typography.labelMedium, color = ElectricBlue)
    }
}

@Composable
private fun CompareBarRow(label: String, a: Long, b: Long) {
    val delta = b - a
    val deltaStr = if (delta >= 0) "+$delta" else "$delta"
    Column(modifier = Modifier.padding(vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = Color.White)
            Text(
                "$a vs $b ($deltaStr)",
                style = MaterialTheme.typography.labelSmall,
                color = if (delta == 0L) MaterialTheme.colorScheme.onSurfaceVariant else IgniteOrange
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(DeepCarbon)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth((a / 200f).coerceIn(0f, 1f))
                    .height(6.dp)
                    .background(StrikeRed)
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(DeepCarbon)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth((b / 200f).coerceIn(0f, 1f))
                    .height(6.dp)
                    .background(ElectricBlue)
            )
        }
    }
}
