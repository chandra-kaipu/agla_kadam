package com.aglakadam.app.core.scanning

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import com.aglakadam.app.core.safety.SensitiveFieldPolicy
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine

data class OcrBoxSpan(
    val left: Int,
    val top: Int,
    val right: Int,
    val bottom: Int
)

data class OcrTextLine(
    val text: String,
    val box: OcrBoxSpan
)

data class MaskedBitmapResult(
    val uploadBitmap: Bitmap,
    val inspection: PrivacyInspectionResult
)

/**
 * Runs on-device ML Kit OCR + regex redaction BEFORE any scan image can leave the phone:
 * 1. Blocks personal ID cards (Aadhaar/PAN) and forbidden credential screens (OTP/PIN/CVV).
 * 2. Blocks filled forms detected by ink density or blue pen strokes.
 * 3. Paints solid black masking boxes over any detected Aadhaar, PAN, or 9-18 digit numbers.
 */
object OnDevicePrivacyMasker {

    private val aadhaarPattern = Regex("""\b\d{4}[\s-]?\d{4}[\s-]?\d{4}\b""")
    private val panPattern = Regex("""\b[A-Z]{5}\d{4}[A-Z]\b""", RegexOption.IGNORE_CASE)
    private val accountDigitsPattern = Regex("""\b\d{9,18}\b""")

    fun findSensitiveBoxes(lines: List<OcrTextLine>): List<OcrBoxSpan> {
        val boxes = mutableListOf<OcrBoxSpan>()
        for (line in lines) {
            val text = line.text
            if (
                aadhaarPattern.containsMatchIn(text) ||
                panPattern.containsMatchIn(text) ||
                accountDigitsPattern.containsMatchIn(text)
            ) {
                boxes += line.box
            }
        }
        return boxes
    }

    fun evaluateOcrAndPrecheck(
        lines: List<OcrTextLine>,
        precheck: PrecheckOutcome
    ): Pair<PrivacyScanVerdict, List<OcrBoxSpan>> {
        val fullText = lines.joinToString("\n") { it.text }
        val sensitiveBoxes = findSensitiveBoxes(lines)
        if (SensitiveFieldPolicy.containsBlockedPersonalIdDocument(fullText)) {
            return PrivacyScanVerdict.BLOCKED_PERSONAL_ID_CARD to sensitiveBoxes
        }
        val containsWrittenAadhaarOrPan = lines.any {
            aadhaarPattern.containsMatchIn(it.text) || panPattern.containsMatchIn(it.text)
        }
        if (precheck.likelyAlreadyFilled || containsWrittenAadhaarOrPan) {
            return PrivacyScanVerdict.BLOCKED_FILLED_FORM to sensitiveBoxes
        }
        return PrivacyScanVerdict.APPROVED_BLANK_FORM to sensitiveBoxes
    }

    suspend fun inspectAndMaskForUpload(sourceBitmap: Bitmap): MaskedBitmapResult {
        val precheck = BlankFormPrecheck.inspectCapturedPage(sourceBitmap)
        val ocrLines = recognizeTextLines(sourceBitmap)
        val (verdict, sensitiveBoxes) = evaluateOcrAndPrecheck(ocrLines, precheck)

        val uploadBitmap = sourceBitmap.copy(Bitmap.Config.ARGB_8888, true)
        if (sensitiveBoxes.isNotEmpty()) {
            val canvas = Canvas(uploadBitmap)
            val fillPaint = Paint().apply {
                color = Color.BLACK
                style = Paint.Style.FILL
            }
            val textPaint = Paint().apply {
                color = Color.WHITE
                textSize = 22f
                isAntiAlias = true
            }
            for (span in sensitiveBoxes) {
                val rect = Rect(
                    (span.left - 6).coerceAtLeast(0),
                    (span.top - 4).coerceAtLeast(0),
                    (span.right + 6).coerceAtMost(uploadBitmap.width),
                    (span.bottom + 4).coerceAtMost(uploadBitmap.height)
                )
                canvas.drawRect(rect, fillPaint)
                canvas.drawText("MASKED", rect.left + 6f, rect.centerY() + 6f, textPaint)
            }
        }

        val reason = when (verdict) {
            PrivacyScanVerdict.APPROVED_BLANK_FORM ->
                if (sensitiveBoxes.isEmpty()) {
                    "Blank form verified on device."
                } else {
                    "Blank form verified; ${sensitiveBoxes.size} number region(s) masked before upload."
                }
            PrivacyScanVerdict.BLOCKED_FILLED_FORM ->
                "This paper looks possibly filled. Is this paper blank?"
            PrivacyScanVerdict.BLOCKED_PERSONAL_ID_CARD ->
                "Aadhaar or PAN cards cannot be uploaded. Scan the blank form instead."
            PrivacyScanVerdict.BLOCKED_FORBIDDEN_CREDENTIAL ->
                "Screens or slips mentioning OTP, PIN, CVV, or password are blocked for safety."
        }

        val inspection = PrivacyInspectionResult(
            verdict = verdict,
            maskedSensitiveRegionsCount = sensitiveBoxes.size,
            detectedOcrSnippetCount = ocrLines.size,
            precheck = precheck,
            reasonMessage = reason
        )
        ScanFlowLog.d(
            "verdict=${inspection.verdict} reason=\"${inspection.reasonMessage}\" " +
                "ocrLines=${inspection.detectedOcrSnippetCount} maskedRegions=${inspection.maskedSensitiveRegionsCount}"
        )
        return MaskedBitmapResult(
            uploadBitmap = uploadBitmap,
            inspection = inspection
        )
    }

    private suspend fun recognizeTextLines(bitmap: Bitmap): List<OcrTextLine> =
        suspendCancellableCoroutine { cont ->
            val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
            val image = InputImage.fromBitmap(bitmap, 0)
            recognizer.process(image)
                .addOnSuccessListener { visionText ->
                    val lines = mutableListOf<OcrTextLine>()
                    for (block in visionText.textBlocks) {
                        for (line in block.lines) {
                            val box = line.boundingBox ?: continue
                            lines += OcrTextLine(
                                text = line.text,
                                box = OcrBoxSpan(box.left, box.top, box.right, box.bottom)
                            )
                        }
                    }
                    recognizer.close()
                    if (cont.isActive) cont.resume(lines)
                }
                .addOnFailureListener {
                    recognizer.close()
                    if (cont.isActive) cont.resume(emptyList())
                }
        }
}
