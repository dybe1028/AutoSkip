package com.dybe.autoskip.services

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

class AutoSkipService : AccessibilityService() {

    private val skipKeywords = listOf("Skip Ads", "Bỏ qua quảng cáo", "Bỏ qua", "Skip")

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event?.eventType == AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED) {
            val rootNode = rootInActiveWindow ?: return
            findAndClick(rootNode)
            rootNode.recycle()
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
            child.recycle()
        }
    }

    override fun onInterrupt() {}
}