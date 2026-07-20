package com.dybe.autoskip.services

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

object ServiceState {
    private val _isServiceActive = MutableStateFlow(false)
    val isServiceActive = _isServiceActive.asStateFlow()

    fun setServiceActive(active: Boolean) {
        _isServiceActive.value = active
    }
}