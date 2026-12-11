package com.example.ui

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AiLoadState
import com.example.ai.DailyInsightData
import com.example.ai.DiaryAiService
import com.example.ai.EntryReflectionData
import com.example.audio.PaperSoundEngine
import com.example.data.AppDatabase
import com.example.data.DiarySettings
import com.example.data.JournalEntry
import com.example.data.JournalRepository
import com.example.data.SettingsRepository
import com.example.ui.theme.DiaryFontChoice
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "DiaryViewModel"

class DiaryViewModel(application: Application) : AndroidViewModel(application) {

    private val journalRepository = JournalRepository(AppDatabase.getInstance(application).journalDao())
    private val settingsRepository = SettingsRepository(application)
    private val aiService = DiaryAiService()

    val entries: StateFlow<List<JournalEntry>> = journalRepository.allEntries
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val settings: StateFlow<DiarySettings> = settingsRepository.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DiarySettings())

    private val _isLocked = MutableStateFlow(true)
    val isLocked: StateFlow<Boolean> = _isLocked.asStateFlow()

    private val _isDiaryCoverOpen = MutableStateFlow(false)
    val isDiaryCoverOpen: StateFlow<Boolean> = _isDiaryCoverOpen.asStateFlow()

    private val _dailyInsightState = MutableStateFlow<AiLoadState<DailyInsightData>>(AiLoadState.Idle)
    val dailyInsightState: StateFlow<AiLoadState<DailyInsightData>> = _dailyInsightState.asStateFlow()

    private val _entryReflectionState = MutableStateFlow<AiLoadState<EntryReflectionData>>(AiLoadState.Idle)
    val entryReflectionState: StateFlow<AiLoadState<EntryReflectionData>> = _entryReflectionState.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedMoodFilter = MutableStateFlow<String?>(null)
    val selectedMoodFilter: StateFlow<String?> = _selectedMoodFilter.asStateFlow()

    private val _pendingPrompt = MutableStateFlow<String?>(null)
    val pendingPrompt: StateFlow<String?> = _pendingPrompt.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    init {
        viewModelScope.launch {
            journalRepository.ensureSeeded()
            val initialSettings = settingsRepository.settingsFlow.first()
            _isLocked.value = initialSettings.isAppLockEnabled

            val seededEntries = journalRepository.getAllOnce()
            if (seededEntries.isNotEmpty() && _dailyInsightState.value is AiLoadState.Idle) {
                generateDailyInsight(seededEntries)
            }
        }
    }

    fun unlockApp() {
        _isLocked.value = false
    }

    fun lockApp() {
        _isLocked.value = true
    }

    fun openDiaryCover() {
        PaperSoundEngine.playCoverOpen(settings.value.isSoundEnabled)
        _isDiaryCoverOpen.value = true
    }

    fun closeDiaryCover() {
        PaperSoundEngine.playCoverOpen(settings.value.isSoundEnabled)
        _isDiaryCoverOpen.value = false
    }

    fun playPageTurnSound() {
        PaperSoundEngine.playPageFlip(settings.value.isSoundEnabled)
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun updateMoodFilter(mood: String?) {
        _selectedMoodFilter.value = mood
    }

    fun setPendingPrompt(prompt: String?) {
        _pendingPrompt.value = prompt
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun calculateStreak(currentEntries: List<JournalEntry>): Int {
        return journalRepository.calculateConsecutiveStreak(currentEntries)
    }

    fun refreshDailyInsight() {
        val current = entries.value
        if (current.isEmpty()) return
        generateDailyInsight(current)
    }

    private fun generateDailyInsight(targetEntries: List<JournalEntry>) {
        viewModelScope.launch {
            _dailyInsightState.value = AiLoadState.Loading
            try {
                val result = aiService.generateDailyInsight(targetEntries)
                _dailyInsightState.value = AiLoadState.Success(result)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Daily insight timed out", e)
                _dailyInsightState.value = AiLoadState.Error("Daily insight timed out. Tap refresh to try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to generate daily insight", e)
                _dailyInsightState.value = AiLoadState.Error(
                    e.localizedMessage ?: "Unable to connect to Gemini AI right now."
                )
            }
        }
    }

    fun requestEntryReflection(
        title: String,
        body: String,
        mood: String,
        tags: List<String>,
        excludeEntryId: Long? = null
    ) {
        if (body.isBlank() && title.isBlank()) {
            _entryReflectionState.value = AiLoadState.Error("Write a few lines first so AI Reflection can resonate with your thoughts.")
            return
        }
        viewModelScope.launch {
            _entryReflectionState.value = AiLoadState.Loading
            try {
                val past = entries.value.filter { it.id != excludeEntryId }
                val result = aiService.analyzeReflectionAndConnections(
                    title = title.ifBlank { "Untitled Reflection" },
                    body = body,
                    selectedMood = mood,
                    currentTags = tags,
                    pastEntries = past
                )
                _entryReflectionState.value = AiLoadState.Success(result)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Entry reflection timed out", e)
                _entryReflectionState.value = AiLoadState.Error("Reflection timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to analyze reflection", e)
                _entryReflectionState.value = AiLoadState.Error(
                    e.localizedMessage ?: "Failed to generate AI reflection."
                )
            }
        }
    }

    fun resetEntryReflection() {
        _entryReflectionState.value = AiLoadState.Idle
    }

    fun saveJournalEntry(
        entry: JournalEntry,
        onSaved: (Long) -> Unit = {}
    ) {
        viewModelScope.launch {
            val savedId = journalRepository.saveEntry(entry)
            _statusMessage.value = if (entry.id == 0L) "Saved to your journal" else "Reflection updated"
            _entryReflectionState.value = AiLoadState.Idle
            onSaved(savedId)
        }
    }

    fun deleteJournalEntry(id: Long, onDeleted: () -> Unit = {}) {
        viewModelScope.launch {
            journalRepository.deleteEntry(id)
            _statusMessage.value = "Entry removed"
            onDeleted()
        }
    }

    fun setDarkTheme(isDark: Boolean) {
        viewModelScope.launch {
            settingsRepository.setDarkTheme(isDark)
        }
    }

    fun setFontChoice(choice: DiaryFontChoice) {
        viewModelScope.launch {
            settingsRepository.setFontChoice(choice)
        }
    }

    fun setSoundEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setSoundEnabled(enabled)
        }
    }

    fun setAppLockEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setAppLockEnabled(enabled)
            if (!enabled) {
                _isLocked.value = false
            }
        }
    }

    fun setBiometricEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setBiometricEnabled(enabled)
        }
    }

    fun updatePinCode(newPin: String) {
        viewModelScope.launch {
            settingsRepository.updatePinCode(newPin)
            _statusMessage.value = "4-digit PIN updated"
        }
    }

    fun buildJsonExport(): String = journalRepository.exportToJson(entries.value)

    fun buildPlainTextExport(): String = journalRepository.exportToPlainText(entries.value)

    fun importJsonEntries(jsonText: String) {
        viewModelScope.launch {
            try {
                val count = journalRepository.importFromJson(jsonText)
                _statusMessage.value = if (count > 0) {
                    "Imported $count reflection${if (count == 1) "" else "s"}"
                } else {
                    "All entries in this backup are already in your journal"
                }
            } catch (e: Exception) {
                Log.e(TAG, "Import failed", e)
                _statusMessage.value = "Import failed: invalid JSON format"
            }
        }
    }
}
