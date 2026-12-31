package com.aglakadam.app.core.scanning

import android.util.Log
import com.aglakadam.app.BuildConfig

/**
 * Debug-only diagnostic logger for the scan pipeline (tag "ScanFlow").
 * Callers must NEVER pass images, base64 payloads, OCR text, file paths, or user answers.
 */
object ScanFlowLog {
    const val TAG = "ScanFlow"

    @Volatile
    var testListener: ((level: String, message: String) -> Unit)? = null

    fun d(message: String) {
        if (!BuildConfig.DEBUG) return
        testListener?.invoke("D", message)
        runCatching { Log.d(TAG, message) }
    }

    fun w(message: String) {
        if (!BuildConfig.DEBUG) return
        testListener?.invoke("W", message)
        runCatching { Log.w(TAG, message) }
    }
}
