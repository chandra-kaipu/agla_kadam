package com.aglakadam.app

import com.aglakadam.app.core.scanning.BlankFormPrecheck
import com.aglakadam.app.core.scanning.LiveScanGuidance
import com.aglakadam.app.core.scanning.PrecheckOutcome
import com.aglakadam.app.core.scanning.PrivacyInspectionResult
import com.aglakadam.app.core.scanning.PrivacyScanVerdict
import com.aglakadam.app.core.scanning.ScanSessionState
import com.aglakadam.app.core.scanning.ScannedFormPage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BlankFormPrecheckTest {

    @Test
    fun detectsDarkBlurryShakyAndReadyCameraFrames() {
        val w = 120
        val h = 120

        // 1. Dark frame (luma = 20)
        val darkBytes = ByteArray(w * h) { 20 }
        val (darkGuidance, _) = BlankFormPrecheck.analyzeCameraLuma(darkBytes, w, h, null)
        assertEquals(LiveScanGuidance.TOO_DARK, darkGuidance)

        // 2. Bright but completely flat/blurry frame (luma = 200, zero edges)
        val flatBytes = ByteArray(w * h) { 200.toByte() }
        val (blurGuidance, _) = BlankFormPrecheck.analyzeCameraLuma(flatBytes, w, h, null)
        assertEquals(LiveScanGuidance.MOVE_CLOSER, blurGuidance)

        // 3. Sharp checkerboard frame with high motion delta -> HOLD_STEADY, then stable -> READY_TO_CAPTURE
        val sharpBytes = ByteArray(w * h) { idx ->
            val x = idx % w
            val y = idx / w
            if ((x + y) % 2 == 0) 230.toByte() else 170.toByte()
        }
        val (motionGuidance, prevGrid) = BlankFormPrecheck.analyzeCameraLuma(sharpBytes, w, h, null)
        assertEquals(LiveScanGuidance.HOLD_STEADY, motionGuidance)

        val (readyGuidance, _) = BlankFormPrecheck.analyzeCameraLuma(sharpBytes, w, h, prevGrid)
        assertEquals(LiveScanGuidance.READY_TO_CAPTURE, readyGuidance)
    }

    @Test
    fun detectsBlankVersusFilledAndBluePenPages() {
        val w = 240
        val h = 320
        val white = (0xFF shl 24) or (250 shl 16) or (250 shl 8) or 250
        val black = (0xFF shl 24) or (20 shl 16) or (20 shl 8) or 20
        val blueInk = (0xFF shl 24) or (20 shl 16) or (50 shl 8) or 190

        // Blank paper with thin printed grid lines (~6% dark pixels)
        val blankPixels = IntArray(w * h) { idx ->
            val x = idx % w
            val y = idx / w
            if (y % 40 == 0 || x % 60 == 0) black else white
        }
        val blankOutcome = BlankFormPrecheck.inspectPixelGrid(blankPixels, w, h)
        assertFalse(blankOutcome.likelyAlreadyFilled)

        // Heavy dark filled sheet (>35% dark interior)
        val heavyPixels = IntArray(w * h) { idx ->
            val x = idx % w
            val y = idx / w
            if (y % 2 == 0 || x % 3 == 0) black else white
        }
        val heavyOutcome = BlankFormPrecheck.inspectPixelGrid(heavyPixels, w, h)
        assertTrue(heavyOutcome.likelyAlreadyFilled)

        // Blue ballpoint handwritten entries (~6% blue ink interior)
        val bluePixels = IntArray(w * h) { idx ->
            val x = idx % w
            val y = idx / w
            if (y in 80..220 && x in 50..180 && (x + y) % 10 == 0) blueInk else white
        }
        val blueOutcome = BlankFormPrecheck.inspectPixelGrid(bluePixels, w, h)
        assertTrue(blueOutcome.likelyAlreadyFilled)
    }

    @Test
    fun bluePrintedBlankFormAllowsUserConfirmationAndProceeds() {
        val w = 240
        val h = 320
        val white = (0xFF shl 24) or (250 shl 16) or (250 shl 8) or 250
        val bluePrint = (0xFF shl 24) or (25 shl 16) or (75 shl 8) or 195

        // Simulate a clean blank form printed in blue ink (~6.6% blue ratio)
        val bluePrintedForm = IntArray(w * h) { idx ->
            val x = idx % w
            val y = idx / w
            if (y % 15 == 0) bluePrint else white
        }
        val precheck = BlankFormPrecheck.inspectPixelGrid(bluePrintedForm, w, h)
        assertTrue(precheck.blueInkRatio > 0.05f)
        assertTrue(precheck.likelyAlreadyFilled)

        val flaggedPage = ScannedFormPage(
            pageId = "p1",
            pageNumber = 1,
            previewImagePath = "preview.jpg",
            uploadMaskedImagePath = "masked.jpg",
            inspection = PrivacyInspectionResult(
                verdict = PrivacyScanVerdict.BLOCKED_FILLED_FORM,
                maskedSensitiveRegionsCount = 0,
                detectedOcrSnippetCount = 6,
                precheck = precheck,
                reasonMessage = "This paper looks possibly filled. Is this paper blank?"
            )
        )

        val beforeConfirm = ScanSessionState(
            sessionId = "s1",
            serviceCode = "BANK_DEPOSIT",
            formDisplayName = "SBI Slip",
            pages = listOf(flaggedPage)
        )
        assertTrue(flaggedPage.needsBlankConfirmation)
        assertFalse(beforeConfirm.canProceedToReading)

        // User confirms "Yes, it is blank"
        val afterConfirm = beforeConfirm.copy(
            pages = listOf(flaggedPage.copy(userConfirmedBlank = true))
        )
        assertTrue(afterConfirm.canProceedToReading)

        // Aadhaar / PAN ID card remains hard-blocked and cannot proceed
        val hardBlockedIdPage = flaggedPage.copy(
            pageId = "p2",
            inspection = flaggedPage.inspection.copy(verdict = PrivacyScanVerdict.BLOCKED_PERSONAL_ID_CARD),
            userConfirmedBlank = true
        )
        val idSession = beforeConfirm.copy(pages = listOf(hardBlockedIdPage))
        assertTrue(hardBlockedIdPage.isHardBlocked)
        assertFalse(idSession.canProceedToReading)
    }
}
