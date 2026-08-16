package com.dybe.autoskip.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.dybe.autoskip.R
import com.dybe.autoskip.models.ActivationMode
import com.dybe.autoskip.models.AppLanguage
import com.dybe.autoskip.settings.AppPreferences
import com.dybe.autoskip.settings.SettingsViewModel

/**
 * SettingsScreen
 *
 * Full settings UI. All text comes from strings.xml (no hardcoded strings).
 * Only settings that have an actual effect on app behavior are active;
 * unimplemented features are disabled and labeled "Coming Soon".
 *
 * Sections:
 *  1. General   — auto-start, notifications, language
 *  2. Automation — detection sensitivity, tap delay, cooldown
 *  3. Debug     — debug logs (active), detection boxes (disabled), OCR text (disabled)
 *  4. Data      — reset (active), export/import (disabled / Coming Soon)
 *
 * Note: Appearance options (cursor, border, themes) belong to the Appearance
 * menu in the Navigation Drawer and are intentionally absent here.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    navController: NavController,
    viewModel: SettingsViewModel = viewModel()
) {
    val prefs by viewModel.uiState.collectAsState()
    var showResetDialog by remember { mutableStateOf(false) }

    // Reset confirmation dialog
    if (showResetDialog) {
        ResetConfirmationDialog(
            onConfirm = {
                viewModel.resetAllSettings()
                showResetDialog = false
            },
            onDismiss = { showResetDialog = false }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings_title)) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.btn_back)
                        )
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
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            GeneralSection(
                prefs = prefs,
                onUpdate = viewModel::updateGeneral,
                onLanguageSelected = viewModel::updateLanguage,
                onActivationModeChanged = { mode ->
                    viewModel.updateActivationMode(mode, dontAskAgain = false)
                },
                onAutoStartYoutube = viewModel::updateAutoStartOnYoutube
            )
            AutomationSection(prefs = prefs, onUpdate = viewModel::updateAutomation)
            DebugSection(prefs = prefs, onUpdate = viewModel::updateDebug)
            DataSection(onResetClick = { showResetDialog = true })
            Spacer(Modifier.height(16.dp))
        }
    }
}

// ─── Section: General ────────────────────────────────────────────────────────

@Composable
private fun GeneralSection(
    prefs: AppPreferences,
    onUpdate: (autoStart: Boolean, notifications: Boolean) -> Unit,
    onLanguageSelected: (AppLanguage) -> Unit,
    onActivationModeChanged: (ActivationMode) -> Unit,
    onAutoStartYoutube: (Boolean) -> Unit
) {
    SettingsSection(title = stringResource(R.string.settings_section_general)) {
        // Auto-start: reads from AppPreferences; writes back via onUpdate.
        SettingSwitch(
            title = stringResource(R.string.settings_auto_start_title),
            description = stringResource(R.string.settings_auto_start_desc),
            checked = prefs.autoStart,
            onCheckedChange = { onUpdate(it, prefs.notificationsEnabled) }
        )

        HorizontalDivider()

        // Notifications: controls whether a foreground notification is shown.
        SettingSwitch(
            title = stringResource(R.string.settings_notifications_title),
            description = stringResource(R.string.settings_notifications_desc),
            checked = prefs.notificationsEnabled,
            onCheckedChange = { onUpdate(prefs.autoStart, it) }
        )

        HorizontalDivider()

        // Auto-start on YouTube (default: off)
        SettingSwitch(
            title = stringResource(R.string.settings_auto_start_youtube_title),
            description = stringResource(R.string.settings_auto_start_youtube_desc),
            checked = prefs.autoStartOnYoutube,
            onCheckedChange = onAutoStartYoutube
        )

        HorizontalDivider()

        // Activation Mode — Direct vs Popup
        ActivationModeSection(
            currentMode = prefs.activationMode,
            onModeChanged = onActivationModeChanged
        )

        HorizontalDivider()

        // Language selector
        LanguageSettingItem(
            currentLanguage = prefs.appLanguage,
            onLanguageSelected = onLanguageSelected
        )
    }
}

@Composable
private fun LanguageSettingItem(
    currentLanguage: AppLanguage,
    onLanguageSelected: (AppLanguage) -> Unit
) {
    var showDialog by remember { mutableStateOf(false) }

    val currentText = when (currentLanguage) {
        AppLanguage.SYSTEM -> stringResource(R.string.settings_language_system)
        AppLanguage.ENGLISH -> stringResource(R.string.settings_language_english)
        AppLanguage.VIETNAMESE -> stringResource(R.string.settings_language_vietnamese)
    }

    ListItem(
        headlineContent = {
            Text(
                text = stringResource(R.string.settings_language_title),
                fontWeight = FontWeight.Medium
            )
        },
        supportingContent = {
            Text(text = stringResource(R.string.settings_language_desc))
        },
        trailingContent = {
            Text(
                text = currentText,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary
            )
        },
        modifier = Modifier.clickable { showDialog = true }
    )

    if (showDialog) {
        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text(stringResource(R.string.settings_language_title)) },
            text = {
                Column {
                    val options = listOf(
                        AppLanguage.SYSTEM to stringResource(R.string.settings_language_system),
                        AppLanguage.ENGLISH to stringResource(R.string.settings_language_english),
                        AppLanguage.VIETNAMESE to stringResource(R.string.settings_language_vietnamese)
                    )
                    options.forEach { (lang, label) ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onLanguageSelected(lang)
                                    showDialog = false
                                }
                                .padding(vertical = 8.dp)
                        ) {
                            RadioButton(
                                selected = (currentLanguage == lang),
                                onClick = {
                                    onLanguageSelected(lang)
                                    showDialog = false
                                }
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(text = label, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showDialog = false }) {
                    Text(stringResource(R.string.btn_cancel))
                }
            }
        )
    }
}

// ─── Activation Mode Setting ──────────────────────────────────────────────────

/**
 * ActivationModeSection — Radio group cho phép người dùng chọn cách điều khiển AutoSkip.
 *
 * Thay đổi mode CHỈ lưu preference — KHÔNG tự động bật/tắt automation.
 * "Không hỏi lại" bị đặt lại về false khi user chủ động thay đổi ở đây (Settings là nguồn chân lý).
 */
@Composable
private fun ActivationModeSection(
    currentMode: ActivationMode,
    onModeChanged: (ActivationMode) -> Unit
) {
    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
        Text(
            text = stringResource(R.string.settings_activation_mode_title),
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = stringResource(R.string.settings_activation_mode_desc),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(8.dp))

        // Option: Trực tiếp
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onModeChanged(ActivationMode.DIRECT) }
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RadioButton(
                selected = currentMode == ActivationMode.DIRECT,
                onClick = { onModeChanged(ActivationMode.DIRECT) }
            )
            Spacer(Modifier.width(8.dp))
            Column {
                Text(
                    text = stringResource(R.string.dialog_mode_direct),
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
                )
                Text(
                    text = stringResource(R.string.dialog_mode_direct_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Option: Popup
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onModeChanged(ActivationMode.POPUP) }
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RadioButton(
                selected = currentMode == ActivationMode.POPUP,
                onClick = { onModeChanged(ActivationMode.POPUP) }
            )
            Spacer(Modifier.width(8.dp))
            Column {
                Text(
                    text = stringResource(R.string.dialog_mode_popup),
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
                )
                Text(
                    text = stringResource(R.string.dialog_mode_popup_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

// ─── Section: Automation ─────────────────────────────────────────────────────

@Composable
private fun AutomationSection(
    prefs: AppPreferences,
    onUpdate: (sensitivity: Float, enableImageVerification: Boolean, imageMatchThreshold: Float, tapDelay: Float, cooldown: Float) -> Unit
) {
    // Local slider state — we persist only when the user lifts their finger
    // (onValueChangeFinished) to avoid hammering DataStore on every frame.
    var sensitivity by remember(prefs.detectionSensitivity) { mutableStateOf(prefs.detectionSensitivity) }
    var tapDelay by remember(prefs.tapDelayMs) { mutableStateOf(prefs.tapDelayMs) }
    var cooldown by remember(prefs.cooldownMs) { mutableStateOf(prefs.cooldownMs) }

    SettingsSection(title = stringResource(R.string.settings_section_automation)) {

        // Detection sensitivity (0.80 – 1.00, step 0.01)
        SettingSlider(
            title = stringResource(R.string.settings_sensitivity_title),
            description = stringResource(R.string.settings_sensitivity_desc),
            value = sensitivity,
            onValueChange = { sensitivity = it },
            onValueChangeFinished = { onUpdate(sensitivity, prefs.enableImageVerification, prefs.imageMatchThreshold, tapDelay, cooldown) },
            valueRange = 0.80f..1.00f,
            valueLabel = String.format("%.2f", sensitivity),
            startLabel = stringResource(R.string.settings_sensitivity_low),
            endLabel = stringResource(R.string.settings_sensitivity_high)
        )

        HorizontalDivider()

        // Tap delay (0 – 500 ms)
        SettingSlider(
            title = stringResource(R.string.settings_tap_delay_title, tapDelay.toInt()),
            description = stringResource(R.string.settings_tap_delay_desc),
            value = tapDelay,
            onValueChange = { tapDelay = it },
            onValueChangeFinished = { onUpdate(sensitivity, prefs.enableImageVerification, prefs.imageMatchThreshold, tapDelay, cooldown) },
            valueRange = 0f..500f,
            valueLabel = "${tapDelay.toInt()} ms",
            startLabel = stringResource(R.string.settings_delay_fast),
            endLabel = stringResource(R.string.settings_delay_slow)
        )

        HorizontalDivider()

        // Cooldown between taps (300 – 3000 ms)
        SettingSlider(
            title = stringResource(R.string.settings_cooldown_title, cooldown.toInt()),
            description = stringResource(R.string.settings_cooldown_desc),
            value = cooldown,
            onValueChange = { cooldown = it },
            onValueChangeFinished = { onUpdate(sensitivity, prefs.enableImageVerification, prefs.imageMatchThreshold, tapDelay, cooldown) },
            valueRange = 300f..3000f,
            valueLabel = "${cooldown.toInt()} ms",
            startLabel = stringResource(R.string.settings_delay_fast),
            endLabel = stringResource(R.string.settings_delay_slow)
        )
    }
}

// ─── Section: Debug ───────────────────────────────────────────────────────────

@Composable
private fun DebugSection(
    prefs: AppPreferences,
    onUpdate: (debugLogs: Boolean, boxes: Boolean, ocr: Boolean) -> Unit
) {
    SettingsSection(title = stringResource(R.string.settings_section_debug)) {

        // Debug logs — ACTIVE: writes to Logcat when enabled.
        SettingSwitch(
            title = stringResource(R.string.settings_debug_logs_title),
            description = stringResource(R.string.settings_debug_logs_desc),
            checked = prefs.debugLogsEnabled,
            onCheckedChange = { onUpdate(it, prefs.showDetectionBoxes, prefs.showOcrText) }
        )

        HorizontalDivider()

        // Detection boxes — NOT YET IMPLEMENTED. Disabled with "Coming Soon" badge.
        // TODO: Enable when the overlay drawing pipeline supports bounding boxes.
        SettingSwitch(
            title = stringResource(R.string.settings_debug_boxes_title),
            description = stringResource(R.string.settings_debug_boxes_desc),
            checked = false,
            onCheckedChange = { /* not yet implemented */ },
            enabled = false,
            badge = stringResource(R.string.label_coming_soon)
        )

        HorizontalDivider()

        // OCR text overlay — NOT YET IMPLEMENTED. Disabled with "Coming Soon" badge.
        // TODO: Enable when the ML Kit OCR pass surfaces text to the overlay layer.
        SettingSwitch(
            title = stringResource(R.string.settings_debug_ocr_title),
            description = stringResource(R.string.settings_debug_ocr_desc),
            checked = false,
            onCheckedChange = { /* not yet implemented */ },
            enabled = false,
            badge = stringResource(R.string.label_coming_soon)
        )
    }
}

// ─── Section: Data ────────────────────────────────────────────────────────────

@Composable
private fun DataSection(onResetClick: () -> Unit) {
    SettingsSection(title = stringResource(R.string.settings_section_data)) {

        // Reset all settings — ACTIVE: shows a confirmation dialog before clearing.
        ListItem(
            headlineContent = {
                Text(
                    stringResource(R.string.settings_reset_title),
                    color = MaterialTheme.colorScheme.error,
                    fontWeight = FontWeight.Medium
                )
            },
            supportingContent = {
                Text(stringResource(R.string.settings_reset_desc))
            },
            trailingContent = {
                OutlinedButton(
                    onClick = onResetClick,
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text(stringResource(R.string.settings_reset_title))
                }
            }
        )

        HorizontalDivider()

        // Export configuration — NOT YET IMPLEMENTED.
        // TODO: Implement file export using ActivityResultContracts.CreateDocument.
        ListItem(
            headlineContent = {
                Text(
                    stringResource(R.string.settings_export_title),
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                )
            },
            supportingContent = {
                Text(
                    stringResource(R.string.settings_export_desc),
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
                )
            },
            trailingContent = {
                ComingSoonBadge()
            }
        )

        HorizontalDivider()

        // Import configuration — NOT YET IMPLEMENTED.
        // TODO: Implement file import using ActivityResultContracts.OpenDocument.
        ListItem(
            headlineContent = {
                Text(
                    stringResource(R.string.settings_import_title),
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                )
            },
            supportingContent = {
                Text(
                    stringResource(R.string.settings_import_desc),
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
                )
            },
            trailingContent = {
                ComingSoonBadge()
            }
        )
    }
}

// ─── Reset Confirmation Dialog ────────────────────────────────────────────────

@Composable
private fun ResetConfirmationDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_reset_dialog_title)) },
        text = { Text(stringResource(R.string.settings_reset_dialog_body)) },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                colors = ButtonDefaults.textButtonColors(
                    contentColor = MaterialTheme.colorScheme.error
                )
            ) {
                Text(stringResource(R.string.btn_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.btn_cancel))
            }
        }
    )
}

// ─── Reusable Composables ─────────────────────────────────────────────────────

/**
 * SettingsSection — Card container with a bold section title.
 * Add new settings by placing [SettingSwitch] or [SettingSlider] inside [content].
 */
@Composable
private fun SettingsSection(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
        )
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column { content() }
        }
    }
}

/**
 * SettingSwitch — Reusable row with a title, optional description, optional badge, and a Switch.
 *
 * @param enabled  When false the row is dimmed and the switch is non-interactive.
 *                 Use for features that are not yet implemented.
 * @param badge    Optional short label shown next to the title (e.g. "Coming Soon").
 */
@Composable
private fun SettingSwitch(
    title: String,
    description: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true,
    badge: String? = null
) {
    val contentAlpha = if (enabled) 1f else 0.38f

    ListItem(
        headlineContent = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = title,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = contentAlpha)
                )
                if (badge != null) {
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Text(
                            text = badge,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        },
        supportingContent = if (description != null) {
            {
                Text(
                    text = description,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = contentAlpha)
                )
            }
        } else null,
        trailingContent = {
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                enabled = enabled
            )
        }
    )
}

/**
 * SettingSlider — Reusable row with a title, description, a Slider, and
 * start/end range labels. Persists only on [onValueChangeFinished] to avoid
 * flooding DataStore with intermediate values while dragging.
 */
@Composable
private fun SettingSlider(
    title: String,
    description: String? = null,
    value: Float,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: (() -> Unit)? = null,
    valueRange: ClosedFloatingPointRange<Float>,
    valueLabel: String,
    startLabel: String = "",
    endLabel: String = ""
) {
    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                modifier = Modifier.weight(1f)
            )
            Text(
                text = valueLabel,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary
            )
        }

        if (description != null) {
            Spacer(Modifier.height(2.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Slider(
            value = value,
            onValueChange = onValueChange,
            onValueChangeFinished = onValueChangeFinished,
            valueRange = valueRange,
            modifier = Modifier.fillMaxWidth()
        )

        if (startLabel.isNotEmpty() || endLabel.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    startLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    endLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/** Small pill badge used to indicate a feature is not yet available. */
@Composable
private fun ComingSoonBadge() {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Text(
            text = stringResource(R.string.label_coming_soon),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}
