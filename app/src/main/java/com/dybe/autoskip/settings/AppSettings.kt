package com.dybe.autoskip.settings

import android.content.Context
import android.graphics.Color
import com.dybe.autoskip.models.AnimationType
import com.dybe.autoskip.models.AppTheme
import com.dybe.autoskip.models.CursorSettings
import com.dybe.autoskip.models.CursorShape
import com.dybe.autoskip.models.CursorVisibility
import com.dybe.autoskip.models.OverlaySettings
import com.dybe.autoskip.models.PopupAppearanceSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * AppSettings — Singleton quản lý toàn bộ settings của AutoSkip.
 *
 * Lưu trữ vào SharedPreferences và expose qua StateFlow để UI reactive.
 * Gọi [init] một lần từ Application hoặc Service trước khi dùng.
 */
object AppSettings {

    private const val PREFS_NAME = "auto_skip_settings"

    // ─── Cursor ────────────────────────────────────────────────────────────────

    private val _cursorSettings = MutableStateFlow(CursorSettings())
    val cursorSettings = _cursorSettings.asStateFlow()

    // ─── Border ────────────────────────────────────────────────────────────────

    private val _borderSettings = MutableStateFlow(OverlaySettings())
    val borderSettings = _borderSettings.asStateFlow()

    // ─── Theme ─────────────────────────────────────────────────────────────────

    private val _appTheme = MutableStateFlow(AppTheme.PURPLE)
    val appTheme = _appTheme.asStateFlow()

    /** Khi bật: màu cursor + border tự động follow màu theme */
    private val _syncOverlayColors = MutableStateFlow(false)
    val syncOverlayColors = _syncOverlayColors.asStateFlow()

    // ─── Popup Appearance ──────────────────────────────────────────────────────

    private val _popupSettings = MutableStateFlow(PopupAppearanceSettings())
    val popupSettings = _popupSettings.asStateFlow()

    // ─── Init ──────────────────────────────────────────────────────────────────

    fun init(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

        // Load cursor settings
        _cursorSettings.value = CursorSettings(
            color = prefs.getInt("cursor_color", Color.parseColor("#FF6B35")), // Vibrant orange
            outlineColor = prefs.getInt("cursor_outline_color", Color.WHITE),
            scale = prefs.getFloat("cursor_scale", 1.0f),
            shape = CursorShape.entries.getOrElse(
                prefs.getInt("cursor_shape", 0)
            ) { CursorShape.ARROW },
            visibility = CursorVisibility.entries.getOrElse(
                prefs.getInt("cursor_visibility", 0)
            ) { CursorVisibility.ALWAYS }
        )

        // Load border settings
        _borderSettings.value = OverlaySettings(
            color = prefs.getInt("border_color", Color.parseColor("#D32F2F")), // Bright Red
            thickness = prefs.getInt("border_thickness", 6),
            opacity = prefs.getFloat("border_opacity", 0.85f),
            cornerRadius = prefs.getInt("border_corner_radius", 16),
            animationType = AnimationType.entries.getOrElse(
                prefs.getInt("border_animation_type", 1)  // default PULSE
            ) { AnimationType.PULSE },
            animationSpeed = prefs.getInt("border_animation_speed", 1000)
        )

        // Load theme settings
        _appTheme.value = AppTheme.entries.getOrElse(
            prefs.getInt("app_theme", 3) // default PURPLE
        ) { AppTheme.PURPLE }

        _syncOverlayColors.value = prefs.getBoolean("sync_overlay_colors", false)

        // Load popup appearance settings
        val def = PopupAppearanceSettings()
        _popupSettings.value = PopupAppearanceSettings(
            backgroundColor   = prefs.getInt("popup_bg_color",            def.backgroundColor),
            powerEnabledColor = prefs.getInt("popup_power_enabled_color", def.powerEnabledColor),
            powerDisabledColor= prefs.getInt("popup_power_disabled_color",def.powerDisabledColor),
            closeColor        = prefs.getInt("popup_close_color",          def.closeColor),
            textColor         = prefs.getInt("popup_text_color",           def.textColor),
            dividerColor      = prefs.getInt("popup_divider_color",        def.dividerColor),
            scale             = prefs.getFloat("popup_scale",              def.scale)
        )
    }

    // ─── Update Cursor ─────────────────────────────────────────────────────────

    fun updateCursor(context: Context, settings: CursorSettings) {
        _cursorSettings.value = settings
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putInt("cursor_color", settings.color)
            .putInt("cursor_outline_color", settings.outlineColor)
            .putFloat("cursor_scale", settings.scale)
            .putInt("cursor_shape", settings.shape.ordinal)
            .putInt("cursor_visibility", settings.visibility.ordinal)
            .apply()
    }

    // ─── Update Border ─────────────────────────────────────────────────────────

    fun updateBorder(context: Context, settings: OverlaySettings) {
        _borderSettings.value = settings
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putInt("border_color", settings.color)
            .putInt("border_thickness", settings.thickness)
            .putFloat("border_opacity", settings.opacity)
            .putInt("border_corner_radius", settings.cornerRadius)
            .putInt("border_animation_type", settings.animationType.ordinal)
            .putInt("border_animation_speed", settings.animationSpeed)
            .apply()
    }

    // ─── Update Theme ──────────────────────────────────────────────────────────

    fun updateTheme(context: Context, theme: AppTheme, syncOverlay: Boolean) {
        _appTheme.value = theme
        _syncOverlayColors.value = syncOverlay
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putInt("app_theme", theme.ordinal)
            .putBoolean("sync_overlay_colors", syncOverlay)
            .apply()

        // Nếu sync: cập nhật màu overlay theo theme seed color
        if (syncOverlay) {
            val themeColor = theme.seedColor
            val currentCursor = _cursorSettings.value
            val currentBorder = _borderSettings.value
            updateCursor(context, currentCursor.copy(color = themeColor))
            updateBorder(context, currentBorder.copy(color = themeColor))
        }
    }

    // ─── Update Popup ──────────────────────────────────────────────────────────

    fun updatePopup(context: Context, settings: PopupAppearanceSettings) {
        _popupSettings.value = settings
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putInt("popup_bg_color",             settings.backgroundColor)
            .putInt("popup_power_enabled_color",  settings.powerEnabledColor)
            .putInt("popup_power_disabled_color", settings.powerDisabledColor)
            .putInt("popup_close_color",           settings.closeColor)
            .putInt("popup_text_color",            settings.textColor)
            .putInt("popup_divider_color",         settings.dividerColor)
            .putFloat("popup_scale",               settings.scale)
            .apply()
    }

    // ─── Helper: seed color cho mỗi theme ─────────────────────────────────────

    /** Màu primary seed của mỗi theme (dùng để sync overlay colors) */
    val AppTheme.seedColor: Int
        get() = when (this) {
            AppTheme.SYSTEM -> Color.parseColor("#6200EE")
            AppTheme.LIGHT  -> Color.parseColor("#1976D2")
            AppTheme.DARK   -> Color.parseColor("#BB86FC")
            AppTheme.PURPLE -> Color.parseColor("#6650A4")
            AppTheme.OCEAN  -> Color.parseColor("#006688")
        }
}
