package com.dybe.autoskip.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import com.dybe.autoskip.models.AppTheme

// ─── Color Schemes ────────────────────────────────────────────────────────────

private val PurpleDarkScheme = darkColorScheme(
    primary = Purple80,
    secondary = PurpleGrey80,
    tertiary = Pink80
)
private val PurpleLightScheme = lightColorScheme(
    primary = Purple40,
    secondary = PurpleGrey40,
    tertiary = Pink40
)

private val OceanDarkScheme = darkColorScheme(
    primary = Ocean80,
    secondary = OceanGrey80,
    tertiary = OceanAccent80
)
private val OceanLightScheme = lightColorScheme(
    primary = Ocean40,
    secondary = OceanGrey40,
    tertiary = OceanAccent40
)

private val LightScheme = lightColorScheme(
    primary = LightBlue40,
    secondary = LightBlueGrey40,
    tertiary = LightAccent40
)

private val DarkScheme = darkColorScheme(
    primary = Dark80,
    secondary = DarkGrey80,
    tertiary = DarkAccent80
)

// ─── AutoSkipTheme ────────────────────────────────────────────────────────────

/**
 * AutoSkipTheme — Compose theme wrapper.
 *
 * Nhận [appTheme] từ [AppSettings] để áp dụng màu sắc phù hợp.
 * Khi [appTheme] = SYSTEM: tự động theo Light/Dark của hệ thống.
 */
@Composable
fun AutoSkipTheme(
    appTheme: AppTheme = AppTheme.PURPLE,
    content: @Composable () -> Unit
) {
    val isDark = isSystemInDarkTheme()

    val colorScheme = when (appTheme) {
        AppTheme.SYSTEM -> if (isDark) PurpleDarkScheme else PurpleLightScheme
        AppTheme.LIGHT  -> LightScheme
        AppTheme.DARK   -> DarkScheme
        AppTheme.PURPLE -> if (isDark) PurpleDarkScheme else PurpleLightScheme
        AppTheme.OCEAN  -> if (isDark) OceanDarkScheme else OceanLightScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}