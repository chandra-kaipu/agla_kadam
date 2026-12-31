package com.aglakadam.app

import com.aglakadam.app.core.scanning.LiveScanGuidance
import com.aglakadam.app.core.scanning.OcrBoxSpan
import com.aglakadam.app.core.scanning.OcrTextLine
import com.aglakadam.app.core.scanning.OnDevicePrivacyMasker
import com.aglakadam.app.core.scanning.PrecheckOutcome
import com.aglakadam.app.core.scanning.PrivacyScanVerdict
import org.junit.Assert.assertEquals
import org.junit.Test

class OnDevicePrivacyMaskerTest {

    private val cleanPrecheck = PrecheckOutcome(
        averageBrightness = 210f,
        sharpnessScore = 18f,
        darkInkRatio = 0.06f,
        blueInkRatio = 0f,
        likelyAlreadyFilled = false,
        liveGuidance = LiveScanGuidance.READY_TO_CAPTURE
    )

    @Test
    fun findsAndMasksOnlySensitiveIdAndAccountNumberBoxes() {
        val lines = listOf(
            OcrTextLine("DATE 2026", OcrBoxSpan(10, 10, 100, 30)),
            OcrTextLine("BRANCH MADHAPUR", OcrBoxSpan(10, 40, 200, 60)),
            OcrTextLine("AADHAAR 2345 6789 0123", OcrBoxSpan(10, 80, 300, 100)),
            OcrTextLine("PAN ABCDE1234F", OcrBoxSpan(10, 110, 250, 130)),
            OcrTextLine("AC 987654321012", OcrBoxSpan(10, 140, 260, 160))
        )

        val boxes = OnDevicePrivacyMasker.findSensitiveBoxes(lines)
        assertEquals(3, boxes.size)
        assertEquals(80, boxes[0].top)
        assertEquals(110, boxes[1].top)
        assertEquals(140, boxes[2].top)
    }

    @Test
    fun blocksPersonalIdCardsCredentialsAndFilledFormsBeforeUpload() {
        val aadhaarCard = listOf(
            OcrTextLine("Government of India", OcrBoxSpan(0, 0, 200, 30)),
            OcrTextLine("Unique Identification Authority of India", OcrBoxSpan(0, 40, 400, 70))
        )
        val (idVerdict, _) = OnDevicePrivacyMasker.evaluateOcrAndPrecheck(aadhaarCard, cleanPrecheck)
        assertEquals(PrivacyScanVerdict.BLOCKED_PERSONAL_ID_CARD, idVerdict)

        val safetyFooterForm = listOf(
            OcrTextLine("STATE BANK OF INDIA", OcrBoxSpan(0, 0, 300, 30)),
            OcrTextLine("PIN Code / Pin-Code", OcrBoxSpan(0, 35, 250, 60)),
            OcrTextLine("Never share your OTP, PIN or password with anyone.", OcrBoxSpan(0, 80, 420, 110)),
            OcrTextLine("Customer Care Security Code Notice", OcrBoxSpan(0, 120, 400, 150)),
            OcrTextLine("AADHAAR 2345 6789 0123", OcrBoxSpan(0, 160, 300, 190))
        )
        // Safety-warning footer must never block the whole page; Aadhaar box still gets marked for masking
        val (footerVerdict, footerMaskBoxes) = OnDevicePrivacyMasker.evaluateOcrAndPrecheck(
            safetyFooterForm.dropLast(1),
            cleanPrecheck
        )
        assertEquals(PrivacyScanVerdict.APPROVED_BLANK_FORM, footerVerdict)
        assertEquals(0, footerMaskBoxes.size)

        val sensitiveFooterBoxes = OnDevicePrivacyMasker.findSensitiveBoxes(safetyFooterForm)
        assertEquals(1, sensitiveFooterBoxes.size)

        val blankSlip = listOf(
            OcrTextLine("STATE BANK DEPOSIT SLIP", OcrBoxSpan(0, 0, 300, 30))
        )
        val filledPrecheck = cleanPrecheck.copy(likelyAlreadyFilled = true, darkInkRatio = 0.35f)
        val (filledVerdict, _) = OnDevicePrivacyMasker.evaluateOcrAndPrecheck(blankSlip, filledPrecheck)
        assertEquals(PrivacyScanVerdict.BLOCKED_FILLED_FORM, filledVerdict)

        val (okVerdict, _) = OnDevicePrivacyMasker.evaluateOcrAndPrecheck(blankSlip, cleanPrecheck)
        assertEquals(PrivacyScanVerdict.APPROVED_BLANK_FORM, okVerdict)
    }
}
