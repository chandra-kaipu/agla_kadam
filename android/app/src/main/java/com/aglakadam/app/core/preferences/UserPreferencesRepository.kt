package com.aglakadam.app.core.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.aglakadam.app.core.model.AppLanguage
import com.aglakadam.app.core.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.userPrefsStore: DataStore<Preferences> by preferencesDataStore(name = "aglakadam_prefs")

data class UserPreferencesState(
    val language: AppLanguage = AppLanguage.ENGLISH,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val onboardingCompleted: Boolean = false,
    val cameraConsentGranted: Boolean = false,
    val micConsentGranted: Boolean = false,
    val aiConsentGranted: Boolean = false,
    val selectedState: String = ""
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val LANGUAGE = stringPreferencesKey("language")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val CAMERA_CONSENT = booleanPreferencesKey("camera_consent")
        val MIC_CONSENT = booleanPreferencesKey("mic_consent")
        val AI_CONSENT = booleanPreferencesKey("ai_consent")
        val SELECTED_STATE = stringPreferencesKey("selected_state")
    }

    val preferences: Flow<UserPreferencesState> = context.userPrefsStore.data.map { prefs ->
        UserPreferencesState(
            language = AppLanguage.fromCode(prefs[Keys.LANGUAGE]),
            themeMode = ThemeMode.fromKey(prefs[Keys.THEME_MODE]),
            onboardingCompleted = prefs[Keys.ONBOARDING_DONE] ?: false,
            cameraConsentGranted = prefs[Keys.CAMERA_CONSENT] ?: false,
            micConsentGranted = prefs[Keys.MIC_CONSENT] ?: false,
            aiConsentGranted = prefs[Keys.AI_CONSENT] ?: false,
            selectedState = prefs[Keys.SELECTED_STATE] ?: ""
        )
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.userPrefsStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.userPrefsStore.edit { it[Keys.THEME_MODE] = mode.storageKey }
    }

    suspend fun saveConsentSetup(
        language: AppLanguage,
        cameraConsent: Boolean,
        micConsent: Boolean,
        aiConsent: Boolean
    ) {
        context.userPrefsStore.edit {
            it[Keys.LANGUAGE] = language.code
            it[Keys.CAMERA_CONSENT] = cameraConsent
            it[Keys.MIC_CONSENT] = micConsent
            it[Keys.AI_CONSENT] = aiConsent
            it[Keys.ONBOARDING_DONE] = true
        }
    }

    suspend fun setSelectedState(stateName: String) {
        context.userPrefsStore.edit { it[Keys.SELECTED_STATE] = stateName.trim() }
    }

    suspend fun clearAll() {
        context.userPrefsStore.edit { it.clear() }
    }
}
