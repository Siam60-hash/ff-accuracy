package com.example.ui.screens

import android.os.SystemClock
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Stop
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DifficultyLevel
import com.example.data.TrainingMode
import com.example.data.TrainingSession
import com.example.ui.components.EsportsCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.SegmentedPillRow
import com.example.ui.components.StatTile
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.DeepCarbon
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.IgniteOrange
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.StrikeRed
import com.example.ui.theme.VictoryGreen
import kotlinx.coroutines.delay
import kotlin.math.hypot
import kotlin.random.Random

private enum class ArenaPhase { IDLE, PLAYING, FINISHED }
private enum class ReactionPhase { WAIT, GO, TOO_EARLY }

@Composable
fun AimArenaScreen(
    sessions: List<TrainingSession>,
    onSaveSession: (
        mode: TrainingMode,
        drillName: String,
        difficulty: DifficultyLevel,
        score: Long,
        accuracyPct: Long,
        avgReactionMs: Long,
        hits: Long,
        misses: Long,
        durationSec: Long
    ) -> Unit
) {
    val arenaModes = listOf(
        TrainingMode.FLICK,
        TrainingMode.MOVING,
        TrainingMode.REACTION,
        TrainingMode.PRECISION
    )
    var selectedModeIdx by remember { mutableIntStateOf(0) }
    var selectedDiffIdx by remember { mutableIntStateOf(1) } // Default PRO

    val activeMode = arenaModes[selectedModeIdx]
    val activeDiff = DifficultyLevel.entries[selectedDiffIdx]

    var phase by remember { mutableStateOf(ArenaPhase.IDLE) }
    var score by remember { mutableLongStateOf(0L) }
    var hits by remember { mutableLongStateOf(0L) }
    var misses by remember { mutableLongStateOf(0L) }
    var timeLeftSec by remember { mutableIntStateOf(20) }
    var sessionStartMs by remember { mutableLongStateOf(0L) }
    var lastTapFeedback by remember { mutableStateOf<Pair<Offset, Boolean>?>(null) }

    val reactionSamples = remember { mutableStateListOf<Long>() }

    // Target state (normalized 0..1)
    var targetX by remember { mutableFloatStateOf(0.5f) }
    var targetY by remember { mutableFloatStateOf(0.5f) }
    var targetVx by remember { mutableFloatStateOf(0.32f) }
    var targetVy by remember { mutableFloatStateOf(0.18f) }
    var targetSpawnMs by remember { mutableLongStateOf(0L) }

    // Reaction Test state
    var reactionPhase by remember { mutableStateOf(ReactionPhase.WAIT) }
    var reactionRound by remember { mutableIntStateOf(0) }
    var reactionGoMs by remember { mutableLongStateOf(0L) }

    val targetRadiusDp = when (activeMode) {
        TrainingMode.PRECISION -> when (activeDiff) {
            DifficultyLevel.ROOKIE -> 20.dp
            DifficultyLevel.PRO -> 15.dp
            DifficultyLevel.ESPORTS -> 11.dp
        }
        TrainingMode.MOVING -> when (activeDiff) {
            DifficultyLevel.ROOKIE -> 26.dp
            DifficultyLevel.PRO -> 21.dp
            DifficultyLevel.ESPORTS -> 16.dp
        }
        else -> when (activeDiff) {
            DifficultyLevel.ROOKIE -> 30.dp
            DifficultyLevel.PRO -> 23.dp
            DifficultyLevel.ESPORTS -> 17.dp
        }
    }

    val diffMultiplier = when (activeDiff) {
        DifficultyLevel.ROOKIE -> 1.0f
        DifficultyLevel.PRO -> 1.45f
        DifficultyLevel.ESPORTS -> 1.95f
    }

    fun spawnTarget() {
        targetX = 0.14f + Random.nextFloat() * 0.72f
        targetY = 0.16f + Random.nextFloat() * 0.68f
        val speed = when (activeDiff) {
            DifficultyLevel.ROOKIE -> 0.25f
            DifficultyLevel.PRO -> 0.44f
            DifficultyLevel.ESPORTS -> 0.66f
        }
        targetVx = if (Random.nextBoolean()) speed else -speed
        targetVy = (Random.nextFloat() - 0.5f) * speed * 1.1f
        targetSpawnMs = SystemClock.elapsedRealtime()
    }

    fun finishRun() {
        if (phase != ArenaPhase.PLAYING) return
        phase = ArenaPhase.FINISHED
        val total = hits + misses
        val acc = if (total > 0L) ((hits * 100L) / total).coerceIn(0L, 100L) else 0L
        val avgRx = if (reactionSamples.isNotEmpty()) reactionSamples.average().toLong() else 0L
        val elapsedSec = ((SystemClock.elapsedRealtime() - sessionStartMs) / 1000L).coerceAtLeast(1L)
        onSaveSession(
            activeMode,
            "${activeMode.label} (${activeDiff.label})",
            activeDiff,
            score,
            acc,
            avgRx,
            hits,
            misses,
            elapsedSec
        )
    }

    fun startRun() {
        score = 0L
        hits = 0L
        misses = 0L
        reactionSamples.clear()
        lastTapFeedback = null
        sessionStartMs = SystemClock.elapsedRealtime()
        timeLeftSec = 20
        reactionRound = 0
        reactionPhase = ReactionPhase.WAIT
        spawnTarget()
        phase = ArenaPhase.PLAYING
    }

    // Countdown timer for target-based modes
    LaunchedEffect(phase, activeMode) {
        if (phase == ArenaPhase.PLAYING && activeMode != TrainingMode.REACTION) {
            while (timeLeftSec > 0 && phase == ArenaPhase.PLAYING) {
                delay(1000L)
                timeLeftSec--
            }
            if (timeLeftSec == 0 && phase == ArenaPhase.PLAYING) {
                finishRun()
            }
        }
    }

    // Auto-expire flicker targets on PRO/ESPORTS for Flick mode
    LaunchedEffect(phase, activeMode, targetSpawnMs, activeDiff) {
        if (phase == ArenaPhase.PLAYING && activeMode == TrainingMode.FLICK) {
            val timeoutMs = when (activeDiff) {
                DifficultyLevel.ROOKIE -> 2600L
                DifficultyLevel.PRO -> 1650L
                DifficultyLevel.ESPORTS -> 1050L
            }
            delay(timeoutMs)
            if (phase == ArenaPhase.PLAYING) {
                misses++
                spawnTarget()
            }
        }
    }

    // Continuous smooth motion for Moving Target mode
    LaunchedEffect(phase, activeMode) {
        if (phase == ArenaPhase.PLAYING && activeMode == TrainingMode.MOVING) {
            var lastNanos = 0L
            while (phase == ArenaPhase.PLAYING) {
                withFrameNanos { now ->
                    if (lastNanos != 0L) {
                        val dt = ((now - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                        var nx = targetX + targetVx * dt
                        var ny = targetY + targetVy * dt
                        if (nx < 0.12f) {
                            nx = 0.12f
                            targetVx = -targetVx
                        } else if (nx > 0.88f) {
                            nx = 0.88f
                            targetVx = -targetVx
                        }
                        if (ny < 0.14f) {
                            ny = 0.14f
                            targetVy = -targetVy
                        } else if (ny > 0.86f) {
                            ny = 0.86f
                            targetVy = -targetVy
                        }
                        targetX = nx
                        targetY = ny
                    }
                    lastNanos = now
                }
            }
        }
    }

    // Reaction Test random trigger
    LaunchedEffect(phase, activeMode, reactionRound, reactionPhase) {
        if (phase == ArenaPhase.PLAYING && activeMode == TrainingMode.REACTION && reactionPhase == ReactionPhase.WAIT) {
            val waitMs = 1100L + Random.nextLong(2200L)
            delay(waitMs)
            if (phase == ArenaPhase.PLAYING && reactionPhase == ReactionPhase.WAIT) {
                reactionPhase = ReactionPhase.GO
                reactionGoMs = SystemClock.elapsedRealtime()
            }
        }
    }

    // Clear tap marker feedback
    LaunchedEffect(lastTapFeedback) {
        if (lastTapFeedback != null) {
            delay(260L)
            lastTapFeedback = null
        }
    }

    // Real Personal Best for currently selected mode
    val bestForMode = remember(sessions, activeMode) {
        val matching = sessions.filter { it.mode == activeMode.name }
        if (activeMode == TrainingMode.REACTION) {
            matching.filter { it.avgReactionMs > 0L }.minByOrNull { it.avgReactionMs }
        } else {
            matching.maxByOrNull { it.score }
        }
    }

    val liveAcc = if (hits + misses > 0L) ((hits * 100L) / (hits + misses)) else 0L
    val liveAvgRx = if (reactionSamples.isNotEmpty()) reactionSamples.average().toLong() else 0L

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeader(
                title = "Aim Training Arena",
                subtitle = "Live interactive drills · Real reaction & accuracy tracking",
                accentColor = StrikeRed
            )
        }

        item {
            SegmentedPillRow(
                options = listOf("Flick", "Moving", "React", "Precis."),
                selectedIndex = selectedModeIdx,
                onSelect = {
                    if (phase == ArenaPhase.PLAYING) phase = ArenaPhase.IDLE
                    selectedModeIdx = it
                    phase = ArenaPhase.IDLE
                },
                accentColor = StrikeRed,
                tagPrefix = "arena_mode"
            )
        }

        item {
            SegmentedPillRow(
                options = DifficultyLevel.entries.map { it.label },
                selectedIndex = selectedDiffIdx,
                onSelect = {
                    if (phase != ArenaPhase.PLAYING) selectedDiffIdx = it
                },
                accentColor = IgniteOrange,
                tagPrefix = "arena_diff"
            )
        }

        // Live Telemetry Strip
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatTile(
                    label = if (activeMode == TrainingMode.REACTION) "Round" else "Time",
                    value = if (activeMode == TrainingMode.REACTION) "$reactionRound/5" else "${timeLeftSec}s",
                    accentColor = IgniteOrange,
                    modifier = Modifier.weight(1f)
                )
                StatTile(
                    label = "Score",
                    value = "$score",
                    accentColor = StrikeRed,
                    modifier = Modifier.weight(1f)
                )
                StatTile(
                    label = "Acc",
                    value = "$liveAcc%",
                    accentColor = ElectricBlue,
                    modifier = Modifier.weight(1f)
                )
                StatTile(
                    label = "React",
                    value = if (liveAvgRx > 0L) "${liveAvgRx}ms" else "--",
                    accentColor = VictoryGreen,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Interactive Canvas Arena
        item {
            val density = LocalDensity.current
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(320.dp)
                    .testTag("aim_arena_canvas"),
                shape = RoundedCornerShape(18.dp),
                color = ObsidianBlack,
                border = BorderStroke(
                    1.5.dp,
                    when {
                        phase == ArenaPhase.PLAYING && activeMode == TrainingMode.REACTION && reactionPhase == ReactionPhase.GO -> VictoryGreen
                        phase == ArenaPhase.PLAYING -> StrikeRed.copy(alpha = 0.75f)
                        else -> BorderHairline
                    }
                )
            ) {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val radiusPx = with(density) { targetRadiusDp.toPx() }
                    val hitTolerancePx = radiusPx * 1.45f

                    if (phase == ArenaPhase.PLAYING && activeMode == TrainingMode.REACTION) {
                        val bgColor = when (reactionPhase) {
                            ReactionPhase.WAIT -> StrikeRed.copy(alpha = 0.25f)
                            ReactionPhase.GO -> VictoryGreen.copy(alpha = 0.30f)
                            ReactionPhase.TOO_EARLY -> IgniteOrange.copy(alpha = 0.28f)
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(bgColor)
                                .pointerInput(reactionPhase, reactionRound) {
                                    detectTapGestures {
                                        when (reactionPhase) {
                                            ReactionPhase.WAIT -> {
                                                misses++
                                                reactionPhase = ReactionPhase.TOO_EARLY
                                            }
                                            ReactionPhase.TOO_EARLY -> {
                                                reactionPhase = ReactionPhase.WAIT
                                            }
                                            ReactionPhase.GO -> {
                                                val rx = (SystemClock.elapsedRealtime() - reactionGoMs).coerceAtLeast(1L)
                                                reactionSamples.add(rx)
                                                hits++
                                                score += (1000L - rx.coerceAtMost(950L))
                                                reactionRound++
                                                if (reactionRound >= 5) {
                                                    finishRun()
                                                } else {
                                                    reactionPhase = ReactionPhase.WAIT
                                                }
                                            }
                                        }
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(24.dp)
                            ) {
                                Text(
                                    text = when (reactionPhase) {
                                        ReactionPhase.WAIT -> "WAIT FOR GREEN..."
                                        ReactionPhase.GO -> "TAP NOW!"
                                        ReactionPhase.TOO_EARLY -> "TOO EARLY! TAP TO RETRY"
                                    },
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = when (reactionPhase) {
                                        ReactionPhase.WAIT -> StrikeRed
                                        ReactionPhase.GO -> VictoryGreen
                                        ReactionPhase.TOO_EARLY -> IgniteOrange
                                    },
                                    textAlign = TextAlign.Center
                                )
                                if (reactionSamples.isNotEmpty()) {
                                    Text(
                                        text = "Last: ${reactionSamples.last()}ms · Avg: ${reactionSamples.average().toLong()}ms",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    } else if (phase == ArenaPhase.PLAYING) {
                        Canvas(
                            modifier = Modifier
                                .fillMaxSize()
                                .pointerInput(activeMode, activeDiff) {
                                    detectTapGestures { tap ->
                                        val cx = targetX * size.width
                                        val cy = targetY * size.height
                                        val dist = hypot(tap.x - cx, tap.y - cy)
                                        if (dist <= hitTolerancePx) {
                                            val rx = (SystemClock.elapsedRealtime() - targetSpawnMs).coerceAtLeast(1L)
                                            reactionSamples.add(rx)
                                            hits++
                                            val precisionBonus = ((1f - (dist / hitTolerancePx).coerceIn(0f, 1f)) * 40f).toLong()
                                            score += ((100L + precisionBonus) * diffMultiplier).toLong()
                                            lastTapFeedback = tap to true
                                            spawnTarget()
                                        } else {
                                            misses++
                                            score = (score - 25L).coerceAtLeast(0L)
                                            lastTapFeedback = tap to false
                                        }
                                    }
                                }
                        ) {
                            // Subtle tactical grid
                            val step = 42.dp.toPx()
                            var gx = 0f
                            while (gx < size.width) {
                                drawLine(BorderHairline.copy(alpha = 0.25f), Offset(gx, 0f), Offset(gx, size.height))
                                gx += step
                            }
                            var gy = 0f
                            while (gy < size.height) {
                                drawLine(BorderHairline.copy(alpha = 0.25f), Offset(0f, gy), Offset(size.width, gy))
                                gy += step
                            }

                            val center = Offset(targetX * size.width, targetY * size.height)
                            // Outer glow
                            drawCircle(
                                brush = Brush.radialGradient(
                                    listOf(StrikeRed.copy(alpha = 0.55f), Color.Transparent),
                                    center = center,
                                    radius = radiusPx * 2.1f
                                ),
                                radius = radiusPx * 2.1f,
                                center = center
                            )
                            // Target rings
                            drawCircle(
                                color = StrikeRed,
                                radius = radiusPx,
                                center = center
                            )
                            drawCircle(
                                color = Color.White,
                                radius = radiusPx * 0.65f,
                                center = center,
                                style = Stroke(width = 2.dp.toPx())
                            )
                            drawCircle(
                                color = ElectricBlue,
                                radius = radiusPx * 0.30f,
                                center = center
                            )

                            // Hit / miss flash
                            lastTapFeedback?.let { (pt, hit) ->
                                drawCircle(
                                    color = if (hit) VictoryGreen else StrikeRed,
                                    radius = if (hit) 16.dp.toPx() else 12.dp.toPx(),
                                    center = pt,
                                    style = Stroke(width = 3.dp.toPx())
                                )
                            }
                        }
                    } else if (phase == ArenaPhase.FINISHED) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.EmojiEvents,
                                contentDescription = "Round Complete",
                                tint = IgniteOrange,
                                modifier = Modifier.size(44.dp)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "ROUND COMPLETE · SAVED",
                                style = MaterialTheme.typography.titleLarge,
                                color = VictoryGreen
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "SCORE $score · ACC $liveAcc% · HITS $hits / MISS $misses",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                                textAlign = TextAlign.Center
                            )
                            if (liveAvgRx > 0L) {
                                Text(
                                    text = "AVG REACTION: ${liveAvgRx}ms",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ElectricBlue
                                )
                            }
                            Spacer(modifier = Modifier.height(14.dp))
                            Button(
                                onClick = { startRun() },
                                colors = ButtonDefaults.buttonColors(containerColor = StrikeRed)
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("RUN AGAIN", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    } else {
                        // Idle launchpad
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = activeMode.label.uppercase(),
                                style = MaterialTheme.typography.headlineMedium,
                                color = ElectricBlue
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = when (activeMode) {
                                    TrainingMode.FLICK -> "Snap-tap targets before they expire. Tests raw flick speed & reaction ms."
                                    TrainingMode.MOVING -> "Track & tap oscillating targets at ${activeDiff.label} velocity for 20s."
                                    TrainingMode.REACTION -> "5-round reflex test. Wait for green, then tap immediately."
                                    TrainingMode.PRECISION -> "Micro headshot-sized targets. High accuracy focus for one-tap control."
                                    TrainingMode.ACADEMY_DRILL -> ""
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(18.dp))
                            Button(
                                onClick = { startRun() },
                                colors = ButtonDefaults.buttonColors(containerColor = StrikeRed),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .height(52.dp)
                                    .testTag("start_arena_button")
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("START ${activeDiff.label.uppercase()} DRILL", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }
        }

        if (phase == ArenaPhase.PLAYING) {
            item {
                OutlinedButton(
                    onClick = { finishRun() },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    border = BorderStroke(1.dp, StrikeRed.copy(alpha = 0.6f))
                ) {
                    Icon(Icons.Default.Stop, contentDescription = null, tint = StrikeRed)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("END & SAVE RUN", color = StrikeRed, style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        // Personal Best Record Card
        item {
            EsportsCard(accentColor = ElectricBlue) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "PERSONAL BEST · ${activeMode.label.uppercase()}",
                            style = MaterialTheme.typography.labelSmall,
                            color = ElectricBlue
                        )
                        if (bestForMode == null) {
                            Text(
                                text = "No record yet — complete a run!",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            Text(
                                text = if (activeMode == TrainingMode.REACTION) {
                                    "${bestForMode.avgReactionMs}ms avg (${bestForMode.difficulty})"
                                } else {
                                    "${bestForMode.score} pts · ${bestForMode.accuracyPct}% acc (${bestForMode.difficulty})"
                                },
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = MaterialTheme.typography.labelMedium.fontFamily
                                ),
                                color = Color.White
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.Default.EmojiEvents,
                        contentDescription = "Personal Best",
                        tint = IgniteOrange,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
        }
    }
}
