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
 * Two-stage detection pipeline:
 *   Stage 1 – ML Kit OCR (handled by [ComputerVisionHelper]) finds candidate regions containing skip text.
 *   Stage 2 – OpenCV Template Matching verifies the candidate region against known skip-button templates.
 *
 * Only when BOTH stages agree does the pipeline report a confirmed click target.
 *
 * @param templateManager    Provides the list of OpenCV Mat templates to compare against.
 * @param similarityThreshold Minimum normalised cross-correlation score (0..1) required for a match.
 *                            Typical values: 0.90 – 0.95.
 * @param roiExpansionRatio  Fractional amount by which the OCR bounding-box is expanded before
 *                            running template matching. 0.15 means 15 % extra on each side.
 */
class DetectionPipeline(
    private val templateManager: TemplateManager,
    val similarityThreshold: Double = 0.92,
    val roiExpansionRatio: Double = 0.20
) {

    companion object {
        /** TM_CCOEFF_NORMED gives values in [-1, 1]; 1 = perfect match. */
        private const val MATCH_METHOD = Imgproc.TM_CCOEFF_NORMED
    }

    /**
     * Verifies whether the region of [screenshot] identified by [ocrBounds] contains a real
     * skip button by running template matching against all available templates.
     *
     * @return `true` if at least one template matches with a score >= [similarityThreshold].
     */
    fun verifyWithTemplateMatching(screenshot: Bitmap, ocrBounds: Rect): Boolean {
        val templates = templateManager.getTemplates()
        if (templates.isEmpty()) {
            // No templates loaded → block the click to avoid false positives.
            // Add template images to assets/skip_templates/ to enable verification.
            return false
        }

        val screenWidth = screenshot.width
        val screenHeight = screenshot.height

        // --- Expand the OCR bounding box ---
        val expandX = (ocrBounds.width() * roiExpansionRatio).toInt()
        val expandY = (ocrBounds.height() * roiExpansionRatio).toInt()
        val roiLeft   = (ocrBounds.left   - expandX).coerceAtLeast(0)
        val roiTop    = (ocrBounds.top    - expandY).coerceAtLeast(0)
        val roiRight  = (ocrBounds.right  + expandX).coerceAtMost(screenWidth)
        val roiBottom = (ocrBounds.bottom + expandY).coerceAtMost(screenHeight)

        val roiWidth  = roiRight  - roiLeft
        val roiHeight = roiBottom - roiTop
        if (roiWidth <= 0 || roiHeight <= 0) return false

        // --- Convert ROI bitmap → grayscale Mat ---
        val roiBitmap = Bitmap.createBitmap(screenshot, roiLeft, roiTop, roiWidth, roiHeight)
        val roiMat = Mat()
        Utils.bitmapToMat(roiBitmap, roiMat)
        roiBitmap.recycle()

        val roiGray = Mat()
        Imgproc.cvtColor(roiMat, roiGray, Imgproc.COLOR_RGBA2GRAY)
        roiMat.release()

        // --- Try each template ---
        for (templateMat in templates) {
            val templateGray = Mat()
            Imgproc.cvtColor(templateMat, templateGray, Imgproc.COLOR_RGBA2GRAY)

            // Template must be smaller than ROI
            if (templateGray.rows() > roiGray.rows() || templateGray.cols() > roiGray.cols()) {
                // Scale template down to fit ROI if needed
                val scaleW = roiGray.cols().toDouble() / templateGray.cols()
                val scaleH = roiGray.rows().toDouble() / templateGray.rows()
                val scale  = minOf(scaleW, scaleH) * 0.9  // 90 % of fit → small margin
                if (scale < 0.1) { templateGray.release(); continue }
                val scaledTemplate = Mat()
                Imgproc.resize(
                    templateGray, scaledTemplate,
                    Size(templateGray.cols() * scale, templateGray.rows() * scale)
                )
                templateGray.release()

                val score = runMatchTemplate(roiGray, scaledTemplate)
                scaledTemplate.release()
                if (score >= similarityThreshold) {
                    roiGray.release()
                    return true
                }
            } else {
                val score = runMatchTemplate(roiGray, templateGray)
                templateGray.release()
                if (score >= similarityThreshold) {
                    roiGray.release()
                    return true
                }
            }
        }

        roiGray.release()
        return false
    }

    // ---------------------------------------------------------------------------
    //  Internals
    // ---------------------------------------------------------------------------

    private fun runMatchTemplate(source: Mat, template: Mat): Double {
        val resultCols = source.cols() - template.cols() + 1
        val resultRows = source.rows() - template.rows() + 1
        if (resultCols <= 0 || resultRows <= 0) return 0.0

        val result = Mat(resultRows, resultCols, CvType.CV_32FC1)
        Imgproc.matchTemplate(source, template, result, MATCH_METHOD)

        val minMaxResult = Core.minMaxLoc(result)
        result.release()

        // TM_CCOEFF_NORMED: maxVal is the best match score
        return minMaxResult.maxVal
    }
}
