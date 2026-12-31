package com.aglakadam.app

import com.aglakadam.app.core.i18n.StringCatalog
import com.aglakadam.app.core.model.AppLanguage
import com.aglakadam.app.core.scanning.LiveScanGuidance
import com.aglakadam.app.core.scanning.PrecheckOutcome
import com.aglakadam.app.core.scanning.PrivacyInspectionResult
import com.aglakadam.app.core.scanning.PrivacyScanVerdict
import com.aglakadam.app.core.scanning.ScanFlowCoordinator
import com.aglakadam.app.core.scanning.ScanSessionState
import com.aglakadam.app.core.scanning.ScannedFormPage
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class StageTwoAutoAdvanceTest {

    private fun makePage(
        pageNumber: Int,
        verdict: PrivacyScanVerdict = PrivacyScanVerdict.APPROVED_BLANK_FORM,
        confirmedBlank: Boolean = false
    ): ScannedFormPage = ScannedFormPage(
        pageId = "page-$pageNumber",
        pageNumber = pageNumber,
        previewImagePath = "p$pageNumber.jpg",
        uploadMaskedImagePath = "m$pageNumber.jpg",
        inspection = PrivacyInspectionResult(
            verdict = verdict,
            maskedSensitiveRegionsCount = 0,
            detectedOcrSnippetCount = 5,
            precheck = PrecheckOutcome(220f, 15f, 0.05f, 0f, false, LiveScanGuidance.READY_TO_CAPTURE),
            reasonMessage = "OK"
        ),
        userConfirmedBlank = confirmedBlank
    )

    @Test
    fun singleApprovedPageAutoAdvancesAfterCountdownWithZeroExtraTaps() = runTest {
        val coordinator = ScanFlowCoordinator(countdownStartSeconds = 3, stepDelayMillis = 1_000L)
        var autoStarted = 0

        coordinator.onCheckingStarted()
        assertTrue(coordinator.state.value.isCheckingPaper)

        val session = ScanSessionState(
            sessionId = "s1",
            serviceCode = "BANK_DEPOSIT",
            formDisplayName = "Deposit",
            pages = listOf(makePage(1))
        )

        coordinator.onCheckingFinished(
            scope = this,
            scanState = session,
            aiAllowed = true,
            onAutoStartReading = { autoStarted++ }
        )

        assertFalse(coordinator.state.value.isCheckingPaper)
        runCurrent()
        assertEquals(3, coordinator.state.value.autoReadCountdownSeconds)

        advanceTimeBy(1_000L)
        runCurrent()
        assertEquals(2, coordinator.state.value.autoReadCountdownSeconds)

        advanceTimeBy(1_000L)
        runCurrent()
        assertEquals(1, coordinator.state.value.autoReadCountdownSeconds)

        advanceTimeBy(1_000L)
        runCurrent()
        assertNull(coordinator.state.value.autoReadCountdownSeconds)
        assertEquals(1, autoStarted)
    }

    @Test
    fun cancellingCountdownOrReadingStopsAdvanceWithoutError() = runTest {
        val coordinator = ScanFlowCoordinator(countdownStartSeconds = 3, stepDelayMillis = 1_000L)
        var autoStarted = 0
        val session = ScanSessionState(
            sessionId = "s2",
            serviceCode = "BANK_DEPOSIT",
            formDisplayName = "Deposit",
            pages = listOf(makePage(1))
        )

        coordinator.onCheckingFinished(
            scope = this,
            scanState = session,
            aiAllowed = true,
            onAutoStartReading = { autoStarted++ }
        )
        runCurrent()
        assertEquals(3, coordinator.state.value.autoReadCountdownSeconds)

        coordinator.cancelCountdown()
        advanceTimeBy(5_000L)
        runCurrent()
        assertNull(coordinator.state.value.autoReadCountdownSeconds)
        assertTrue(coordinator.state.value.countdownDismissedForSession)
        assertEquals(0, autoStarted)

        coordinator.onReadingStarted()
        assertTrue(coordinator.state.value.isReadingForm)
        coordinator.cancelReading()
        assertFalse(coordinator.state.value.isReadingForm)
    }

    @Test
    fun multiPageAndAiOffDoNotAutoCountdownAndCheckingFailureResetsSpinner() = runTest {
        val coordinator = ScanFlowCoordinator(countdownStartSeconds = 3, stepDelayMillis = 1_000L)
        var autoStarted = 0

        coordinator.onCheckingStarted()
        assertTrue(coordinator.state.value.isCheckingPaper)
        coordinator.onCheckingFailed()
        assertFalse(coordinator.state.value.isCheckingPaper)

        val twoPageSession = ScanSessionState(
            sessionId = "s3",
            serviceCode = "BANK_DEPOSIT",
            formDisplayName = "Deposit",
            pages = listOf(makePage(1), makePage(2))
        )
        coordinator.onCheckingFinished(
            scope = this,
            scanState = twoPageSession,
            aiAllowed = true,
            onAutoStartReading = { autoStarted++ }
        )
        runCurrent()
        assertNull(coordinator.state.value.autoReadCountdownSeconds)
        assertEquals(0, autoStarted)

        val onePageSession = twoPageSession.copy(pages = listOf(makePage(1)))
        coordinator.onCheckingFinished(
            scope = this,
            scanState = onePageSession,
            aiAllowed = false,
            onAutoStartReading = { autoStarted++ }
        )
        runCurrent()
        assertNull(coordinator.state.value.autoReadCountdownSeconds)
        assertEquals(0, autoStarted)
    }

    @Test
    fun stage2ProgressAndActionStringsExistInAllThreeLanguages() {
        for (lang in AppLanguage.entries) {
            val s = StringCatalog.forLanguage(lang)
            assertTrue(s.checkingPaperMessage.isNotBlank())
            assertTrue(s.readingFormMessage.isNotBlank())
            assertTrue(s.readMyFormButton.isNotBlank())
            assertTrue(s.autoReadCountdownTemplate.contains("{sec}"))
            assertTrue(s.autoReadCountdownSpoken.isNotBlank())
            assertTrue(s.readingCancelledMessage.isNotBlank())
        }
    }
}
