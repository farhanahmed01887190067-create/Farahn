package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.DiaryFontChoice
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.diaryDataStore by preferencesDataStore(name = "farhan_diary_settings")

data class DiarySettings(
    val isDarkTheme: Boolean = true,
    val isAppLockEnabled: Boolean = true,
    val pinCode: String = "1234",
    val isBiometricEnabled: Boolean = true,
    val hasCustomizedPin: Boolean = false,
    val fontChoice: DiaryFontChoice = DiaryFontChoice.LITERARY_SERIF,
    val isSoundEnabled: Boolean = true
)

class SettingsRepository(private val context: Context) {

    private object Keys {
        val IS_DARK_THEME = booleanPreferencesKey("is_dark_theme")
        val IS_APP_LOCK_ENABLED = booleanPreferencesKey("is_app_lock_enabled")
        val PIN_CODE = stringPreferencesKey("pin_code")
        val IS_BIOMETRIC_ENABLED = booleanPreferencesKey("is_biometric_enabled")
        val HAS_CUSTOMIZED_PIN = booleanPreferencesKey("has_customized_pin")
        val FONT_CHOICE = stringPreferencesKey("font_choice")
        val IS_SOUND_ENABLED = booleanPreferencesKey("is_sound_enabled")
    }

    val settingsFlow: Flow<DiarySettings> = context.diaryDataStore.data.map { prefs ->
        DiarySettings(
            isDarkTheme = prefs[Keys.IS_DARK_THEME] ?: true,
            isAppLockEnabled = prefs[Keys.IS_APP_LOCK_ENABLED] ?: true,
            pinCode = prefs[Keys.PIN_CODE] ?: "1234",
            isBiometricEnabled = prefs[Keys.IS_BIOMETRIC_ENABLED] ?: true,
            hasCustomizedPin = prefs[Keys.HAS_CUSTOMIZED_PIN] ?: false,
            fontChoice = DiaryFontChoice.fromId(prefs[Keys.FONT_CHOICE]),
            isSoundEnabled = prefs[Keys.IS_SOUND_ENABLED] ?: true
        )
    }

    suspend fun setDarkTheme(isDark: Boolean) {
        context.diaryDataStore.edit { it[Keys.IS_DARK_THEME] = isDark }
    }

    suspend fun setAppLockEnabled(enabled: Boolean) {
        context.diaryDataStore.edit { it[Keys.IS_APP_LOCK_ENABLED] = enabled }
    }

    suspend fun setBiometricEnabled(enabled: Boolean) {
        context.diaryDataStore.edit { it[Keys.IS_BIOMETRIC_ENABLED] = enabled }
    }

    suspend fun updatePinCode(newPin: String) {
        context.diaryDataStore.edit {
            it[Keys.PIN_CODE] = newPin
            it[Keys.HAS_CUSTOMIZED_PIN] = true
        }
    }

    suspend fun setFontChoice(choice: DiaryFontChoice) {
        context.diaryDataStore.edit { it[Keys.FONT_CHOICE] = choice.id }
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        context.diaryDataStore.edit { it[Keys.IS_SOUND_ENABLED] = enabled }
    }
}
