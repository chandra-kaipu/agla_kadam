package com.aglakadam.app

import com.aglakadam.app.core.model.DetectedFormField
import com.aglakadam.app.core.model.FormAnalysisResponse
import com.aglakadam.app.core.model.NormalizedBox
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FormAnalysisValidationTest {

    @Test
    fun validatesBoundingBoxCoordinatesAndConfidence() {
        val validField = DetectedFormField(
            fieldId = "f1",
            fieldName = "Account Holder Name",
            page = 1,
            box = NormalizedBox(ymin = 100, xmin = 50, ymax = 160, xmax = 700),
            instruction = "Write your full name in block letters.",
            confidence = 0.91f
        )
        val invertedBoxField = validField.copy(
            fieldId = "f2",
            box = NormalizedBox(ymin = 200, xmin = 50, ymax = 100, xmax = 700)
        )
        val outOfPageField = validField.copy(fieldId = "f3", page = 4)
        val lowConfidenceField = validField.copy(fieldId = "f4", confidence = 0.40f)

        assertTrue(validField.isHighConfidence)
        assertFalse(invertedBoxField.isHighConfidence)
        assertFalse(lowConfidenceField.isHighConfidence)

        val response = FormAnalysisResponse(
            formName = "Cash Deposit Slip",
            category = "BANK",
            totalPages = 2,
            overallConfidence = 0.85f,
            fields = listOf(validField, invertedBoxField, outOfPageField, lowConfidenceField)
        )

        val filtered = response.validatedFields()
        assertEquals(2, filtered.size)
        assertEquals(listOf("f1", "f4"), filtered.map { it.fieldId })
    }
}
