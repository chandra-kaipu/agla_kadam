package com.aglakadam.app.core.scanning

import android.graphics.Bitmap
import java.util.Locale
import kotlin.math.abs

/**
 * On-device frame & bitmap analyzer running BEFORE anything leaves the phone:
 * 1. Guides elderly users during live CameraX preview (dark / blurry / shaky / ready).
 * 2. Detects likely pre-filled forms (blue ballpoint pen or dense dark ink inside boxes).
 */
object BlankFormPrecheck {

    fun analyzeCameraLuma(
        lumaPlaneBytes: ByteArray,
        width: Int,
        height: Int,
        previousSampleHash: FloatArray?
    ): Pair<LiveScanGuidance, FloatArray> {
        if (lumaPlaneBytes.isEmpty() || width <= 16 || height <= 16) {
            return LiveScanGuidance.MOVE_CLOSER to floatArrayOf(0f)
        }

        var sumLuma = 0L
        var edgeSum = 0L
        var count = 0
        val step = 12
        val grid = FloatArray(16)
        var gridIdx = 0

        for (y in step until height - step step step) {
            for (x in step until width - step step step) {
                val idx = y * width + x
                if (idx + 1 >= lumaPlaneBytes.size || (y + 1) * width + x >= lumaPlaneBytes.size) continue
                val center = lumaPlaneBytes[idx].toInt() and 0xFF
                val right = lumaPlaneBytes[idx + 1].toInt() and 0xFF
                val down = lumaPlaneBytes[(y + 1) * width + x].toInt() and 0xFF
                sumLuma += center
                edgeSum += abs(center - right) + abs(center - down)
                if (count % 40 == 0 && gridIdx < grid.size) {
                    grid[gridIdx++] = center.toFloat()
                }
                count++
            }
        }

        if (count == 0) return LiveScanGuidance.MOVE_CLOSER to grid

        val avgLuma = sumLuma.toFloat() / count
        val avgEdge = edgeSum.toFloat() / count

        val motionDelta = if (previousSampleHash != null && previousSampleHash.size == grid.size) {
            var diff = 0f
            for (i in grid.indices) {
                diff += abs(grid[i] - previousSampleHash[i])
            }
            diff / grid.size
        } else {
            999f
        }

        val guidance = when {
            avgLuma < 58f -> LiveScanGuidance.TOO_DARK
            avgEdge < 7.0f -> LiveScanGuidance.MOVE_CLOSER
            motionDelta > 15f -> LiveScanGuidance.HOLD_STEADY
            else -> LiveScanGuidance.READY_TO_CAPTURE
        }
        return guidance to grid
    }

    fun inspectCapturedPage(bitmap: Bitmap): PrecheckOutcome {
        val targetW = 480
        val targetH = 640
        val scaled = Bitmap.createScaledBitmap(bitmap, targetW, targetH, false)
        val pixels = IntArray(targetW * targetH)
        scaled.getPixels(pixels, 0, targetW, 0, 0, targetW, targetH)
        if (scaled != bitmap) scaled.recycle()
        return inspectPixelGrid(pixels, targetW, targetH)
    }

    /**
     * Pure JVM-testable pixel inspection across interior 70% form area.
     */
    fun inspectPixelGrid(pixels: IntArray, width: Int, height: Int): PrecheckOutcome {
        if (pixels.isEmpty() || width < 10 || height < 10) {
            return PrecheckOutcome(
                averageBrightness = 0f,
                sharpnessScore = 0f,
                darkInkRatio = 0f,
                blueInkRatio = 0f,
                likelyAlreadyFilled = false,
                liveGuidance = LiveScanGuidance.MOVE_CLOSER
            )
        }

        val minX = (width * 0.15f).toInt()
        val maxX = (width * 0.85f).toInt() - 1
        val minY = (height * 0.15f).toInt()
        val maxY = (height * 0.88f).toInt()

        var brightnessSum = 0L
        var edgeSum = 0L
        var heavyDarkPixels = 0
        var blueInkPixels = 0
        var totalSampled = 0

        for (y in minY until maxY step 2) {
            for (x in minX until maxX step 2) {
                val pixel = pixels[y * width + x]
                val r = (pixel shr 16) and 0xFF
                val g = (pixel shr 8) and 0xFF
                val b = pixel and 0xFF
                val luma = 0.299f * r + 0.587f * g + 0.114f * b
                brightnessSum += luma.toLong()

                if (luma < 85f) {
                    heavyDarkPixels++
                }
                // Blue ballpoint ink commonly used on Indian bank/RTO paper forms
                if (b - r >= 20 && b - g >= 10 && luma < 205f) {
                    blueInkPixels++
                }

                val right = pixels[y * width + (x + 1)]
                val rr = (right shr 16) and 0xFF
                val rg = (right shr 8) and 0xFF
                val rb = right and 0xFF
                val rightLuma = 0.299f * rr + 0.587f * rg + 0.114f * rb
                edgeSum += abs(luma - rightLuma).toLong()
                totalSampled++
            }
        }

        val avgBright = if (totalSampled > 0) brightnessSum.toFloat() / totalSampled else 0f
        val sharpness = if (totalSampled > 0) edgeSum.toFloat() / totalSampled else 0f
        val darkRatio = if (totalSampled > 0) heavyDarkPixels.toFloat() / totalSampled else 0f
        val blueRatio = if (totalSampled > 0) blueInkPixels.toFloat() / totalSampled else 0f

        val likelyFilled = darkRatio > 0.28f || blueRatio > 0.004f

        val guidance = when {
            avgBright < 65f -> LiveScanGuidance.TOO_DARK
            sharpness < 5.5f -> LiveScanGuidance.MOVE_CLOSER
            else -> LiveScanGuidance.READY_TO_CAPTURE
        }

        val outcome = PrecheckOutcome(
            averageBrightness = avgBright,
            sharpnessScore = sharpness,
            darkInkRatio = darkRatio,
            blueInkRatio = blueRatio,
            likelyAlreadyFilled = likelyFilled,
            liveGuidance = guidance
        )
        ScanFlowLog.d(
            String.format(
                Locale.US,
                "precheck avgBright=%.1f sharpness=%.1f darkInkRatio=%.4f blueInkRatio=%.4f likelyFilled=%s guidance=%s",
                avgBright,
                sharpness,
                darkRatio,
                blueRatio,
                likelyFilled,
                guidance
            )
        )
        return outcome
    }
}
