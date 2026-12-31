package com.aglakadam.app.core.scanning

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import java.util.UUID
import kotlin.math.max

/**
 * Manages app-private scan images inside filesDir/scans/<sessionId>/.
 * Downsamples large photos to protect low-RAM phones and wipes everything on "Delete my data".
 */
class ScanStorage(private val context: Context) {

    private val scansRoot: File
        get() = File(context.filesDir, "scans").apply { mkdirs() }

    fun decodeBoundedBitmapFromUri(uri: Uri, maxEdgePx: Int = 1800): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, bounds)
        } ?: return null

        val rawMax = max(bounds.outWidth, bounds.outHeight)
        if (rawMax <= 0) return null

        var sampleSize = 1
        while (rawMax / sampleSize > maxEdgePx * 2) {
            sampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        } ?: return null

        val rotationDegrees = readExifRotationDegrees(uri)
        val oriented = if (rotationDegrees != 0f) {
            val matrix = Matrix().apply { postRotate(rotationDegrees) }
            Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true).also {
                if (it != decoded) decoded.recycle()
            }
        } else {
            decoded
        }

        return scaleDownIfNeeded(oriented, maxEdgePx)
    }

    fun decodeBoundedBitmapFromFile(file: File, maxEdgePx: Int = 1800): Bitmap? {
        if (!file.exists()) return null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        val rawMax = max(bounds.outWidth, bounds.outHeight)
        if (rawMax <= 0) return null

        var sampleSize = 1
        while (rawMax / sampleSize > maxEdgePx * 2) {
            sampleSize *= 2
        }
        val decoded = BitmapFactory.decodeFile(
            file.absolutePath,
            BitmapFactory.Options().apply { inSampleSize = sampleSize }
        ) ?: return null

        val exif = runCatching { ExifInterface(file.absolutePath) }.getOrNull()
        val rotation = orientationToDegrees(
            exif?.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
                ?: ExifInterface.ORIENTATION_NORMAL
        )
        val oriented = if (rotation != 0f) {
            val matrix = Matrix().apply { postRotate(rotation) }
            Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true).also {
                if (it != decoded) decoded.recycle()
            }
        } else {
            decoded
        }
        return scaleDownIfNeeded(oriented, maxEdgePx)
    }

    suspend fun processAndStorePage(
        sessionId: String,
        pageNumber: Int,
        sourceBitmap: Bitmap,
        isPracticeDummy: Boolean = false
    ): ScannedFormPage {
        val pageId = UUID.randomUUID().toString()
        val sessionDir = File(scansRoot, sessionId).apply { mkdirs() }

        val previewBitmap = scaleDownIfNeeded(sourceBitmap, 1800)
        val previewFile = File(sessionDir, "page_${pageNumber}_${pageId.take(6)}_preview.jpg")
        saveJpeg(previewBitmap, previewFile, quality = 86)

        val maskedResult = OnDevicePrivacyMasker.inspectAndMaskForUpload(previewBitmap)
        val uploadBitmap = scaleDownIfNeeded(maskedResult.uploadBitmap, 1400)
        val uploadFile = File(sessionDir, "page_${pageNumber}_${pageId.take(6)}_masked.jpg")
        saveJpeg(uploadBitmap, uploadFile, quality = 80)

        if (uploadBitmap !== maskedResult.uploadBitmap && !uploadBitmap.isRecycled) {
            uploadBitmap.recycle()
        }
        if (maskedResult.uploadBitmap !== previewBitmap && !maskedResult.uploadBitmap.isRecycled) {
            maskedResult.uploadBitmap.recycle()
        }
        if (previewBitmap !== sourceBitmap && !previewBitmap.isRecycled) {
            previewBitmap.recycle()
        }

        val page = ScannedFormPage(
            pageId = pageId,
            pageNumber = pageNumber,
            previewImagePath = previewFile.absolutePath,
            uploadMaskedImagePath = uploadFile.absolutePath,
            inspection = maskedResult.inspection,
            isPracticeDummy = isPracticeDummy
        )
        ScanFlowLog.d(
            String.format(
                Locale.US,
                "storedPage page=%d isDummy=%s verdict=%s darkInkRatio=%.4f blueInkRatio=%.4f reason=\"%s\"",
                pageNumber,
                isPracticeDummy,
                maskedResult.inspection.verdict,
                maskedResult.inspection.precheck.darkInkRatio,
                maskedResult.inspection.precheck.blueInkRatio,
                maskedResult.inspection.reasonMessage
            )
        )
        return page
    }

    fun deletePageFiles(page: ScannedFormPage) {
        runCatching { File(page.previewImagePath).delete() }
        runCatching { File(page.uploadMaskedImagePath).delete() }
    }

    fun deleteSessionScans(sessionId: String) {
        File(scansRoot, sessionId).deleteRecursively()
    }

    fun clearAllScans() {
        scansRoot.deleteRecursively()
    }

    private fun saveJpeg(bitmap: Bitmap, file: File, quality: Int) {
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
        }
    }

    private fun scaleDownIfNeeded(bitmap: Bitmap, maxEdgePx: Int): Bitmap {
        val currentMax = max(bitmap.width, bitmap.height)
        if (currentMax <= maxEdgePx) return bitmap
        val ratio = maxEdgePx.toFloat() / currentMax.toFloat()
        val targetW = (bitmap.width * ratio).toInt().coerceAtLeast(1)
        val targetH = (bitmap.height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
    }

    private fun readExifRotationDegrees(uri: Uri): Float {
        val orientation = runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            }
        }.getOrNull() ?: ExifInterface.ORIENTATION_NORMAL
        return orientationToDegrees(orientation)
    }

    private fun orientationToDegrees(orientation: Int): Float = when (orientation) {
        ExifInterface.ORIENTATION_ROTATE_90 -> 90f
        ExifInterface.ORIENTATION_ROTATE_180 -> 180f
        ExifInterface.ORIENTATION_ROTATE_270 -> 270f
        else -> 0f
    }
}
