package com.example.ui.screens

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.data.FfProRepository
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
import com.example.ui.theme.StrikeRed
import com.example.ui.theme.VictoryGreen
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
fun AnalyticsScreen(sessions: List<TrainingSession>) {
    val chronological = remember(sessions) {
        sessions.sortedBy { it.createdAtMs }
    }

    val totalMin = remember(sessions) { (sessions.sumOf { it.durationSec } / 60L).toInt() }
    val avgAcc = remember(sessions) {
        if (sessions.isEmpty()) 0 else sessions.map { it.accuracyPct }.average().toInt()
    }
    val rxList = remember(chronological) { chronological.filter { it.avgReactionMs > 0L } }
    val avgRx = remember(rxList) { if (rxList.isEmpty()) 0 else rxList.map { it.avgReactionMs }.average().toInt() }
    val streak = remember(sessions) { FfProRepository.computeStreakDays(sessions) }

    // Last 7 days training minutes
    val dailyBuckets = remember(sessions) {
        val fmt = SimpleDateFormat("EEE", Locale.getDefault())
        val cal = Calendar.getInstance()
        val result = MutableList(7) { "" to 0f }
        for (i in 6 downTo 0) {
            cal.timeInMillis = System.currentTimeMillis()
            cal.add(Calendar.DAY_OF_YEAR, -i)
            val y = cal.get(Calendar.YEAR)
            val d = cal.get(Calendar.DAY_OF_YEAR)
            val label = fmt.format(cal.time).uppercase().take(3)
            val mins = sessions.sumOf { s ->
                if (s.createdAtMs <= 0L) return@sumOf 0L
                val sc = Calendar.getInstance().apply { timeInMillis = s.createdAtMs }
                if (sc.get(Calendar.YEAR) == y && sc.get(Calendar.DAY_OF_YEAR) == d) s.durationSec else 0L
            } / 60f
            result[6 - i] = label to mins
        }
        result
    }

    val accuracyTrend = remember(chronological) {
        chronological.takeLast(12).map { it.accuracyPct.toFloat() }
    }
    val reactionTrend = remember(rxList) {
        rxList.takeLast(12).map { it.avgReactionMs.toFloat() }
    }

    // Improvement delta comparing first half vs latest half of accuracy sessions
    val accImprovement = remember(accuracyTrend) {
        if (accuracyTrend.size < 4) null
        else {
            val mid = accuracyTrend.size / 2
            val early = accuracyTrend.subList(0, mid).average()
            val recent = accuracyTrend.subList(mid, accuracyTrend.size).average()
            (recent - early).toInt()
        }
    }

    // Mode counts
    val modeCounts = remember(sessions) {
        TrainingMode.entries.map { mode ->
            mode to sessions.count { it.mode == mode.name }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeader(
                title = "Performance Analytics",
                subtitle = "100% real metrics from your logged training sessions",
                accentColor = ElectricBlue
            )
        }

        if (sessions.isEmpty()) {
            item {
                EmptyStatePanel(
                    icon = Icons.Default.Analytics,
                    title = "No Historical Data Yet",
                    message = "Charts and improvement deltas unlock automatically once you complete Aim Arena runs or Academy drills. FF_PRO never displays fake statistics.",
                    accentColor = ElectricBlue
                )
            }
        } else {
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatTile("Time", "${totalMin}m", ElectricBlue, modifier = Modifier.weight(1f))
                    StatTile("Avg Acc", "$avgAcc%", StrikeRed, modifier = Modifier.weight(1f))
                    StatTile("Avg React", if (avgRx > 0) "${avgRx}ms" else "--", IgniteOrange, modifier = Modifier.weight(1f))
                    StatTile("Streak", "${streak}d", VictoryGreen, modifier = Modifier.weight(1f))
                }
            }

            if (accImprovement != null) {
                item {
                    val sign = if (accImprovement >= 0) "+" else ""
                    EsportsCard(accentColor = if (accImprovement >= 0) VictoryGreen else StrikeRed) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("RECENT ACCURACY TREND", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                "$sign$accImprovement% vs earlier sessions",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (accImprovement >= 0) VictoryGreen else StrikeRed
                            )
                        }
                    }
                }
            }

            // Daily Training Time Bar Chart
            item {
                EsportsCard(accentColor = IgniteOrange) {
                    Text("DAILY TRAINING TIME (LAST 7 DAYS)", style = MaterialTheme.typography.titleMedium, color = IgniteOrange)
                    Spacer(modifier = Modifier.height(10.dp))
                    val maxVal = (dailyBuckets.maxOfOrNull { it.second } ?: 1f).coerceAtLeast(1f)
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp)
                    ) {
                        val count = dailyBuckets.size
                        val slotW = size.width / count
                        val barW = slotW * 0.56f
                        dailyBuckets.forEachIndexed { idx, (_, value) ->
                            val frac = (value / maxVal).coerceIn(0f, 1f)
                            val barH = (size.height - 16f) * frac
                            val left = idx * slotW + (slotW - barW) / 2f
                            drawRoundRect(
                                color = BorderHairline.copy(alpha = 0.45f),
                                topLeft = Offset(left, 8f),
                                size = Size(barW, size.height - 16f),
                                cornerRadius = CornerRadius(6.dp.toPx())
                            )
                            if (barH > 2f) {
                                drawRoundRect(
                                    brush = Brush.verticalGradient(listOf(IgniteOrange, StrikeRed)),
                                    topLeft = Offset(left, size.height - 8f - barH),
                                    size = Size(barW, barH),
                                    cornerRadius = CornerRadius(6.dp.toPx())
                                )
                            }
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        dailyBuckets.forEach { (day, mins) ->
                            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                                Text(day, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("${mins.toInt()}m", style = MaterialTheme.typography.labelSmall, color = Color.White)
                            }
                        }
                    }
                }
            }

            // Accuracy Line Chart
            if (accuracyTrend.size >= 2) {
                item {
                    EsportsCard(accentColor = ElectricBlue) {
                        Text("AIM ACCURACY HISTORY (%)", style = MaterialTheme.typography.titleMedium, color = ElectricBlue)
                        Spacer(modifier = Modifier.height(10.dp))
                        TrendLineChart(
                            values = accuracyTrend,
                            minVal = 0f,
                            maxVal = 100f,
                            lineColor = ElectricBlue
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Oldest (${accuracyTrend.first().toInt()}%)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("Latest (${accuracyTrend.last().toInt()}%)", style = MaterialTheme.typography.labelSmall, color = ElectricBlue)
                        }
                    }
                }
            }

            // Reaction Time Trend Chart
            if (reactionTrend.size >= 2) {
                item {
                    val minRx = (reactionTrend.minOrNull() ?: 150f).coerceAtLeast(50f) - 25f
                    val maxRx = (reactionTrend.maxOrNull() ?: 600f) + 25f
                    EsportsCard(accentColor = StrikeRed) {
                        Text("REACTION TIME TREND (MS · LOWER IS FASTER)", style = MaterialTheme.typography.titleMedium, color = StrikeRed)
                        Spacer(modifier = Modifier.height(10.dp))
                        TrendLineChart(
                            values = reactionTrend,
                            minVal = minRx,
                            maxVal = maxRx.coerceAtLeast(minRx + 50f),
                            lineColor = StrikeRed
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Best: ${reactionTrend.minOrNull()?.toInt() ?: 0}ms", style = MaterialTheme.typography.labelSmall, color = VictoryGreen)
                            Text("Latest: ${reactionTrend.last().toInt()}ms", style = MaterialTheme.typography.labelSmall, color = StrikeRed)
                        }
                    }
                }
            }

            // Mode Consistency Breakdown
            item {
                val maxMode = modeCounts.maxOfOrNull { it.second }?.coerceAtLeast(1) ?: 1
                EsportsCard {
                    Text("TRAINING MODE CONSISTENCY", style = MaterialTheme.typography.titleMedium, color = Color.White)
                    Spacer(modifier = Modifier.height(8.dp))
                    modeCounts.forEach { (mode, count) ->
                        Column(modifier = Modifier.padding(vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(mode.label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("$count runs", style = MaterialTheme.typography.labelSmall, color = Color.White)
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(DeepCarbon)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth((count.toFloat() / maxMode.toFloat()).coerceIn(0f, 1f))
                                        .height(7.dp)
                                        .background(ElectricBlue)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TrendLineChart(
    values: List<Float>,
    minVal: Float,
    maxVal: Float,
    lineColor: Color
) {
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(140.dp)
    ) {
        val range = (maxVal - minVal).coerceAtLeast(1f)
        val pad = 12.dp.toPx()
        val usableW = size.width - pad * 2
        val usableH = size.height - pad * 2

        // Reference grid lines
        repeat(3) { i ->
            val gy = pad + (usableH / 2f) * i
            drawLine(BorderHairline.copy(alpha = 0.4f), Offset(pad, gy), Offset(size.width - pad, gy))
        }

        val points = values.mapIndexed { idx, v ->
            val x = pad + usableW * (idx.toFloat() / (values.size - 1).coerceAtLeast(1).toFloat())
            val norm = ((v - minVal) / range).coerceIn(0f, 1f)
            val y = pad + usableH * (1f - norm)
            Offset(x, y)
        }

        val linePath = Path().apply {
            points.forEachIndexed { idx, pt ->
                if (idx == 0) moveTo(pt.x, pt.y) else lineTo(pt.x, pt.y)
            }
        }
        val fillPath = Path().apply {
            addPath(linePath)
            lineTo(points.last().x, size.height - pad)
            lineTo(points.first().x, size.height - pad)
            close()
        }
        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(lineColor.copy(alpha = 0.32f), Color.Transparent),
                startY = pad,
                endY = size.height - pad
            )
        )
        drawPath(
            path = linePath,
            color = lineColor,
            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
        )
        points.forEach { pt ->
            drawCircle(color = Color.White, radius = 4.dp.toPx(), center = pt)
            drawCircle(color = lineColor, radius = 2.5.dp.toPx(), center = pt)
        }
    }
}
