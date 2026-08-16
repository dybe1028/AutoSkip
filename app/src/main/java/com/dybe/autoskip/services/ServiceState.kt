package com.dybe.autoskip.services

import com.dybe.autoskip.models.ActivationMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * ServiceState — Runtime-only state cho AutoSkip.
 *
 * QUAN TRỌNG: Không có trạng thái nào ở đây được persist qua SharedPreferences.
 * Mọi StateFlow ở đây đều bắt đầu từ trạng thái mặc định (tắt) mỗi khi app khởi động.
 * Điều này ngăn AutoSkip tự động bật khi mở lại app.
 *
 * Các preference người dùng (chế độ kích hoạt, "không hỏi lại") được lưu trong DataStore
 * thông qua SettingsRepository — không qua ServiceState.
 */
object ServiceState {

    // ── Automation Running ────────────────────────────────────────────────────
    // true = automation đang chạy (scanning + clicking)
    // KHÔNG bao giờ persist giá trị này sang disk — luôn bắt đầu bằng false.
    private val _isServiceActive = MutableStateFlow(false)
    val isServiceActive = _isServiceActive.asStateFlow()

    // ── Current Activation Mode ───────────────────────────────────────────────
    // Được set ngay trước khi start automation, từ DataStore preference.
    // Runtime only — không persist ở đây.
    private val _activationMode = MutableStateFlow(ActivationMode.DIRECT)
    val activationMode = _activationMode.asStateFlow()

    // ── Popup Visible ─────────────────────────────────────────────────────────
    // true = popup overlay đang hiển thị trên màn hình.
    private val _isPopupVisible = MutableStateFlow(false)
    val isPopupVisible = _isPopupVisible.asStateFlow()

    // ── Automation Paused ─────────────────────────────────────────────────────
    // true = người dùng đã nhấn nút Power trên Popup để tạm dừng quét/click.
    // Popup vẫn hiển thị, nhưng automation tạm ngừng.
    private val _isAutomationPaused = MutableStateFlow(false)
    val isAutomationPaused = _isAutomationPaused.asStateFlow()

    // ── Setters ───────────────────────────────────────────────────────────────

    /** Bật hoặc tắt automation. Không persist — luôn reset khi app khởi động. */
    fun setServiceActive(active: Boolean) {
        _isServiceActive.value = active
        if (!active) {
            _isAutomationPaused.value = false
        }
    }

    /** Đặt chế độ kích hoạt TRƯỚC khi gọi setServiceActive(true). */
    fun setActivationMode(mode: ActivationMode) {
        _activationMode.value = mode
    }

    /** Tạm dừng hoặc tiếp tục automation. */
    fun setAutomationPaused(paused: Boolean) {
        _isAutomationPaused.value = paused
    }

    /** Cập nhật trạng thái popup (được gọi bởi PopupController). */
    fun setPopupVisible(visible: Boolean) {
        _isPopupVisible.value = visible
    }

    /**
     * init() — Giữ lại để tương thích ngược với các điểm gọi cũ.
     * KHÔNG còn restore trạng thái từ SharedPreferences nữa.
     * Automation luôn bắt đầu ở trạng thái TẮT.
     */
    @Suppress("UNUSED_PARAMETER")
    fun init(context: android.content.Context) {
        // Intentionally empty — do NOT restore automation state from disk.
        // Automation must always start STOPPED when the app is opened.
    }

    /**
     * setServiceActive với context — Giữ lại để tương thích ngược.
     * Context parameter bị bỏ qua (không còn persist sang SharedPreferences).
     */
    @Suppress("UNUSED_PARAMETER")
    fun setServiceActive(context: android.content.Context, active: Boolean) {
        setServiceActive(active)
    }
}