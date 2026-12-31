package com.aglakadam.app.core.data.repository

import com.aglakadam.app.core.data.local.FormDraftEntity
import com.aglakadam.app.core.model.FormAnalysisResponse
import com.aglakadam.app.core.safety.SensitiveFieldPolicy
import com.aglakadam.app.core.scanning.LiveScanGuidance
import com.aglakadam.app.core.scanning.PrecheckOutcome
import com.aglakadam.app.core.scanning.PrivacyInspectionResult
import com.aglakadam.app.core.scanning.PrivacyScanVerdict
import com.aglakadam.app.core.scanning.ScannedFormPage
import java.io.File
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class SavedScanPageRef(
    val pageId: String,
    val pageNumber: Int,
    val previewImagePath: String,
    val uploadMaskedImagePath: String,
    val maskedSensitiveRegionsCount: Int,
    val isPracticeDummy: Boolean = false
)

data class RestoredDraftState(
    val pages: List<ScannedFormPage>,
    val activePageIndex: Int,
    val analysis: FormAnalysisResponse?,
    val answersByFieldId: Map<String, String>,
    val currentBoxIndex: Int
)

/**
 * Serializes and restores scanned multi-page drafts while guaranteeing that
 * Aadhaar, PAN, and account numbers never enter disk payloads.
 */
object FormDraftCodec {
    private val json = Json { ignoreUnknownKeys = true }

    fun extractSafeDraftMaps(
        analysis: FormAnalysisResponse?,
        answersByFieldId: Map<String, String>,
        onVolatileValue: (fieldLabel: String, value: String) -> Unit = { _, _ -> }
    ): Pair<Map<String, String>, Map<String, String>> {
        val safeAnswersById = linkedMapOf<String, String>()
        val safeAnswersByLabel = linkedMapOf<String, String>()
        val fieldById = analysis?.fields?.associateBy { it.fieldId }.orEmpty()

        for ((fid, valStr) in answersByFieldId) {
            val field = fieldById[fid]
            val fLabel = field?.fieldName ?: fid
            val fKind = field?.inputKind ?: "text"
            when (SensitiveFieldPolicy.classifyFieldLabel(fLabel, fKind)) {
                SensitiveFieldPolicy.Classification.FORBIDDEN_CREDENTIAL -> Unit
                SensitiveFieldPolicy.Classification.VOLATILE_RAM_ONLY -> {
                    onVolatileValue(fLabel, valStr)
                }
                SensitiveFieldPolicy.Classification.PERSISTABLE_NON_SECRET -> {
                    val clean = SensitiveFieldPolicy.redactSensitiveTokens(valStr)
                    safeAnswersById[fid] = clean
                    safeAnswersByLabel[fLabel] = clean
                }
            }
        }
        return safeAnswersById to safeAnswersByLabel
    }

    fun buildDraftPayload(
        pages: List<ScannedFormPage>,
        analysis: FormAnalysisResponse?,
        safeAnswersById: Map<String, String>,
        labeledAnswers: Map<String, String>
    ): Map<String, String> {
        val refs = pages.map { page ->
            SavedScanPageRef(
                pageId = page.pageId,
                pageNumber = page.pageNumber,
                previewImagePath = page.previewImagePath,
                uploadMaskedImagePath = page.uploadMaskedImagePath,
                maskedSensitiveRegionsCount = page.inspection.maskedSensitiveRegionsCount,
                isPracticeDummy = page.isPracticeDummy
            )
        }
        val payload = linkedMapOf<String, String>()
        payload["scan_pages_json"] = json.encodeToString(refs)
        if (safeAnswersById.isNotEmpty()) {
            payload["field_answers_by_id_json"] = json.encodeToString(safeAnswersById)
        }
        if (analysis != null) {
            payload["analysis_json"] = json.encodeToString(analysis)
        }
        payload.putAll(labeledAnswers)
        return payload
    }

    fun restoreDraftState(
        draft: FormDraftEntity,
        pageExists: (String) -> Boolean = { path -> File(path).exists() }
    ): RestoredDraftState {
        val answersMap = runCatching {
            json.decodeFromString<Map<String, String>>(draft.safeAnswersJson)
        }.getOrDefault(emptyMap())

        val refs = answersMap["scan_pages_json"]?.let { raw ->
            runCatching { json.decodeFromString<List<SavedScanPageRef>>(raw) }.getOrNull()
        }.orEmpty()

        val pages = refs.mapNotNull { ref ->
            if (!pageExists(ref.previewImagePath)) return@mapNotNull null
            ScannedFormPage(
                pageId = ref.pageId,
                pageNumber = ref.pageNumber,
                previewImagePath = ref.previewImagePath,
                uploadMaskedImagePath = ref.uploadMaskedImagePath,
                inspection = PrivacyInspectionResult(
                    verdict = PrivacyScanVerdict.APPROVED_BLANK_FORM,
                    maskedSensitiveRegionsCount = ref.maskedSensitiveRegionsCount,
                    detectedOcrSnippetCount = 0,
                    precheck = PrecheckOutcome(
                        averageBrightness = 180f,
                        sharpnessScore = 20f,
                        darkInkRatio = 0.05f,
                        blueInkRatio = 0f,
                        likelyAlreadyFilled = false,
                        liveGuidance = LiveScanGuidance.READY_TO_CAPTURE
                    ),
                    reasonMessage = "Resumed blank form"
                ),
                isPracticeDummy = ref.isPracticeDummy
            )
        }

        val restoredAnalysis = answersMap["analysis_json"]?.let { raw ->
            runCatching { json.decodeFromString<FormAnalysisResponse>(raw) }.getOrNull()
        }
        val rawById = answersMap["field_answers_by_id_json"]?.let { raw ->
            runCatching { json.decodeFromString<Map<String, String>>(raw) }.getOrNull()
        }.orEmpty()

        val fieldById = restoredAnalysis?.fields?.associateBy { it.fieldId }.orEmpty()
        val safeRestoredById = rawById.filterKeys { fid ->
            val f = fieldById[fid]
            SensitiveFieldPolicy.classifyFieldLabel(f?.fieldName ?: fid, f?.inputKind ?: "text") ==
                SensitiveFieldPolicy.Classification.PERSISTABLE_NON_SECRET
        }

        val validFields = restoredAnalysis?.validatedFields().orEmpty()
        val coercedBoxIndex = if (validFields.isEmpty()) {
            draft.currentBoxIndex.coerceAtLeast(0)
        } else {
            draft.currentBoxIndex.coerceIn(0, validFields.lastIndex)
        }
        val targetPageNumber = validFields.getOrNull(coercedBoxIndex)?.page ?: 1
        val matchingPageIdx = pages.indexOfFirst { it.pageNumber == targetPageNumber }.coerceAtLeast(0)

        return RestoredDraftState(
            pages = pages,
            activePageIndex = matchingPageIdx,
            analysis = restoredAnalysis,
            answersByFieldId = safeRestoredById,
            currentBoxIndex = coercedBoxIndex
        )
    }
}
