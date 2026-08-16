package com.dybe.autoskip.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.dybe.autoskip.R
import com.dybe.autoskip.models.PopupAppearanceSettings
import com.dybe.autoskip.settings.AppSettings
import java.util.Locale

// ─── Popup Appearance Settings Screen ────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PopupAppearanceScreen(navController: NavController) {
    val context = LocalContext.current

    val savedSettings by AppSettings.popupSettings.collectAsState()
    var settings by remember { mutableStateOf(savedSettings) }

    // Persist settings when the user leaves the screen
    DisposableEffect(Unit) {
        onDispose { AppSettings.updatePopup(context, settings) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.popup_settings_title)) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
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
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // ── Live Preview ─────────────────────────────────────────────────
            PopupSectionCard(title = stringResource(R.string.popup_section_preview)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                    contentAlignment = Alignment.Center
                ) {
                    AutoSkipPopupPreview(
                        settings = settings,
                        isEnabled = true
                    )
                }
            }

            // ── Background Color ─────────────────────────────────────────────
            PopupSectionCard(title = stringResource(R.string.popup_section_bg_color)) {
                PopupColorPickerRow(
                    selectedColor = Color(settings.backgroundColor),
                    colors = POPUP_BG_COLORS,
                    onColorSelected = { settings = settings.copy(backgroundColor = it.toArgb()) }
                )
                Spacer(modifier = Modifier.height(12.dp))
                CustomColorPicker(
                    color = Color(settings.backgroundColor),
                    onColorChanged = { settings = settings.copy(backgroundColor = it.toArgb()) }
                )
            }

            // ── Power Button Color (Enabled) ─────────────────────────────────
            PopupSectionCard(title = stringResource(R.string.popup_section_power_enabled)) {
                PopupColorPickerRow(
                    selectedColor = Color(settings.powerEnabledColor),
                    colors = POPUP_BUTTON_COLORS,
                    onColorSelected = { settings = settings.copy(powerEnabledColor = it.toArgb()) }
                )
                Spacer(modifier = Modifier.height(12.dp))
                CustomColorPicker(
                    color = Color(settings.powerEnabledColor),
                    onColorChanged = { settings = settings.copy(powerEnabledColor = it.toArgb()) }
                )
            }

            // ── Power Button Color (Disabled) ────────────────────────────────
            PopupSectionCard(title = stringResource(R.string.popup_section_power_disabled)) {
                PopupColorPickerRow(
                    selectedColor = Color(settings.powerDisabledColor),
                    colors = POPUP_BUTTON_COLORS,
                    onColorSelected = { settings = settings.copy(powerDisabledColor = it.toArgb()) }
                )
                Spacer(modifier = Modifier.height(12.dp))
                CustomColorPicker(
                    color = Color(settings.powerDisabledColor),
                    onColorChanged = { settings = settings.copy(powerDisabledColor = it.toArgb()) }
                )
            }

            // ── Close Button Color ───────────────────────────────────────────
            PopupSectionCard(title = stringResource(R.string.popup_section_close_color)) {
                PopupColorPickerRow(
                    selectedColor = Color(settings.closeColor),
                    colors = POPUP_BUTTON_COLORS,
                    onColorSelected = { settings = settings.copy(closeColor = it.toArgb()) }
                )
                Spacer(modifier = Modifier.height(12.dp))
                CustomColorPicker(
                    color = Color(settings.closeColor),
                    onColorChanged = { settings = settings.copy(closeColor = it.toArgb()) }
                )
            }

            // ── Text Color ───────────────────────────────────────────────────
            PopupSectionCard(title = stringResource(R.string.popup_section_text_color)) {
                PopupColorPickerRow(
                    selectedColor = Color(settings.textColor),
                    colors = POPUP_TEXT_COLORS,
                    onColorSelected = { settings = settings.copy(textColor = it.toArgb()) }
                )
                Spacer(modifier = Modifier.height(12.dp))
                CustomColorPicker(
                    color = Color(settings.textColor),
                    onColorChanged = { settings = settings.copy(textColor = it.toArgb()) }
                )
            }

            // ── Scale Slider ─────────────────────────────────────────────────
            PopupSectionCard(
                title = stringResource(
                    R.string.popup_section_size,
                    String.format(Locale.getDefault(), "%.1f", settings.scale)
                )
            ) {
                Slider(
                    value = settings.scale,
                    onValueChange = { settings = settings.copy(scale = it) },
                    valueRange = 0.5f..2.0f,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        "0.5×",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        "2.0×",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // ── Save Button ──────────────────────────────────────────────────
            Button(
                onClick = {
                    AppSettings.updatePopup(context, settings)
                    navController.popBackStack()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(
                    stringResource(R.string.btn_save_changes),
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

// ─── Reusable Popup Preview Composable ───────────────────────────────────────

/**
 * AutoSkipPopupPreview — Compose rendition of the floating AutoSkip popup.
 *
 * This composable is the single source of truth for the popup's visual appearance.
 * Used here for the live settings preview. The real floating popup (PopupController)
 * reads the same [PopupAppearanceSettings] from AppSettings to stay visually in sync.
 *
 * @param settings  The current popup appearance settings.
 * @param isEnabled Whether to show the power icon in the "enabled" (active) state.
 */
@Composable
fun AutoSkipPopupPreview(
    settings: PopupAppearanceSettings,
    isEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    val scale = settings.scale
    val bgColor by animateColorAsState(
        targetValue = Color(settings.backgroundColor),
        animationSpec = tween(200),
        label = "popupBg"
    )
    val textColor by animateColorAsState(
        targetValue = Color(settings.textColor),
        animationSpec = tween(200),
        label = "popupText"
    )
    val dividerColor by animateColorAsState(
        targetValue = Color(settings.dividerColor),
        animationSpec = tween(200),
        label = "popupDivider"
    )
    val powerColor by animateColorAsState(
        targetValue = if (isEnabled) Color(settings.powerEnabledColor) else Color(settings.powerDisabledColor),
        animationSpec = tween(200),
        label = "popupPower"
    )
    val closeColor by animateColorAsState(
        targetValue = Color(settings.closeColor),
        animationSpec = tween(200),
        label = "popupClose"
    )

    // Scale helpers (base values match PopupController's dp() values)
    fun scaled(base: Dp): Dp = base * scale

    Row(
        modifier = modifier
            .shadow(elevation = scaled(8.dp), shape = RoundedCornerShape(scaled(24.dp)))
            .clip(RoundedCornerShape(scaled(24.dp)))
            .background(bgColor)
            .padding(horizontal = scaled(10.dp), vertical = scaled(6.dp)),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(scaled(4.dp))
    ) {
        // Drag handle
        Text(
            text = "║",
            color = textColor.copy(alpha = 0.8f),
            fontSize = (16 * scale).sp,
            modifier = Modifier.padding(end = scaled(4.dp))
        )

        // "AutoSkip" label
        Text(
            text = "AutoSkip",
            color = textColor,
            fontSize = (14 * scale).sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(end = scaled(4.dp))
        )

        // Divider
        Box(
            modifier = Modifier
                .width(1.dp)
                .height(scaled(24.dp))
                .background(dividerColor)
        )

        // Power button
        Icon(
            imageVector = Icons.Default.PowerSettingsNew,
            contentDescription = null,
            tint = powerColor,
            modifier = Modifier
                .padding(scaled(6.dp))
                .size(scaled(20.dp))
        )

        // Divider 2
        Box(
            modifier = Modifier
                .width(1.dp)
                .height(scaled(24.dp))
                .background(dividerColor)
        )

        // Close button
        Icon(
            imageVector = Icons.Default.Close,
            contentDescription = null,
            tint = closeColor,
            modifier = Modifier
                .padding(scaled(6.dp))
                .size(scaled(20.dp))
        )
    }
}

// ─── Custom Color Picker (Hex + RGB sliders) ──────────────────────────────────

@Composable
private fun CustomColorPicker(
    color: Color,
    onColorChanged: (Color) -> Unit
) {
    // Derive initial hex ignoring alpha for simplicity in display
    val initialHex = remember(color) {
        val argb = color.toArgb()
        String.format("%06X", argb and 0xFFFFFF)
    }

    var hexText by remember(color) { mutableStateOf(initialHex) }
    var rSlider by remember(color) { mutableStateOf(color.red) }
    var gSlider by remember(color) { mutableStateOf(color.green) }
    var bSlider by remember(color) { mutableStateOf(color.blue) }
    var hexError by remember { mutableStateOf(false) }

    // Helper: rebuild color from r/g/b preserving existing alpha
    fun colorFromRgb(r: Float, g: Float, b: Float): Color {
        val alpha = color.alpha
        return Color(r, g, b, alpha)
    }

    // Sync: sliders → hex + color
    fun onSliderChange(r: Float, g: Float, b: Float) {
        rSlider = r; gSlider = g; bSlider = b
        hexError = false
        val newColor = colorFromRgb(r, g, b)
        hexText = String.format("%06X", newColor.toArgb() and 0xFFFFFF)
        onColorChanged(newColor)
    }

    // Sync: hex → sliders + color
    fun onHexCommit(hex: String) {
        val cleaned = hex.trimStart('#').take(6)
        try {
            val parsed = android.graphics.Color.parseColor("#$cleaned")
            val c = Color(parsed)
            rSlider = c.red; gSlider = c.green; bSlider = c.blue
            hexError = false
            onColorChanged(Color(parsed).copy(alpha = color.alpha))
        } catch (_: Exception) {
            hexError = true
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Current color swatch + hex field
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(color)
                    .border(1.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
            )
            OutlinedTextField(
                value = hexText,
                onValueChange = { hexText = it.trimStart('#').take(6).uppercase() },
                label = { Text("HEX") },
                prefix = { Text("#") },
                isError = hexError,
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii),
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(10.dp)
            )
            // Apply hex on trailing button
            TextButton(
                onClick = { onHexCommit(hexText) },
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(stringResource(R.string.btn_apply), fontWeight = FontWeight.SemiBold)
            }
        }

        if (hexError) {
            Text(
                text = stringResource(R.string.popup_hex_invalid),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.labelSmall
            )
        }

        // RGB Sliders
        RgbSliderRow(
            label = "R",
            value = rSlider,
            trackColor = Color.Red,
            onValueChange = { onSliderChange(it, gSlider, bSlider) }
        )
        RgbSliderRow(
            label = "G",
            value = gSlider,
            trackColor = Color(0xFF4CAF50),
            onValueChange = { onSliderChange(rSlider, it, bSlider) }
        )
        RgbSliderRow(
            label = "B",
            value = bSlider,
            trackColor = Color(0xFF2196F3),
            onValueChange = { onSliderChange(rSlider, gSlider, it) }
        )
    }
}

@Composable
private fun RgbSliderRow(
    label: String,
    value: Float,
    trackColor: Color,
    onValueChange: (Float) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = trackColor,
            modifier = Modifier.width(14.dp),
            textAlign = TextAlign.Center
        )
        Text(
            text = (value * 255).toInt().toString(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(28.dp),
            textAlign = TextAlign.End
        )
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = 0f..1f,
            modifier = Modifier.weight(1f),
            colors = SliderDefaults.colors(
                thumbColor = trackColor,
                activeTrackColor = trackColor,
                inactiveTrackColor = trackColor.copy(alpha = 0.25f)
            )
        )
    }
}

// ─── Color Picker Row (preset circles) ───────────────────────────────────────

@Composable
private fun PopupColorPickerRow(
    selectedColor: Color,
    colors: List<Color>,
    onColorSelected: (Color) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        colors.forEach { c ->
            val isSelected = c.toArgb() == selectedColor.toArgb()
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(c)
                    .border(
                        width = if (isSelected) 3.dp else 1.dp,
                        color = if (isSelected) MaterialTheme.colorScheme.primary
                        else Color.Gray.copy(alpha = 0.4f),
                        shape = CircleShape
                    )
                    .clickable { onColorSelected(c) }
            )
        }
    }
}

// ─── Section Card ─────────────────────────────────────────────────────────────

@Composable
private fun PopupSectionCard(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary
            )
            content()
        }
    }
}

// ─── Color Palettes ───────────────────────────────────────────────────────────

private val POPUP_BG_COLORS = listOf(
    Color(0xFF111111),  // Black
    Color(0xFFFFFFFF),  // White
    Color(0xFF6650A4),  // Purple
    Color(0xFF1976D2),  // Blue
    Color(0xFF2E7D32),  // Green
    Color(0xFFD32F2F),  // Red
    Color(0xFFE65100),  // Orange
    Color(0xFF00838F)   // Cyan/Teal
)

private val POPUP_BUTTON_COLORS = listOf(
    Color(0xFF4CAF50),  // Green
    Color(0xFFE57373),  // Red
    Color(0xFF2196F3),  // Blue
    Color(0xFFFFB300),  // Amber
    Color(0xFFFFFFFF),  // White
    Color(0xFFAAAAAA),  // Grey
    Color(0xFF9C27B0),  // Purple
    Color(0xFF00BCD4)   // Cyan
)

private val POPUP_TEXT_COLORS = listOf(
    Color(0xFFFFFFFF),  // White
    Color(0xFF000000),  // Black
    Color(0xFFD0BCFF),  // Light purple
    Color(0xFF90CAF9),  // Light blue
    Color(0xFFA5D6A7),  // Light green
    Color(0xFFFFCC80),  // Light amber
    Color(0xFFCCCCCC),  // Light grey
    Color(0xFFEF9A9A)   // Light red
)
