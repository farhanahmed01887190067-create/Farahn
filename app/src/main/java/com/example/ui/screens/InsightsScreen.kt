package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.example.ai.AiLoadState
import com.example.ai.DailyInsightData
import com.example.data.JournalEntry
import com.example.ui.components.moodAccentColor
import com.example.ui.theme.LocalDiaryColors
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun InsightsScreen(
    entries: List<JournalEntry>,
    streakDays: Int,
    dailyInsightState: AiLoadState<DailyInsightData>,
    modifier: Modifier = Modifier
) {
    val diaryColors = LocalDiaryColors.current

    val totalWords = remember(entries) {
        entries.sumOf { entry ->
            entry.content.trim().split(Regex("\\s+")).count { it.isNotBlank() }
        }
    }
    val avgHarmony = remember(entries) {
        if (entries.isEmpty()) 0 else entries.map { it.harmonyScore }.average().toInt()
    }
    val moodBreakdown = remember(entries) {
        val total = entries.size.coerceAtLeast(1)
        entries.groupingBy { it.mood }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .map { (mood, count) ->
                Triple(mood, count, ((count * 100f) / total).toInt())
            }
    }
    val topTags = remember(entries) {
        entries.flatMap { it.tags }
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .take(8)
    }

    // Last 7 days bar metrics
    val last7DaysStats = remember(entries) {
        val cal = Calendar.getInstance()
        val sdf = SimpleDateFormat("EEE", Locale.getDefault())
        (6 downTo 0).map { offset ->
            cal.timeInMillis = System.currentTimeMillis()
            cal.add(Calendar.DAY_OF_YEAR, -offset)
            val yearDay = cal.get(Calendar.YEAR) * 1000 + cal.get(Calendar.DAY_OF_YEAR)
            val label = sdf.format(Date(cal.timeInMillis))
            val dayEntries = entries.filter { e ->
                val ec = Calendar.getInstance().apply { timeInMillis = e.timestamp }
                ec.get(Calendar.YEAR) * 1000 + ec.get(Calendar.DAY_OF_YEAR) == yearDay
            }
            val score = if (dayEntries.isNotEmpty()) dayEntries.map { it.harmonyScore }.average().toInt() else 0
            Triple(label, dayEntries.size, score)
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Column {
                    Text(
                        text = "REFLECTION ANALYTICS",
                        style = MaterialTheme.typography.labelSmall,
                        color = diaryColors.goldAccent
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Mindful Insights",
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
            }

            // 2x2 Summary Stat Grid
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        InsightStatCard(
                            title = "Total Entries",
                            value = "${entries.size}",
                            icon = Icons.Rounded.AutoStories,
                            accent = diaryColors.indigoAccent,
                            modifier = Modifier.weight(1f)
                        )
                        InsightStatCard(
                            title = "Writing Streak",
                            value = "${streakDays} days",
                            icon = Icons.Rounded.LocalFireDepartment,
                            accent = diaryColors.goldAccent,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        InsightStatCard(
                            title = "Words Reflected",
                            value = "$totalWords",
                            icon = Icons.Rounded.TextFields,
                            accent = diaryColors.cyanAccent,
                            modifier = Modifier.weight(1f)
                        )
                        InsightStatCard(
                            title = "Avg Harmony",
                            value = "$avgHarmony%",
                            icon = Icons.Rounded.Favorite,
                            accent = diaryColors.emeraldAccent,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // 7-day Rhythm Chart
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, diaryColors.cardBorder, RoundedCornerShape(22.dp)),
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            text = "7-Day Writing & Harmony Rhythm",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Daily consistency and emotional balance",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(18.dp))

                        val barColorTop = diaryColors.goldAccent
                        val barColorBottom = diaryColors.indigoAccent
                        val emptyBar = MaterialTheme.colorScheme.surfaceVariant

                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(130.dp)
                        ) {
                            val count = last7DaysStats.size.coerceAtLeast(1)
                            val slotW = size.width / count
                            val barW = (slotW * 0.42f).coerceAtMost(28.dp.toPx())
                            val maxH = size.height - 10.dp.toPx()

                            last7DaysStats.forEachIndexed { idx, (_, entryCount, score) ->
                                val x = idx * slotW + (slotW - barW) / 2f
                                drawRoundRect(
                                    color = emptyBar,
                                    topLeft = Offset(x, 4.dp.toPx()),
                                    size = Size(barW, maxH),
                                    cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
                                )
                                if (entryCount > 0) {
                                    val fillH = (maxH * (score / 100f)).coerceAtLeast(18.dp.toPx())
                                    val y = 4.dp.toPx() + (maxH - fillH)
                                    drawRoundRect(
                                        brush = Brush.verticalGradient(
                                            colors = listOf(barColorTop, barColorBottom)
                                        ),
                                        topLeft = Offset(x, y),
                                        size = Size(barW, fillH),
                                        cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        Row(modifier = Modifier.fillMaxWidth()) {
                            last7DaysStats.forEach { (day, count, _) ->
                                Column(
                                    modifier = Modifier.weight(1f),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = day,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = if (count > 0) "●" else "○",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (count > 0) diaryColors.goldAccent else MaterialTheme.colorScheme.outline
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Mood Distribution Breakdown
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, diaryColors.cardBorder, RoundedCornerShape(22.dp)),
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            text = "Emotional Landscape",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(14.dp))

                        if (moodBreakdown.isEmpty()) {
                            Text(
                                text = "Write reflections to see your mood breakdown.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                moodBreakdown.forEach { (mood, count, pct) ->
                                    val color = moodAccentColor(mood)
                                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = mood,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = "$pct% ($count)",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = color
                                            )
                                        }
                                        LinearProgressIndicator(
                                            progress = { (pct / 100f).coerceIn(0.05f, 1f) },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(8.dp)
                                                .clip(RoundedCornerShape(50)),
                                            color = color,
                                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                            strokeCap = StrokeCap.Round
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Recurring Themes & AI Summary
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, diaryColors.cardBorder, RoundedCornerShape(22.dp)),
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            text = "Recurring Themes",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            topTags.forEach { (tag, count) ->
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = diaryColors.indigoAccent.copy(alpha = 0.14f),
                                    modifier = Modifier.border(
                                        1.dp,
                                        diaryColors.indigoAccent.copy(alpha = 0.3f),
                                        RoundedCornerShape(50)
                                    )
                                ) {
                                    Text(
                                        text = "#$tag · $count",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }

                        if (dailyInsightState is AiLoadState.Success) {
                            Spacer(modifier = Modifier.height(16.dp))
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = diaryColors.goldAccent.copy(alpha = 0.1f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        tint = diaryColors.goldAccent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Column {
                                        Text(
                                            text = dailyInsightState.data.headline,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = diaryColors.goldAccent
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = dailyInsightState.data.insight,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InsightStatCard(
    title: String,
    value: String,
    icon: ImageVector,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    val diaryColors = LocalDiaryColors.current
    Surface(
        modifier = modifier.border(1.dp, diaryColors.cardBorder, RoundedCornerShape(18.dp)),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = title,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
