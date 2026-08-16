package com.dybe.autoskip

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.activity.compose.setContent
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.core.os.LocaleListCompat
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.dybe.autoskip.models.AppLanguage
import com.dybe.autoskip.screens.AboutScreen
import com.dybe.autoskip.screens.BorderScreen
import com.dybe.autoskip.screens.CursorScreen
import com.dybe.autoskip.screens.DashboardScreen
import com.dybe.autoskip.screens.PopupAppearanceScreen
import com.dybe.autoskip.screens.SettingsScreen
import com.dybe.autoskip.screens.SetupScreen
import com.dybe.autoskip.screens.ThemesScreen
import com.dybe.autoskip.services.ServiceState
import com.dybe.autoskip.settings.AppSettings
import com.dybe.autoskip.settings.SettingsRepository
import com.dybe.autoskip.ui.theme.AutoSkipTheme
import com.dybe.autoskip.utils.isAccessibilityEnabled
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Load settings từ SharedPreferences
        AppSettings.init(this)
        ServiceState.init(this)

        // Load saved language and sync with AppCompatDelegate
        val repo = SettingsRepository(this)
        try {
            val prefs = runBlocking { repo.settingsFlow.first() }
            val locales = when (prefs.appLanguage) {
                AppLanguage.SYSTEM -> LocaleListCompat.getEmptyLocaleList()
                AppLanguage.ENGLISH -> LocaleListCompat.forLanguageTags("en")
                AppLanguage.VIETNAMESE -> LocaleListCompat.forLanguageTags("vi")
            }
            AppCompatDelegate.setApplicationLocales(locales)
        } catch (_: Exception) {}

        // Kiểm tra quyền Accessibility để chọn màn hình khởi đầu.
        // KHÔNG tự động bật automation — người dùng phải nhấn nút "Bật tự động hóa".
        val hasPermission = isAccessibilityEnabled(this)
        val startDestination = if (hasPermission) "dashboard" else "setup"

        setContent {
            // Observe theme để UI recompose khi user đổi theme
            val appTheme by AppSettings.appTheme.collectAsState()

            AutoSkipTheme(appTheme = appTheme) {
                val navController = rememberNavController()
                NavHost(navController = navController, startDestination = startDestination) {
                    composable("setup")            { SetupScreen(navController) }
                    composable("dashboard")         { DashboardScreen(navController) }
                    composable("cursor")            { CursorScreen(navController) }
                    composable("border")            { BorderScreen(navController) }
                    composable("themes")            { ThemesScreen(navController) }
                    composable("settings")          { SettingsScreen(navController) }
                    composable("about")             { AboutScreen(navController) }
                    composable("popup_appearance")  { PopupAppearanceScreen(navController) }
                }
            }
        }
    }
}