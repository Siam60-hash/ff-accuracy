package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DashboardCustomize
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Save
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.FingerMode
import com.example.data.HudControlItem
import com.example.data.HudLayout
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.EsportsCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.SegmentedPillRow
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.DeepCarbon
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.IgniteOrange
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.StrikeRed
import kotlin.math.roundToInt

private fun presetControlsFor(mode: FingerMode): List<HudControlItem> = when (mode) {
    FingerMode.TWO_FINGER -> listOf(
        HudControlItem("fire", "FIRE", 0.84f, 0.72f, 1.35f),
        HudControlItem("scope", "ADS", 0.90f, 0.44f, 1.0f),
        HudControlItem("jump", "JMP", 0.90f, 0.58f, 0.95f),
        HudControlItem("crouch", "CRC", 0.76f, 0.84f, 0.95f),
        HudControlItem("gloo", "GLO", 0.22f, 0.58f, 1.05f),
        HudControlItem("reload", "RLD", 0.72f, 0.28f, 0.9f),
        HudControlItem("move", "JOY", 0.16f, 0.74f, 1.25f)
    )
    FingerMode.THREE_FINGER -> listOf(
        HudControlItem("fire", "FIRE", 0.16f, 0.22f, 1.3f),
        HudControlItem("scope", "ADS", 0.88f, 0.48f, 1.05f),
        HudControlItem("jump", "JMP", 0.88f, 0.66f, 1.0f),
        HudControlItem("crouch", "CRC", 0.76f, 0.80f, 1.0f),
        HudControlItem("gloo", "GLO", 0.24f, 0.44f, 1.15f),
        HudControlItem("fire2", "DRG", 0.80f, 0.70f, 1.1f),
        HudControlItem("move", "JOY", 0.16f, 0.74f, 1.2f)
    )
    FingerMode.FOUR_FINGER -> listOf(
        HudControlItem("fire", "L-FR", 0.16f, 0.22f, 1.25f),
        HudControlItem("scope", "ADS", 0.84f, 0.22f, 1.1f),
        HudControlItem("jump", "JMP", 0.90f, 0.44f, 1.05f),
        HudControlItem("crouch", "CRC", 0.78f, 0.38f, 1.0f),
        HudControlItem("gloo", "GLO", 0.26f, 0.36f, 1.2f),
        HudControlItem("fire2", "DRG", 0.84f, 0.72f, 1.1f),
        HudControlItem("reload", "RLD", 0.70f, 0.22f, 0.9f),
        HudControlItem("move", "JOY", 0.16f, 0.76f, 1.2f)
    )
}

@Composable
fun HudBuilderScreen(
    layouts: List<HudLayout>,
    onSaveLayout: (String?, String, FingerMode, String, List<HudControlItem>) -> Unit,
    onDeleteLayout: (String) -> Unit
) {
    var editingId by remember { mutableStateOf<String?>(null) }
    var fingerIdx by remember { mutableIntStateOf(2) } // Default 4-finger
    var layoutName by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var selectedControlId by remember { mutableStateOf<String?>("fire") }

    val controls = remember {
        mutableStateListOf<HudControlItem>().apply {
            addAll(presetControlsFor(FingerMode.FOUR_FINGER))
        }
    }

    val activeMode = FingerMode.entries[fingerIdx]
    val selectedControl = controls.firstOrNull { it.id == selectedControlId }

    fun applyPreset(mode: FingerMode) {
        controls.clear()
        controls.addAll(presetControlsFor(mode))
        selectedControlId = controls.firstOrNull()?.id
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeader(
                title = "HUD Builder",
                subtitle = "Drag buttons on the phone deck to plan your claw layout",
                accentColor = ElectricBlue
            )
        }

        item {
            SegmentedPillRow(
                options = FingerMode.entries.map { it.label },
                selectedIndex = fingerIdx,
                onSelect = {
                    fingerIdx = it
                    applyPreset(FingerMode.entries[it])
                },
                accentColor = ElectricBlue,
                tagPrefix = "hud_finger"
            )
        }

        // Interactive Landscape HUD Canvas
        item {
            val density = LocalDensity.current
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .testTag("hud_canvas"),
                shape = RoundedCornerShape(16.dp),
                color = ObsidianBlack,
                border = BorderStroke(1.5.dp, ElectricBlue.copy(alpha = 0.5f))
            ) {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val widthPx = with(density) { maxWidth.toPx() }
                    val heightPx = with(density) { maxHeight.toPx() }

                    // Crosshair center guide
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(StrikeRed.copy(alpha = 0.35f))
                    )
                    Text(
                        text = "${activeMode.label.uppercase()} PREVIEW · DRAG CONTROLS",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 6.dp)
                    )

                    controls.forEachIndexed { idx, ctrl ->
                        val isSelected = ctrl.id == selectedControlId
                        val sizeDp = (38f * ctrl.scale).dp
                        val sizePx = with(density) { sizeDp.toPx() }
                        val btnColor = when (ctrl.id) {
                            "fire", "fire2" -> StrikeRed
                            "gloo" -> ElectricBlue
                            "scope" -> IgniteOrange
                            else -> Color(0xFF475569)
                        }
                        Box(
                            modifier = Modifier
                                .offset {
                                    IntOffset(
                                        x = ((ctrl.x * widthPx) - sizePx / 2f).roundToInt(),
                                        y = ((ctrl.y * heightPx) - sizePx / 2f).roundToInt()
                                    )
                                }
                                .size(sizeDp)
                                .clip(CircleShape)
                                .background(btnColor.copy(alpha = if (isSelected) 0.92f else 0.62f))
                                .clickable { selectedControlId = ctrl.id }
                                .pointerInput(ctrl.id, widthPx, heightPx) {
                                    detectDragGestures(
                                        onDragStart = { selectedControlId = ctrl.id }
                                    ) { change, dragAmount ->
                                        change.consume()
                                        val current = controls.getOrNull(idx) ?: return@detectDragGestures
                                        val nx = (current.x + dragAmount.x / widthPx).coerceIn(0.08f, 0.92f)
                                        val ny = (current.y + dragAmount.y / heightPx).coerceIn(0.12f, 0.88f)
                                        controls[idx] = current.copy(x = nx, y = ny)
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = ctrl.label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }

        // Control Scale Adjuster
        if (selectedControl != null) {
            item {
                EsportsCard(contentPadding = PaddingValues(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "SELECTED: ${selectedControl.label}",
                            style = MaterialTheme.typography.labelMedium,
                            color = ElectricBlue
                        )
                        Text(
                            text = "SIZE ${(selectedControl.scale * 100).roundToInt()}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = IgniteOrange
                        )
                    }
                    Slider(
                        value = selectedControl.scale,
                        onValueChange = { newScale ->
                            val idx = controls.indexOfFirst { it.id == selectedControl.id }
                            if (idx >= 0) controls[idx] = controls[idx].copy(scale = newScale)
                        },
                        valueRange = 0.7f..1.6f,
                        colors = SliderDefaults.colors(
                            thumbColor = ElectricBlue,
                            activeTrackColor = ElectricBlue,
                            inactiveTrackColor = BorderHairline
                        )
                    )
                }
            }
        }

        // Save Configuration Card
        item {
            EsportsCard(accentColor = ElectricBlue) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = layoutName,
                        onValueChange = { layoutName = it.take(40) },
                        label = { Text("HUD Config Name (e.g. Tournament 4F)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("hud_name_input")
                    )
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it.take(400) },
                        label = { Text("Layout Notes (fire button %, transparency, grip)") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2
                    )
                    Button(
                        onClick = {
                            if (layoutName.isNotBlank()) {
                                onSaveLayout(editingId, layoutName, activeMode, notes, controls.toList())
                                editingId = null
                                layoutName = ""
                                notes = ""
                            }
                        },
                        enabled = layoutName.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("save_hud_button")
                    ) {
                        Icon(Icons.Default.Save, contentDescription = null, tint = Color.Black)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (editingId == null) "SAVE HUD LAYOUT" else "UPDATE HUD LAYOUT",
                            color = Color.Black,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }

        item {
            SectionHeader("Saved Configurations", "Tap a layout to load it onto the canvas", StrikeRed)
        }
        if (layouts.isEmpty()) {
            item {
                EmptyStatePanel(
                    icon = Icons.Default.DashboardCustomize,
                    title = "No Saved HUD Layouts",
                    message = "Pick 2, 3, or 4-finger mode, drag buttons into position, add grip notes, and save.",
                    accentColor = ElectricBlue
                )
            }
        } else {
            items(layouts, key = { it.id }) { layout ->
                EsportsCard(
                    onClick = {
                        editingId = layout.id
                        layoutName = layout.name
                        notes = layout.notes
                        val mode = FingerMode.safeValueOf(layout.fingerMode)
                        fingerIdx = FingerMode.entries.indexOf(mode).coerceAtLeast(0)
                        val loaded = layout.parsedControls()
                        if (loaded.isNotEmpty()) {
                            controls.clear()
                            controls.addAll(loaded)
                            selectedControlId = loaded.first().id
                        }
                    }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(layout.name, style = MaterialTheme.typography.titleMedium, color = Color.White)
                            Text(
                                "${FingerMode.safeValueOf(layout.fingerMode).label} · ${layout.parsedControls().size} controls",
                                style = MaterialTheme.typography.bodySmall,
                                color = ElectricBlue
                            )
                        }
                        IconButton(onClick = { onDeleteLayout(layout.id) }) {
                            Icon(
                                Icons.Default.Delete,
                                contentDescription = "Delete HUD layout",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    if (layout.notes.isNotBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(layout.notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}
