package com.aglakadam.app.core.data.repository

import com.aglakadam.app.core.data.local.FormDraftDao
import com.aglakadam.app.core.data.local.FormDraftEntity
import com.aglakadam.app.core.safety.SensitiveFieldPolicy
import com.aglakadam.app.core.safety.SensitiveSessionVault
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class FormDraftRepository(
    private val dao: FormDraftDao,
    private val sensitiveVault: SensitiveSessionVault
) {
    private val json = Json { ignoreUnknownKeys = true }

    fun observeDrafts(): Flow<List<FormDraftEntity>> = dao.observeDrafts()

    /**
     * Splits incoming form answers by privacy policy:
     * - Forbidden credentials (OTP/PIN/CVV/password) are rejected.
     * - Sensitive IDs (Aadhaar/PAN/Account No) stay in volatile RAM only.
     * - Non-secret answers (e.g. Name, IFSC, Purpose, Amount) are persisted encrypted in Room.
     */
    suspend fun saveDraftFiltered(
        draftId: String,
        serviceCode: String,
        formName: String,
        currentBoxIndex: Int,
        totalBoxes: Int,
        answersByLabel: Map<String, String>,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        val persistable = linkedMapOf<String, String>()
        for ((label, value) in answersByLabel) {
            when (SensitiveFieldPolicy.classifyFieldLabel(label)) {
                SensitiveFieldPolicy.Classification.FORBIDDEN_CREDENTIAL -> {
                    throw SecurityException("Refusing forbidden credential field: $label")
                }
                SensitiveFieldPolicy.Classification.VOLATILE_RAM_ONLY -> {
                    sensitiveVault.putVolatileValue(label, value)
                }
                SensitiveFieldPolicy.Classification.PERSISTABLE_NON_SECRET -> {
                    persistable[label] = SensitiveFieldPolicy.redactSensitiveTokens(value)
                }
            }
        }

        dao.upsertDraft(
            FormDraftEntity(
                draftId = draftId,
                serviceCode = serviceCode,
                formName = formName,
                currentBoxIndex = currentBoxIndex,
                totalBoxes = totalBoxes,
                safeAnswersJson = json.encodeToString(persistable),
                updatedAtMillis = nowMillis
            )
        )
    }

    suspend fun deleteAllDraftsAndSecrets() {
        sensitiveVault.clearAll()
        dao.deleteAll()
    }
}
