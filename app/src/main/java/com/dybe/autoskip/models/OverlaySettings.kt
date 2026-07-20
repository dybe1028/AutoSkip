package com.dybe.autoskip.models

import android.graphics.Color

data class OverlaySettings(
    val isEnabled: Boolean = true,
    val color: Int = Color.RED,
    val thickness: Int = 4, // in dp
    val opacity: Float = 0.5f,
    val cornerRadius: Int = 0, // in dp
    val animationType: AnimationType = AnimationType.NONE,
    val animationSpeed: Int = 1000 // in ms
)

enum class AnimationType {
    NONE,
    PULSE,
    BREATHING
}