package com.aglakadam.app

import com.aglakadam.app.core.data.local.FormDraftDao
import com.aglakadam.app.core.data.local.FormDraftEntity
import com.aglakadam.app.core.data.repository.FormDraftCodec
import com.aglakadam.app.core.data.repository.FormDraftRepository
import com.aglakadam.app.core.i18n.StringCatalog
import com.aglakadam.app.core.model.AppLanguage
import com.aglakadam.app.core.model.BlankRowStatus
import com.aglakadam.app.core.model.BlanksSummaryBuilder
import com.aglakadam.app.core.model.DetectedFormField
import com.aglakadam.app.core.model.FormAnalysisResponse
import com.aglakadam.app.core.model.NormalizedBox
import com.aglakadam.app.core.safety.SensitiveFieldPolicy
import com.aglakadam.app.core.safety.SensitiveSessionVault
import com.aglakadam.app.core.scanning.LiveScanGuidance
import com.aglakadam.app.core.scanning.PrecheckOutcome
import com.aglakadam.app.core.scanning.PrivacyInspectionResult
import com.aglakadam.app.core.scanning.PrivacyScanVerdict
import com.aglakadam.app.core.scanning.ScannedFormPage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StageSixGuidedFillAndReviewTest {

    private class FakeFormDraftDao : FormDraftDao {
        private val store = MutableStateFlow<LinkedHashMap<String, FormDraftEntity>>(linkedMapOf())

        override fun observeDrafts(): Flow<List<FormDraftEntity>> =
            store.map { it.values.sortedByDescending { d -> d.updatedAtMillis } }

        override suspend fun getDraft(draftId: String): FormDraftEntity? = store.value[draftId]

        override suspend fun upsertDraft(draft: FormDraftEntity) {
            val next = LinkedHashMap(store.value)
            next[draft.draftId] = draft
            store.value = next
        }

        override suspend fun deleteExpiredDrafts(cutoffMillis: Long) {
            val next = LinkedHashMap(store.value)
            next.entries.removeAll { it.value.updatedAtMillis < cutoffMillis }
            store.value = next
        }

        override suspend fun deleteAll() {
            store.value = linkedMapOf()
        }
    }

    private fun twoPageAnalysis(): FormAnalysisResponse {
        val box = NormalizedBox(100, 100, 180, 700)
        return FormAnalysisResponse(
            formName = "2-Page Bank KYC & Deposit",
            category = "BANK",
            totalPages = 2,
            overallConfidence = 0.91f,
            fields = listOf(
                DetectedFormField("f1", "Date", 1, box, "Write today's date.", 0.95f, "date"),
                DetectedFormField("f2", "Applicant Full Name", 1, box, "Write your full name.", 0.94f, "text"),
                DetectedFormField("f3", "Aadhaar Number", 1, box, "Copy 12-digit Aadhaar on paper.", 0.92f, "number"),
                DetectedFormField("f4", "PAN Number", 1, box, "Copy 10-character PAN on paper.", 0.93f, "text"),
                DetectedFormField("f5", "खाता नंबर", 2, box, "Enter account number.", 0.94f, "account_number"),
                DetectedFormField("f6", "Amount in Rupees", 2, box, "Say deposit amount.", 0.91f, "amount_rupees"),
                DetectedFormField("f7", "Applicant Signature", 2, box, "Sign at bank counter.", 0.96f, "signature")
            )
        )
    }

    private fun twoScannedPages(): List<ScannedFormPage> = listOf(
        ScannedFormPage(
            pageId = "p1",
            pageNumber = 1,
            previewImagePath = "/tmp/p1.jpg",
            uploadMaskedImagePath = "/tmp/m1.jpg",
            inspection = PrivacyInspectionResult(
                verdict = PrivacyScanVerdict.APPROVED_BLANK_FORM,
                maskedSensitiveRegionsCount = 0,
                detectedOcrSnippetCount = 8,
                precheck = PrecheckOutcome(200f, 20f, 0.05f, 0f, false, LiveScanGuidance.READY_TO_CAPTURE),
                reasonMessage = "OK"
            )
        ),
        ScannedFormPage(
            pageId = "p2",
            pageNumber = 2,
            previewImagePath = "/tmp/p2.jpg",
            uploadMaskedImagePath = "/tmp/m2.jpg",
            inspection = PrivacyInspectionResult(
                verdict = PrivacyScanVerdict.APPROVED_BLANK_FORM,
                maskedSensitiveRegionsCount = 0,
                detectedOcrSnippetCount = 6,
                precheck = PrecheckOutcome(200f, 20f, 0.05f, 0f, false, LiveScanGuidance.READY_TO_CAPTURE),
                reasonMessage = "OK"
            )
        )
    )

    @Test
    fun twoPageFormCanBeCompletedClosedResumedAtSameBoxAndReviewedWithIdsInMemoryOnly() = runTest {
        val dao = FakeFormDraftDao()
        val vault = SensitiveSessionVault()
        val repo = FormDraftRepository(dao, vault)
        val analysis = twoPageAnalysis()
        val pages = twoScannedPages()

        // Step A: User fills Page 1 (non-secret + Aadhaar + PAN) and Page 2 Account Number, moves to Box 6 (index 5)
        val inMemoryAnswers = linkedMapOf(
            "f1" to "31/12/2026",
            "f2" to "Rama Rao",
            "f3" to "2345 6789 0123",
            "f4" to "ABCDE1234F",
            "f5" to "987654321012"
        )
        val liveRows = BlanksSummaryBuilder.buildRows(analysis, inMemoryAnswers)
        assertEquals(BlankRowStatus.DONE, liveRows[0].status)
        assertEquals(BlankRowStatus.DONE, liveRows[2].status)
        assertEquals(BlankRowStatus.TO_FILL, liveRows[5].status)
        assertEquals(BlankRowStatus.SIGN_AT_COUNTER, liveRows[6].status)

        val (safeById, safeByLabel) = FormDraftCodec.extractSafeDraftMaps(analysis, inMemoryAnswers) { k, v ->
            vault.putVolatileValue(k, v)
        }
        val payload = FormDraftCodec.buildDraftPayload(pages, analysis, safeById, safeByLabel)
        repo.saveDraftFiltered(
            draftId = "draft-2p",
            serviceCode = "BANK_DEPOSIT",
            formName = analysis.formName,
            currentBoxIndex = 5, // Box #6 on Page 2
            totalBoxes = analysis.validatedFields().size,
            answersByLabel = payload
        )

        // Verify sensitive IDs are in RAM vault ONLY and completely absent from saved Room JSON
        assertEquals("2345 6789 0123", vault.getVolatileValue("Aadhaar Number"))
        assertEquals("ABCDE1234F", vault.getVolatileValue("PAN Number"))
        assertEquals("987654321012", vault.getVolatileValue("खाता नंबर"))

        val stored = dao.getDraft("draft-2p")!!
        assertFalse(stored.safeAnswersJson.contains("2345 6789 0123"))
        assertFalse(stored.safeAnswersJson.contains("ABCDE1234F"))
        assertFalse(stored.safeAnswersJson.contains("987654321012"))
        assertFalse(stored.safeAnswersJson.contains("\"f3\""))
        assertFalse(stored.safeAnswersJson.contains("\"f4\""))
        assertFalse(stored.safeAnswersJson.contains("\"f5\""))
        assertTrue(stored.safeAnswersJson.contains("Rama Rao"))

        // Step B: Simulate app close (new RAM vault) and reopen -> resume draft
        val freshRamVault = SensitiveSessionVault()
        assertNull(freshRamVault.getVolatileValue("Aadhaar Number"))

        val restored = FormDraftCodec.restoreDraftState(stored) { true }
        assertEquals(2, restored.pages.size)
        assertEquals(5, restored.currentBoxIndex) // Exact same Box #6
        assertEquals(1, restored.activePageIndex) // Aligned to Page 2 bitmap!
        assertEquals(mapOf("f1" to "31/12/2026", "f2" to "Rama Rao"), restored.answersByFieldId)

        // Step C: Finish Page 2 remaining boxes & save for final Review
        val resumedAnswers = restored.answersByFieldId.toMutableMap().apply {
            put("f6", "50000")
            put("f7", "[Signature at counter]")
        }
        val (safeAfterResumeById, safeAfterResumeByLabel) =
            FormDraftCodec.extractSafeDraftMaps(restored.analysis, resumedAnswers)
        repo.saveDraftFiltered(
            draftId = "draft-2p",
            serviceCode = "BANK_DEPOSIT",
            formName = analysis.formName,
            currentBoxIndex = 6,
            totalBoxes = analysis.validatedFields().size,
            answersByLabel = FormDraftCodec.buildDraftPayload(
                restored.pages,
                restored.analysis,
                safeAfterResumeById,
                safeAfterResumeByLabel
            )
        )
        val reviewedRows = BlanksSummaryBuilder.buildRows(restored.analysis!!, resumedAnswers)
        assertEquals(BlankRowStatus.DONE, reviewedRows[5].status)
        assertEquals(BlankRowStatus.SIGN_AT_COUNTER, reviewedRows[6].status)
        assertEquals(6, dao.getDraft("draft-2p")!!.currentBoxIndex)
    }

    @Test
    fun localizedSensitiveIdsStayInMemoryWhileAccountHolderNamesPersistSafely() {
        val sensitiveFields = listOf(
            "आधार नंबर" to "text",
            "पैन कार्ड" to "text",
            "खाता नंबर" to "account_number",
            "ఆధార్ నంబర్" to "text",
            "పాన్ నంబర్" to "text",
            "ఖాతా నంబర్" to "account_number",
            "Your PAN" to "text"
        )
        sensitiveFields.forEach { (label, kind) ->
            assertEquals(
                "Expected VOLATILE_RAM_ONLY for $label/$kind",
                SensitiveFieldPolicy.Classification.VOLATILE_RAM_ONLY,
                SensitiveFieldPolicy.classifyFieldLabel(label, kind)
            )
            assertFalse(SensitiveFieldPolicy.canPersistToDisk(label, kind))
        }

        val allowedNameFields = listOf(
            "Full Name (as on Passbook / Aadhaar)",
            "खाताधारक का पूरा नाम",
            "ఖాతాదారు పూర్తి పేరు"
        )
        allowedNameFields.forEach { label ->
            assertTrue("Expected persistable name field: $label", SensitiveFieldPolicy.canPersistToDisk(label))
        }
    }

    @Test
    fun reviewStringsAreLocalizedInEnglishHindiAndTelugu() {
        for (lang in AppLanguage.entries) {
            val s = StringCatalog.forLanguage(lang)
            assertTrue(s.reviewScreenTitle.isNotBlank())
            assertTrue(s.reviewReadAloudButton.isNotBlank())
            assertTrue(s.reviewCheckOnPaper.isNotBlank())
            assertTrue(s.reviewVolatilePaperHint.isNotBlank())
            assertTrue(s.reviewWhereToSignTitle.isNotBlank())
            assertTrue(s.reviewWhichCounterTitle.isNotBlank())
            assertTrue(s.reviewDoneHomeButton.isNotBlank())
        }
    }
}
