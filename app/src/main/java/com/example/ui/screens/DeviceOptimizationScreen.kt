package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Thermostat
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.DeviceLog
import com.example.data.FpsStability
import com.example.data.FpsTarget
import com.example.data.GraphicsSetting
import com.example.data.PlayerProfile
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.EsportsCard
import com.example.ui.components.SectionHeader
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.DeepCarbon
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.IgniteOrange
import com.example.ui.theme.StrikeRed
import com.example.ui.theme.VictoryGreen
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val fpsChecklist = listOf(
    "fps_bg" to "Clear background apps before launching Free Fire",
    "fps_game_mode" to "Enable device Game Mode / Performance Mode",
    "fps_charge" to "Avoid charging while playing to cut thermal throttling",
    "fps_storage" to "Keep at least 15% free storage space",
    "fps_brightness" to "Set manual 65–75% brightness to reduce heat"
)

private val touchChecklist = listOf(
    "touch_clean" to "Wipe screen & dry hands / use finger sleeves",
    "touch_screen_prot" to "Check screen protector thickness for drag drag-lag",
    "touch_refresh" to "Force display refresh rate to highest Hz (90/120Hz)",
    "touch_gestures" to "Disable 3-finger screenshot gesture during scrims"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeviceOptimizationScreen(
    profile: PlayerProfile?,
    logs: List<DeviceLog>,
    onSaveDeviceProfile: (String, Long, Long, GraphicsSetting, FpsTarget, List<String>) -> Unit,
    onAddLog: (String, Long, FpsStability, Boolean, Long) -> Unit,
    onDeleteLog: (String) -> Unit
) {
    var deviceName by remember(profile?.deviceName) { mutableStateOf(profile?.deviceName ?: "") }
    var ramStr by remember(profile?.deviceRamGb) { mutableStateOf((profile?.deviceRamGb ?: 6L).toString()) }
    var refreshStr by remember(profile?.deviceRefreshHz) { mutableStateOf((profile?.deviceRefreshHz ?: 90L).toString()) }
    var graphics by remember(profile?.deviceGraphics) { mutableStateOf(GraphicsSetting.safeValueOf(profile?.deviceGraphics ?: "SMOOTH")) }
    var fpsTarget by remember(profile?.deviceFpsTarget) { mutableStateOf(FpsTarget.safeValueOf(profile?.deviceFpsTarget ?: "HIGH_FPS")) }

    val checkedIds = remember { mutableStateListOf<String>() }
    LaunchedEffect(profile?.deviceCheckState) {
        checkedIds.clear()
        checkedIds.addAll(profile?.deviceCheckState.orEmpty())
    }

    val ramGb = ramStr.toLongOrNull() ?: 6L
    val refreshHz = refreshStr.toLongOrNull() ?: 90L

    // Hardware-derived recommendation (transparent rule-based, not fake!)
    val recommendedGraphics = when {
        ramGb <= 4L -> "SMOOTH + HIGH FPS (prioritize locked frame times)"
        ramGb <= 6L && refreshHz <= 90L -> "SMOOTH or STANDARD + HIGH FPS (minimal drops in final zone)"
        else -> "STANDARD or ULTRA + HIGH FPS (avoid Max shadows in scrims)"
    }
    val trainingAdjustment = when {
        refreshHz >= 120L -> "120Hz display: fine-tune Red Dot slightly lower (-5 to -10) for steadier micro-drags."
        refreshHz >= 90L -> "90Hz display: balanced drag speed; log heating whenever playing >45m."
        else -> "60Hz display: focus on pre-aim & crosshair placement over extreme flick speed."
    }

    // Heating / FPS log inputs
    var logNote by remember { mutableStateOf("") }
    var tempStr by remember { mutableStateOf("39") }
    var battStr by remember { mutableStateOf("12") }
    var stability by remember { mutableStateOf(FpsStability.LOCKED) }
    var stabilityExpanded by remember { mutableStateOf(false) }
    var touchLag by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeader(
                title = "Device Optimization",
                subtitle = "Hardware profile, FPS/touch checklists & thermal logs",
                accentColor = IgniteOrange
            )
        }

        // Device Profile Card
        item {
            EsportsCard(accentColor = ElectricBlue) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("DEVICE PROFILE", style = MaterialTheme.typography.titleMedium, color = ElectricBlue)
                    OutlinedTextField(
                        value = deviceName,
                        onValueChange = { deviceName = it.take(60) },
                        label = { Text("Phone / Tablet Model") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = ramStr,
                            onValueChange = { ramStr = it.filter { c -> c.isDigit() }.take(2) },
                            label = { Text("RAM (GB)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = refreshStr,
                            onValueChange = { refreshStr = it.filter { c -> c.isDigit() }.take(3) },
                            label = { Text("Refresh (Hz)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = DeepCarbon,
                        border = BorderStroke(1.dp, VictoryGreen.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("RECOMMENDED SETTINGS", style = MaterialTheme.typography.labelSmall, color = VictoryGreen)
                            Text(recommendedGraphics, style = MaterialTheme.typography.bodySmall, color = Color.White)
                            Text(trainingAdjustment, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }

                    Button(
                        onClick = {
                            onSaveDeviceProfile(
                                deviceName,
                                ramGb.coerceIn(1L, 32L),
                                refreshHz.coerceIn(30L, 240L),
                                graphics,
                                fpsTarget,
                                checkedIds.toList()
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("save_device_button")
                    ) {
                        Icon(Icons.Default.Save, contentDescription = null, tint = Color.Black)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("SAVE DEVICE & CHECKLIST", color = Color.Black, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        // FPS Troubleshooting Checklist
        item {
            EsportsCard(accentColor = IgniteOrange) {
                Text("FPS TROUBLESHOOTING CHECKLIST", style = MaterialTheme.typography.titleMedium, color = IgniteOrange)
                Spacer(modifier = Modifier.height(6.dp))
                fpsChecklist.forEach { (id, label) ->
                    val checked = id in checkedIds
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (checked) checkedIds.remove(id) else checkedIds.add(id)
                            }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = checked,
                            onCheckedChange = { if (it) { if (id !in checkedIds) checkedIds.add(id) } else checkedIds.remove(id) },
                            colors = CheckboxDefaults.colors(checkedColor = IgniteOrange)
                        )
                        Text(label, style = MaterialTheme.typography.bodyMedium, color = Color.White)
                    }
                }
            }
        }

        // Touch Responsiveness Checklist
        item {
            EsportsCard(accentColor = ElectricBlue) {
                Text("TOUCH RESPONSIVENESS CHECKLIST", style = MaterialTheme.typography.titleMedium, color = ElectricBlue)
                Spacer(modifier = Modifier.height(6.dp))
                touchChecklist.forEach { (id, label) ->
                    val checked = id in checkedIds
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (checked) checkedIds.remove(id) else checkedIds.add(id)
                            }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = checked,
                            onCheckedChange = { if (it) { if (id !in checkedIds) checkedIds.add(id) } else checkedIds.remove(id) },
                            colors = CheckboxDefaults.colors(checkedColor = ElectricBlue)
                        )
                        Text(label, style = MaterialTheme.typography.bodyMedium, color = Color.White)
                    }
                }
            }
        }

        // Heating & Performance Logger
        item {
            EsportsCard(accentColor = StrikeRed) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("LOG HEATING & PERFORMANCE", style = MaterialTheme.typography.titleMedium, color = StrikeRed)
                    OutlinedTextField(
                        value = logNote,
                        onValueChange = { logNote = it.take(200) },
                        label = { Text("Session note (e.g. 6 scrim matches, Purgatory final)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = tempStr,
                            onValueChange = { tempStr = it.filter { c -> c.isDigit() }.take(2) },
                            label = { Text("Peak Temp °C") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = battStr,
                            onValueChange = { battStr = it.filter { c -> c.isDigit() }.take(3) },
                            label = { Text("Battery Drop %") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    ExposedDropdownMenuBox(expanded = stabilityExpanded, onExpandedChange = { stabilityExpanded = it }) {
                        OutlinedTextField(
                            value = stability.label,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("FPS Stability") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(stabilityExpanded) },
                            modifier = Modifier
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth()
                        )
                        ExposedDropdownMenu(expanded = stabilityExpanded, onDismissRequest = { stabilityExpanded = false }) {
                            FpsStability.entries.forEach { st ->
                                DropdownMenuItem(
                                    text = { Text(st.label) },
                                    onClick = {
                                        stability = st
                                        stabilityExpanded = false
                                    }
                                )
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Touch lag / ghost taps occurred?", style = MaterialTheme.typography.bodyMedium, color = Color.White)
                        Switch(checked = touchLag, onCheckedChange = { touchLag = it })
                    }
                    Button(
                        onClick = {
                            if (logNote.isNotBlank()) {
                                onAddLog(
                                    logNote,
                                    (tempStr.toLongOrNull() ?: 39L).coerceIn(15L, 80L),
                                    stability,
                                    touchLag,
                                    (battStr.toLongOrNull() ?: 10L).coerceIn(0L, 100L)
                                )
                                logNote = ""
                            }
                        },
                        enabled = logNote.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = StrikeRed),
                        modifier = Modifier.fillMaxWidth().height(50.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("LOG THERMAL DATA", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        // Historical Logs
        item {
            SectionHeader("Thermal & FPS Logs", "Track throttling trends over time", StrikeRed)
        }
        if (logs.isEmpty()) {
            item {
                EmptyStatePanel(
                    icon = Icons.Default.Memory,
                    title = "No Device Logs Yet",
                    message = "Record temperatures, FPS drops, and touch lag after intense scrims to catch thermal throttling.",
                    accentColor = IgniteOrange
                )
            }
        } else {
            items(logs, key = { it.id }) { log ->
                val tempColor = when {
                    log.tempCelsius >= 43L -> StrikeRed
                    log.tempCelsius >= 39L -> IgniteOrange
                    else -> VictoryGreen
                }
                val dateStr = if (log.createdAtMs > 0L) {
                    SimpleDateFormat("MMM d · HH:mm", Locale.getDefault()).format(Date(log.createdAtMs))
                } else "Just now"
                EsportsCard(contentPadding = PaddingValues(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(log.sessionNote, style = MaterialTheme.typography.titleMedium, color = Color.White)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Thermostat, contentDescription = null, tint = tempColor, modifier = Modifier.size(14.dp))
                                Text("${log.tempCelsius}°C", style = MaterialTheme.typography.labelSmall, color = tempColor)
                                Text("· ${FpsStability.safeValueOf(log.fpsStability).label}", style = MaterialTheme.typography.labelSmall, color = ElectricBlue)
                                Text("· -${log.batteryDropPct}% batt", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(
                                "$dateStr${if (log.touchLag) " · TOUCH LAG" else ""}",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (log.touchLag) StrikeRed else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { onDeleteLog(log.id) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete log", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}
