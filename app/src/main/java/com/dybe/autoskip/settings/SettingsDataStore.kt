package com.dybe.autoskip.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore

/**
 * SettingsDataStore
 *
 * Single DataStore instance for the app (one instance per process, scoped to Context).
 * All preference keys are defined here as constants so they can be shared between
 * SettingsRepository and any future migration utilities.
 *
 * To add a new setting:
 *  1. Add a Key<T> constant here.
 *  2. Add the field to AppPreferences in SettingsRepository.
 *  3. Map it in settingsFlow and in the appropriate update function.
 */

// Extension property creates a single DataStore attached to the application context.
val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "autoskip_settings"
)

/** All DataStore preference keys in one place. */
object SettingsKeys {

    // ── General ──────────────────────────────────────────────────────────────
    /** Auto-enable automation when the Accessibility Service is turned on. */
    val AUTO_START = booleanPreferencesKey("auto_start_on_accessibility")

    /** Show a persistent foreground notification while automation is running. */
    val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")

    /** Selected app language code ("system", "en", "vi"). */
    val APP_LANGUAGE = stringPreferencesKey("app_language")

    // ── Automation ────────────────────────────────────────────────────────────
    /**
     * Template-matching similarity threshold (0.80 – 1.00).
     * Higher = fewer false positives but may miss some buttons.
     */
    val DETECTION_SENSITIVITY = floatPreferencesKey("detection_sensitivity")

    /**
     * Enable image verification for other skip buttons. (Có is always verified).
     */
    val ENABLE_IMAGE_VERIFICATION = booleanPreferencesKey("enable_image_verification")

    /**
     * Threshold specifically used for the 'Có' image matching verification.
     */
    val IMAGE_MATCH_THRESHOLD = floatPreferencesKey("image_match_threshold")

    /**
     * Delay (ms) between detecting a skip button and actually tapping it.
     * Range: 0 – 500 ms.
     */
    val TAP_DELAY = floatPreferencesKey("tap_delay_ms")

    /**
     * Minimum cooldown (ms) before the service can tap again.
     * Prevents rapid-fire accidental taps. Range: 300 – 3000 ms.
     */
    val COOLDOWN = floatPreferencesKey("cooldown_ms")

    // ── Debug ─────────────────────────────────────────────────────────────────
    /** Write verbose detection logs to Logcat under the AutoSkipService tag. */
    val DEBUG_LOGS = booleanPreferencesKey("debug_logs_enabled")

    /**
     * Overlay bounding boxes around detected regions on-screen.
     * NOT YET IMPLEMENTED – stored so the key is ready when the feature lands.
     */
    val SHOW_DETECTION_BOXES = booleanPreferencesKey("show_detection_boxes")

    /**
     * Display recognized OCR text as an overlay.
     * NOT YET IMPLEMENTED – stored so the key is ready when the feature lands.
     */
    val SHOW_OCR_TEXT = booleanPreferencesKey("show_ocr_text")

    // ── General (extra) ───────────────────────────────────────────────────────
    /**
     * Tự động bật tự động hóa khi người dùng mở YouTube.
     * Mặc định: false (tắt).
     */
    val AUTO_START_ON_YOUTUBE = booleanPreferencesKey("auto_start_on_youtube")

    // ── Activation Mode ───────────────────────────────────────────────────────
    /**
     * How the user wants to control AutoSkip: "direct" (in-app) or "popup" (floating overlay).
     * Default: "direct".
     */
    val ACTIVATION_MODE = stringPreferencesKey("activation_mode")

    /**
     * When true the mode-selection dialog is skipped and [ACTIVATION_MODE] is used directly.
     * The user can still change the mode from Settings at any time.
     */
    val DONT_ASK_AGAIN = booleanPreferencesKey("dont_ask_again")
}
