package com.dybe.autoskip.services

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Bitmap
import android.graphics.Path
import android.graphics.Rect
import android.os.Build
import android.util.Log
import android.view.Display
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.dybe.autoskip.models.AnimationType
import com.dybe.autoskip.models.OverlaySettings
import com.dybe.autoskip.overlay.BorderOverlay
import com.dybe.autoskip.overlay.CursorOverlay
import com.dybe.autoskip.utils.ComputerVisionHelper
import com.dybe.autoskip.utils.DetectionPipeline
import com.dybe.autoskip.utils.NotificationUtils
import com.dybe.autoskip.utils.TemplateManager
import org.opencv.android.OpenCVLoader
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.concurrent.Executor

class AutoSkipService : AccessibilityService() {

    // Only match specific skip-ad phrases. Avoid generic words like "tiếp theo", "close", "×"
    // which appear in unrelated UI elements and cause false positives.
    private val skipKeywords = listOf(
        "bỏ qua quảng cáo",
        "bỏ qua",
        "skip ads",
        "skip ad",
        "skip"
    )
    private val skipResourceIds = listOf(
        "com.google.android.youtube:id/skip_ad_button",
        "com.google.android.youtube:id/ad_skip_button",
        "com.google.android.youtube:id/skip_ad_button_text",
        "com.google.android.youtube:id/preskip_component"
    )

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private lateinit var borderOverlay: BorderOverlay
    private lateinit var cursorOverlay: CursorOverlay
    private var isCurrentlyActive = false
    private val computerVisionHelper = ComputerVisionHelper()
    private var pollingJob: Job? = null

    // --- Two-stage verification ---
    private lateinit var templateManager: TemplateManager
    private lateinit var detectionPipeline: DetectionPipeline

    override fun onCreate() {
        super.onCreate()
        borderOverlay = BorderOverlay(this)
        cursorOverlay = CursorOverlay(this)
        ServiceState.init(this)

        // Initialise OpenCV native libraries BEFORE creating TemplateManager
        OpenCVLoader.initLocal()

        templateManager = TemplateManager(this)
        detectionPipeline = DetectionPipeline(
            templateManager = templateManager,
            similarityThreshold = 0.95,  // Stricter: must closely match a real skip button
            roiExpansionRatio   = 0.15
        )
        
        serviceScope.launch {
            ServiceState.isServiceActive.collectLatest { active ->
                isCurrentlyActive = active
                Log.d(TAG, "isServiceActive changed -> $active")
                if (active) {
                    startForegroundService()
                    Log.d(TAG, "Calling borderOverlay.show() + cursorOverlay.show()")
                    borderOverlay.show(OverlaySettings(animationType = AnimationType.PULSE))
                    cursorOverlay.show()
                    startPollingLoop()
                } else {
                    stopForegroundService()
                    Log.d(TAG, "Calling borderOverlay.hide() + cursorOverlay.hide()")
                    borderOverlay.hide()
                    cursorOverlay.hide()
                    pollingJob?.cancel()
                }
            }
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        Log.d(TAG, "onServiceConnected — accessibility service bound")
        val currentlyActive = ServiceState.isServiceActive.value
        Log.d(TAG, "onServiceConnected: currentlyActive=$currentlyActive")
        if (currentlyActive) {
            borderOverlay.show(OverlaySettings(animationType = AnimationType.PULSE))
            cursorOverlay.show()
        }
    }

    private fun startPollingLoop() {
        pollingJob?.cancel()
        pollingJob = serviceScope.launch {
            while (isActive) {
                if (isCurrentlyActive) {
                    val rootNode = rootInActiveWindow
                    val activePkg = rootNode?.packageName?.toString()

                    // Do not run on our own app
                    if (activePkg != null && activePkg != packageName) {
                        val clickedByTree = findAndClick(rootNode)
                        if (!clickedByTree) {
                            runComputerVisionScan()
                        }
                    }
                }
                delay(700L) // Poll every 700ms for faster skip response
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

        val eventType = event?.eventType
        if (eventType == AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED || eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            val rootNode = rootInActiveWindow ?: return
            
            if (rootNode.packageName?.toString() == packageName) return

            val clickedByTree = findAndClick(rootNode)
            if (!clickedByTree) {
                runComputerVisionScan()
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun findAndClick(node: AccessibilityNodeInfo?): Boolean {
        if (node == null) return false

        val text = node.text?.toString()?.lowercase()
        val contentDesc = node.contentDescription?.toString()?.lowercase()
        val viewId = node.viewIdResourceName

        val isResourceIdMatch = viewId != null && skipResourceIds.any { viewId.contains(it, ignoreCase = true) }
        val isTextMatch = skipKeywords.any { keyword ->
            (text != null && text.contains(keyword)) || (contentDesc != null && contentDesc.contains(keyword))
        }

        if (isResourceIdMatch || isTextMatch) {
            if (performClickOnNodeOrParent(node)) {
                return true
            }
            if (clickNodeByBounds(node)) {
                return true
            }
        }

        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            val found = findAndClick(child)
            child.recycle()
            if (found) return true
        }
        return false
    }

    private fun performClickOnNodeOrParent(node: AccessibilityNodeInfo): Boolean {
        var current: AccessibilityNodeInfo? = node
        while (current != null) {
            if (current.isClickable) {
                return current.performAction(AccessibilityNodeInfo.ACTION_CLICK)
            }
            current = current.parent
        }
        return false
    }

    private fun clickNodeByBounds(node: AccessibilityNodeInfo): Boolean {
        val rect = Rect()
        node.getBoundsInScreen(rect)
        if (rect.width() > 0 && rect.height() > 0) {
            return clickAtCoordinates(rect.centerX().toFloat(), rect.centerY().toFloat())
        }
        return false
    }

    private fun clickAtCoordinates(x: Float, y: Float): Boolean {
        // Hiển thị con trỏ ảo trước khi tap để debug
        cursorOverlay.moveTo(x, y)
        cursorOverlay.showClick()

        val path = Path().apply { moveTo(x, y) }
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, 50))
            .build()
        return dispatchGesture(gesture, null, null)
    }

    private fun runComputerVisionScan() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val executor = Executor { command -> command.run() }
            takeScreenshot(Display.DEFAULT_DISPLAY, executor, object : TakeScreenshotCallback {
                override fun onSuccess(screenshotResult: ScreenshotResult) {
                    val hardwareBuffer = screenshotResult.hardwareBuffer
                    val colorSpace = screenshotResult.colorSpace
                    val bitmap = Bitmap.wrapHardwareBuffer(hardwareBuffer, colorSpace)
                    hardwareBuffer.close()

                    if (bitmap != null) {
                        val copyBitmap = bitmap.copy(Bitmap.Config.ARGB_8888, true)
                        computerVisionHelper.detectSkipButton(
                            bitmap          = copyBitmap,
                            verifyCallback  = { bmp, bounds ->
                                // Stage-2: template matching verification
                                detectionPipeline.verifyWithTemplateMatching(bmp, bounds)
                            },
                            onConfirmedFound = { bounds ->
                                clickAtCoordinates(bounds.centerX().toFloat(), bounds.centerY().toFloat())
                            }
                        )
                    }
                }

                override fun onFailure(errorCode: Int) {
                    // Ignore screenshot failures
                }
            })
        }
    }

    override fun onInterrupt() {}

    override fun onDestroy() {
        super.onDestroy()
        Log.d(TAG, "onDestroy")
        pollingJob?.cancel()
        serviceScope.cancel()
        borderOverlay.hide()
        cursorOverlay.hide()
    }

    companion object {
        private const val TAG = "AutoSkipService"
    }
}