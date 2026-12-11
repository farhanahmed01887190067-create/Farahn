package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.JournalEntry
import com.example.ui.components.formatEntryTimestamp
import com.example.ui.components.moodAccentColor
import com.example.ui.theme.LocalDiaryColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

private enum class MindNodeType { CENTER, THEME, ENTRY }

private data class MindNode(
    val id: String,
    val label: String,
    val type: MindNodeType,
    val baseOffset: Offset,
    val radiusPx: Float,
    val color: Color,
    val entry: JournalEntry? = null,
    val themeTag: String? = null
)

private data class MindEdge(
    val fromId: String,
    val toId: String,
    val isResonance: Boolean = false
)

@Composable
fun MindMapScreen(
    entries: List<JournalEntry>,
    onOpenEntry: (JournalEntry) -> Unit,
    modifier: Modifier = Modifier
) {
    val diaryColors = LocalDiaryColors.current
    val textMeasurer = rememberTextMeasurer()

    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }
    var selectedNodeId by remember { mutableStateOf<String?>(null) }
    var filterMode by remember { mutableStateOf("All") }

    // Build graph nodes and edges dynamically from entries, moods, and tags
    val topThemes = remember(entries) {
        entries.flatMap { it.tags }
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .take(5)
            .map { it.key }
    }

    val graphData = remember(entries, topThemes, canvasSize, filterMode, diaryColors) {
        if (canvasSize.width == 0 || canvasSize.height == 0) {
            emptyList<MindNode>() to emptyList<MindEdge>()
        } else {
            val cx = canvasSize.width / 2f
            val cy = canvasSize.height / 2f
            val minDim = minOf(canvasSize.width, canvasSize.height).toFloat()

            val nodes = mutableListOf<MindNode>()
            val edges = mutableListOf<MindEdge>()

            // Center Hub
            nodes.add(
                MindNode(
                    id = "center",
                    label = "Farhan",
                    type = MindNodeType.CENTER,
                    baseOffset = Offset(cx, cy),
                    radiusPx = minDim * 0.085f,
                    color = diaryColors.goldAccent
                )
            )

            // Theme ring
            val themeRadius = minDim * 0.25f
            val themeColors = listOf(
                diaryColors.indigoAccent,
                diaryColors.cyanAccent,
                diaryColors.emeraldAccent,
                diaryColors.goldAccent,
                diaryColors.roseAccent
            )
            topThemes.forEachIndexed { idx, tag ->
                val angle = (2 * PI * idx / topThemes.size.coerceAtLeast(1)) - PI / 2
                val pos = Offset(
                    cx + (themeRadius * cos(angle)).toFloat(),
                    cy + (themeRadius * sin(angle)).toFloat()
                )
                val themeNodeId = "theme_$tag"
                nodes.add(
                    MindNode(
                        id = themeNodeId,
                        label = "#$tag",
                        type = MindNodeType.THEME,
                        baseOffset = pos,
                        radiusPx = minDim * 0.062f,
                        color = themeColors[idx % themeColors.size],
                        themeTag = tag
                    )
                )
                edges.add(MindEdge("center", themeNodeId))
            }

            // Entry outer ring (up to 10 entries)
            val visibleEntries = entries.take(10)
            val entryRadius = minDim * 0.42f
            visibleEntries.forEachIndexed { idx, entry ->
                val angle = (2 * PI * idx / visibleEntries.size.coerceAtLeast(1)) - PI / 3
                val pos = Offset(
                    cx + (entryRadius * cos(angle)).toFloat(),
                    cy + (entryRadius * sin(angle)).toFloat()
                )
                val entryNodeId = "entry_${entry.id}"
                val moodColor = when (entry.mood.lowercase()) {
                    "reflective" -> diaryColors.indigoAccent
                    "calm", "peaceful" -> diaryColors.cyanAccent
                    "creative" -> diaryColors.goldAccent
                    "grateful" -> diaryColors.emeraldAccent
                    else -> diaryColors.roseAccent
                }
                nodes.add(
                    MindNode(
                        id = entryNodeId,
                        label = entry.title.take(16) + if (entry.title.length > 16) "…" else "",
                        type = MindNodeType.ENTRY,
                        baseOffset = pos,
                        radiusPx = minDim * 0.052f,
                        color = moodColor,
                        entry = entry
                    )
                )

                // Link to matching themes
                var linkedToTheme = false
                entry.tags.forEach { tag ->
                    if (tag in topThemes) {
                        edges.add(MindEdge("theme_$tag", entryNodeId))
                        linkedToTheme = true
                    }
                }
                if (!linkedToTheme) {
                    edges.add(MindEdge("center", entryNodeId))
                }

                // Neural Resonance links between entries
                entry.connectedIds.forEach { targetId ->
                    if (visibleEntries.any { it.id == targetId } && entry.id < targetId) {
                        edges.add(MindEdge(entryNodeId, "entry_$targetId", isResonance = true))
                    }
                }
            }

            val filteredNodes = when (filterMode) {
                "Themes" -> nodes.filter { it.type != MindNodeType.ENTRY }
                "Entries" -> nodes.filter { it.type != MindNodeType.THEME }
                else -> nodes
            }
            val visibleIds = filteredNodes.map { it.id }.toSet()
            val filteredEdges = edges.filter { it.fromId in visibleIds && it.toId in visibleIds }

            filteredNodes to filteredEdges
        }
    }

    val nodes = graphData.first
    val edges = graphData.second

    val selectedNode = remember(selectedNodeId, nodes) {
        nodes.find { it.id == selectedNodeId }
    }

    val connectedNodeIds = remember(selectedNodeId, edges) {
        if (selectedNodeId == null) emptySet()
        else buildSet {
            add(selectedNodeId!!)
            edges.forEach { edge ->
                if (edge.fromId == selectedNodeId) add(edge.toId)
                if (edge.toId == selectedNodeId) add(edge.fromId)
            }
        }
    }

    val relatedEntriesForSelection = remember(selectedNode, entries) {
        when (selectedNode?.type) {
            MindNodeType.ENTRY -> listOfNotNull(selectedNode.entry)
            MindNodeType.THEME -> entries.filter { selectedNode.themeTag in it.tags }
            MindNodeType.CENTER -> entries.take(4)
            null -> emptyList()
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        // Background Mind Map Canvas
        val labelStyle = MaterialTheme.typography.labelSmall.copy(
            fontWeight = FontWeight.SemiBold,
            fontSize = 11.sp
        )
        val surfaceColor = MaterialTheme.colorScheme.surface
        val textColor = MaterialTheme.colorScheme.onSurface

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .onSizeChanged { canvasSize = it }
                .pointerInput(Unit) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        panOffset += dragAmount
                    }
                }
                .pointerInput(nodes, panOffset) {
                    detectTapGestures { tapOffset ->
                        val hit = nodes.lastOrNull { node ->
                            val center = node.baseOffset + panOffset
                            hypot(
                                (tapOffset.x - center.x).toDouble(),
                                (tapOffset.y - center.y).toDouble()
                            ) <= node.radiusPx + 24f
                        }
                        selectedNodeId = if (hit?.id == selectedNodeId) null else hit?.id
                    }
                }
                .testTag("mind_map_canvas")
        ) {
            val hasSelection = selectedNodeId != null

            // Draw subtle concentric rings
            val center = Offset(size.width / 2f, size.height / 2f) + panOffset
            val minDim = minOf(size.width, size.height)
            listOf(0.25f, 0.42f).forEach { factor ->
                drawCircle(
                    color = diaryColors.cardBorder.copy(alpha = 0.25f),
                    radius = minDim * factor,
                    center = center,
                    style = Stroke(width = 1.dp.toPx())
                )
            }

            // Draw Edges
            val nodeMap = nodes.associateBy { it.id }
            edges.forEach { edge ->
                val from = nodeMap[edge.fromId] ?: return@forEach
                val to = nodeMap[edge.toId] ?: return@forEach
                val p1 = from.baseOffset + panOffset
                val p2 = to.baseOffset + panOffset

                val isHighlighted = !hasSelection ||
                    edge.fromId == selectedNodeId ||
                    edge.toId == selectedNodeId

                val edgeColor = when {
                    edge.isResonance -> diaryColors.goldAccent.copy(alpha = if (isHighlighted) 0.72f else 0.12f)
                    else -> to.color.copy(alpha = if (isHighlighted) 0.48f else 0.1f)
                }

                val mid = Offset((p1.x + p2.x) / 2f, (p1.y + p2.y) / 2f - 18f)
                val path = Path().apply {
                    moveTo(p1.x, p1.y)
                    quadraticTo(mid.x, mid.y, p2.x, p2.y)
                }
                drawPath(
                    path = path,
                    color = edgeColor,
                    style = Stroke(width = if (isHighlighted && hasSelection) 2.6.dp.toPx() else 1.5.dp.toPx())
                )
            }

            // Draw Nodes
            nodes.forEach { node ->
                val pos = node.baseOffset + panOffset
                val isSelected = node.id == selectedNodeId
                val isConnected = node.id in connectedNodeIds
                val alphaFactor = if (!hasSelection || isSelected || isConnected) 1f else 0.28f

                // Outer glow
                if (isSelected || node.type == MindNodeType.CENTER) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                node.color.copy(alpha = 0.35f * alphaFactor),
                                Color.Transparent
                            ),
                            center = pos,
                            radius = node.radiusPx * 1.9f
                        ),
                        radius = node.radiusPx * 1.9f,
                        center = pos
                    )
                }

                drawCircle(
                    color = surfaceColor.copy(alpha = alphaFactor),
                    radius = node.radiusPx,
                    center = pos
                )
                drawCircle(
                    color = node.color.copy(alpha = if (isSelected) 0.34f else 0.16f * alphaFactor),
                    radius = node.radiusPx,
                    center = pos
                )
                drawCircle(
                    color = node.color.copy(alpha = alphaFactor),
                    radius = node.radiusPx,
                    center = pos,
                    style = Stroke(width = if (isSelected) 3.dp.toPx() else 1.8.dp.toPx())
                )

                drawNodeLabel(
                    textMeasurer = textMeasurer,
                    text = node.label,
                    center = Offset(pos.x, pos.y + node.radiusPx + 14.dp.toPx()),
                    style = labelStyle.copy(color = textColor.copy(alpha = alphaFactor))
                )
            }
        }

        // Top Overlay Header & Controls
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "NEURAL RESONANCE",
                        style = MaterialTheme.typography.labelSmall,
                        color = diaryColors.goldAccent
                    )
                    Text(
                        text = "Mind Map",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }

                IconButton(
                    onClick = {
                        panOffset = Offset.Zero
                        selectedNodeId = null
                    },
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surface)
                        .border(1.dp, diaryColors.cardBorder, CircleShape)
                        .testTag("mind_map_reset_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CenterFocusStrong,
                        contentDescription = "Reset Mind Map View",
                        tint = diaryColors.goldAccent
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("All", "Themes", "Entries").forEach { mode ->
                    FilterChip(
                        selected = filterMode == mode,
                        onClick = {
                            filterMode = mode
                            selectedNodeId = null
                        },
                        label = { Text(mode) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = diaryColors.goldAccent.copy(alpha = 0.2f),
                            selectedLabelColor = diaryColors.goldAccent
                        )
                    )
                }
            }
        }

        // Hint pill when nothing selected
        if (selectedNode == null) {
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(18.dp)
                    .border(1.dp, diaryColors.cardBorder, RoundedCornerShape(50)),
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Hub,
                        contentDescription = null,
                        tint = diaryColors.goldAccent,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Drag to pan • Tap any node to explore connections",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Selected Node Detail Card
        AnimatedVisibility(
            visible = selectedNode != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(16.dp)
        ) {
            selectedNode?.let { node ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, node.color.copy(alpha = 0.55f), RoundedCornerShape(22.dp))
                        .testTag("mind_map_detail_card"),
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.97f)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(node.color)
                                )
                                Text(
                                    text = when (node.type) {
                                        MindNodeType.ENTRY -> node.entry?.title ?: node.label
                                        MindNodeType.THEME -> "Theme ${node.label}"
                                        MindNodeType.CENTER -> "Farhan's Reflection Network"
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = { selectedNodeId = null },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "Close selection")
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        if (node.type == MindNodeType.ENTRY && node.entry != null) {
                            val entry = node.entry
                            Text(
                                text = "${formatEntryTimestamp(entry.timestamp)} • ${entry.mood} • Harmony ${entry.harmonyScore}%",
                                style = MaterialTheme.typography.labelSmall,
                                color = moodAccentColor(entry.mood)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = entry.content.replace("**", "").replace("*", ""),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Button(
                                onClick = { onOpenEntry(entry) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Open Reflection")
                            }
                        } else {
                            Text(
                                text = "${relatedEntriesForSelection.size} connected reflection${if (relatedEntriesForSelection.size == 1) "" else "s"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                relatedEntriesForSelection.take(3).forEach { rel ->
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable { onOpenEntry(rel) }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = rel.title,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = rel.mood,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = moodAccentColor(rel.mood)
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
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawNodeLabel(
    textMeasurer: TextMeasurer,
    text: String,
    center: Offset,
    style: TextStyle
) {
    val result = textMeasurer.measure(text = text, style = style)
    val topLeft = Offset(
        x = center.x - result.size.width / 2f,
        y = center.y - result.size.height / 2f
    )
    drawText(textLayoutResult = result, topLeft = topLeft)
}
