package com.aglakadam.app.ui

import android.app.Application
import android.graphics.Bitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.aglakadam.app.AglaKadamApp
import com.aglakadam.app.core.data.local.FormDraftEntity
import com.aglakadam.app.core.data.local.LocalProfileEntity
import com.aglakadam.app.core.i18n.AppStrings
import com.aglakadam.app.core.model.AppLanguage
import com.aglakadam.app.core.model.ThemeMode
import com.aglakadam.app.core.preferences.UserPreferencesState
import com.aglakadam.app.core.scanning.LiveScanGuidance
import com.aglakadam.app.core.scanning.PrecheckOutcome
import com.aglakadam.app.core.scanning.PrivacyInspectionResult
import com.aglakadam.app.core.scanning.PrivacyScanVerdict
import com.aglakadam.app.core.scanning.ScanSessionState
import com.aglakadam.app.core.scanning.ScanStorage
import com.aglakadam.app.core.scanning.ScannedFormPage
import java.io.File
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
private data class SavedScanPageRef(
    val pageId: String,
    val pageNumber: Int,
    val previewImagePath: String,
    val uploadMaskedImagePath: String,
    val maskedSensitiveRegionsCount: Int
)

class AglaKadamAppViewModel(application: Application) : AndroidViewModel(application) {
    private val container = (application as AglaKadamApp).container
    private val json = Json { ignoreUnknownKeys = true }

    val scanStorage: ScanStorage
        get() = container.scanStorage

    val prefs: StateFlow<UserPreferencesState?> = container.preferencesRepository.preferences
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = null
        )

    val localProfile: StateFlow<LocalProfileEntity?> = container.localProfileRepository.observeProfile()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = null
        )

    val savedDrafts: StateFlow<List<FormDraftEntity>> = container.draftRepository.observeDrafts()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    private val _scanState = MutableStateFlow(
        ScanSessionState(
            sessionId = UUID.randomUUID().toString(),
            serviceCode = "BANK_CAMERA",
            formDisplayName = "Bank Form"
        )
    )
    val scanState: StateFlow<ScanSessionState> = _scanState.asStateFlow()

    private val _voiceMuted = MutableStateFlow(false)
    val voiceMuted: StateFlow<Boolean> = _voiceMuted.asStateFlow()

    private val _counterBrightMode = MutableStateFlow(false)
    val counterBrightMode: StateFlow<Boolean> = _counterBrightMode.asStateFlow()

    private val _backendStatus = MutableStateFlow<String?>(null)
    val backendStatus: StateFlow<String?> = _backendStatus.asStateFlow()

    private val _statusBannerMessage = MutableStateFlow<String?>(null)
    val statusBannerMessage: StateFlow<String?> = _statusBannerMessage.asStateFlow()

    fun selectLanguage(language: AppLanguage) {
        viewModelScope.launch {
            container.preferencesRepository.setLanguage(language)
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            container.preferencesRepository.setThemeMode(mode)
        }
    }

    fun setSelectedState(stateName: String) {
        viewModelScope.launch {
            container.preferencesRepository.setSelectedState(stateName)
        }
    }

    fun saveConsentSetup(
        language: AppLanguage,
        cameraConsent: Boolean,
        micConsent: Boolean,
        aiConsent: Boolean,
        selectedState: String
    ) {
        viewModelScope.launch {
            container.preferencesRepository.saveConsentSetup(
                language = language,
                cameraConsent = cameraConsent,
                micConsent = micConsent,
                aiConsent = aiConsent
            )
            container.preferencesRepository.setSelectedState(selectedState)
        }
    }

    fun updateConsentToggles(camera: Boolean, mic: Boolean, ai: Boolean) {
        viewModelScope.launch {
            val currentLang = prefs.value?.language ?: AppLanguage.ENGLISH
            container.preferencesRepository.saveConsentSetup(
                language = currentLang,
                cameraConsent = camera,
                micConsent = mic,
                aiConsent = ai
            )
        }
    }

    fun startNewScanSession(serviceCode: String, defaultFormName: String) {
        _scanState.value = ScanSessionState(
            sessionId = UUID.randomUUID().toString(),
            serviceCode = serviceCode,
            formDisplayName = defaultFormName
        )
    }

    fun resumeScanDraft(draft: FormDraftEntity) {
        val answersMap = runCatching {
            json.decodeFromString<Map<String, String>>(draft.safeAnswersJson)
        }.getOrDefault(emptyMap())

        val refs = answersMap["scan_pages_json"]?.let { raw ->
            runCatching { json.decodeFromString<List<SavedScanPageRef>>(raw) }.getOrNull()
        }.orEmpty()

        val pages = refs.mapNotNull { ref ->
            if (!File(ref.previewImagePath).exists()) return@mapNotNull null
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
                )
            )
        }

        _scanState.value = ScanSessionState(
            sessionId = draft.draftId,
            serviceCode = draft.serviceCode,
            formDisplayName = draft.formName,
            pages = pages,
            activePageIndex = 0,
            formNameConfirmed = true
        )
    }

    fun addCapturedBitmaps(bitmaps: List<Bitmap>, strings: AppStrings) {
        if (bitmaps.isEmpty()) return
        val sessionId = _scanState.value.sessionId
        val startNum = _scanState.value.pages.size + 1

        viewModelScope.launch(Dispatchers.IO) {
            val newPages = bitmaps.mapIndexed { offset, bmp ->
                container.scanStorage.processAndStorePage(
                    sessionId = sessionId,
                    pageNumber = startNum + offset,
                    sourceBitmap = bmp
                )
            }
            _scanState.update { current ->
                val merged = current.pages + newPages
                current.copy(
                    pages = merged,
                    activePageIndex = (merged.size - 1).coerceAtLeast(0)
                )
            }

            val blocked = newPages.firstOrNull {
                it.inspection.verdict != PrivacyScanVerdict.APPROVED_BLANK_FORM
            }
            val spoken = when (blocked?.inspection?.verdict) {
                PrivacyScanVerdict.BLOCKED_FILLED_FORM -> strings.scanBlockedFilledMessage
                PrivacyScanVerdict.BLOCKED_PERSONAL_ID_CARD -> strings.scanBlockedIdCardMessage
                PrivacyScanVerdict.BLOCKED_FORBIDDEN_CREDENTIAL -> strings.scanBlockedCredentialMessage
                else -> strings.scanApprovedMessage
            }
            launch(Dispatchers.Main) {
                speak(spoken, prefs.value?.language ?: AppLanguage.ENGLISH)
            }
        }
    }

    fun selectScanPage(index: Int) {
        _scanState.update { state ->
            if (index in state.pages.indices) state.copy(activePageIndex = index) else state
        }
    }

    fun removeScanPage(page: ScannedFormPage) {
        viewModelScope.launch(Dispatchers.IO) {
            container.scanStorage.deletePageFiles(page)
        }
        _scanState.update { state ->
            val remaining = state.pages.filterNot { it.pageId == page.pageId }
                .mapIndexed { idx, item -> item.copy(pageNumber = idx + 1) }
            state.copy(
                pages = remaining,
                activePageIndex = (remaining.size - 1).coerceAtLeast(0)
            )
        }
    }

    fun updateScanFormName(name: String) {
        _scanState.update { it.copy(formDisplayName = name) }
    }

    fun confirmAndSaveScanSession(savedMessage: String) {
        val current = _scanState.value
        if (!current.canProceedToReading) return

        val refs = current.pages.map { page ->
            SavedScanPageRef(
                pageId = page.pageId,
                pageNumber = page.pageNumber,
                previewImagePath = page.previewImagePath,
                uploadMaskedImagePath = page.uploadMaskedImagePath,
                maskedSensitiveRegionsCount = page.inspection.maskedSensitiveRegionsCount
            )
        }

        viewModelScope.launch(Dispatchers.IO) {
            container.draftRepository.saveDraftFiltered(
                draftId = current.sessionId,
                serviceCode = current.serviceCode,
                formName = current.formDisplayName.ifBlank { "Paper Form" },
                currentBoxIndex = 0,
                totalBoxes = current.pages.size,
                answersByLabel = mapOf(
                    "scan_pages_json" to json.encodeToString(refs)
                )
            )
            _scanState.update { it.copy(formNameConfirmed = true) }
            _statusBannerMessage.value = savedMessage
        }
    }

    fun saveLocalProfile(
        fullName: String,
        guardianName: String,
        dateOfBirth: String,
        address: String,
        pinCode: String,
        homeState: String,
        savedNotice: String
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                container.localProfileRepository.saveSafeProfile(
                    fullName = fullName,
                    guardianName = guardianName,
                    dateOfBirth = dateOfBirth,
                    address = address,
                    pinCode = pinCode,
                    homeState = homeState
                )
            }.onSuccess {
                _statusBannerMessage.value = savedNotice
            }.onFailure { err ->
                _statusBannerMessage.value = err.message ?: "Blocked unsafe field"
            }
        }
    }

    fun clearLocalProfile(clearedNotice: String) {
        viewModelScope.launch(Dispatchers.IO) {
            container.localProfileRepository.clearProfile()
            _statusBannerMessage.value = clearedNotice
        }
    }

    fun speak(text: String, language: AppLanguage) {
        if (!_voiceMuted.value) {
            container.voiceSpeaker.speak(text, language)
        }
    }

    fun stopVoice() {
        container.voiceSpeaker.stop()
    }

    fun toggleVoiceMute() {
        val next = !_voiceMuted.value
        _voiceMuted.value = next
        if (next) {
            container.voiceSpeaker.stop()
        }
    }

    fun toggleCounterBrightMode() {
        _counterBrightMode.value = !_counterBrightMode.value
    }

    fun testBackendConnection() {
        _backendStatus.value = "Checking..."
        viewModelScope.launch(Dispatchers.IO) {
            val result = container.backendClient.fetchConfigSync()
            _backendStatus.value = result.fold(
                onSuccess = { cfg ->
                    "Connected: primary=${cfg.primaryVisionModel}, live=${cfg.liveAudioModel}, backup=${cfg.backupReasoningModel}, ZDR=${cfg.openrouterZdrEnforced}, realDataAllowed=${cfg.realUserDataAllowed}"
                },
                onFailure = { err ->
                    "Offline / Not reached (${err.message ?: "start FastAPI & adb reverse"})"
                }
            )
        }
    }

    fun deleteAllUserData(confirmationMessage: String, onFinished: () -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            container.scanStorage.clearAllScans()
            container.draftRepository.deleteAllDraftsAndSecrets()
            container.localProfileRepository.clearProfile()
            container.preferencesRepository.clearAll()
            container.keyProvider.clearKeys()
            _scanState.value = ScanSessionState(
                sessionId = UUID.randomUUID().toString(),
                serviceCode = "BANK_CAMERA",
                formDisplayName = "Bank Form"
            )
            _statusBannerMessage.value = confirmationMessage
            launch(Dispatchers.Main) {
                onFinished()
            }
        }
    }

    fun clearBannerMessage() {
        _statusBannerMessage.value = null
    }
}
