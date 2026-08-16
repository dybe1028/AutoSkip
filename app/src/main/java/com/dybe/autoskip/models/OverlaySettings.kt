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

// ─── Popup Appearance Settings ────────────────────────────────────────────────

/**
 * PopupAppearanceSettings — Toàn bộ cài đặt giao diện của floating popup.
 *
 * Defaults khớp chính xác với màu hard-code hiện tại trong PopupController,
 * đảm bảo popup trông giống hệt trước khi người dùng thay đổi bất kỳ cài đặt nào.
 *
 * Màu lưu dưới dạng ARGB Int (android.graphics.Color int).
 */
data class PopupAppearanceSettings(
    /** Màu nền container của popup. Default: #E6222222 (semi-transparent dark). */
    val backgroundColor: Int = 0xE6222222.toInt(),
    /** Màu nút nguồn khi automation đang chạy (active). Default: Material Green 500. */
    val powerEnabledColor: Int = 0xFF4CAF50.toInt(),
    /** Màu nút nguồn khi automation tạm dừng (paused). Default: grey. */
    val powerDisabledColor: Int = 0xFFAAAAAA.toInt(),
    /** Màu nút đóng (✕). Default: #E57373 (soft red). */
    val closeColor: Int = 0xFFE57373.toInt(),
    /** Màu chữ "AutoSkip". Default: white. */
    val textColor: Int = 0xFFFFFFFF.toInt(),
    /** Màu đường phân cách giữa các phần. Default: translucent white. */
    val dividerColor: Int = 0x55FFFFFF,
    /**
     * Hệ số tỷ lệ toàn bộ popup (0.5 – 2.0).
     * Ảnh hưởng đến padding, kích thước icon, cỡ chữ, border-radius và spacing.
     */
    val scale: Float = 1.0f
)