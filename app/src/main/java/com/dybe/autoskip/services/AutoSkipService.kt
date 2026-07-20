package com.dybe.autoskip.services

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.dybe.autoskip.models.AnimationType
import com.dybe.autoskip.models.OverlaySettings
import com.dybe.autoskip.overlay.BorderOverlay
import com.dybe.autoskip.utils.NotificationUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class AutoSkipService : AccessibilityService() {

    private val skipKeywords = listOf("Skip Ads", "Bỏ qua quảng cáo", "Bỏ qua", "Skip", "Close", "×", "Tiếp theo")
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private lateinit var borderOverlay: BorderOverlay
    private var isCurrentlyActive = false

    override fun onCreate() {
        super.onCreate()
        borderOverlay = BorderOverlay(this)
        
        serviceScope.launch {
            ServiceState.isServiceActive.collectLatest { active ->
                isCurrentlyActive = active
                if (active) {
                    startForegroundService()
                    borderOverlay.show(OverlaySettings(animationType = AnimationType.PULSE)) // Using pulse animation by default
                } else {
                    stopForegroundService()
                    borderOverlay.hide()
                }
            }
        }
    }

    private fun startForegroundService() {
        val notification = NotificationUtils.createNotification(this)
        startForeground(1, notification)
    }

    private fun stopForegroundService() {
        stopForeground(STOP_FOREGROUND_REMOVE)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (!isCurrentlyActive) return

        if ((event?.eventType == AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED) || 
            (event?.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED)) {
            val rootNode = rootInActiveWindow ?: return
            findAndClick(rootNode)
        }
    }

    private fun findAndClick(node: AccessibilityNodeInfo) {
        if (node.text != null && node.isClickable) {
            val text = node.text.toString()
            if (skipKeywords.any { it.equals(text, ignoreCase = true) }) {
                node.performAction(AccessibilityNodeInfo.ACTION_CLICK)
            }
        }

        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            findAndClick(child)
        }
    }

    override fun onInterrupt() {}

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
        borderOverlay.hide()
    }
}