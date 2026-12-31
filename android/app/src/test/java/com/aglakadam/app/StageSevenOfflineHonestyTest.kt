package com.aglakadam.app

import com.aglakadam.app.core.data.catalog.OfflineFormTemplates
import com.aglakadam.app.core.i18n.StringCatalog
import com.aglakadam.app.core.model.AppLanguage
import com.aglakadam.app.core.model.BlanksSummaryBuilder
import com.aglakadam.app.core.model.DetectedFormField
import com.aglakadam.app.core.model.FormAnalysisResponse
import com.aglakadam.app.core.model.FormAnalysisSource
import com.aglakadam.app.core.model.NormalizedBox
import com.aglakadam.app.core.model.ServiceDestination
import com.aglakadam.app.core.scanning.LiveScanGuidance
import com.aglakadam.app.core.scanning.PrecheckOutcome
import com.aglakadam.app.core.scanning.PrivacyInspectionResult
import com.aglakadam.app.core.scanning.PrivacyScanVerdict
import com.aglakadam.app.core.scanning.ScannedFormPage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StageSevenOfflineHonestyTest {

    private fun page(pageNum: Int, isPractice: Boolean): ScannedFormPage = ScannedFormPage(
        pageId = "p$pageNum",
        pageNumber = pageNum,
        previewImagePath = "p$pageNum.jpg",
        uploadMaskedImagePath = "m$pageNum.jpg",
        inspection = PrivacyInspectionResult(
            verdict = PrivacyScanVerdict.APPROVED_BLANK_FORM,
            maskedSensitiveRegionsCount = 0,
            detectedOcrSnippetCount = 6,
            precheck = PrecheckOutcome(200f, 20f, 0.05f, 0f, false, LiveScanGuidance.READY_TO_CAPTURE),
            reasonMessage = "OK"
        ),
        isPracticeDummy = isPractice
    )

    @Test
    fun offlineGeneralTemplatesNeverAllowBoxHighlightingOnAnyScan() {
        val realScanPage = page(1, isPractice = false)
        val practicePage = page(1, isPractice = true)

        for (lang in AppLanguage.entries) {
            for (dest in ServiceDestination.entries) {
                val guide = OfflineFormTemplates.templateForService(dest, lang, isPracticeSlip = false)
                assertEquals(FormAnalysisSource.GENERAL_OFFLINE_GUIDANCE, guide.analysisSource)
                assertTrue(guide.isGeneralGuidanceOnly)
                guide.fields.forEach { field ->
                    assertFalse(
                        "Must never highlight template box on real scan for $dest/$lang",
                        guide.shouldHighlightBoxOnPage(field, realScanPage)
                    )
                    assertFalse(
                        "General offline template must not draw boxes without practice flag",
                        guide.shouldHighlightBoxOnPage(field, practicePage)
                    )
                    assertFalse(guide.shouldHighlightBoxOnPage(field, null))
                }
            }
        }
    }

    @Test
    fun practiceSlipExceptionHighlightsOnlyMatchingPracticePageNeverRealCameraScan() {
        val practicePage1 = page(1, isPractice = true)
        val practicePage2 = page(2, isPractice = true)
        val realScanPage1 = page(1, isPractice = false)

        val practiceGuide = OfflineFormTemplates.templateForService(
            destination = ServiceDestination.BANK_BORROW,
            language = AppLanguage.ENGLISH,
            isPracticeSlip = true
        )
        assertEquals(FormAnalysisSource.PRACTICE_SAMPLE_TEMPLATE, practiceGuide.analysisSource)
        assertFalse(practiceGuide.isGeneralGuidanceOnly)
        assertEquals(7, practiceGuide.fields.size)

        val firstField = practiceGuide.fields.first()
        assertTrue(practiceGuide.shouldHighlightBoxOnPage(firstField, practicePage1))
        assertFalse(practiceGuide.shouldHighlightBoxOnPage(firstField, realScanPage1))
        assertFalse(practiceGuide.shouldHighlightBoxOnPage(firstField, practicePage2))
    }

    @Test
    fun cloudAiReadingHighlightsOnlyExactMatchingValidPageAndBox() {
        val realScanPage1 = page(1, isPractice = false)
        val realScanPage2 = page(2, isPractice = false)
        val validBox = NormalizedBox(100, 100, 180, 500)
        val invalidBox = NormalizedBox(500, 500, 500, 500)

        val page1Field = DetectedFormField("f1", "Name", 1, validBox, "Write name", 0.9f)
        val page2Field = DetectedFormField("f2", "Signature", 2, validBox, "Sign", 0.95f, "signature")
        val badBoxField = DetectedFormField("f3", "Noise", 1, invalidBox, "Invalid", 0.9f)

        val aiResponse = FormAnalysisResponse(
            formName = "Bank Form",
            category = "BANK",
            totalPages = 2,
            overallConfidence = 0.92f,
            fields = listOf(page1Field, page2Field, badBoxField),
            analysisSource = FormAnalysisSource.CLOUD_AI_READ
        )

        assertTrue(aiResponse.shouldHighlightBoxOnPage(page1Field, realScanPage1))
        assertFalse(aiResponse.shouldHighlightBoxOnPage(page1Field, realScanPage2))
        assertFalse(aiResponse.shouldHighlightBoxOnPage(page2Field, realScanPage1))
        assertTrue(aiResponse.shouldHighlightBoxOnPage(page2Field, realScanPage2))
        assertFalse(aiResponse.shouldHighlightBoxOnPage(page1Field, null))
        assertFalse(aiResponse.shouldHighlightBoxOnPage(badBoxField, realScanPage1))
    }

    @Test
    fun stageSevenHonestyStringsAndReadAloudAreLocalized() {
        for (lang in AppLanguage.entries) {
            val s = StringCatalog.forLanguage(lang)
            assertTrue(s.generalChecklistGuideButton.isNotBlank())
            assertTrue(s.continueGeneralGuideButton.isNotBlank())
            assertTrue(s.continuePracticeGuideButton.isNotBlank())
            assertTrue(s.viewGeneralChecklistAiOffButton.isNotBlank())
            assertTrue(s.generalGuidanceBadgeTitle.isNotBlank())
            assertTrue(s.generalGuidanceNotReadBody.isNotBlank())
            assertTrue(s.generalChecklistCountTemplate.contains("{count}"))
            assertTrue(s.generalChecklistItemTemplate.contains("{num}"))
            assertTrue(s.generalChecklistItemTemplate.contains("{total}"))

            val guide = OfflineFormTemplates.templateForService(ServiceDestination.BANK_DEPOSIT, lang, isPracticeSlip = false)
            val rows = BlanksSummaryBuilder.buildRows(guide, emptyMap())
            val speech = BlanksSummaryBuilder.buildReadAllSpeech(
                formName = guide.formName,
                rows = rows,
                strings = s,
                isGeneralGuidanceOnly = true
            )
            assertTrue(speech.startsWith(s.generalGuidanceBadgeTitle))
        }
    }
}
