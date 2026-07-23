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
     * Runs ML Kit OCR on [bitmap].
     *
     * @param bitmap           Full-screen screenshot (ARGB_8888).
     * @param verifyCallback   Called with each candidate bounding-box; must return `true`
     *                         if template matching (Stage-2) confirms the box.
     * @param onConfirmedFound Called when a box passes both OCR and template verification.
     */
    fun detectSkipButton(
        bitmap: Bitmap,
        verifyCallback: ((Bitmap, Rect) -> Boolean)? = null,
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

                        val isSkipText = skipKeywords.any { keyword -> text.contains(keyword) }
                        if (!isSkipText) continue

                        val box = line.boundingBox
                        if (box == null || box.width() <= 0 || box.height() <= 0) continue

                        // Stage-2 verification (template matching)
                        val confirmed = verifyCallback?.invoke(bitmap, box) ?: true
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
