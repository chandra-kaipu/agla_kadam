package com.aglakadam.app

import com.aglakadam.app.core.i18n.StringCatalog
import com.aglakadam.app.core.model.AppLanguage
import com.aglakadam.app.core.model.BlankRowStatus
import com.aglakadam.app.core.model.BlanksSummaryBuilder
import com.aglakadam.app.core.model.DetectedFormField
import com.aglakadam.app.core.model.FormAnalysisResponse
import com.aglakadam.app.core.model.NormalizedBox
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StageFiveBlanksDialogTest {

    private fun sampleAnalysis(): FormAnalysisResponse = FormAnalysisResponse(
        formName = "Bank Deposit Slip",
        category = "BANK",
        totalPages = 2,
        overallConfidence = 0.86f,
        fields = listOf(
            DetectedFormField(
                fieldId = "f1",
                fieldName = "Date",
                page = 1,
                box = NormalizedBox(100, 100, 160, 400),
                instruction = "Write today's date e.g. 31/12/2026. Keep inside box.",
                confidence = 0.92f,
                inputKind = "date"
            ),
            DetectedFormField(
                fieldId = "f2",
                fieldName = "Branch Name",
                page = 1,
                box = NormalizedBox(180, 100, 240, 500),
                instruction = "Write your bank branch name.",
                confidence = 0.52f, // low confidence -> Check with counter staff
                inputKind = "text"
            ),
            DetectedFormField(
                fieldId = "f_invalid_box",
                fieldName = "Garbage Box",
                page = 1,
                box = NormalizedBox(500, 500, 500, 502),
                instruction = "Should be excluded by validatedFields",
                confidence = 0.9f
            ),
            DetectedFormField(
                fieldId = "f_otp_credential",
                fieldName = "Enter OTP",
                page = 1,
                box = NormalizedBox(260, 100, 320, 400),
                instruction = "Enter OTP code",
                confidence = 0.95f
            ),
            DetectedFormField(
                fieldId = "f3",
                fieldName = "Amount in Rupees",
                page = 2,
                box = NormalizedBox(340, 100, 410, 600),
                instruction = "Write Rs. 5000 in digits. Match words below.",
                confidence = 0.89f,
                inputKind = "amount_rupees"
            ),
            DetectedFormField(
                fieldId = "f4",
                fieldName = "Depositor Signature",
                page = 2,
                box = NormalizedBox(800, 600, 880, 920),
                instruction = "Sign here only at the counter.",
                confidence = 0.94f,
                inputKind = "signature"
            )
        )
    )

    @Test
    fun buildsRowsStrictlyFromValidatedFieldsWithUniqueOneToOneBoxMapping() {
        val analysis = sampleAnalysis()
        val validated = analysis.validatedFields()
        val rows = BlanksSummaryBuilder.buildRows(
            analysis = analysis,
            answersByFieldId = mapOf("f1" to "31/12/2026")
        )

        // Exactly 4 valid non-credential fields appear once each, matching validatedFields() 1-to-1
        assertEquals(4, validated.size)
        assertEquals(validated.size, rows.size)
        assertEquals(listOf("f1", "f2", "f3", "f4"), rows.map { it.field.fieldId })
        assertEquals(listOf(1, 2, 3, 4), rows.map { it.number })

        // Tapping any row index maps directly to the matching validated box
        rows.forEach { row ->
            assertEquals(validated[row.index].fieldId, row.field.fieldId)
            assertEquals(validated[row.index].box, row.field.box)
        }

        // Statuses & pages
        assertEquals(BlankRowStatus.DONE, rows[0].status)
        assertEquals(BlankRowStatus.TO_FILL, rows[1].status)
        assertEquals(BlankRowStatus.TO_FILL, rows[2].status)
        assertEquals(BlankRowStatus.SIGN_AT_COUNTER, rows[3].status)
        assertEquals(1, rows[0].page)
        assertEquals(2, rows[2].page)

        // Low-confidence flagging
        assertFalse(rows[0].isLowConfidence)
        assertTrue(rows[1].isLowConfidence)
        assertFalse(rows[2].isLowConfidence)

        // First unfilled index points to Box #2 (index 1) because Box #1 is DONE
        assertEquals(1, BlanksSummaryBuilder.firstUnfilledIndex(rows))
    }

    @Test
    fun singleSentenceExtractionAndReadAllSpeechCoverAllRequiredParts() {
        val strings = StringCatalog.forLanguage(AppLanguage.ENGLISH)
        val rows = BlanksSummaryBuilder.buildRows(sampleAnalysis(), emptyMap())

        // Keeps e.g. / Rs. intact while cutting second sentence
        assertEquals("Write today's date e.g. 31/12/2026.", rows[0].oneSentenceInstruction)
        assertEquals("Write Rs. 5000 in digits.", rows[2].oneSentenceInstruction)
        assertEquals(
            "अपना नाम लिखें।",
            BlanksSummaryBuilder.toSingleSimpleSentence("अपना नाम लिखें। अक्षर साफ हों।", "नाम")
        )

        val speech = BlanksSummaryBuilder.buildReadAllSpeech("Bank Deposit Slip", rows, strings)
        assertTrue(speech.contains("You need to fill 4 blanks"))
        rows.forEach { row ->
            assertTrue(speech.contains("${row.number}. ${row.field.fieldName}"))
            assertTrue(speech.contains(row.oneSentenceInstruction))
        }
        assertTrue(speech.contains(strings.blanksCheckWithCounterStaff))
    }

    @Test
    fun stageFiveStringsExistInEnglishHindiAndTeluguWithValidPlaceholders() {
        for (lang in AppLanguage.entries) {
            val s = StringCatalog.forLanguage(lang)
            assertTrue(s.blanksDialogTitle.isNotBlank())
            assertTrue(s.blanksCountSingular.isNotBlank())
            assertTrue(s.blanksCountPluralTemplate.contains("{count}"))
            assertTrue(s.blankPageNumberTemplate.contains("{page}"))
            assertTrue(s.blankStatusToFill.isNotBlank())
            assertTrue(s.blankStatusDone.isNotBlank())
            assertTrue(s.blankStatusSignAtCounter.isNotBlank())
            assertTrue(s.blanksCheckWithCounterStaff.isNotBlank())
            assertTrue(s.startFillingButton.isNotBlank())
            assertTrue(s.readAllAloudButton.isNotBlank())
            assertTrue(s.stopReadingAloudButton.isNotBlank())
            assertTrue(s.viewAllBlanksTemplate.contains("{count}"))
        }
    }
}
