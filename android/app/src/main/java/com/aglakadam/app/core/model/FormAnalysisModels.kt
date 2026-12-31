package com.aglakadam.app.core.model

import com.aglakadam.app.core.safety.SensitiveFieldPolicy
import com.aglakadam.app.core.scanning.ScannedFormPage
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
enum class FormAnalysisSource {
    CLOUD_AI_READ,
    PRACTICE_SAMPLE_TEMPLATE,
    GENERAL_OFFLINE_GUIDANCE
}

/**
 * Normalized bounding box coordinates in [0, 1000] image space.
 */
@Serializable
data class NormalizedBox(
    val ymin: Int,
    val xmin: Int,
    val ymax: Int,
    val xmax: Int
) {
    fun isValid(): Boolean {
        val inRange = ymin in 0..999 && xmin in 0..999 && ymax in 1..1000 && xmax in 1..1000
        val wellOrdered = ymin < ymax && xmin < xmax
        val minimumSpan = (ymax - ymin) >= 8 && (xmax - xmin) >= 8
        return inRange && wellOrdered && minimumSpan
    }
}

@Serializable
data class DetectedFormField(
    @SerialName("field_id") val fieldId: String,
    @SerialName("field_name") val fieldName: String,
    val page: Int,
    val box: NormalizedBox,
    val instruction: String,
    val confidence: Float,
    @SerialName("input_kind") val inputKind: String = "text"
) {
    val isHighConfidence: Boolean
        get() = confidence >= MIN_CONFIDENCE_THRESHOLD && box.isValid() && page >= 1

    companion object {
        const val MIN_CONFIDENCE_THRESHOLD = 0.65f
    }
}

@Serializable
data class FormAnalysisResponse(
    @SerialName("form_name") val formName: String,
    @SerialName("category") val category: String,
    @SerialName("total_pages") val totalPages: Int,
    @SerialName("overall_confidence") val overallConfidence: Float,
    val fields: List<DetectedFormField>,
    @SerialName("needs_rescan") val needsRescan: Boolean = false,
    @SerialName("source_url") val sourceUrl: String? = null,
    @SerialName("last_checked_date") val lastCheckedDate: String? = null,
    @SerialName("analysis_source") val analysisSource: FormAnalysisSource = FormAnalysisSource.CLOUD_AI_READ
) {
    val isGeneralGuidanceOnly: Boolean
        get() = analysisSource == FormAnalysisSource.GENERAL_OFFLINE_GUIDANCE

    fun shouldHighlightBoxOnPage(
        field: DetectedFormField,
        matchingPage: ScannedFormPage?
    ): Boolean {
        if (matchingPage == null || matchingPage.pageNumber != field.page) return false
        if (!field.box.isValid()) return false
        return when (analysisSource) {
            FormAnalysisSource.CLOUD_AI_READ -> true
            FormAnalysisSource.PRACTICE_SAMPLE_TEMPLATE -> matchingPage.isPracticeDummy
            FormAnalysisSource.GENERAL_OFFLINE_GUIDANCE -> false
        }
    }

    fun validatedFields(): List<DetectedFormField> =
        fields.filter {
            it.box.isValid() &&
                it.page in 1..totalPages.coerceAtLeast(1) &&
                !SensitiveFieldPolicy.isFieldRequestingForbiddenCredential(it.fieldName, it.instruction)
        }
}
