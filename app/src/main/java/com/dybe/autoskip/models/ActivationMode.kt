package com.dybe.autoskip.models

/**
 * ActivationMode — Cách người dùng muốn điều khiển AutoSkip.
 *
 * DIRECT: Bật/tắt trực tiếp trong ứng dụng AutoSkip.
 * POPUP:  Dùng popup nổi (floating WindowManager overlay) trên mọi ứng dụng.
 */
enum class ActivationMode(val code: String) {
    DIRECT("direct"),
    POPUP("popup");

    companion object {
        fun fromCode(code: String?): ActivationMode {
            return entries.firstOrNull { it.code == code } ?: DIRECT
        }
    }
}
