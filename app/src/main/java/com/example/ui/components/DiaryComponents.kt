package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.JournalEntry
import com.example.ui.theme.LocalDiaryColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

val AVAILABLE_MOODS = listOf("Reflective", "Calm", "Creative", "Grateful", "Peaceful", "Productive")

@Composable
fun moodAccentColor(mood: String): Color {
    val c = LocalDiaryColors.current
    return when (mood.lowercase()) {
        "reflective" -> c.indigoAccent
        "calm", "peaceful" -> c.cyanAccent
        "creative" -> c.goldAccent
        "grateful" -> c.emeraldAccent
        "productive" -> c.roseAccent
        else -> c.goldAccent
    }
}

@Composable
fun JournalThumbnail(
    imageUri: String?,
    contentDescription: String,
    modifier: Modifier = Modifier
) {
    if (imageUri.isNullOrBlank()) return

    val drawableRes = when (imageUri) {
        "drawable://img_entry_night_rain" -> R.drawable.img_entry_night_rain
        "drawable://img_entry_morning_forest" -> R.drawable.img_entry_morning_forest
        "drawable://img_entry_tea_study" -> R.drawable.img_entry_tea_study
        "drawable://img_entry_stargazing" -> R.drawable.img_entry_stargazing
        else -> null
    }

    if (drawableRes != null) {
        Image(
            painter = painterResource(id = drawableRes),
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = modifier
        )
    } else {
        AsyncImage(
            model = ImageRequest.Builder(LocalContext.current)
                .data(imageUri)
                .crossfade(true)
                .build(),
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = modifier
        )
    }
}

fun formatEntryTimestamp(timestamp: Long): String {
    val sdf = SimpleDateFormat("MMM d • h:mm a", Locale.getDefault())
    return sdf.format(Date(timestamp))
}

fun formatRichDiaryText(raw: String): AnnotatedString {
    return buildAnnotatedString {
        val lines = raw.lines()
        lines.forEachIndexed { lineIdx, line ->
            val displayLine = if (line.trimStart().startsWith("- ")) {
                "•  " + line.trimStart().removePrefix("- ")
            } else {
                line
            }
            var i = 0
            while (i < displayLine.length) {
                if (i + 1 < displayLine.length && displayLine[i] == '*' && displayLine[i + 1] == '*') {
                    val end = displayLine.indexOf("**", i + 2)
                    if (end != -1) {
                        pushStyle(SpanStyle(fontWeight = FontWeight.SemiBold))
                        append(displayLine.substring(i + 2, end))
                        pop()
                        i = end + 2
                        continue
                    }
                }
                if (displayLine[i] == '*') {
                    val end = displayLine.indexOf('*', i + 1)
                    if (end != -1) {
                        pushStyle(SpanStyle(fontStyle = FontStyle.Italic))
                        append(displayLine.substring(i + 1, end))
                        pop()
                        i = end + 1
                        continue
                    }
                }
                append(displayLine[i])
                i++
            }
            if (lineIdx < lines.lastIndex) append('\n')
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EmotionalHarmonyCard(
    entries: List<JournalEntry>,
    modifier: Modifier = Modifier
) {
    val diaryColors = LocalDiaryColors.current
    val recent = entries.take(7).reversed()

    val avgHarmony = if (entries.isEmpty()) 84 else entries.map { it.harmonyScore }.average().toInt()

    val moodCounts = entries.groupingBy { it.mood }.eachCount()
    val total = entries.size.coerceAtLeast(1)
    val pillSpecs = listOf(
        "Reflective" to diaryColors.indigoAccent,
        "Calm" to diaryColors.cyanAccent,
        "Creative" to diaryColors.goldAccent,
        "Grateful" to diaryColors.emeraldAccent
    ).map { (name, color) ->
        val count = when (name) {
            "Calm" -> (moodCounts["Calm"] ?: 0) + (moodCounts["Peaceful"] ?: 0)
            "Creative" -> (moodCounts["Creative"] ?: 0) + (moodCounts["Productive"] ?: 0)
            else -> moodCounts[name] ?: 0
        }
        val pct = ((count * 100f) / total).toInt()
        Triple(name, pct, color)
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, diaryColors.cardBorder, RoundedCornerShape(22.dp)),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Emotional & Mental Harmony",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "7-day resonance wave across your reflections",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = diaryColors.goldAccent.copy(alpha = 0.16f)
                ) {
                    Text(
                        text = "$avgHarmony%",
                        style = MaterialTheme.typography.labelLarge,
                        color = diaryColors.goldAccent,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Smooth multi-line wave chart
            val calmWave = if (recent.size >= 2) {
                recent.map { (it.harmonyScore / 100f).coerceIn(0.3f, 0.98f) }
            } else {
                listOf(0.68f, 0.74f, 0.72f, 0.85f, 0.80f, 0.88f, 0.91f)
            }
            val reflectiveWave = calmWave.mapIndexed { idx, v ->
                (v - 0.12f + (if (idx % 2 == 0) 0.08f else -0.05f)).coerceIn(0.25f, 0.92f)
            }
            val creativeWave = calmWave.mapIndexed { idx, v ->
                (v - 0.18f + (if (idx % 3 == 0) 0.16f else 0.04f)).coerceIn(0.2f, 0.94f)
            }

            val cyan = diaryColors.cyanAccent
            val indigo = diaryColors.indigoAccent
            val gold = diaryColors.goldAccent
            val gridColor = diaryColors.cardBorder.copy(alpha = 0.45f)

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(126.dp)
            ) {
                val w = size.width
                val h = size.height
                val topPad = 10.dp.toPx()
                val bottomPad = 10.dp.toPx()
                val usableH = h - topPad - bottomPad

                // Subtle horizontal baseline guides
                for (g in 0..2) {
                    val y = topPad + (usableH * g / 2f)
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, y),
                        end = Offset(w, y),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                fun buildSmoothPath(values: List<Float>): Path {
                    val path = Path()
                    if (values.isEmpty()) return path
                    val points = values.mapIndexed { index, value ->
                        val x = if (values.size == 1) w / 2f else (index.toFloat() / (values.size - 1)) * w
                        val y = topPad + (1f - value) * usableH
                        Offset(x, y)
                    }
                    path.moveTo(points.first().x, points.first().y)
                    for (i in 0 until points.lastIndex) {
                        val p0 = points[i]
                        val p1 = points[i + 1]
                        val cx = (p0.x + p1.x) / 2f
                        path.cubicTo(cx, p0.y, cx, p1.y, p1.x, p1.y)
                    }
                    return path
                }

                fun drawWave(values: List<Float>, color: Color, strokeDp: Float, fillAlpha: Float) {
                    val linePath = buildSmoothPath(values)
                    val fillPath = Path().apply {
                        addPath(linePath)
                        lineTo(w, h)
                        lineTo(0f, h)
                        close()
                    }
                    drawPath(
                        path = fillPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(color.copy(alpha = fillAlpha), Color.Transparent),
                            startY = 0f,
                            endY = h
                        )
                    )
                    drawPath(
                        path = linePath,
                        color = color,
                        style = Stroke(
                            width = strokeDp.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )
                }

                drawWave(creativeWave, gold, 2.2f, 0.14f)
                drawWave(reflectiveWave, indigo, 2.4f, 0.16f)
                drawWave(calmWave, cyan, 2.8f, 0.22f)
            }

            Spacer(modifier = Modifier.height(14.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                pillSpecs.forEach { (label, pct, color) ->
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = color.copy(alpha = 0.12f),
                        modifier = Modifier.border(
                            1.dp,
                            color.copy(alpha = 0.28f),
                            RoundedCornerShape(50)
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(color)
                            )
                            Text(
                                text = "$label $pct%",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }
}
