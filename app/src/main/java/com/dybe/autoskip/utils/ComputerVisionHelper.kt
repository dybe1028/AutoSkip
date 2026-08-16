package com.dybe.autoskip.utils

import android.graphics.Bitmap
import android.graphics.Rect
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions

/**
 * Stage-1 of the detection pipeline.
 *
 * Uses Google ML Kit OCR to locate text blocks that look like a "skip" phrase.
 * When a candidate is found, it immediately passes the bounding-box to [onCandidateFound]
 * so that [DetectionPipeline] (Stage-2) can perform template-matching verification.
 *
 * If [verifyCallback] returns `true` (i.e., template matching confirms the button),
 * [onConfirmedFound] is called with the verified bounding-box.
 */
class ComputerVisionHelper {

    private val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)

    /** Skip-related keywords in order of priority (most specific first). */
    private val skipKeywords = listOf(
        "bỏ qua quảng cáo",
        "bỏ qua",
        "skip ads",
        "skip ad",
        "skip"
    )

    /**
     * Kiểm tra từ khóa khớp với từ ranh giới (word-boundary) cho các keyword ngắn
     * để tránh match nhầm chữ trong từ ghép (nhất quán với Accessibility path).
     */
    private fun isKeywordMatchedOcr(fullText: String, keyword: String): Boolean {
        return when (keyword) {
            "skip", "close", "×" ->
                Regex("\\b${Regex.escape(keyword)}\\b", RegexOption.IGNORE_CASE).containsMatchIn(fullText)
            else ->
                fullText.contains(keyword, ignoreCase = true)
        }
    }

    /**
     * Runs ML Kit OCR on [bitmap].
     *
     * @param bitmap           Full-screen screenshot (ARGB_8888).
     * @param screenWidth      Chiều rộng màn hình (pixel). Dùng để lọc bounding box theo tỷ lệ,
     *                         tránh match text block trải hết chiều rộng (tiêu đề video, bình luận).
     * @param verifyCallback   Called with each candidate bounding-box; must return `true`
     *                         if template matching (Stage-2) confirms the box.
     * @param onConfirmedFound Called when a box passes both OCR and template verification.
     */
    fun detectSkipButton(
        bitmap: Bitmap,
        screenWidth: Int,
        verifyCallback: ((Bitmap, Rect, String) -> Boolean)? = null,
        onConfirmedFound: (Rect) -> Unit
    ) {
        val image = InputImage.fromBitmap(bitmap, 0)
        recognizer.process(image)
            .addOnSuccessListener { visionText ->
                for (block in visionText.textBlocks) {
                    for (line in block.lines) {
                        val text = line.text.lowercase().trim()

                        // Never self-click
                        if (text.contains("autoskip")) continue

                        // CÓ verification rule: we MUST detect "có" to pass it along if it's the target
                        val isSkipText = text == "có" || text.contains("có") && text.contains("tiếp tục xem") || skipKeywords.any { keyword -> isKeywordMatchedOcr(text, keyword) }
                        if (!isSkipText) continue

                        val box = line.boundingBox
                        if (box == null || box.width() <= 0 || box.height() <= 0) continue

                        // Loại bỏ text block quá rộng so với màn hình:
                        // Nút Skip Ads nhỏ gọn, không bao giờ trải hết 55% chiều rộng màn hình.
                        // Tiêu đề video và bình luận thường chiếm đến 80-100% width → bị lọc.
                        if (screenWidth > 0 && box.width() > screenWidth * 0.55f) continue

                        // Stage-2 verification (template matching)
                        val confirmed = verifyCallback?.invoke(bitmap, box, text) ?: true
                        if (confirmed) {
                            onConfirmedFound(box)
                            return@addOnSuccessListener
                        }
                    }
                }
            }
            .addOnFailureListener {
                // Ignore OCR failure silently
            }
    }
}
