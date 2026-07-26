package com.dybe.autoskip.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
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
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.dybe.autoskip.R
import com.dybe.autoskip.models.AnimationType
import com.dybe.autoskip.models.OverlaySettings
import com.dybe.autoskip.settings.AppSettings

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BorderScreen(navController: NavController) {
    val context = LocalContext.current

    val savedSettings by AppSettings.borderSettings.collectAsState()
    var settings by remember { mutableStateOf(savedSettings) }

    // Persist settings when the user leaves this screen
    DisposableEffect(Unit) {
        onDispose { AppSettings.updateBorder(context, settings) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.border_title)) },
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

            // ── Preview ──────────────────────────────────────────────────────
            SectionCard(title = stringResource(R.string.border_section_preview)) {
                BorderPreview(settings = settings)
            }

            // ── Border Color ─────────────────────────────────────────────────
            SectionCard(title = stringResource(R.string.border_section_color)) {
                ColorPickerRow(
                    selectedColor = Color(settings.color),
                    colors = BORDER_COLORS,
                    onColorSelected = { settings = settings.copy(color = it.toArgb()) }
                )
            }

            // ── Thickness ────────────────────────────────────────────────────
            SectionCard(title = stringResource(R.string.border_section_thickness, settings.thickness)) {
                Slider(
                    value = settings.thickness.toFloat(),
                    onValueChange = { settings = settings.copy(thickness = it.toInt()) },
                    valueRange = 1f..16f,
                    steps = 14,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(stringResource(R.string.border_thickness_min), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(stringResource(R.string.border_thickness_max), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            // ── Corner Radius ────────────────────────────────────────────────
            SectionCard(title = stringResource(R.string.border_section_corner, settings.cornerRadius)) {
                Slider(
                    value = settings.cornerRadius.toFloat(),
                    onValueChange = { settings = settings.copy(cornerRadius = it.toInt()) },
                    valueRange = 0f..48f,
                    steps = 11,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(stringResource(R.string.border_corner_min), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(stringResource(R.string.border_corner_max), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            // ── Brightness / Opacity ─────────────────────────────────────────
            SectionCard(title = stringResource(R.string.border_section_opacity, (settings.opacity * 100).toInt())) {
                Slider(
                    value = settings.opacity,
                    onValueChange = { settings = settings.copy(opacity = it) },
                    valueRange = 0.1f..1.0f,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(stringResource(R.string.border_opacity_min), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(stringResource(R.string.border_opacity_max), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            // ── Animation ────────────────────────────────────────────────────
            SectionCard(title = stringResource(R.string.border_section_animation)) {
                AnimationTypeSelector(
                    selected = settings.animationType,
                    onSelected = { settings = settings.copy(animationType = it) }
                )
            }

            // ── Animation Speed (only when animation is active) ───────────────
            if (settings.animationType != AnimationType.NONE) {
                SectionCard(title = stringResource(R.string.border_section_speed, settings.animationSpeed)) {
                    Slider(
                        value = settings.animationSpeed.toFloat(),
                        onValueChange = { settings = settings.copy(animationSpeed = it.toInt()) },
                        valueRange = 300f..3000f,
                        steps = 8,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(stringResource(R.string.border_speed_min), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(stringResource(R.string.border_speed_max), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            // ── Save ─────────────────────────────────────────────────────────
            Button(
                onClick = {
                    AppSettings.updateBorder(context, settings)
                    navController.popBackStack()
                },
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(stringResource(R.string.btn_save_changes), fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

// ─── Border Live Preview ──────────────────────────────────────────────────────

@Composable
private fun BorderPreview(settings: OverlaySettings) {
    val borderColor = Color(settings.color).copy(alpha = settings.opacity)
    val animatedAlpha by rememberAnimatedAlpha(settings)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(120.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
            .padding(8.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = settings.thickness.dp.toPx()
            val radius = settings.cornerRadius.dp.toPx()
            val halfStroke = strokePx / 2f
            val path = Path().apply {
                addRoundRect(
                    RoundRect(
                        left = halfStroke, top = halfStroke,
                        right = size.width - halfStroke, bottom = size.height - halfStroke,
                        radiusX = radius, radiusY = radius
                    )
                )
            }
            drawPath(
                path,
                color = borderColor.copy(alpha = animatedAlpha),
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
        }
        Text(
            stringResource(R.string.border_preview_label),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
        )
    }
}

@Composable
private fun rememberAnimatedAlpha(settings: OverlaySettings): State<Float> {
    return when (settings.animationType) {
        AnimationType.NONE -> remember { mutableStateOf(settings.opacity) }
        AnimationType.PULSE, AnimationType.BREATHING -> {
            val infiniteTransition = rememberInfiniteTransition(label = "borderAnim")
            infiniteTransition.animateFloat(
                initialValue = settings.opacity,
                targetValue = settings.opacity * 0.35f,
                animationSpec = infiniteRepeatable(
                    animation = tween(settings.animationSpeed, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "alpha"
            )
        }
    }
}

// ─── Animation Type Selector ──────────────────────────────────────────────────

@Composable
private fun AnimationTypeSelector(selected: AnimationType, onSelected: (AnimationType) -> Unit) {
    val types = listOf(
        AnimationType.NONE      to Pair(R.string.border_anim_none,      R.string.border_anim_none_desc),
        AnimationType.PULSE     to Pair(R.string.border_anim_pulse,     R.string.border_anim_pulse_desc),
        AnimationType.BREATHING to Pair(R.string.border_anim_breathing, R.string.border_anim_breathing_desc)
    )
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        types.forEach { (type, resIds) ->
            val (labelRes, descRes) = resIds
            val label = stringResource(labelRes)
            val desc = stringResource(descRes)
            val isSelected = type == selected
            val bg by animateColorAsState(
                if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                label = "animBg"
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(bg)
                    .border(
                        if (isSelected) 2.dp else 1.dp,
                        if (isSelected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
                        RoundedCornerShape(12.dp)
                    )
                    .clickable { onSelected(type) }
                    .padding(vertical = 12.dp, horizontal = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    label,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                )
                Text(
                    desc,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

// ─── Color Picker Row ─────────────────────────────────────────────────────────

@Composable
private fun ColorPickerRow(selectedColor: Color, colors: List<Color>, onColorSelected: (Color) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        colors.forEach { color ->
            val isSelected = color.toArgb() == selectedColor.toArgb()
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(color)
                    .border(
                        if (isSelected) 3.dp else 1.dp,
                        if (isSelected) MaterialTheme.colorScheme.primary else Color.Gray.copy(alpha = 0.4f),
                        CircleShape
                    )
                    .clickable { onColorSelected(color) }
            )
        }
    }
}

// ─── Section Card ─────────────────────────────────────────────────────────────

@Composable
private fun SectionCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary
            )
            content()
        }
    }
}

// ─── Color Palette ────────────────────────────────────────────────────────────

private val BORDER_COLORS = listOf(
    Color(0xFFD32F2F),  // Red
    Color(0xFF6650A4),  // Purple
    Color(0xFF1976D2),  // Blue
    Color(0xFF006688),  // Ocean
    Color(0xFF2E7D32),  // Green
    Color(0xFFFF6F00),  // Orange
    Color.White,
    Color(0xFF212121),  // Near Black
)
