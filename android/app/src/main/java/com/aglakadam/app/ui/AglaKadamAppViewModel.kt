package com.aglakadam.app.ui

import android.app.Application
import android.graphics.Bitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.aglakadam.app.AglaKadamApp
import com.aglakadam.app.core.data.catalog.OfflineFormTemplates
import com.aglakadam.app.core.data.local.FormDraftEntity
import com.aglakadam.app.core.data.local.LocalProfileEntity
import com.aglakadam.app.core.i18n.AppStrings
import com.aglakadam.app.core.model.AppErrorCatalog
import com.aglakadam.app.core.model.AppErrorKind
import com.aglakadam.app.core.model.AppErrorRecovery
import com.aglakadam.app.core.model.AppLanguage
import com.aglakadam.app.core.model.DetectedFormField
import com.aglakadam.app.core.model.FormAnalysisResponse
import com.aglakadam.app.core.model.ServiceDestination
import com.aglakadam.app.core.model.ThemeMode
import com.aglakadam.app.core.navigation.AglaKadamRoutes
import com.aglakadam.app.core.network.BackendClient
import com.aglakadam.app.core.pdf.ComplaintPdfGenerator
import com.aglakadam.app.core.preferences.UserPreferencesState
import com.aglakadam.app.core.safety.SensitiveFieldPolicy
import com.aglakadam.app.core.scanning.LiveScanGuidance
import com.aglakadam.app.core.scanning.PrecheckOutcome
import com.aglakadam.app.core.scanning.PrivacyInspectionResult
import com.aglakadam.app.core.scanning.PrivacyScanVerdict
import com.aglakadam.app.core.scanning.ScanSessionState
import com.aglakadam.app.core.scanning.ScanStorage
import com.aglakadam.app.core.scanning.ScannedFormPage
import com.aglakadam.app.core.voice.StageOneVoiceSpeaker
import java.io.File
import java.io.IOException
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

    val voiceSpeaker: StageOneVoiceSpeaker
        get() = container.voiceSpeaker

    val backendClient: BackendClient
        get() = container.backendClient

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

    private val _activeAnalysis = MutableStateFlow<FormAnalysisResponse?>(null)
    val activeAnalysis: StateFlow<FormAnalysisResponse?> = _activeAnalysis.asStateFlow()

    private val _activeBoxIndex = MutableStateFlow(0)
    val activeBoxIndex: StateFlow<Int> = _activeBoxIndex.asStateFlow()

    private val _guidedAnswers = MutableStateFlow<Map<String, String>>(emptyMap())
    val guidedAnswers: StateFlow<Map<String, String>> = _guidedAnswers.asStateFlow()

    private val _isAnalyzingForm = MutableStateFlow(false)
    val isAnalyzingForm: StateFlow<Boolean> = _isAnalyzingForm.asStateFlow()

    private val _analysisError = MutableStateFlow<AppErrorRecovery?>(null)
    val analysisError: StateFlow<AppErrorRecovery?> = _analysisError.asStateFlow()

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
        _analysisError.value = null
        _guidedAnswers.value = emptyMap()
        _activeBoxIndex.value = 0
        _scanState.value = ScanSessionState(
            sessionId = UUID.randomUUID().toString(),
            serviceCode = serviceCode,
            formDisplayName = defaultFormName
        )
    }

    fun startOfflineTemplateSession(destination: ServiceDestination, customName: String? = null) {
        val lang = prefs.value?.language ?: AppLanguage.ENGLISH
        val template = OfflineFormTemplates.templateForService(destination, lang, customName)
        _activeAnalysis.value = template
        _activeBoxIndex.value = 0
        _analysisError.value = null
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

        val restoredAnalysis = answersMap["analysis_json"]?.let { raw ->
            runCatching { json.decodeFromString<FormAnalysisResponse>(raw) }.getOrNull()
        }
        val restoredById = answersMap["field_answers_by_id_json"]?.let { raw ->
            runCatching { json.decodeFromString<Map<String, String>>(raw) }.getOrNull()
        }.orEmpty()

        _guidedAnswers.value = restoredById
        _activeBoxIndex.value = draft.currentBoxIndex.coerceAtLeast(0)

        _scanState.value = ScanSessionState(
            sessionId = draft.draftId,
            serviceCode = draft.serviceCode,
            formDisplayName = draft.formName,
            pages = pages,
            activePageIndex = 0,
            formNameConfirmed = true
        )
        val lang = prefs.value?.language ?: AppLanguage.ENGLISH
        val dest = AglaKadamRoutes.parseDestination(draft.serviceCode)
        _activeAnalysis.value = restoredAnalysis
            ?: OfflineFormTemplates.templateForService(dest, lang, draft.formName)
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

    fun analyzeAndStartGuidedFill(
        onReadyForGuidedFill: (ServiceDestination) -> Unit
    ) {
        val current = _scanState.value
        if (!current.canProceedToReading) return

        val dest = AglaKadamRoutes.parseDestination(current.serviceCode)
        val lang = prefs.value?.language ?: AppLanguage.ENGLISH
        val aiAllowed = prefs.value?.aiConsentGranted == true

        _analysisError.value = null

        if (!aiAllowed) {
            _activeAnalysis.value = OfflineFormTemplates.templateForService(dest, lang, current.formDisplayName)
            _activeBoxIndex.value = 0
            persistCurrentDraft(current, 0)
            onReadyForGuidedFill(dest)
            return
        }

        val maskedFiles = current.pages.map { File(it.uploadMaskedImagePath) }.filter { it.exists() }
        if (maskedFiles.isEmpty()) {
            val err = AppErrorCatalog.build(AppErrorKind.BAD_PHOTO, lang)
            _analysisError.value = err
            speak(err.spokenNextStep, lang)
            return
        }

        _isAnalyzingForm.value = true
        viewModelScope.launch(Dispatchers.IO) {
            val result = container.backendClient.analyzeMaskedPagesSync(
                languageCode = lang.code,
                serviceHint = current.formDisplayName.ifBlank { current.serviceCode },
                maskedImageFiles = maskedFiles,
                isDummyForm = false
            )
            launch(Dispatchers.Main) {
                _isAnalyzingForm.value = false
                result.onSuccess { apiResult ->
                    val validated = apiResult.analysis
                    if (validated.needsRescan || validated.validatedFields().isEmpty()) {
                        val err = AppErrorCatalog.build(AppErrorKind.BAD_PHOTO, lang)
                        _analysisError.value = err
                        speak(err.spokenNextStep, lang)
                    } else {
                        _activeAnalysis.value = validated
                        _activeBoxIndex.value = 0
                        persistCurrentDraft(current, 0)
                        onReadyForGuidedFill(dest)
                    }
                }.onFailure { ex ->
                    val kind = if (ex is IOException) AppErrorKind.NO_INTERNET else AppErrorKind.MODEL_FAILURE
                    val err = AppErrorCatalog.build(kind, lang, ex.message.orEmpty())
                    _analysisError.value = err
                    speak(err.spokenNextStep, lang)
                }
            }
        }
    }

    fun fallbackToOfflineTemplateAndStart(onReadyForGuidedFill: (ServiceDestination) -> Unit) {
        val current = _scanState.value
        val dest = AglaKadamRoutes.parseDestination(current.serviceCode)
        val lang = prefs.value?.language ?: AppLanguage.ENGLISH
        _analysisError.value = null
        _activeAnalysis.value = OfflineFormTemplates.templateForService(dest, lang, current.formDisplayName)
        _activeBoxIndex.value = 0
        persistCurrentDraft(current, 0)
        onReadyForGuidedFill(dest)
    }

    fun saveBoxAnswer(field: DetectedFormField, answer: String) {
        if (SensitiveFieldPolicy.isForbiddenCredentialRequest(field.fieldName)) return
        val updated = _guidedAnswers.value + (field.fieldId to answer)
        _guidedAnswers.value = updated

        val currentScan = _scanState.value
        val analysis = _activeAnalysis.value
        val safeAnswersById = linkedMapOf<String, String>()
        val safeAnswersByLabel = linkedMapOf<String, String>()
        val fieldById = analysis?.fields?.associateBy { it.fieldId }.orEmpty()

        for ((fid, valStr) in updated) {
            val fLabel = fieldById[fid]?.fieldName ?: fid
            when (SensitiveFieldPolicy.classifyFieldLabel(fLabel)) {
                SensitiveFieldPolicy.Classification.FORBIDDEN_CREDENTIAL -> Unit
                SensitiveFieldPolicy.Classification.VOLATILE_RAM_ONLY -> {
                    container.sensitiveVault.putVolatileValue(fLabel, valStr)
                }
                SensitiveFieldPolicy.Classification.PERSISTABLE_NON_SECRET -> {
                    val clean = SensitiveFieldPolicy.redactSensitiveTokens(valStr)
                    safeAnswersById[fid] = clean
                    safeAnswersByLabel[fLabel] = clean
                }
            }
        }

        persistCurrentDraft(
            scan = currentScan,
            boxIndex = _activeBoxIndex.value,
            safeAnswersById = safeAnswersById,
            labeledAnswers = safeAnswersByLabel
        )
    }

    fun putVolatileBankTransferValue(label: String, value: String) {
        if (SensitiveFieldPolicy.isForbiddenCredentialRequest(label)) return
        container.sensitiveVault.putVolatileValue(label, value)
    }

    fun nextBox() {
        val total = _activeAnalysis.value?.fields?.size ?: 0
        if (_activeBoxIndex.value < total - 1) {
            _activeBoxIndex.value += 1
        }
    }

    fun previousBox() {
        if (_activeBoxIndex.value > 0) {
            _activeBoxIndex.value -= 1
        }
    }

    private fun persistCurrentDraft(
        scan: ScanSessionState,
        boxIndex: Int,
        safeAnswersById: Map<String, String> = emptyMap(),
        labeledAnswers: Map<String, String> = emptyMap()
    ) {
        val refs = scan.pages.map { page ->
            SavedScanPageRef(
                pageId = page.pageId,
                pageNumber = page.pageNumber,
                previewImagePath = page.previewImagePath,
                uploadMaskedImagePath = page.uploadMaskedImagePath,
                maskedSensitiveRegionsCount = page.inspection.maskedSensitiveRegionsCount
            )
        }
        val payload = linkedMapOf<String, String>()
        payload["scan_pages_json"] = json.encodeToString(refs)
        if (safeAnswersById.isNotEmpty()) {
            payload["field_answers_by_id_json"] = json.encodeToString(safeAnswersById)
        }
        _activeAnalysis.value?.let { analysis ->
            payload["analysis_json"] = json.encodeToString(analysis)
        }
        payload.putAll(labeledAnswers)

        viewModelScope.launch(Dispatchers.IO) {
            container.draftRepository.saveDraftFiltered(
                draftId = scan.sessionId,
                serviceCode = scan.serviceCode,
                formName = scan.formDisplayName.ifBlank { "Paper Form" },
                currentBoxIndex = boxIndex,
                totalBoxes = (_activeAnalysis.value?.fields?.size ?: scan.pages.size).coerceAtLeast(1),
                answersByLabel = payload
            )
            _scanState.update { it.copy(formNameConfirmed = true) }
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
            ComplaintPdfGenerator.clearAllPdfs(getApplication())
            container.draftRepository.deleteAllDraftsAndSecrets()
            container.localProfileRepository.clearProfile()
            container.preferencesRepository.clearAll()
            container.keyProvider.clearKeys()
            _guidedAnswers.value = emptyMap()
            _activeAnalysis.value = null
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
