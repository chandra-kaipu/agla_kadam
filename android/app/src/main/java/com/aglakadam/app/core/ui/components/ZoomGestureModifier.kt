package com.aglakadam.app.core.ui.components

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import kotlin.math.abs

/**
 * Supports two-finger pinch-to-zoom at all times, and one-finger pan ONLY when zoomed in
 * (> 1.02x). At 1x scale, single-finger vertical drags pass through to parent scrollables.
 */
fun Modifier.smartZoomPan(
    key: Any?,
    currentScale: () -> Float,
    onTransform: (zoom: Float, pan: Offset) -> Unit
): Modifier = pointerInput(key) {
    awaitEachGesture {
        awaitFirstDown(requireUnconsumed = false)
        do {
            val event = awaitPointerEvent()
            val pointerCount = event.changes.count { it.pressed }
            if (pointerCount >= 2) {
                val zoomChange = event.calculateZoom()
                val panChange = event.calculatePan()
                if (abs(zoomChange - 1f) > 0.001f || panChange != Offset.Zero) {
                    onTransform(zoomChange, panChange)
                    event.changes.forEach { if (it.positionChanged()) it.consume() }
                }
            } else if (currentScale() > 1.02f) {
                val panChange = event.calculatePan()
                if (panChange != Offset.Zero) {
                    onTransform(1f, panChange)
                    event.changes.forEach { if (it.positionChanged()) it.consume() }
                }
            }
        } while (event.changes.any { it.pressed })
    }
}
