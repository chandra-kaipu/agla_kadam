package com.aglakadam.app.core.safety

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Holds sensitive IDs (Aadhaar, PAN, Bank Account Number) ONLY in volatile RAM.
 * Never persisted to Room, DataStore, files, or exported PDFs.
 */
class SensitiveSessionVault {

    private val _entries = MutableStateFlow<Map<String, String>>(emptyMap())
    val entries: StateFlow<Map<String, String>> = _entries.asStateFlow()

    fun putVolatileValue(fieldKey: String, value: String) {
        if (SensitiveFieldPolicy.isForbiddenCredentialRequest(fieldKey)) {
            throw SecurityException("Forbidden credential field cannot be accepted: $fieldKey")
        }
        _entries.update { current -> current + (fieldKey to value) }
    }

    fun getVolatileValue(fieldKey: String): String? = _entries.value[fieldKey]

    fun getMaskedPreview(fieldKey: String): String? =
        _entries.value[fieldKey]?.let { SensitiveFieldPolicy.maskValueForDisplay(it) }

    fun clearAll() {
        _entries.value = emptyMap()
    }
}
