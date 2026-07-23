package com.dybe.autoskip.services

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

object ServiceState {
    private val _isServiceActive = MutableStateFlow(false)
    val isServiceActive = _isServiceActive.asStateFlow()

    fun init(context: Context) {
        val prefs = context.getSharedPreferences("auto_skip_prefs", Context.MODE_PRIVATE)
        _isServiceActive.value = prefs.getBoolean("is_service_active", false)
    }

    fun setServiceActive(context: Context, active: Boolean) {
        _isServiceActive.value = active
        val prefs = context.getSharedPreferences("auto_skip_prefs", Context.MODE_PRIVATE)
        prefs.edit().putBoolean("is_service_active", active).apply()
    }
}