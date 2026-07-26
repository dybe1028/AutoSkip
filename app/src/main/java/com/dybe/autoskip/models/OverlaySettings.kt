package com.dybe.autoskip.models

import android.graphics.Color

// ─── Border Overlay Settings ──────────────────────────────────────────────────

data class OverlaySettings(
    val isEnabled: Boolean = true,
    val color: Int = Color.RED,
    val thickness: Int = 4,        // dp
    val opacity: Float = 0.5f,
    val cornerRadius: Int = 0,     // dp
    val animationType: AnimationType = AnimationType.NONE,
    val animationSpeed: Int = 1000 // ms
)

enum class AnimationType {
    NONE,
    PULSE,
    BREATHING
}

// ─── Cursor Settings ──────────────────────────────────────────────────────────

/** Hình dạng con trỏ ảo */
enum class CursorShape {
    ARROW,      // Mũi tên (mặc định)
    CIRCLE,     // Hình tròn
    CROSSHAIR   // Chữ thập / crosshair
}

/** Chế độ hiển thị con trỏ */
enum class CursorVisibility {
    ALWAYS,   // Luôn hiện khi service bật
    ADS_ONLY  // Chỉ hiện khi đang click QC, tự ẩn sau 5 giây
}

data class CursorSettings(
    val color: Int = Color.BLACK,
    val outlineColor: Int = Color.WHITE,
    val scale: Float = 1.0f,           // 0.5x – 2.0x
    val shape: CursorShape = CursorShape.ARROW,
    val visibility: CursorVisibility = CursorVisibility.ALWAYS
)

// ─── App Theme ────────────────────────────────────────────────────────────────

/** Theme tổng thể của app */
enum class AppTheme {
    SYSTEM,   // Theo hệ thống (Light/Dark tự động)
    LIGHT,    // Sáng
    DARK,     // Tối
    PURPLE,   // Tím (màu chủ đạo hiện tại)
    OCEAN     // Xanh dương đậm
}