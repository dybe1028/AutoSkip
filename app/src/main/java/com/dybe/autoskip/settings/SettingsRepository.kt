package com.dybe.autoskip.settings

import android.content.Context
import androidx.datastore.preferences.core.edit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

import com.dybe.autoskip.models.AppLanguage

/**
 * AppPreferences
 *
 * Immutable snapshot of every user-configurable setting.
 * Default values here are the authoritative factory defaults for the app.
 *
 * To add a new setting: add a field here with its default value, then wire it up
 * in SettingsRepository.settingsFlow and the appropriate update* function.
 */
data class AppPreferences(
    // General
    val autoStart: Boolean = false,
    val notificationsEnabled: Boolean = true,
    val appLanguage: AppLanguage = AppLanguage.SYSTEM,

    // Automation
    /** Similarity threshold for template matching (0.80 – 1.00). */
    val detectionSensitivity: Float = 0.95f,
    /** Delay before tapping a detected button, in milliseconds (0 – 500). */
    val tapDelayMs: Float = 50f,
    /** Minimum gap between consecutive taps, in milliseconds (300 – 3000). */
    val cooldownMs: Float = 700f,

    // Debug
    val debugLogsEnabled: Boolean = false,
    /** NOT YET IMPLEMENTED – key is persisted, feature pending. */
    val showDetectionBoxes: Boolean = false,
    /** NOT YET IMPLEMENTED – key is persisted, feature pending. */
    val showOcrText: Boolean = false
)

/**
 * SettingsRepository
 *
 * Single source of truth for application-behavior settings.
 * Reads from and writes to DataStore; exposes a [settingsFlow] so any
 * consumer (ViewModel, Service) automatically receives updates.
 *
 * Usage:
 *   val repo = SettingsRepository(context)
 *   repo.settingsFlow.collect { prefs -> ... }
 *   repo.updateGeneral(autoStart = true, ...)
 */
class SettingsRepository(context: Context) {

    // Use applicationContext to avoid leaking an Activity/Fragment context.
    private val dataStore = context.applicationContext.settingsDataStore

    // ── Read ─────────────────────────────────────────────────────────────────

    /**
     * Reactive stream of all settings.
     * Emits a new [AppPreferences] whenever any value changes in DataStore.
     */
    val settingsFlow: Flow<AppPreferences> = dataStore.data.map { prefs ->
        AppPreferences(
            autoStart             = prefs[SettingsKeys.AUTO_START]            ?: false,
            notificationsEnabled  = prefs[SettingsKeys.NOTIFICATIONS_ENABLED] ?: true,
            appLanguage           = AppLanguage.fromCode(prefs[SettingsKeys.APP_LANGUAGE]),
            detectionSensitivity  = prefs[SettingsKeys.DETECTION_SENSITIVITY] ?: 0.95f,
            tapDelayMs            = prefs[SettingsKeys.TAP_DELAY]             ?: 50f,
            cooldownMs            = prefs[SettingsKeys.COOLDOWN]              ?: 700f,
            debugLogsEnabled      = prefs[SettingsKeys.DEBUG_LOGS]            ?: false,
            showDetectionBoxes    = prefs[SettingsKeys.SHOW_DETECTION_BOXES]  ?: false,
            showOcrText           = prefs[SettingsKeys.SHOW_OCR_TEXT]         ?: false
        )
    }

    // ── Write ─────────────────────────────────────────────────────────────────

    /** Persist General settings. */
    suspend fun updateGeneral(autoStart: Boolean, notificationsEnabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[SettingsKeys.AUTO_START]           = autoStart
            prefs[SettingsKeys.NOTIFICATIONS_ENABLED] = notificationsEnabled
        }
    }

    /** Persist Language setting. */
    suspend fun updateLanguage(language: AppLanguage) {
        dataStore.edit { prefs ->
            prefs[SettingsKeys.APP_LANGUAGE] = language.code
        }
    }

    /** Persist Automation settings. */
    suspend fun updateAutomation(
        sensitivity: Float,
        tapDelayMs: Float,
        cooldownMs: Float
    ) {
        dataStore.edit { prefs ->
            prefs[SettingsKeys.DETECTION_SENSITIVITY] = sensitivity
            prefs[SettingsKeys.TAP_DELAY]             = tapDelayMs
            prefs[SettingsKeys.COOLDOWN]              = cooldownMs
        }
    }

    /** Persist Debug settings. */
    suspend fun updateDebug(
        debugLogs: Boolean,
        showDetectionBoxes: Boolean,
        showOcrText: Boolean
    ) {
        dataStore.edit { prefs ->
            prefs[SettingsKeys.DEBUG_LOGS]           = debugLogs
            prefs[SettingsKeys.SHOW_DETECTION_BOXES] = showDetectionBoxes
            prefs[SettingsKeys.SHOW_OCR_TEXT]        = showOcrText
        }
    }

    /** Clear every DataStore entry, restoring factory defaults on next read. */
    suspend fun resetAllSettings() {
        dataStore.edit { it.clear() }
    }
}
