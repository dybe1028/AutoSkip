package com.dybe.autoskip.settings

import android.app.Application
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.dybe.autoskip.models.ActivationMode
import com.dybe.autoskip.models.AppLanguage
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * SettingsViewModel
 *
 * MVVM ViewModel for the Settings screen.
 *
 * Exposes [uiState] as a [StateFlow<AppPreferences>] so the Compose UI
 * always reflects the latest persisted values without manual loading.
 *
 * Each update* function launches a coroutine on [viewModelScope] and
 * delegates persistence to [SettingsRepository]. Changes are reflected
 * in [uiState] immediately via DataStore's reactive Flow.
 *
 * Architecture note: AndroidViewModel is used (instead of plain ViewModel)
 * because the repository needs an applicationContext to create the DataStore.
 */
class SettingsViewModel(app: Application) : AndroidViewModel(app) {

    private val repository = SettingsRepository(app)

    /**
     * The current settings state.
     *
     * - [SharingStarted.WhileSubscribed(5000)] keeps the upstream Flow active
     *   for 5 s after the last subscriber disappears, avoiding a DataStore
     *   re-read on rapid configuration changes (e.g. screen rotation).
     * - Default value is [AppPreferences()] (factory defaults) shown while
     *   the first DataStore emission is in flight.
     */
    val uiState: StateFlow<AppPreferences> = repository.settingsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = AppPreferences()
        )

    // ── Update helpers ────────────────────────────────────────────────────────

    /** Called whenever the user toggles the auto-start or notifications switch. */
    fun updateGeneral(autoStart: Boolean, notificationsEnabled: Boolean) {
        viewModelScope.launch {
            repository.updateGeneral(autoStart, notificationsEnabled)
        }
    }

    /** Called whenever the user selects a new language. */
    fun updateLanguage(language: AppLanguage) {
        viewModelScope.launch {
            repository.updateLanguage(language)
            val locales = when (language) {
                AppLanguage.SYSTEM -> LocaleListCompat.getEmptyLocaleList()
                AppLanguage.ENGLISH -> LocaleListCompat.forLanguageTags("en")
                AppLanguage.VIETNAMESE -> LocaleListCompat.forLanguageTags("vi")
            }
            AppCompatDelegate.setApplicationLocales(locales)
        }
    }

    /** Called whenever the user moves any Automation slider or switch. */
    fun updateAutomation(
        sensitivity: Float,
        enableImageVerification: Boolean,
        imageMatchThreshold: Float,
        tapDelayMs: Float,
        cooldownMs: Float
    ) {
        viewModelScope.launch {
            repository.updateAutomation(
                sensitivity,
                enableImageVerification,
                imageMatchThreshold,
                tapDelayMs,
                cooldownMs
            )
        }
    }

    /** Called whenever the user toggles any Debug switch. */
    fun updateDebug(
        debugLogs: Boolean,
        showDetectionBoxes: Boolean,
        showOcrText: Boolean
    ) {
        viewModelScope.launch {
            repository.updateDebug(debugLogs, showDetectionBoxes, showOcrText)
        }
    }

    /** Called whenever the user changes the activation mode preference. */
    fun updateActivationMode(mode: ActivationMode, dontAskAgain: Boolean) {
        viewModelScope.launch {
            repository.updateActivationMode(mode, dontAskAgain)
        }
    }

    /** Called whenever the user toggles the auto-start on YouTube switch. */
    fun updateAutoStartOnYoutube(enabled: Boolean) {
        viewModelScope.launch {
            repository.updateAutoStartOnYoutube(enabled)
        }
    }

    /**
     * Clears all DataStore entries.
     * The [uiState] Flow automatically emits [AppPreferences()] (factory defaults)
     * on the next read because DataStore returns null for missing keys.
     */
    fun resetAllSettings() {
        viewModelScope.launch {
            repository.resetAllSettings()
        }
    }
}
