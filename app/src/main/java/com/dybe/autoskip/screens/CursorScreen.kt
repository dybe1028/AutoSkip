package com.dybe.autoskip.screens

import android.graphics.Color as AndroidColor
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.dybe.autoskip.R
import com.dybe.autoskip.models.CursorSettings
import com.dybe.autoskip.models.CursorShape
import com.dybe.autoskip.models.CursorVisibility
import com.dybe.autoskip.settings.AppSettings

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CursorScreen(navController: NavController) {
    val context = LocalContext.current

    val savedSettings by AppSettings.cursorSettings.collectAsState()
    var settings by remember { mutableStateOf(savedSettings) }

    // Persist settings when the user leaves this screen
    DisposableEffect(Unit) {
        onDispose { AppSettings.updateCursor(context, settings) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.cursor_title)) },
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
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            // ── Preview ──────────────────────────────────────────────────────
            SectionCard(title = stringResource(R.string.cursor_section_preview)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                    contentAlignment = Alignment.Center
                ) {
                    CursorPreview(settings = settings)
                }
            }

            // ── Cursor Color ─────────────────────────────────────────────────
            SectionCard(title = stringResource(R.string.cursor_section_color)) {
                ColorPickerRow(
                    selectedColor = Color(settings.color),
                    colors = CURSOR_COLORS,
                    onColorSelected = { settings = settings.copy(color = it.toArgb()) }
                )
            }

            // ── Outline Color ────────────────────────────────────────────────
            SectionCard(title = stringResource(R.string.cursor_section_outline)) {
                ColorPickerRow(
                    selectedColor = Color(settings.outlineColor),
                    colors = OUTLINE_COLORS,
                    onColorSelected = { settings = settings.copy(outlineColor = it.toArgb()) }
                )
            }

            // ── Size ─────────────────────────────────────────────────────────
            SectionCard(title = stringResource(R.string.cursor_section_size, String.format("%.1f", settings.scale))) {
                Slider(
                    value = settings.scale,
                    onValueChange = { settings = settings.copy(scale = it) },
                    valueRange = 0.5f..2.0f,
                    steps = 5,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(stringResource(R.string.cursor_size_min), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(stringResource(R.string.cursor_size_max), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            // ── Shape ────────────────────────────────────────────────────────
            SectionCard(title = stringResource(R.string.cursor_section_shape)) {
                ShapeSelector(
                    selected = settings.shape,
                    onSelected = { settings = settings.copy(shape = it) }
                )
            }

            // ── Visibility Mode ──────────────────────────────────────────────
            SectionCard(title = stringResource(R.string.cursor_section_visibility)) {
                VisibilitySelector(
                    selected = settings.visibility,
                    onSelected = { settings = settings.copy(visibility = it) }
                )
            }

            // ── Save ─────────────────────────────────────────────────────────
            Button(
                onClick = {
                    AppSettings.updateCursor(context, settings)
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

// ─── Cursor Live Preview ──────────────────────────────────────────────────────

@Composable
private fun CursorPreview(settings: CursorSettings) {
    val animScale by animateFloatAsState(settings.scale, tween(200), label = "scale")
    val cursorColor = Color(settings.color)
    val outlineColor = Color(settings.outlineColor)

    Canvas(modifier = Modifier.size(80.dp)) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val s = animScale * 0.7f
        drawCursorShape(shape = settings.shape, cx = cx, cy = cy, scale = s, fill = cursorColor, outline = outlineColor)
    }
}

private fun DrawScope.drawCursorShape(
    shape: CursorShape, cx: Float, cy: Float,
    scale: Float, fill: Color, outline: Color
) {
    val stroke = Stroke(width = 3f, join = StrokeJoin.Round, cap = StrokeCap.Round)
    when (shape) {
        CursorShape.ARROW -> {
            val path = Path().apply {
                moveTo(cx, cy)
                lineTo(cx + 40f * scale, cy + 16f * scale)
                lineTo(cx + 23f * scale, cy + 23f * scale)
                lineTo(cx + 16f * scale, cy + 40f * scale)
                close()
            }
            drawPath(path, fill, style = Fill)
            drawPath(path, outline, style = stroke)
        }
        CursorShape.CIRCLE -> {
            drawCircle(fill, radius = 22f * scale, center = Offset(cx, cy))
            drawCircle(outline, radius = 22f * scale, center = Offset(cx, cy), style = stroke)
        }
        CursorShape.CROSSHAIR -> {
            val arm = 28f * scale; val gap = 8f * scale
            drawLine(outline, Offset(cx - arm, cy), Offset(cx - gap, cy), strokeWidth = 3f, cap = StrokeCap.Round)
            drawLine(outline, Offset(cx + gap, cy), Offset(cx + arm, cy), strokeWidth = 3f, cap = StrokeCap.Round)
            drawLine(outline, Offset(cx, cy - arm), Offset(cx, cy - gap), strokeWidth = 3f, cap = StrokeCap.Round)
            drawLine(outline, Offset(cx, cy + gap), Offset(cx, cy + arm), strokeWidth = 3f, cap = StrokeCap.Round)
            drawCircle(fill, radius = 4f * scale, center = Offset(cx, cy))
        }
    }
}

// ─── Shape Selector ───────────────────────────────────────────────────────────

@Composable
private fun ShapeSelector(selected: CursorShape, onSelected: (CursorShape) -> Unit) {
    val shapes = listOf(
        CursorShape.ARROW to R.string.cursor_shape_arrow,
        CursorShape.CIRCLE to R.string.cursor_shape_circle,
        CursorShape.CROSSHAIR to R.string.cursor_shape_crosshair
    )
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        shapes.forEach { (shape, labelRes) ->
            val label = stringResource(labelRes)
            val isSelected = shape == selected
            val bgColor by animateColorAsState(
                if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                label = "shapeBg"
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(bgColor)
                    .border(
                        width = if (isSelected) 2.dp else 1.dp,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                        shape = RoundedCornerShape(12.dp)
                    )
                    .clickable { onSelected(shape) }
                    .padding(vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Canvas(modifier = Modifier.size(36.dp)) {
                    val cx = size.width / 2f; val cy = size.height / 2f
                    val fillColor = if (isSelected) AndroidColor.parseColor("#6650A4") else AndroidColor.parseColor("#9E9E9E")
                    drawCursorShape(shape, cx, cy, 0.55f, Color(fillColor), Color.White)
                }
                Text(
                    label,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

// ─── Visibility Selector ──────────────────────────────────────────────────────

@Composable
private fun VisibilitySelector(selected: CursorVisibility, onSelected: (CursorVisibility) -> Unit) {
    val options = listOf(
        CursorVisibility.ALWAYS to Pair(R.string.cursor_visibility_always, R.string.cursor_visibility_always_desc),
        CursorVisibility.ADS_ONLY to Pair(R.string.cursor_visibility_ads_only, R.string.cursor_visibility_ads_only_desc)
    )
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { (mode, resIds) ->
            val (titleRes, descRes) = resIds
            val title = stringResource(titleRes)
            val desc = stringResource(descRes)
            val isSelected = mode == selected
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                        else Color.Transparent
                    )
                    .border(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
                        shape = RoundedCornerShape(12.dp)
                    )
                    .clickable { onSelected(mode) }
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadioButton(selected = isSelected, onClick = { onSelected(mode) })
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(title, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                    Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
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
                        width = if (isSelected) 3.dp else 1.dp,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Gray.copy(alpha = 0.4f),
                        shape = CircleShape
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
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary
            )
            content()
        }
    }
}

// ─── Color Palettes ───────────────────────────────────────────────────────────

private val CURSOR_COLORS = listOf(
    Color.Black, Color.White,
    Color(0xFF6650A4), Color(0xFF1976D2), Color(0xFF2E7D32),
    Color(0xFFD32F2F), Color(0xFFFF6F00), Color(0xFF006688)
)

private val OUTLINE_COLORS = listOf(
    Color.White, Color.Black,
    Color(0xFFD0BCFF), Color(0xFF90CAF9), Color(0xFFA5D6A7),
    Color(0xFFEF9A9A), Color(0xFFFFCC80)
)
