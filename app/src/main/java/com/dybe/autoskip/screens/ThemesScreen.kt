package com.dybe.autoskip.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.dybe.autoskip.R
import com.dybe.autoskip.models.AppTheme
import com.dybe.autoskip.settings.AppSettings

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThemesScreen(navController: NavController) {
    val context = LocalContext.current

    val currentTheme by AppSettings.appTheme.collectAsState()
    val currentSync by AppSettings.syncOverlayColors.collectAsState()

    var selectedTheme by remember { mutableStateOf(currentTheme) }
    var syncOverlay by remember { mutableStateOf(currentSync) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.themes_title)) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.btn_back))
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {

            // ── Header ────────────────────────────────────────────────────────
            Text(
                stringResource(R.string.themes_description),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // ── Theme Cards ───────────────────────────────────────────────────
            themeOptions().forEach { themeOption ->
                ThemeCard(
                    themeOption = themeOption,
                    isSelected = selectedTheme == themeOption.theme,
                    onClick = { selectedTheme = themeOption.theme }
                )
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

            // ── Sync overlay colors ───────────────────────────────────────────
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            stringResource(R.string.themes_sync_overlay_title),
                            fontWeight = FontWeight.SemiBold,
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            stringResource(R.string.themes_sync_overlay_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Switch(
                        checked = syncOverlay,
                        onCheckedChange = { syncOverlay = it }
                    )
                }
            }

            // ── Apply button ──────────────────────────────────────────────────
            Button(
                onClick = {
                    AppSettings.updateTheme(context, selectedTheme, syncOverlay)
                    navController.popBackStack()
                },
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(stringResource(R.string.themes_btn_apply), fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

// ─── Theme Card ───────────────────────────────────────────────────────────────

@Composable
private fun ThemeCard(
    themeOption: ThemeOption,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val borderColor by animateColorAsState(
        if (isSelected) themeOption.primaryColor else Color.Transparent,
        label = "themeCardBorder"
    )
    val bgColor by animateColorAsState(
        if (isSelected) themeOption.primaryColor.copy(alpha = 0.06f)
        else MaterialTheme.colorScheme.surface,
        label = "themeCardBg"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(bgColor)
            .border(
                width = if (isSelected) 2.dp else 1.dp,
                color = if (isSelected) borderColor else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f),
                shape = RoundedCornerShape(16.dp)
            )
            .clickable { onClick() }
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Color palette preview circles
        Box(modifier = Modifier.size(52.dp)) {
            Box(
                modifier = Modifier.size(52.dp).clip(CircleShape)
                    .background(themeOption.secondaryColor.copy(alpha = 0.3f))
            )
            Box(
                modifier = Modifier.size(36.dp).align(Alignment.Center)
                    .clip(CircleShape).background(themeOption.primaryColor)
            )
            Box(
                modifier = Modifier.size(14.dp).align(Alignment.BottomEnd)
                    .clip(CircleShape).background(themeOption.accentColor)
                    .border(1.5.dp, Color.White, CircleShape)
            )
        }

        Spacer(modifier = Modifier.width(16.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                themeOption.name,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.bodyLarge,
                color = if (isSelected) themeOption.primaryColor else MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(2.dp))
            Text(
                themeOption.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Selected checkmark
        if (isSelected) {
            Box(
                modifier = Modifier.size(28.dp).clip(CircleShape)
                    .background(themeOption.primaryColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.Check,
                    contentDescription = stringResource(R.string.label_selected),
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

// ─── Theme Data ───────────────────────────────────────────────────────────────

private data class ThemeOption(
    val theme: AppTheme,
    val name: String,
    val description: String,
    val primaryColor: Color,
    val secondaryColor: Color,
    val accentColor: Color
)

/**
 * Returns the list of available themes with names and descriptions sourced from
 * string resources. Called as a Composable so that [stringResource] can be used.
 */
@Composable
private fun themeOptions(): List<ThemeOption> = listOf(
    ThemeOption(
        theme = AppTheme.SYSTEM,
        name = stringResource(R.string.theme_system_name),
        description = stringResource(R.string.theme_system_desc),
        primaryColor = Color(0xFF6650A4),
        secondaryColor = Color(0xFFCCC2DC),
        accentColor = Color(0xFF7D5260)
    ),
    ThemeOption(
        theme = AppTheme.PURPLE,
        name = stringResource(R.string.theme_purple_name),
        description = stringResource(R.string.theme_purple_desc),
        primaryColor = Color(0xFF6650A4),
        secondaryColor = Color(0xFFD0BCFF),
        accentColor = Color(0xFF7D5260)
    ),
    ThemeOption(
        theme = AppTheme.LIGHT,
        name = stringResource(R.string.theme_light_name),
        description = stringResource(R.string.theme_light_desc),
        primaryColor = Color(0xFF1976D2),
        secondaryColor = Color(0xFFBBDEFB),
        accentColor = Color(0xFF0288D1)
    ),
    ThemeOption(
        theme = AppTheme.DARK,
        name = stringResource(R.string.theme_dark_name),
        description = stringResource(R.string.theme_dark_desc),
        primaryColor = Color(0xFFBB86FC),
        secondaryColor = Color(0xFF3700B3),
        accentColor = Color(0xFF03DAC6)
    ),
    ThemeOption(
        theme = AppTheme.OCEAN,
        name = stringResource(R.string.theme_ocean_name),
        description = stringResource(R.string.theme_ocean_desc),
        primaryColor = Color(0xFF006688),
        secondaryColor = Color(0xFF80D8FF),
        accentColor = Color(0xFF00838F)
    )
)
