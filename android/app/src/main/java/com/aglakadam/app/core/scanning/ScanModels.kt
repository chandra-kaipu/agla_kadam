package com.aglakadam.app.core.scanning

enum class LiveScanGuidance {
    TOO_DARK,
    MOVE_CLOSER,
    HOLD_STEADY,
    READY_TO_CAPTURE
}

data class PrecheckOutcome(
    val averageBrightness: Float,
    val sharpnessScore: Float,
    val darkInkRatio: Float,
    val blueInkRatio: Float,
    val likelyAlreadyFilled: Boolean,
    val liveGuidance: LiveScanGuidance
)

enum class PrivacyScanVerdict {
    APPROVED_BLANK_FORM,
    BLOCKED_FILLED_FORM,
    BLOCKED_PERSONAL_ID_CARD,
    BLOCKED_FORBIDDEN_CREDENTIAL
}

data class PrivacyInspectionResult(
    val verdict: PrivacyScanVerdict,
    val maskedSensitiveRegionsCount: Int,
    val detectedOcrSnippetCount: Int,
    val precheck: PrecheckOutcome,
    val reasonMessage: String
)

data class ScannedFormPage(
    val pageId: String,
    val pageNumber: Int,
    val previewImagePath: String,
    val uploadMaskedImagePath: String,
    val inspection: PrivacyInspectionResult,
    val userConfirmedBlank: Boolean = false,
    val isPracticeDummy: Boolean = false
) {
    val isHardBlocked: Boolean
        get() = inspection.verdict == PrivacyScanVerdict.BLOCKED_PERSONAL_ID_CARD

    val needsBlankConfirmation: Boolean
        get() = inspection.verdict == PrivacyScanVerdict.BLOCKED_FILLED_FORM && !userConfirmedBlank

    val isClearedToProceed: Boolean
        get() = inspection.verdict == PrivacyScanVerdict.APPROVED_BLANK_FORM ||
            inspection.verdict == PrivacyScanVerdict.BLOCKED_FORBIDDEN_CREDENTIAL ||
            (inspection.verdict == PrivacyScanVerdict.BLOCKED_FILLED_FORM && userConfirmedBlank)
}

data class ScanSessionState(
    val sessionId: String,
    val serviceCode: String,
    val formDisplayName: String,
    val pages: List<ScannedFormPage> = emptyList(),
    val activePageIndex: Int = 0,
    val formNameConfirmed: Boolean = false
) {
    val hasBlockedPage: Boolean
        get() = pages.any { !it.isClearedToProceed }

    val hasHardBlockedPage: Boolean
        get() = pages.any { it.isHardBlocked }

    val canProceedToReading: Boolean
        get() = pages.isNotEmpty() && !hasBlockedPage

    val isPracticeDummySession: Boolean
        get() = pages.isNotEmpty() && pages.all { it.isPracticeDummy }
}
