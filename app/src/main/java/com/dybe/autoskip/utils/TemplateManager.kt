package com.dybe.autoskip.utils

import android.content.Context
import android.graphics.BitmapFactory
import org.opencv.android.Utils
import org.opencv.core.Mat
import java.io.IOException

/**
 * Manages loading and caching skip-button template images from assets/skip_templates/.
 * All PNG files in that folder are treated as templates.
 * Templates are loaded lazily on first request and cached for the lifetime of the instance.
 */
class TemplateManager(private val context: Context) {

    companion object {
        private const val TEMPLATES_FOLDER = "skip_templates"
    }

    private val cachedTemplates: MutableList<Mat> = mutableListOf()
    private var loaded = false

    /**
     * Returns the list of loaded template Mats.
     * Loads from assets on first call.
     */
    fun getTemplates(): List<Mat> {
        if (!loaded) {
            loadTemplates()
            loaded = true
        }
        return cachedTemplates
    }

    /**
     * Force reload templates (e.g., after adding new template files at runtime).
     */
    fun reload() {
        cachedTemplates.forEach { it.release() }
        cachedTemplates.clear()
        loaded = false
    }

    private fun loadTemplates() {
        val assetManager = context.assets
        val templateFiles = try {
            assetManager.list(TEMPLATES_FOLDER) ?: emptyArray()
        } catch (e: IOException) {
            emptyArray<String>()
        }

        for (fileName in templateFiles) {
            if (!fileName.endsWith(".png", ignoreCase = true) &&
                !fileName.endsWith(".jpg", ignoreCase = true)) continue

            try {
                val inputStream = assetManager.open("$TEMPLATES_FOLDER/$fileName")
                val bitmap = BitmapFactory.decodeStream(inputStream)
                inputStream.close()

                if (bitmap != null) {
                    val mat = Mat()
                    Utils.bitmapToMat(bitmap, mat)
                    bitmap.recycle()
                    cachedTemplates.add(mat)
                }
            } catch (e: Exception) {
                // Skip unreadable template files silently
            }
        }
    }
}
