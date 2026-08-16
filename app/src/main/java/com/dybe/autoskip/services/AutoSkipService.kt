package com.dybe.autoskip.services

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Bitmap
import android.graphics.Path
import android.graphics.Rect
import android.os.Build
import android.util.Log
import android.view.Display
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.dybe.autoskip.overlay.BorderOverlay
import com.dybe.autoskip.overlay.CursorOverlay
import com.dybe.autoskip.overlay.PopupController
import com.dybe.autoskip.settings.AppSettings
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
    private val skipKeywords = listOf(
        "có",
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

    // Bỏ qua thanh thông báo hệ thống và ứng dụng AutoSkip của chính mình
    private val ignoredPackages = listOf(
        "com.android.systemui",
        "com.samsung.android.systemui",
        "com.miui.securitycenter",
        "com.oppo.systemui",
        "com.vivo.systemui"
    )

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private lateinit var borderOverlay: BorderOverlay
    private lateinit var cursorOverlay: CursorOverlay
    private lateinit var popupController: PopupController
    private var isCurrentlyActive = false
    private val computerVisionHelper = ComputerVisionHelper()
    private var pollingJob: Job? = null

    // --- Two-stage verification ---
    private lateinit var templateManager: TemplateManager
    private lateinit var detectionPipeline: DetectionPipeline

    // --- Shared cooldown: dùng chung cho cả Accessibility path và OCR path ---
    // Tránh double-click khi cả hai pipeline cùng phát hiện nút Skip
    private var lastClickTimeMs = 0L
    private val SHARED_COOLDOWN_MS = 1500L

    // --- Auto-start on YouTube ---
    private var currentForegroundPackage: String? = null
    /** True nếu lần bật service hiện tại là do tính năng auto-start YouTube kích hoạt */
    private var wasAutoStartedByYoutube = false

    private lateinit var settingsRepository: com.dybe.autoskip.settings.SettingsRepository
    private var appPreferences = com.dybe.autoskip.settings.AppPreferences()

    override fun onCreate() {
        super.onCreate()
        borderOverlay = BorderOverlay(this)
        cursorOverlay = CursorOverlay(this)
        popupController = PopupController(this)
        ServiceState.init(this)

        // Khởi tạo AppSettings để load preferences từ disk
        AppSettings.init(this)
        settingsRepository = com.dybe.autoskip.settings.SettingsRepository(this)

        // Initialise OpenCV native libraries BEFORE creating TemplateManager
        OpenCVLoader.initLocal()

        templateManager = TemplateManager(this)
        detectionPipeline = DetectionPipeline(templateManager)

        // Lắng nghe thay đổi Settings (DataStore)
        serviceScope.launch {
            settingsRepository.settingsFlow.collectLatest { prefs ->
                appPreferences = prefs
            }
        }

        // Lắng nghe trạng thái Bật/Tắt Hệ thống
        serviceScope.launch {
            ServiceState.isServiceActive.collectLatest { active ->
                isCurrentlyActive = active
                Log.d(TAG, "isServiceActive changed -> $active")
                if (active) {
                    startForegroundService()
                    // Show popup only in POPUP mode
                    if (ServiceState.activationMode.value == com.dybe.autoskip.models.ActivationMode.POPUP) {
                        popupController.show()
                    }
                    // Bắt đầu quét nếu không bị pause
                    if (!ServiceState.isAutomationPaused.value) {
                        startOverlaysAndPolling()
                    }
                } else {
                    stopForegroundService()
                    stopOverlaysAndPolling()
                    // Always hide popup when system stops completely
                    popupController.hide()
                }
            }
        }

        // Lắng nghe trạng thái Tạm dừng (Pause)
        serviceScope.launch {
            ServiceState.isAutomationPaused.collectLatest { paused ->
                if (!ServiceState.isServiceActive.value) return@collectLatest
                if (paused) {
                    stopOverlaysAndPolling()
                } else {
                    startOverlaysAndPolling()
                }
            }
        }

        // Lắng nghe thay đổi Border Settings thời gian thực
        serviceScope.launch {
            AppSettings.borderSettings.collect { settings ->
                if (isCurrentlyActive) {
                    borderOverlay.updateSettings(settings)
                }
            }
        }

        // Lắng nghe thay đổi Cursor Settings thời gian thực
        serviceScope.launch {
            AppSettings.cursorSettings.collect { settings ->
                if (isCurrentlyActive) {
                    cursorOverlay.updateSettings(settings)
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
            borderOverlay.show(AppSettings.borderSettings.value)
            cursorOverlay.show(AppSettings.cursorSettings.value)
        }
    }

    private fun startOverlaysAndPolling() {
        val borderSettings = AppSettings.borderSettings.value
        val cursorSettings = AppSettings.cursorSettings.value
        Log.d(TAG, "Calling borderOverlay.show() + cursorOverlay.show()")
        borderOverlay.show(borderSettings)
        cursorOverlay.show(cursorSettings)
        startPollingLoop()
    }

    private fun stopOverlaysAndPolling() {
        Log.d(TAG, "Calling borderOverlay.hide() + cursorOverlay.hide()")
        borderOverlay.hide()
        cursorOverlay.hide()
        pollingJob?.cancel()
    }

    private fun startPollingLoop() {
        pollingJob?.cancel()
        pollingJob = serviceScope.launch {
            while (isActive) {
                if (isCurrentlyActive) {
                    val rootNode = rootInActiveWindow
                    val activePkg = rootNode?.packageName?.toString()

                    // Không chạy trên app của chính mình và không chạy trên SystemUI (thanh thông báo)
                    if (shouldScanPackage(activePkg)) {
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

    private fun shouldScanPackage(pkgName: String?): Boolean {
        if (pkgName.isNullOrEmpty()) return false
        if (pkgName == packageName) return false // App AutoSkip của chính mình
        if (ignoredPackages.any { pkgName.contains(it, ignoreCase = true) }) return false // Notification shade SystemUI
        return true
    }

    private fun startForegroundService() {
        val notification = NotificationUtils.createNotification(this)
        startForeground(1, notification)
    }

    private fun stopForegroundService() {
        stopForeground(STOP_FOREGROUND_REMOVE)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val eventType = event?.eventType

        // ─── Auto-start on YouTube ───────────────────────────────────────────
        if (eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            val pkg = event.packageName?.toString()
            if (!pkg.isNullOrEmpty() && pkg != currentForegroundPackage) {
                val prevPackage = currentForegroundPackage
                currentForegroundPackage = pkg

                if (appPreferences.autoStartOnYoutube) {
                    val isYoutube = pkg == YOUTUBE_PACKAGE
                    val wasYoutube = prevPackage == YOUTUBE_PACKAGE

                    if (isYoutube && !ServiceState.isServiceActive.value) {
                        // Người dùng mở YouTube → tự động bật
                        Log.d(TAG, "[AutoStartYT] YouTube detected — auto-enabling automation")
                        wasAutoStartedByYoutube = true
                        ServiceState.setServiceActive(true)
                    } else if (!isYoutube && wasYoutube && wasAutoStartedByYoutube) {
                        // Người dùng rời YouTube (service được bật tự động) → tự động tắt
                        Log.d(TAG, "[AutoStartYT] Left YouTube — auto-disabling automation")
                        wasAutoStartedByYoutube = false
                        ServiceState.setServiceActive(false)
                    }
                }
            }
        }
        // ────────────────────────────────────────────────────────────────────

        if (!isCurrentlyActive || ServiceState.isAutomationPaused.value) return

        if (eventType == AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED || eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            val rootNode = rootInActiveWindow ?: return
            val pkg = rootNode.packageName?.toString()

            if (!shouldScanPackage(pkg)) return

            val clickedByTree = findAndClick(rootNode)
            if (!clickedByTree) {
                runComputerVisionScan()
            }
        }
    }

    /**
     * Lấy kích thước màn hình usable (không bao gồm insets nếu API 30+).
     * API 29 fallback: dùng displayMetrics.
     * Trả về Pair(width, height) theo pixel.
     */
    private fun getScreenDimensions(): Pair<Int, Int> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val wm = getSystemService(WINDOW_SERVICE) as WindowManager
            val metrics = wm.currentWindowMetrics
            val bounds = metrics.bounds
            Pair(bounds.width(), bounds.height())
        } else {
            val dm = resources.displayMetrics
            Pair(dm.widthPixels, dm.heightPixels)
        }
    }

    /**
     * Tính điểm tin cậy cho một node để quyết định có click hay không.
     *
     * Thay vì whitelist className cứng (không đáng tin cậy vì YouTube dùng custom View),
     * dùng hệ thống đa lớp: mỗi lớp cộng điểm, node cần đủ ngưỡng mới được click.
     *
     * Ngưỡng tối thiểu: SKIP_NODE_MIN_SCORE
     * ResourceId match: trả về điểm cao nhất ngay lập tức (auto-pass)
     *
     * @param node       Node cần đánh giá
     * @param screenW    Chiều rộng màn hình (pixel)
     * @param screenH    Chiều cao màn hình (pixel)
     * @return           Điểm tổng (>=SKIP_NODE_MIN_SCORE = đủ để click)
     */
    private fun scoreSkipNode(
        node: AccessibilityNodeInfo,
        screenW: Int,
        screenH: Int
    ): Int {
        val text        = node.text?.toString()?.lowercase()
        val contentDesc = node.contentDescription?.toString()?.lowercase()
        val viewId      = node.viewIdResourceName
        val className   = node.className?.toString() ?: ""

        // Lọc sớm: bỏ qua node của chính AutoSkip
        if (text != null && text.contains("autoskip")) return 0
        if (contentDesc != null && contentDesc.contains("autoskip")) return 0

        // Lớp ResourceId — độ tin cậy cao nhất, auto-pass
        if (viewId != null && skipResourceIds.any { viewId.contains(it, ignoreCase = true) }) {
            return SKIP_NODE_AUTO_PASS
        }

        var score = 0

        // Lớp Text/ContentDesc — phải khớp ít nhất 1 keyword
        val hasTextMatch = skipKeywords.any { keyword ->
            val matchText = text != null && isKeywordMatched(text, keyword)
            val matchDesc = contentDesc != null && isKeywordMatched(contentDesc, keyword)
            matchText || matchDesc
        }
        if (!hasTextMatch) return 0  // Không có text match → không xét tiếp
        score += 3

        // Lớp Clickable
        if (node.isClickable) score += 3

        // Lớp Visible
        if (node.isVisibleToUser) score += 2

        // Lớp Enabled
        if (node.isEnabled) score += 1

        // Lớp ClassName gợi ý button/image (không whitelist cứng, chỉ cộng điểm)
        if (className.contains("Button", ignoreCase = true) ||
            className.contains("ImageView", ignoreCase = true)) {
            score += 2
        }

        // Lớp Bounding Box — kích thước hợp lý theo tỷ lệ màn hình
        // Nút Skip Ads thường nhỏ gọn, không chiếm quá 60% width hoặc 15% height
        val rect = Rect()
        node.getBoundsInScreen(rect)
        if (rect.width() > 0 && rect.height() > 0) {
            if (rect.width() <= screenW * 0.6f) score += 1
            if (rect.height() <= screenH * 0.15f) score += 1
        }

        return score
    }

    /**
     * Kiểm tra node có phải là scrollable container không
     * (RecyclerView, ListView, ScrollView, HorizontalScrollView, ViewPager, NestedScrollView).
     * Dùng để dừng leo parent khi gặp container → tránh click vào list item.
     */
    private fun isScrollableContainer(node: AccessibilityNodeInfo): Boolean {
        val cls = node.className?.toString() ?: return false
        return cls.contains("RecyclerView", ignoreCase = true) ||
               cls.contains("ListView", ignoreCase = true) ||
               cls.contains("ScrollView", ignoreCase = true) ||
               cls.contains("ViewPager", ignoreCase = true)
    }

    @Suppress("DEPRECATION")
    private fun findAndClick(node: AccessibilityNodeInfo?): Boolean {
        if (node == null) return false

        // Kiểm tra cooldown chung: tránh click lại quá nhanh
        val now = System.currentTimeMillis()
        if (now - lastClickTimeMs < SHARED_COOLDOWN_MS) return false

        val (screenW, screenH) = getScreenDimensions()
        return findAndClickInternal(node, screenW, screenH)
    }

    /**
     * Hàm đệ quy thực sự — tách riêng để không gọi getScreenDimensions() mỗi lần đệ quy.
     */
    private fun findAndClickInternal(
        node: AccessibilityNodeInfo?,
        screenW: Int,
        screenH: Int
    ): Boolean {
        if (node == null) return false

        val score = scoreSkipNode(node, screenW, screenH)

        if (score >= SKIP_NODE_MIN_SCORE) {
            Log.d(TAG, "Skip node found: score=$score id=${node.viewIdResourceName} class=${node.className} text=${node.text}")
            
            val bounds = Rect()
            node.getBoundsInScreen(bounds)
            val handled = verifyAndClickIfAllowed(node.text?.toString(), node, bounds)
            if (handled) {
                return true
            }
        }

        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            val found = findAndClickInternal(child, screenW, screenH)
            child.recycle()
            if (found) return true
        }
        return false
    }

    /** Kiểm tra khớp từ khóa bằng Ranh giới từ (Word Boundary) tránh khớp nhầm chữ trong từ ghép như AutoSkip */
    private fun isKeywordMatched(fullText: String, keyword: String): Boolean {
        // Các keyword ngắn dùng word-boundary để tránh match nhầm trong từ ghép
        return when (keyword) {
            "skip", "close", "×" ->
                Regex("\\b${Regex.escape(keyword)}\\b", RegexOption.IGNORE_CASE).containsMatchIn(fullText)
            else ->
                fullText.contains(keyword, ignoreCase = true)
        }
    }

    /**
     * Leo lên parent tìm clickable node để click.
     *
     * Giới hạn: tối đa MAX_PARENT_CLIMB cấp.
     * Dừng sớm nếu gặp scrollable container (RecyclerView, ListView, ScrollView...)
     * để tránh click vào list item thay vì nút Skip Ads.
     */
    private fun performClickOnNodeOrParent(node: AccessibilityNodeInfo): Boolean {
        var current: AccessibilityNodeInfo? = node
        var depth = 0
        while (current != null && depth < MAX_PARENT_CLIMB) {
            // Nếu gặp scrollable container thì dừng — không leo qua container
            if (depth > 0 && isScrollableContainer(current)) break
            if (current.isClickable) {
                return current.performAction(AccessibilityNodeInfo.ACTION_CLICK)
            }
            current = current.parent
            depth++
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

    private fun verifyImageAndLog(
        screenshot: Bitmap,
        bounds: Rect,
        text: String?,
        isCoTarget: Boolean
    ): Boolean {
        val lowerText = text?.lowercase()?.trim() ?: ""
        val threshold = if (isCoTarget) appPreferences.imageMatchThreshold.toDouble() else appPreferences.detectionSensitivity.toDouble()
        
        val matchResult = detectionPipeline.verifyWithTemplateMatching(
            screenshot = screenshot,
            ocrBounds = bounds,
            threshold = threshold,
            expandAdaptive = true
        )
        
        val logPrefix = if (isCoTarget) "Có" else lowerText.take(15)
        Log.d(TAG, "[AutoSkip] Candidate detected: $logPrefix")
        Log.d(TAG, "[AutoSkip] Image similarity: ${String.format("%.3f", matchResult.bestScore)}")
        Log.d(TAG, "[AutoSkip] Best scale: ${matchResult.bestScale}")
        Log.d(TAG, "[AutoSkip] Required threshold: ${String.format("%.3f", threshold)}")
        
        if (matchResult.isMatch) {
            Log.d(TAG, "[AutoSkip] Verification PASSED")
            Log.d(TAG, "[AutoSkip] Clicking candidate")
            return true
        } else {
            Log.d(TAG, "[AutoSkip] Verification FAILED")
            Log.d(TAG, "[AutoSkip] Click cancelled")
            return false
        }
    }

    private fun verifyAndClickIfAllowed(
        text: String?,
        node: AccessibilityNodeInfo?,
        bounds: Rect
    ): Boolean {
        val lowerText = text?.lowercase()?.trim() ?: ""
        
        // 1. Is this the "có" button?
        val isCoTarget = lowerText == "có" || (lowerText.contains("có") && lowerText.contains("tiếp tục xem"))
        
        // 2. Determine if image verification is REQUIRED
        val verificationRequired = isCoTarget || appPreferences.enableImageVerification
        
        if (!verificationRequired) {
            // Normal skip keyword AND user disabled verification
            val clicked = if (node != null) {
                performClickOnNodeOrParent(node) || clickNodeByBounds(node)
            } else {
                clickAtCoordinates(bounds.centerX().toFloat(), bounds.centerY().toFloat())
            }
            if (clicked) {
                lastClickTimeMs = System.currentTimeMillis()
                return true
            }
            return false
        }
        
        // --- Verification Path ---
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
                        
                        val isMatch = verifyImageAndLog(copyBitmap, bounds, text, isCoTarget)
                        
                        if (isMatch) {
                            val now = System.currentTimeMillis()
                            if (now - lastClickTimeMs >= SHARED_COOLDOWN_MS) {
                                lastClickTimeMs = now
                                clickAtCoordinates(bounds.centerX().toFloat(), bounds.centerY().toFloat())
                            }
                        }
                    }
                }

                override fun onFailure(errorCode: Int) {
                    Log.e(TAG, "[AutoSkip] Screenshot failed for verification")
                }
            })
            // Return true because we successfully handled the candidate (enqueued for async verification).
            // This stops further tree traversal.
            return true
        } else {
            Log.e(TAG, "[AutoSkip] Verification requires Android 11+ (API 30+). Cannot verify.")
            // Safety: if it's "Có", we MUST NOT click if we can't verify.
            if (isCoTarget) {
                return false
            } else {
                // Fallback for older OS if it's a normal skip
                val clicked = if (node != null) {
                    performClickOnNodeOrParent(node) || clickNodeByBounds(node)
                } else {
                    clickAtCoordinates(bounds.centerX().toFloat(), bounds.centerY().toFloat())
                }
                if (clicked) {
                    lastClickTimeMs = System.currentTimeMillis()
                    return true
                }
                return false
            }
        }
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
            val (screenW, _) = getScreenDimensions()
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
                            screenWidth     = screenW,
                            verifyCallback  = { bmp, bounds, text ->
                                val lowerText = text.lowercase().trim()
                                val isCoTarget = lowerText == "có" || (lowerText.contains("có") && lowerText.contains("tiếp tục xem"))
                                val verificationRequired = isCoTarget || appPreferences.enableImageVerification
                                
                                if (!verificationRequired) {
                                    return@detectSkipButton true
                                }
                                
                                verifyImageAndLog(bmp, bounds, text, isCoTarget)
                            },
                            onConfirmedFound = { bounds ->
                                // Kiểm tra cooldown chung trước khi OCR click
                                // Tránh double-click nếu Accessibility đã click trước đó
                                val now = System.currentTimeMillis()
                                if (now - lastClickTimeMs >= SHARED_COOLDOWN_MS) {
                                    lastClickTimeMs = now
                                    clickAtCoordinates(bounds.centerX().toFloat(), bounds.centerY().toFloat())
                                }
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
        popupController.destroy()
    }

    companion object {
        private const val TAG = "AutoSkipService"

        /** Package name của YouTube chính thức. */
        private const val YOUTUBE_PACKAGE = "com.google.android.youtube"

        /**
         * Ngưỡng điểm tối thiểu để một node được coi là nút Skip Ads hợp lệ.
         * Xem [scoreSkipNode] để biết cách tính điểm.
         * ResourceId match vượt ngưỡng này ngay lập tức (SKIP_NODE_AUTO_PASS).
         */
        private const val SKIP_NODE_MIN_SCORE = 8

        /** Điểm trả về khi ResourceId khớp → bỏ qua các lớp kiểm tra khác */
        private const val SKIP_NODE_AUTO_PASS = 100

        /** Số cấp parent tối đa được leo khi tìm clickable node */
        private const val MAX_PARENT_CLIMB = 5
    }
}