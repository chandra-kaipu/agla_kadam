package com.aglakadam.app

import com.aglakadam.app.core.data.catalog.LearnerLicenseQuestionBank
import com.aglakadam.app.core.data.catalog.OfflineFormTemplates
import com.aglakadam.app.core.data.catalog.RoadSignKind
import com.aglakadam.app.core.model.AppErrorCatalog
import com.aglakadam.app.core.model.AppErrorKind
import com.aglakadam.app.core.model.AppLanguage
import com.aglakadam.app.core.model.ServiceDestination
import com.aglakadam.app.core.safety.SensitiveFieldPolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StageFourThroughNineTest {

    @Test
    fun offlineTemplatesCoverAllServicesWithValidBoxesAndZeroForbiddenFields() {
        for (lang in AppLanguage.entries) {
            for (dest in ServiceDestination.entries) {
                val template = OfflineFormTemplates.templateForService(dest, lang)
                assertTrue("No fields for $dest/$lang", template.fields.isNotEmpty())
                assertTrue(
                    "Invalid box in $dest/$lang",
                    template.fields.all { it.box.isValid() && it.page in 1..template.totalPages }
                )
                assertFalse(
                    "Forbidden credential leaked into template $dest/$lang",
                    template.fields.any {
                        SensitiveFieldPolicy.isForbiddenCredentialRequest(it.fieldName) ||
                            SensitiveFieldPolicy.isForbiddenCredentialRequest(it.instruction)
                    }
                )
            }
        }
    }

    @Test
    fun learnerLicenseMockBankHas15QuestionsAndValidSignsInAllLanguages() {
        for (lang in AppLanguage.entries) {
            val questions = LearnerLicenseQuestionBank.getQuestions(lang)
            assertEquals(15, questions.size)
            assertTrue(questions.count { it.sign != RoadSignKind.NONE } >= 8)
            questions.forEach { q ->
                assertTrue(q.question.isNotBlank())
                assertTrue(q.correctIndex in q.options.indices)
                assertTrue(q.explanation.isNotBlank())
            }
        }
        assertEquals(9, LearnerLicenseQuestionBank.PASS_THRESHOLD_OUT_OF_15)
        assertTrue(LearnerLicenseQuestionBank.SOURCE_URL.startsWith("https://"))
    }

    @Test
    fun allErrorModesHaveSpokenNextStepInTeluguHindiAndEnglish() {
        for (lang in AppLanguage.entries) {
            for (kind in AppErrorKind.entries) {
                val recovery = AppErrorCatalog.build(kind, lang, "timeout")
                assertTrue("Empty title for $kind/$lang", recovery.title.isNotBlank())
                assertTrue("Empty message for $kind/$lang", recovery.message.isNotBlank())
                assertTrue("Empty spokenNextStep for $kind/$lang", recovery.spokenNextStep.isNotBlank())
            }
        }
    }
}
