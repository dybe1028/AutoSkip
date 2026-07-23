package com.dybe.autoskip.utils

import android.graphics.Bitmap
import android.graphics.Rect
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions

class ComputerVisionHelper {

    private val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    private val skipKeywords = listOf(
        "bỏ qua quảng cáo",
        "bỏ qua",
        "skip ads",
        "skip ad",
        "skip"
    )

    fun detectSkipButton(bitmap: Bitmap, onFound: (Rect) -> Unit) {
        val image = InputImage.fromBitmap(bitmap, 0)
        recognizer.process(image)
            .addOnSuccessListener { visionText ->
                for (block in visionText.textBlocks) {
                    for (line in block.lines) {
                        val text = line.text.lowercase().trim()
                        if (text.contains("autoskip")) continue

                        if (skipKeywords.any { keyword -> text.contains(keyword) }) {
                            val box = line.boundingBox
                            if (box != null && box.width() > 0 && box.height() > 0) {
                                onFound(box)
                                return@addOnSuccessListener
                            }
                        }
                    }
                }
            }
            .addOnFailureListener {
                // Ignore failure silently
            }
    }
}
