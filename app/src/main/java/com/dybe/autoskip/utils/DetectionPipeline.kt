package com.dybe.autoskip.utils

import android.graphics.Bitmap
import android.graphics.Rect
import org.opencv.android.Utils
import org.opencv.core.Core
import org.opencv.core.CvType
import org.opencv.core.Mat
import org.opencv.core.Size
import org.opencv.imgproc.Imgproc

/**
 * Result of template matching.
 */
data class MatchResult(
    val isMatch: Boolean,
    val bestScore: Double,
    val bestScale: Double,
    val bestMatchLocation: org.opencv.core.Point?
)

/**
 * Two-stage detection pipeline:
 *   Stage 1 – ML Kit OCR (handled by [ComputerVisionHelper]) finds candidate regions containing skip text.
 *   Stage 2 – OpenCV Template Matching verifies the candidate region against known skip-button templates.
 *
 * Only when BOTH stages agree does the pipeline report a confirmed click target.
 *
 * @param templateManager    Provides the list of OpenCV Mat templates to compare against.
 */
class DetectionPipeline(
    private val templateManager: TemplateManager
) {

    companion object {
        /** TM_CCOEFF_NORMED gives values in [-1, 1]; 1 = perfect match. */
        private const val MATCH_METHOD = Imgproc.TM_CCOEFF_NORMED
    }

    /**
     * Verifies whether the region of [screenshot] identified by [ocrBounds] contains a real
     * skip button by running template matching against all available templates.
     *
     * @param threshold Minimum normalised cross-correlation score (0..1) required for a match.
     * @param expandAdaptive If true, applies the adaptive margin (max(16, bounds / 2)).
     */
    fun verifyWithTemplateMatching(
        screenshot: Bitmap,
        ocrBounds: Rect,
        threshold: Double,
        expandAdaptive: Boolean = true
    ): MatchResult {
        val templates = templateManager.getTemplates()
        if (templates.isEmpty()) {
            return MatchResult(false, 0.0, 1.0, null)
        }

        val screenWidth = screenshot.width
        val screenHeight = screenshot.height

        val expandX: Int
        val expandY: Int
        if (expandAdaptive) {
            expandX = maxOf(16, ocrBounds.width() / 2)
            expandY = maxOf(16, ocrBounds.height() / 2)
        } else {
            expandX = 0
            expandY = 0
        }

        val roiLeft   = (ocrBounds.left   - expandX).coerceAtLeast(0)
        val roiTop    = (ocrBounds.top    - expandY).coerceAtLeast(0)
        val roiRight  = (ocrBounds.right  + expandX).coerceAtMost(screenWidth)
        val roiBottom = (ocrBounds.bottom + expandY).coerceAtMost(screenHeight)

        val roiWidth  = roiRight  - roiLeft
        val roiHeight = roiBottom - roiTop
        if (roiWidth <= 0 || roiHeight <= 0) return MatchResult(false, 0.0, 1.0, null)

        // --- Convert ROI bitmap → grayscale Mat ---
        val roiBitmap = Bitmap.createBitmap(screenshot, roiLeft, roiTop, roiWidth, roiHeight)
        val roiMat = Mat()
        Utils.bitmapToMat(roiBitmap, roiMat)
        roiBitmap.recycle()

        val roiGray = Mat()
        Imgproc.cvtColor(roiMat, roiGray, Imgproc.COLOR_RGBA2GRAY)
        roiMat.release()

        var globalBestScore = 0.0
        var globalBestScale = 1.0
        var globalBestLoc: org.opencv.core.Point? = null

        val scales = listOf(0.8, 0.9, 1.0, 1.1, 1.2)

        for (templateMat in templates) {
            val templateGray = Mat()
            Imgproc.cvtColor(templateMat, templateGray, Imgproc.COLOR_RGBA2GRAY)

            for (scale in scales) {
                val scaledTemplate = Mat()
                val targetSize = Size(templateGray.cols() * scale, templateGray.rows() * scale)
                
                // Skip if scaled template is larger than ROI
                if (targetSize.width > roiGray.cols() || targetSize.height > roiGray.rows()) {
                    continue
                }

                Imgproc.resize(templateGray, scaledTemplate, targetSize)

                val resultCols = roiGray.cols() - scaledTemplate.cols() + 1
                val resultRows = roiGray.rows() - scaledTemplate.rows() + 1
                if (resultCols <= 0 || resultRows <= 0) {
                    scaledTemplate.release()
                    continue
                }

                val result = Mat(resultRows, resultCols, CvType.CV_32FC1)
                Imgproc.matchTemplate(roiGray, scaledTemplate, result, MATCH_METHOD)

                val minMaxResult = Core.minMaxLoc(result)
                result.release()
                scaledTemplate.release()

                if (minMaxResult.maxVal > globalBestScore) {
                    globalBestScore = minMaxResult.maxVal
                    globalBestScale = scale
                    globalBestLoc = minMaxResult.maxLoc
                }
            }
            templateGray.release()
            
            // Short-circuit if we found a very good match
            if (globalBestScore >= threshold) {
                break
            }
        }

        roiGray.release()
        return MatchResult(
            isMatch = globalBestScore >= threshold,
            bestScore = globalBestScore,
            bestScale = globalBestScale,
            bestMatchLocation = globalBestLoc
        )
    }
}
