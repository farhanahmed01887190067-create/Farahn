package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ai.configureAppCheck
import com.example.data.JournalEntry
import com.example.ui.DiaryViewModel
import com.example.ui.lock.AppLockOverlay
import com.example.ui.screens.EntryDetailScreen
import com.example.ui.screens.InsightsScreen
import com.example.ui.screens.JournalScreen
import com.example.ui.screens.MindMapScreen
import com.example.ui.screens.NewEntryScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.FarhanDiaryTheme
import com.example.ui.theme.LocalDiaryColors
import kotlinx.coroutines.launch

private enum class DiaryTab(val label: String, val tag: String) {
    JOURNAL("Journal", "nav_journal"),
    INSIGHTS("Insights", "nav_insights"),
    NEW_ENTRY("New", "nav_new_entry"),
    MIND_MAP("Mind Map", "nav_mind_map"),
    SETTINGS("Settings", "nav_settings")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure App Check with launch intent before any UI or Firebase operations
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        setContent {
            val viewModel: DiaryViewModel = viewModel()
            FarhanDiaryApp(viewModel = viewModel)
        }
    }
}

@Composable
fun FarhanDiaryApp(viewModel: DiaryViewModel) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val entries by viewModel.entries.collectAsStateWithLifecycle()
    val isLocked by viewModel.isLocked.collectAsStateWithLifecycle()
    val isDiaryCoverOpen by viewModel.isDiaryCoverOpen.collectAsStateWithLifecycle()
    val dailyInsightState by viewModel.dailyInsightState.collectAsStateWithLifecycle()
    val entryReflectionState by viewModel.entryReflectionState.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedMoodFilter by viewModel.selectedMoodFilter.collectAsStateWithLifecycle()
    val pendingPrompt by viewModel.pendingPrompt.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var currentTab by remember { mutableStateOf(DiaryTab.JOURNAL) }
    var viewingEntryId by remember { mutableStateOf<Long?>(null) }
    var editingEntry by remember { mutableStateOf<JournalEntry?>(null) }

    LaunchedEffect(statusMessage) {
        val msg = statusMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessage()
        }
    }

    FarhanDiaryTheme(
        darkTheme = settings.isDarkTheme,
        fontChoice = settings.fontChoice
    ) {
        val diaryColors = LocalDiaryColors.current

        Box(modifier = Modifier.fillMaxSize()) {
            // Back handling for secondary screens
            if (viewingEntryId != null) {
                BackHandler { viewingEntryId = null }
            } else if (editingEntry != null) {
                BackHandler {
                    editingEntry = null
                    viewModel.resetEntryReflection()
                }
            } else if (currentTab != DiaryTab.JOURNAL) {
                BackHandler { currentTab = DiaryTab.JOURNAL }
            }

            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.statusBars,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                bottomBar = {
                    if (viewingEntryId == null && editingEntry == null) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.surface)
                        ) {
                            HorizontalDivider(
                                thickness = 1.dp,
                                color = diaryColors.cardBorder.copy(alpha = 0.65f)
                            )
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surface,
                                tonalElevation = 0.dp,
                                windowInsets = WindowInsets.navigationBars,
                                modifier = Modifier.height(74.dp)
                            ) {
                                DiaryTab.entries.forEach { tab ->
                                    val selected = currentTab == tab
                                    if (tab == DiaryTab.NEW_ENTRY) {
                                        NavigationBarItem(
                                            selected = selected,
                                            onClick = {
                                                editingEntry = null
                                                viewModel.resetEntryReflection()
                                                currentTab = DiaryTab.NEW_ENTRY
                                            },
                                            icon = {
                                                Box(
                                                    modifier = Modifier
                                                        .size(44.dp)
                                                        .shadow(6.dp, CircleShape, ambientColor = diaryColors.goldAccent)
                                                        .clip(CircleShape)
                                                        .background(diaryColors.goldAccent),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Add,
                                                        contentDescription = "Write new reflection",
                                                        tint = MaterialTheme.colorScheme.onPrimary,
                                                        modifier = Modifier.size(24.dp)
                                                    )
                                                }
                                            },
                                            label = null,
                                            colors = NavigationBarItemDefaults.colors(
                                                indicatorColor = Color.Transparent
                                            ),
                                            modifier = Modifier.testTag(tab.tag)
                                        )
                                    } else {
                                        val icon = when (tab) {
                                            DiaryTab.JOURNAL -> if (selected) Icons.Rounded.AutoStories else Icons.Outlined.AutoStories
                                            DiaryTab.INSIGHTS -> if (selected) Icons.Rounded.Insights else Icons.Outlined.Insights
                                            DiaryTab.MIND_MAP -> if (selected) Icons.Rounded.Hub else Icons.Outlined.Hub
                                            DiaryTab.SETTINGS -> if (selected) Icons.Rounded.Settings else Icons.Outlined.Settings
                                            DiaryTab.NEW_ENTRY -> Icons.Rounded.Add
                                        }
                                        NavigationBarItem(
                                            selected = selected,
                                            onClick = {
                                                viewingEntryId = null
                                                editingEntry = null
                                                currentTab = tab
                                            },
                                            icon = {
                                                Icon(
                                                    imageVector = icon,
                                                    contentDescription = tab.label
                                                )
                                            },
                                            label = {
                                                Text(
                                                    text = tab.label,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    maxLines = 1
                                                )
                                            },
                                            colors = NavigationBarItemDefaults.colors(
                                                selectedIconColor = diaryColors.goldAccent,
                                                selectedTextColor = diaryColors.goldAccent,
                                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                                indicatorColor = diaryColors.goldAccent.copy(alpha = 0.14f)
                                            ),
                                            modifier = Modifier.testTag(tab.tag)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    val activeDetailEntry = viewingEntryId?.let { id ->
                        entries.find { it.id == id }
                    }

                    when {
                        activeDetailEntry != null -> {
                            EntryDetailScreen(
                                entry = activeDetailEntry,
                                allEntries = entries,
                                onBack = { viewingEntryId = null },
                                onEdit = { target ->
                                    viewingEntryId = null
                                    editingEntry = target
                                    viewModel.resetEntryReflection()
                                },
                                onDelete = { id ->
                                    viewingEntryId = null
                                    viewModel.deleteJournalEntry(id)
                                },
                                onOpenRelated = { related ->
                                    viewingEntryId = related.id
                                }
                            )
                        }

                        editingEntry != null -> {
                            NewEntryScreen(
                                existingEntry = editingEntry,
                                allEntries = entries,
                                initialPrompt = null,
                                reflectionState = entryReflectionState,
                                onClearInitialPrompt = {},
                                onRequestAiReflection = { t, b, m, tags, exId ->
                                    viewModel.requestEntryReflection(t, b, m, tags, exId)
                                },
                                onSaveEntry = { updated ->
                                    viewModel.playPageTurnSound()
                                    viewModel.saveJournalEntry(updated) { savedId ->
                                        editingEntry = null
                                        viewingEntryId = savedId
                                    }
                                },
                                onCancel = {
                                    editingEntry = null
                                    viewModel.resetEntryReflection()
                                },
                                onOpenRelatedEntry = { rel ->
                                    editingEntry = null
                                    viewingEntryId = rel.id
                                },
                                onPlayPageSound = viewModel::playPageTurnSound
                            )
                        }

                        else -> {
                            Crossfade(targetState = currentTab, label = "tab_crossfade") { tab ->
                                when (tab) {
                                    DiaryTab.JOURNAL -> {
                                        JournalScreen(
                                            entries = entries,
                                            streakDays = viewModel.calculateStreak(entries),
                                            isDiaryCoverOpen = isDiaryCoverOpen,
                                            searchQuery = searchQuery,
                                            selectedMood = selectedMoodFilter,
                                            dailyInsightState = dailyInsightState,
                                            onOpenDiaryCover = viewModel::openDiaryCover,
                                            onCloseDiaryCover = viewModel::closeDiaryCover,
                                            onPlayPageSound = viewModel::playPageTurnSound,
                                            onSavePageEntry = { entry -> viewModel.saveJournalEntry(entry) },
                                            onSearchQueryChange = viewModel::updateSearchQuery,
                                            onMoodFilterChange = viewModel::updateMoodFilter,
                                            onLockClick = { viewModel.lockApp() },
                                            onRefreshInsight = { viewModel.refreshDailyInsight() },
                                            onUseInsightPrompt = { prompt ->
                                                viewModel.setPendingPrompt(prompt)
                                                viewModel.resetEntryReflection()
                                                currentTab = DiaryTab.NEW_ENTRY
                                            },
                                            onEntryClick = { entry -> viewingEntryId = entry.id },
                                            onNewEntryClick = {
                                                viewModel.resetEntryReflection()
                                                currentTab = DiaryTab.NEW_ENTRY
                                            }
                                        )
                                    }

                                    DiaryTab.INSIGHTS -> {
                                        InsightsScreen(
                                            entries = entries,
                                            streakDays = viewModel.calculateStreak(entries),
                                            dailyInsightState = dailyInsightState
                                        )
                                    }

                                    DiaryTab.NEW_ENTRY -> {
                                        NewEntryScreen(
                                            existingEntry = null,
                                            allEntries = entries,
                                            initialPrompt = pendingPrompt,
                                            reflectionState = entryReflectionState,
                                            onClearInitialPrompt = { viewModel.setPendingPrompt(null) },
                                            onRequestAiReflection = { t, b, m, tags, exId ->
                                                viewModel.requestEntryReflection(t, b, m, tags, exId)
                                            },
                                            onSaveEntry = { newEntry ->
                                                viewModel.playPageTurnSound()
                                                viewModel.saveJournalEntry(newEntry) {
                                                    viewModel.openDiaryCover()
                                                    currentTab = DiaryTab.JOURNAL
                                                }
                                            },
                                            onOpenRelatedEntry = { rel ->
                                                viewingEntryId = rel.id
                                            },
                                            onPlayPageSound = viewModel::playPageTurnSound,
                                            onAutoTurnSavePage = { filled ->
                                                viewModel.saveJournalEntry(filled)
                                                scope.launch {
                                                    snackbarHostState.showSnackbar("Page filled (100%) — turned to fresh sheet")
                                                }
                                            }
                                        )
                                    }

                                    DiaryTab.MIND_MAP -> {
                                        MindMapScreen(
                                            entries = entries,
                                            onOpenEntry = { entry -> viewingEntryId = entry.id }
                                        )
                                    }

                                    DiaryTab.SETTINGS -> {
                                        SettingsScreen(
                                            settings = settings,
                                            entryCount = entries.size,
                                            onSetDarkTheme = viewModel::setDarkTheme,
                                            onSetFontChoice = viewModel::setFontChoice,
                                            onSetSoundEnabled = viewModel::setSoundEnabled,
                                            onSetAppLockEnabled = viewModel::setAppLockEnabled,
                                            onSetBiometricEnabled = viewModel::setBiometricEnabled,
                                            onUpdatePinCode = viewModel::updatePinCode,
                                            onLockNow = {
                                                viewModel.setAppLockEnabled(true)
                                                viewModel.lockApp()
                                            },
                                            onBuildJsonExport = viewModel::buildJsonExport,
                                            onBuildTextExport = viewModel::buildPlainTextExport,
                                            onImportJson = viewModel::importJsonEntries,
                                            onShowMessage = { msg ->
                                                scope.launch { snackbarHostState.showSnackbar(msg) }
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Default App Lock Overlay
            AnimatedVisibility(
                visible = settings.isAppLockEnabled && isLocked,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                AppLockOverlay(
                    expectedPin = settings.pinCode,
                    isBiometricEnabled = settings.isBiometricEnabled,
                    showDefaultPinHint = !settings.hasCustomizedPin && settings.pinCode == "1234",
                    onUnlocked = { viewModel.unlockApp() }
                )
            }
        }
    }
}
