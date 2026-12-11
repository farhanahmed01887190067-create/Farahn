package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ai.AiLoadState
import com.example.ai.DailyInsightData
import com.example.data.JournalEntry
import com.example.ui.components.AVAILABLE_MOODS
import com.example.ui.components.EmotionalHarmonyCard
import com.example.ui.components.JournalThumbnail
import com.example.ui.components.LuxuryLeatherCoverStage
import com.example.ui.components.LuxuryPageFlipBook
import com.example.ui.components.formatEntryTimestamp
import com.example.ui.components.moodAccentColor
import com.example.ui.theme.LocalDiaryColors
import com.example.ui.theme.LocalDiaryFontChoice
import com.example.ui.theme.SerifFontFamily
import com.example.ui.theme.diaryProseFontFamily
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun JournalScreen(
    entries: List<JournalEntry>,
    streakDays: Int,
    isDiaryCoverOpen: Boolean,
    searchQuery: String,
    selectedMood: String?,
    dailyInsightState: AiLoadState<DailyInsightData>,
    onOpenDiaryCover: () -> Unit,
    onCloseDiaryCover: () -> Unit,
    onPlayPageSound: () -> Unit,
    onSavePageEntry: (JournalEntry) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onMoodFilterChange: (String?) -> Unit,
    onLockClick: () -> Unit,
    onRefreshInsight: () -> Unit,
    onUseInsightPrompt: (String) -> Unit,
    onEntryClick: (JournalEntry) -> Unit,
    onNewEntryClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val diaryColors = LocalDiaryColors.current
    var showSearchBar by remember { mutableStateOf(false) }
    var useBookView by remember { mutableStateOf(true) }
    var selectedBookPageIndex by remember { mutableIntStateOf(0) }
    var showHistoryDialog by remember { mutableStateOf(false) }

    val filteredEntries = remember(entries, searchQuery, selectedMood) {
        entries.filter { entry ->
            val matchesMood = selectedMood == null || entry.mood.equals(selectedMood, ignoreCase = true)
            val q = searchQuery.trim()
            val matchesQuery = q.isEmpty() ||
                entry.title.contains(q, ignoreCase = true) ||
                entry.content.contains(q, ignoreCase = true) ||
                entry.tagsCsv.contains(q, ignoreCase = true) ||
                entry.mood.contains(q, ignoreCase = true)
            matchesMood && matchesQuery
        }
    }

    val todayFormatted = remember {
        SimpleDateFormat("EEEE, MMMM d", Locale.getDefault()).format(Date())
    }

    Crossfade(
        targetState = isDiaryCoverOpen,
        label = "cover_to_pages_crossfade",
        modifier = modifier.fillMaxSize()
    ) { isOpen ->
        if (!isOpen) {
            LuxuryLeatherCoverStage(
                entryCount = entries.size,
                streakDays = streakDays,
                onOpenDiary = onOpenDiaryCover
            )
        } else {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter
            ) {
                LazyColumn(
                    modifier = Modifier
                        .widthIn(max = 680.dp)
                        .fillMaxSize()
                        .testTag("journal_list"),
                    contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Header
                    item {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = todayFormatted.uppercase(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = diaryColors.goldAccent
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "Welcome back, Farhan",
                                        style = MaterialTheme.typography.displaySmall,
                                        color = MaterialTheme.colorScheme.onBackground
                                    )
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    // Streak Badge
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = diaryColors.goldAccent.copy(alpha = 0.16f),
                                        modifier = Modifier
                                            .border(
                                                1.dp,
                                                diaryColors.goldAccent.copy(alpha = 0.35f),
                                                RoundedCornerShape(50)
                                            )
                                            .testTag("streak_badge")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.LocalFireDepartment,
                                                contentDescription = "Day streak",
                                                tint = diaryColors.goldAccent,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Text(
                                                text = "${streakDays}d",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = diaryColors.goldAccent
                                            )
                                        }
                                    }

                                    // Close back to 3D Cover
                                    IconButton(
                                        onClick = onCloseDiaryCover,
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.surface)
                                            .border(1.dp, diaryColors.cardBorder, CircleShape)
                                            .testTag("close_cover_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Book,
                                            contentDescription = "Close leather cover",
                                            tint = diaryColors.goldAccent,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }

                                    // Search Toggle
                                    IconButton(
                                        onClick = {
                                            showSearchBar = !showSearchBar
                                            if (!showSearchBar) onSearchQueryChange("")
                                            if (showSearchBar) useBookView = false
                                        },
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.surface)
                                            .border(1.dp, diaryColors.cardBorder, CircleShape)
                                            .testTag("search_toggle_button")
                                    ) {
                                        Icon(
                                            imageVector = if (showSearchBar) Icons.Rounded.Close else Icons.Rounded.Search,
                                            contentDescription = "Search reflections",
                                            tint = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }

                                    // Quick Lock Button
                                    IconButton(
                                        onClick = onLockClick,
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.surface)
                                            .border(1.dp, diaryColors.cardBorder, CircleShape)
                                            .testTag("quick_lock_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Lock,
                                            contentDescription = "Lock Farhan Diary",
                                            tint = diaryColors.indigoAccent,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                }
                            }

                            AnimatedVisibility(
                                visible = showSearchBar,
                                enter = fadeIn() + expandVertically(),
                                exit = fadeOut() + shrinkVertically()
                            ) {
                                OutlinedTextField(
                                    value = searchQuery,
                                    onValueChange = onSearchQueryChange,
                                    placeholder = { Text("Search titles, moods, or #tags...") },
                                    singleLine = true,
                                    leadingIcon = {
                                        Icon(Icons.Rounded.Search, contentDescription = null)
                                    },
                                    trailingIcon = {
                                        if (searchQuery.isNotEmpty()) {
                                            IconButton(onClick = { onSearchQueryChange("") }) {
                                                Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                                            }
                                        }
                                    },
                                    shape = RoundedCornerShape(16.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                                        focusedBorderColor = diaryColors.goldAccent,
                                        unfocusedBorderColor = diaryColors.cardBorder
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 12.dp)
                                        .testTag("journal_search_input")
                                )
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            // Studio Mode Switcher: 3D Book Pages vs Entry Feed & Harmony
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                StudioModePill(
                                    label = "3D Book Pages",
                                    icon = Icons.AutoMirrored.Rounded.MenuBook,
                                    selected = useBookView,
                                    onClick = { useBookView = true },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("mode_book_pages")
                                )
                                StudioModePill(
                                    label = "Feed & Harmony",
                                    icon = Icons.Rounded.ViewAgenda,
                                    selected = !useBookView,
                                    onClick = { useBookView = false },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("mode_feed_harmony")
                                )
                            }
                        }
                    }

                    if (useBookView) {
                        item {
                            LuxuryPageFlipBook(
                                entries = entries,
                                onPlayPageSound = onPlayPageSound,
                                onSavePageEntry = onSavePageEntry,
                                onOpenFullDetail = onEntryClick,
                                onOpenCalendarHistory = { showHistoryDialog = true },
                                selectedPageIndex = selectedBookPageIndex,
                                onPageIndexChange = { selectedBookPageIndex = it }
                            )
                        }

                        item {
                            AiInsightOfTheDayCard(
                                state = dailyInsightState,
                                onRefresh = onRefreshInsight,
                                onUsePrompt = onUseInsightPrompt
                            )
                        }
                    } else {
                        // Mood Filter Row
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilterChip(
                                    selected = selectedMood == null,
                                    onClick = { onMoodFilterChange(null) },
                                    label = { Text("All (${entries.size})") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = diaryColors.goldAccent.copy(alpha = 0.2f),
                                        selectedLabelColor = diaryColors.goldAccent
                                    ),
                                    modifier = Modifier.testTag("filter_mood_all")
                                )
                                AVAILABLE_MOODS.forEach { mood ->
                                    val accent = moodAccentColor(mood)
                                    FilterChip(
                                        selected = selectedMood == mood,
                                        onClick = {
                                            onMoodFilterChange(if (selectedMood == mood) null else mood)
                                        },
                                        label = { Text(mood) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = accent.copy(alpha = 0.2f),
                                            selectedLabelColor = accent
                                        ),
                                        modifier = Modifier.testTag("filter_mood_${mood.lowercase()}")
                                    )
                                }
                            }
                        }

                        // Emotional & Mental Harmony Chart Card
                        item {
                            EmotionalHarmonyCard(entries = entries)
                        }

                        // AI Insight of the Day Card
                        item {
                            AiInsightOfTheDayCard(
                                state = dailyInsightState,
                                onRefresh = onRefreshInsight,
                                onUsePrompt = onUseInsightPrompt
                            )
                        }

                        // Section Title
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Recent Reflections",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                Text(
                                    text = "${filteredEntries.size} ${if (filteredEntries.size == 1) "entry" else "entries"}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        if (filteredEntries.isEmpty()) {
                            item {
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(1.dp, diaryColors.cardBorder, RoundedCornerShape(20.dp)),
                                    shape = RoundedCornerShape(20.dp),
                                    color = MaterialTheme.colorScheme.surface
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(28.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = "No reflections match your filter",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = "Try clearing the search or capture a fresh thought.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Spacer(modifier = Modifier.height(14.dp))
                                        TextButton(onClick = onNewEntryClick) {
                                            Text("Write a New Reflection", color = diaryColors.goldAccent)
                                        }
                                    }
                                }
                            }
                        } else {
                            items(filteredEntries, key = { it.id }) { entry ->
                                JournalFeedCard(
                                    entry = entry,
                                    onClick = { onEntryClick(entry) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showHistoryDialog) {
        EntryHistoryCalendarDialog(
            entries = entries,
            onSelectIndex = { idx ->
                onPlayPageSound()
                selectedBookPageIndex = idx
                showHistoryDialog = false
            },
            onDismiss = { showHistoryDialog = false }
        )
    }
}

@Composable
private fun StudioModePill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val diaryColors = LocalDiaryColors.current
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .border(
                width = 1.dp,
                color = if (selected) diaryColors.goldAccent.copy(alpha = 0.55f) else diaryColors.cardBorder,
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) diaryColors.goldAccent.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surface
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) diaryColors.goldAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) diaryColors.goldAccent else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun EntryHistoryCalendarDialog(
    entries: List<JournalEntry>,
    onSelectIndex: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val diaryColors = LocalDiaryColors.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Calendar & Page History") },
        text = {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 320.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(entries.indices.toList()) { idx ->
                    val entry = entries[idx]
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelectIndex(idx) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Page ${idx + 1} • ${entry.title}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = formatEntryTimestamp(entry.timestamp),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = entry.mood,
                                style = MaterialTheme.typography.labelSmall,
                                color = moodAccentColor(entry.mood)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = diaryColors.goldAccent)
            }
        }
    )
}

@Composable
private fun AiInsightOfTheDayCard(
    state: AiLoadState<DailyInsightData>,
    onRefresh: () -> Unit,
    onUsePrompt: (String) -> Unit
) {
    val diaryColors = LocalDiaryColors.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        diaryColors.goldAccent.copy(alpha = 0.5f),
                        diaryColors.indigoAccent.copy(alpha = 0.45f)
                    )
                ),
                shape = RoundedCornerShape(22.dp)
            )
            .testTag("ai_insight_card"),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface
    ) {
        Box(
            modifier = Modifier
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            diaryColors.indigoAccent.copy(alpha = 0.12f),
                            MaterialTheme.colorScheme.surface
                        )
                    )
                )
                .padding(18.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(diaryColors.goldAccent.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = diaryColors.goldAccent,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                        Text(
                            text = "AI Insight of the Day",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    IconButton(
                        onClick = onRefresh,
                        enabled = state !is AiLoadState.Loading,
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("refresh_daily_insight_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Refresh AI Insight",
                            tint = diaryColors.goldAccent
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                when (state) {
                    is AiLoadState.Idle, is AiLoadState.Loading -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.padding(vertical = 8.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = diaryColors.goldAccent
                            )
                            Text(
                                text = "Reading your weekly reflection rhythms...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    is AiLoadState.Error -> {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = state.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.error
                            )
                            TextButton(
                                onClick = onRefresh,
                                colors = ButtonDefaults.textButtonColors(contentColor = diaryColors.goldAccent)
                            ) {
                                Text("Try Again")
                            }
                        }
                    }

                    is AiLoadState.Success -> {
                        val data = state.data
                        Text(
                            text = data.headline,
                            style = MaterialTheme.typography.titleLarge,
                            color = diaryColors.goldAccent
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = data.insight,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (data.patternNote.isNotBlank()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = data.patternNote,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = SerifFontFamily,
                                    fontStyle = FontStyle.Italic
                                ),
                                color = diaryColors.cyanAccent
                            )
                        }
                        if (data.suggestedPrompt.isNotBlank()) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onUsePrompt(data.suggestedPrompt) }
                                    .testTag("use_insight_prompt_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Prompt: \"${data.suggestedPrompt}\"",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Write →",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = diaryColors.goldAccent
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun JournalFeedCard(
    entry: JournalEntry,
    onClick: () -> Unit
) {
    val diaryColors = LocalDiaryColors.current
    val fontChoice = LocalDiaryFontChoice.current
    val proseFamily = diaryProseFontFamily(fontChoice)
    val moodColor = moodAccentColor(entry.mood)
    val cleanPreview = remember(entry.content) {
        entry.content
            .replace("**", "")
            .replace("*", "")
            .replace(Regex("(?m)^-\\s+"), "• ")
            .trim()
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .border(1.dp, diaryColors.cardBorder, RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag("journal_card_${entry.id}"),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = formatEntryTimestamp(entry.timestamp),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Surface(
                    shape = RoundedCornerShape(50),
                    color = moodColor.copy(alpha = 0.16f)
                ) {
                    Text(
                        text = entry.mood,
                        style = MaterialTheme.typography.labelSmall,
                        color = moodColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = entry.title.ifBlank { "Untitled Reflection" },
                        style = MaterialTheme.typography.titleLarge.copy(fontFamily = proseFamily),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = cleanPreview,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontFamily = proseFamily,
                            fontSize = MaterialTheme.typography.bodyMedium.fontSize,
                            lineHeight = MaterialTheme.typography.bodyLarge.lineHeight
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (!entry.imageUri.isNullOrBlank()) {
                    JournalThumbnail(
                        imageUri = entry.imageUri,
                        contentDescription = "Thumbnail for ${entry.title}",
                        modifier = Modifier
                            .size(84.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .border(1.dp, diaryColors.cardBorder, RoundedCornerShape(14.dp))
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                entry.tags.take(4).forEach { tag ->
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.75f)
                    ) {
                        Text(
                            text = "#$tag",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                if (!entry.locationTag.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = diaryColors.cyanAccent.copy(alpha = 0.12f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Place,
                                contentDescription = null,
                                tint = diaryColors.cyanAccent,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = entry.locationTag,
                                style = MaterialTheme.typography.labelSmall,
                                color = diaryColors.cyanAccent
                            )
                        }
                    }
                }

                if (entry.hasVoiceNote) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = diaryColors.goldAccent.copy(alpha = 0.12f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.GraphicEq,
                                contentDescription = "Voice note attached",
                                tint = diaryColors.goldAccent,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = "${entry.voiceDurationSec}s",
                                style = MaterialTheme.typography.labelSmall,
                                color = diaryColors.goldAccent
                            )
                        }
                    }
                }
            }
        }
    }
}
