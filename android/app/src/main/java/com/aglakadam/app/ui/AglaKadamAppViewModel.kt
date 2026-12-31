package com.aglakadam.app.ui

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.aglakadam.app.AglaKadamApp
import com.aglakadam.app.core.data.catalog.OfflineFormTemplates
import com.aglakadam.app.core.data.local.FormDraftEntity
import com.aglakadam.app.core.data.local.LocalProfileEntity
import com.aglakadam.app.core.data.repository.FormDraftCodec
import com.aglakadam.app.core.i18n.AppStrings
import com.aglakadam.app.core.i18n.StringCatalog
import com.aglakadam.app.core.model.AppErrorCatalog
import com.aglakadam.app.core.model.AppErrorKind
import com.aglakadam.app.core.model.AppErrorRecovery
import com.aglakadam.app.core.model.AppLanguage
import com.aglakadam.app.core.model.BlanksSummaryBuilder
import com.aglakadam.app.core.model.DetectedFormField
import com.aglakadam.app.core.model.FormAnalysisResponse
import com.aglakadam.app.core.model.ServiceDestination
import com.aglakadam.app.core.model.ThemeMode
import com.aglakadam.app.core.navigation.AglaKadamRoutes
import com.aglakadam.app.core.network.BackendClient
import com.aglakadam.app.core.network.BackendErrorMapper
import com.aglakadam.app.core.pdf.ComplaintPdfGenerator
import com.aglakadam.app.core.preferences.UserPreferencesState
import com.aglakadam.app.core.safety.SensitiveFieldPolicy
import com.aglakadam.app.core.scanning.LiveScanGuidance
import com.aglakadam.app.core.scanning.PrecheckOutcome
import com.aglakadam.app.core.scanning.PrivacyInspectionResult
import com.aglakadam.app.core.scanning.PrivacyScanVerdict
import com.aglakadam.app.core.scanning.ScanFlowCoordinator
import com.aglakadam.app.core.scanning.ScanFlowLog
import com.aglakadam.app.core.scanning.ScanFlowUiState
import com.aglakadam.app.core.scanning.ScanSessionState
import com.aglakadam.app.core.scanning.ScanStorage
import com.aglakadam.app.core.scanning.ScannedFormPage
import com.aglakadam.app.core.voice.StageOneVoiceSpeaker
import java.io.File
import java.io.IOException
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import okhttp3.Call

class AglaKadamAppViewModel(application: Application) : AndroidViewModel(application) {
    private val container = (application as AglaKadamApp).container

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

    private val scanFlowCoordinator = ScanFlowCoordinator()
    val scanFlowState: StateFlow<ScanFlowUiState> = scanFlowCoordinator.state

    private val _readyToNavigateDestination = MutableStateFlow<ServiceDestination?>(null)
    val readyToNavigateDestination: StateFlow<ServiceDestination?> = _readyToNavigateDestination.asStateFlow()

    private val _showBlanksDialog = MutableStateFlow(false)
    val showBlanksDialog: StateFlow<Boolean> = _showBlanksDialog.asStateFlow()

    private var analyzeJob: Job? = null
    private var activeAnalyzeCall: Call? = null
    @Volatile
    private var readingCancelledManually: Boolean = false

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
        readingCancelledManually = true
        activeAnalyzeCall?.cancel()
        activeAnalyzeCall = null
        analyzeJob?.cancel()
        analyzeJob = null
        _isAnalyzingForm.value = false
        _readyToNavigateDestination.value = null
        _showBlanksDialog.value = false
        scanFlowCoordinator.resetForNewSession()
        _analysisError.value = null
        _activeAnalysis.value = null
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
        _showBlanksDialog.value = false
        _analysisError.value = null
    }

    fun resumeScanDraft(draft: FormDraftEntity) {
        scanFlowCoordinator.resetForNewSession()
        _readyToNavigateDestination.value = null
        _showBlanksDialog.value = false
        _analysisError.value = null

        val restored = FormDraftCodec.restoreDraftState(draft)
        val lang = prefs.value?.language ?: AppLanguage.ENGLISH
        val dest = AglaKadamRoutes.parseDestination(draft.serviceCode)
        val resolvedAnalysis = restored.analysis
            ?: OfflineFormTemplates.templateForService(dest, lang, draft.formName)
        val validFields = resolvedAnalysis.validatedFields()
        val coercedBoxIndex = if (validFields.isEmpty()) {
            restored.currentBoxIndex
        } else {
            draft.currentBoxIndex.coerceIn(0, validFields.lastIndex)
        }
        val targetPage = validFields.getOrNull(coercedBoxIndex)?.page ?: 1
        val activePageIdx = restored.pages.indexOfFirst { it.pageNumber == targetPage }.coerceAtLeast(0)

        _guidedAnswers.value = restored.answersByFieldId
        _activeBoxIndex.value = coercedBoxIndex
        _activeAnalysis.value = resolvedAnalysis
        _scanState.value = ScanSessionState(
            sessionId = draft.draftId,
            serviceCode = draft.serviceCode,
            formDisplayName = draft.formName,
            pages = restored.pages,
            activePageIndex = activePageIdx,
            formNameConfirmed = true
        )
    }

    fun processCapturedUris(uris: List<Uri>, strings: AppStrings) {
        if (uris.isEmpty()) return
        val sessionId = _scanState.value.sessionId
        val startNum = _scanState.value.pages.size + 1
        val lang = prefs.value?.language ?: AppLanguage.ENGLISH

        _analysisError.value = null
        scanFlowCoordinator.onCheckingStarted()
        speak(strings.checkingPaperMessage, lang)

        viewModelScope.launch(Dispatchers.IO) {
            try {
                val bitmaps = uris.mapNotNull { uri ->
                    container.scanStorage.decodeBoundedBitmapFromUri(uri, maxEdgePx = 1800)
                }
                if (bitmaps.isEmpty()) {
                    throw IllegalStateException("No readable image pages decoded from scan URI")
                }
                val newPages = bitmaps.mapIndexed { offset, bmp ->
                    container.scanStorage.processAndStorePage(
                        sessionId = sessionId,
                        pageNumber = startNum + offset,
                        sourceBitmap = bmp
                    )
                }
                launch(Dispatchers.Main) {
                    applyProcessedPages(newPages, strings)
                }
            } catch (t: Throwable) {
                if (t is CancellationException) throw t
                ScanFlowLog.w("processCapturedUrisFailed error=${t::class.simpleName}")
                launch(Dispatchers.Main) {
                    scanFlowCoordinator.onCheckingFailed()
                    val err = AppErrorCatalog.build(AppErrorKind.BAD_PHOTO, lang)
                    _analysisError.value = err
                    speak(err.spokenNextStep, lang)
                }
            }
        }
    }

    fun addPracticeBlankBitmap(bitmap: Bitmap, strings: AppStrings) {
        addCapturedBitmapsInternal(listOf(bitmap), strings, isPracticeDummy = true)
    }

    fun addCapturedBitmaps(bitmaps: List<Bitmap>, strings: AppStrings) {
        addCapturedBitmapsInternal(bitmaps, strings, isPracticeDummy = false)
    }

    private fun addCapturedBitmapsInternal(
        bitmaps: List<Bitmap>,
        strings: AppStrings,
        isPracticeDummy: Boolean
    ) {
        if (bitmaps.isEmpty()) return
        val sessionId = _scanState.value.sessionId
        val startNum = _scanState.value.pages.size + 1
        val lang = prefs.value?.language ?: AppLanguage.ENGLISH

        _analysisError.value = null
        scanFlowCoordinator.onCheckingStarted()
        speak(strings.checkingPaperMessage, lang)

        viewModelScope.launch(Dispatchers.IO) {
            try {
                val newPages = bitmaps.mapIndexed { offset, bmp ->
                    container.scanStorage.processAndStorePage(
                        sessionId = sessionId,
                        pageNumber = startNum + offset,
                        sourceBitmap = bmp,
                        isPracticeDummy = isPracticeDummy
                    )
                }
                launch(Dispatchers.Main) {
                    applyProcessedPages(newPages, strings)
                }
            } catch (t: Throwable) {
                if (t is CancellationException) throw t
                ScanFlowLog.w("processCapturedBitmapFailed error=${t::class.simpleName}")
                launch(Dispatchers.Main) {
                    scanFlowCoordinator.onCheckingFailed()
                    val err = AppErrorCatalog.build(AppErrorKind.BAD_PHOTO, lang)
                    _analysisError.value = err
                    speak(err.spokenNextStep, lang)
                }
            }
        }
    }

    private fun applyProcessedPages(newPages: List<ScannedFormPage>, strings: AppStrings) {
        val lang = prefs.value?.language ?: AppLanguage.ENGLISH
        val aiAllowed = prefs.value?.aiConsentGranted == true

        _scanState.update { current ->
            val merged = current.pages + newPages
            current.copy(
                pages = merged,
                activePageIndex = (merged.size - 1).coerceAtLeast(0)
            )
        }

        val firstNeedingAction = newPages.firstOrNull { !it.isClearedToProceed }
        val latest = _scanState.value
        ScanFlowLog.d(
            "sessionPagesUpdated pages=${latest.pages.size} hasBlocked=${latest.hasBlockedPage} " +
                "canProceedToReading=${latest.canProceedToReading} blockedVerdict=${firstNeedingAction?.inspection?.verdict}"
        )

        val willAutoCountdown = latest.pages.size == 1 &&
            latest.canProceedToReading &&
            aiAllowed &&
            !scanFlowCoordinator.state.value.countdownDismissedForSession

        if (!willAutoCountdown) {
            val spoken = when {
                firstNeedingAction?.inspection?.verdict == PrivacyScanVerdict.BLOCKED_PERSONAL_ID_CARD ->
                    strings.scanBlockedIdCardMessage
                firstNeedingAction?.needsBlankConfirmation == true ->
                    strings.scanBlockedFilledMessage
                else -> strings.scanApprovedMessage
            }
            speak(spoken, lang)
        }

        scanFlowCoordinator.onCheckingFinished(
            scope = viewModelScope,
            scanState = latest,
            aiAllowed = aiAllowed,
            onCountdownStarted = { speak(strings.autoReadCountdownSpoken, lang) },
            onAutoStartReading = { analyzeAndStartGuidedFill(strings = strings) }
        )
    }

    fun confirmPageIsBlank(pageId: String, strings: AppStrings) {
        val lang = prefs.value?.language ?: AppLanguage.ENGLISH
        val aiAllowed = prefs.value?.aiConsentGranted == true
        _scanState.update { state ->
            val updatedPages = state.pages.map { page ->
                if (page.pageId == pageId && !page.isHardBlocked) {
                    page.copy(userConfirmedBlank = true)
                } else {
                    page
                }
            }
            state.copy(pages = updatedPages)
        }
        val latest = _scanState.value
        ScanFlowLog.d(
            "userConfirmedBlank pages=${latest.pages.size} canProceedToReading=${latest.canProceedToReading}"
        )
        val willAutoCountdown = latest.pages.size == 1 &&
            latest.canProceedToReading &&
            aiAllowed &&
            !scanFlowCoordinator.state.value.countdownDismissedForSession
        if (!willAutoCountdown) {
            speak(strings.scanApprovedMessage, lang)
        }
        scanFlowCoordinator.onConfirmBlankConfirmed(
            scope = viewModelScope,
            scanState = latest,
            aiAllowed = aiAllowed,
            onCountdownStarted = { speak(strings.autoReadCountdownSpoken, lang) },
            onAutoStartReading = { analyzeAndStartGuidedFill(strings = strings) }
        )
    }

    fun cancelCountdown(strings: AppStrings) {
        scanFlowCoordinator.cancelCountdown(dismissForSession = true)
        speak(strings.readingCancelledMessage, prefs.value?.language ?: AppLanguage.ENGLISH)
    }

    fun cancelReading(strings: AppStrings) {
        readingCancelledManually = true
        activeAnalyzeCall?.cancel()
        activeAnalyzeCall = null
        analyzeJob?.cancel()
        analyzeJob = null
        _isAnalyzingForm.value = false
        scanFlowCoordinator.cancelReading()
        ScanFlowLog.d("readingCancelledManually")
        speak(strings.readingCancelledMessage, prefs.value?.language ?: AppLanguage.ENGLISH)
    }

    fun consumeReadyNavigation() {
        _readyToNavigateDestination.value = null
    }

    fun selectScanPage(index: Int) {
        _scanState.update { state ->
            if (index in state.pages.indices) state.copy(activePageIndex = index) else state
        }
    }

    fun removeScanPage(page: ScannedFormPage) {
        scanFlowCoordinator.cancelCountdown(dismissForSession = false)
        _analysisError.value = null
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
        strings: AppStrings? = null,
        onReadyForGuidedFill: ((ServiceDestination) -> Unit)? = null
    ) {
        scanFlowCoordinator.cancelCountdown(dismissForSession = false)
        val current = _scanState.value
        if (!current.canProceedToReading) {
            ScanFlowLog.w(
                "analyzeBlocked pages=${current.pages.size} hasBlocked=${current.hasBlockedPage} " +
                    "firstBlockedVerdict=${current.pages.firstOrNull { !it.isClearedToProceed }?.inspection?.verdict}"
            )
            return
        }

        val dest = AglaKadamRoutes.parseDestination(current.serviceCode)
        val lang = prefs.value?.language ?: AppLanguage.ENGLISH
        val resolvedStrings = strings ?: StringCatalog.forLanguage(lang)
        val aiAllowed = prefs.value?.aiConsentGranted == true

        _analysisError.value = null

        if (!aiAllowed) {
            val isPractice = current.isPracticeDummySession
            val template = OfflineFormTemplates.templateForService(
                destination = dest,
                language = lang,
                formNameOverride = current.formDisplayName,
                isPracticeSlip = isPractice
            )
            ScanFlowLog.d(
                "analyzeSkipped aiConsentGranted=false isPractice=$isPractice source=${template.analysisSource} templateFields=${template.fields.size}"
            )
            _activeAnalysis.value = template
            _activeBoxIndex.value = 0
            persistCurrentDraft(current, 0)
            _showBlanksDialog.value = true
            return
        }

        val maskedFiles = current.pages.map { File(it.uploadMaskedImagePath) }.filter { it.exists() }
        if (maskedFiles.isEmpty()) {
            val err = AppErrorCatalog.build(AppErrorKind.BAD_PHOTO, lang)
            _analysisError.value = err
            speak(err.spokenNextStep, lang)
            return
        }

        readingCancelledManually = false
        scanFlowCoordinator.onReadingStarted()
        _isAnalyzingForm.value = true
        speak(resolvedStrings.readingFormMessage, lang)

        analyzeJob?.cancel()
        analyzeJob = viewModelScope.launch(Dispatchers.IO) {
            val result = container.backendClient.analyzeMaskedPagesSync(
                languageCode = lang.code,
                serviceHint = current.formDisplayName.ifBlank { current.serviceCode },
                maskedImageFiles = maskedFiles,
                isDummyForm = current.isPracticeDummySession,
                onCallCreated = { call -> activeAnalyzeCall = call }
            )
            launch(Dispatchers.Main) {
                activeAnalyzeCall = null
                _isAnalyzingForm.value = false
                if (readingCancelledManually) {
                    scanFlowCoordinator.cancelReading()
                    return@launch
                }
                scanFlowCoordinator.onReadingFinished()
                result.onSuccess { apiResult ->
                    val validated = apiResult.analysis
                    val validFields = validated.validatedFields()
                    ScanFlowLog.d(
                        "analyzeComplete fieldCount=${validated.fields.size} " +
                            "validatedCount=${validFields.size} needsRescan=${validated.needsRescan}"
                    )
                    if (validated.needsRescan || validFields.isEmpty()) {
                        val err = AppErrorCatalog.build(AppErrorKind.BAD_PHOTO, lang)
                        _analysisError.value = err
                        speak(err.spokenNextStep, lang)
                    } else {
                        _activeAnalysis.value = validated
                        _activeBoxIndex.value = 0
                        persistCurrentDraft(current, 0)
                        _showBlanksDialog.value = true
                        val countSentence = BlanksSummaryBuilder.formatCountText(resolvedStrings, validFields.size)
                        val title = validated.formName.ifBlank { current.formDisplayName.ifBlank { resolvedStrings.blanksDialogTitle } }
                        speak("$title. $countSentence.", lang)
                        onReadyForGuidedFill?.invoke(dest)
                    }
                }.onFailure { ex ->
                    val kind = BackendErrorMapper.mapErrorKind(ex, hasNetworkConnection())
                    ScanFlowLog.w("analyzeFailed errorKind=$kind")
                    val err = AppErrorCatalog.build(kind, lang)
                    _analysisError.value = err
                    speak(err.spokenNextStep, lang)
                }
            }
        }
    }

    fun fallbackToOfflineTemplateAndStart(onReadyForGuidedFill: ((ServiceDestination) -> Unit)? = null) {
        val current = _scanState.value
        val dest = AglaKadamRoutes.parseDestination(current.serviceCode)
        val lang = prefs.value?.language ?: AppLanguage.ENGLISH
        val isPractice = current.isPracticeDummySession
        val template = OfflineFormTemplates.templateForService(
            destination = dest,
            language = lang,
            formNameOverride = current.formDisplayName,
            isPracticeSlip = isPractice
        )
        ScanFlowLog.d(
            "offlineFallbackActivated service=${dest.name} isPractice=$isPractice source=${template.analysisSource} fieldCount=${template.fields.size}"
        )
        _analysisError.value = null
        _activeAnalysis.value = template
        _activeBoxIndex.value = 0
        persistCurrentDraft(current, 0)
        _showBlanksDialog.value = true
        onReadyForGuidedFill?.invoke(dest)
    }

    fun openBlanksDialog() {
        val hasFields = _activeAnalysis.value?.validatedFields()?.isNotEmpty() == true
        if (hasFields) {
            _showBlanksDialog.value = true
        }
    }

    fun closeBlanksDialog() {
        stopVoice()
        _showBlanksDialog.value = false
    }

    fun startFillingFromDialog(isCurrentlyOnScanScreen: Boolean) {
        stopVoice()
        val analysis = _activeAnalysis.value ?: return
        val rows = BlanksSummaryBuilder.buildRows(analysis, _guidedAnswers.value)
        if (rows.isEmpty()) return
        val targetIndex = BlanksSummaryBuilder.firstUnfilledIndex(rows)
        openBlankBoxFromDialog(targetIndex, isCurrentlyOnScanScreen)
    }

    fun openBlankBoxFromDialog(boxIndex: Int, isCurrentlyOnScanScreen: Boolean) {
        stopVoice()
        val analysis = _activeAnalysis.value ?: return
        val validFields = analysis.validatedFields()
        if (validFields.isEmpty()) return
        val safeIndex = boxIndex.coerceIn(0, validFields.lastIndex)
        _activeBoxIndex.value = safeIndex
        _showBlanksDialog.value = false
        val current = _scanState.value
        if (current.pages.isNotEmpty()) {
            val (safeById, safeByLabel) = extractSafeDraftMaps(analysis, _guidedAnswers.value)
            persistCurrentDraft(
                scan = current,
                boxIndex = safeIndex,
                safeAnswersById = safeById,
                labeledAnswers = safeByLabel
            )
        }
        ScanFlowLog.d("openBlankBoxFromDialog index=$safeIndex total=${validFields.size} onScan=$isCurrentlyOnScanScreen")
        if (isCurrentlyOnScanScreen) {
            _readyToNavigateDestination.value = AglaKadamRoutes.parseDestination(current.serviceCode)
        }
    }

    fun restartScanFromBlanksDialog() {
        val current = _scanState.value
        startNewScanSession(current.serviceCode, current.formDisplayName)
    }

    private fun extractSafeDraftMaps(
        analysis: FormAnalysisResponse?,
        answersByFieldId: Map<String, String>
    ): Pair<Map<String, String>, Map<String, String>> =
        FormDraftCodec.extractSafeDraftMaps(
            analysis = analysis,
            answersByFieldId = answersByFieldId,
            onVolatileValue = { label, value ->
                container.sensitiveVault.putVolatileValue(label, value)
            }
        )

    private fun persistProgressSnapshot(boxIndex: Int = _activeBoxIndex.value) {
        val current = _scanState.value
        val analysis = _activeAnalysis.value
        if (current.pages.isEmpty() && analysis == null) return
        val (safeById, safeByLabel) = extractSafeDraftMaps(analysis, _guidedAnswers.value)
        persistCurrentDraft(
            scan = current,
            boxIndex = boxIndex,
            safeAnswersById = safeById,
            labeledAnswers = safeByLabel
        )
    }

    fun saveBoxAnswer(field: DetectedFormField, answer: String) {
        if (SensitiveFieldPolicy.isForbiddenCredentialRequest(field.fieldName)) return
        val updated = _guidedAnswers.value + (field.fieldId to answer)
        _guidedAnswers.value = updated
        persistProgressSnapshot(_activeBoxIndex.value)
    }

    fun putVolatileBankTransferValue(label: String, value: String) {
        if (SensitiveFieldPolicy.isForbiddenCredentialRequest(label)) return
        container.sensitiveVault.putVolatileValue(label, value)
    }

    fun nextBox() {
        val total = _activeAnalysis.value?.validatedFields()?.size ?: 0
        if (_activeBoxIndex.value < total - 1) {
            val next = _activeBoxIndex.value + 1
            _activeBoxIndex.value = next
            persistProgressSnapshot(next)
        }
    }

    fun previousBox() {
        if (_activeBoxIndex.value > 0) {
            val prev = _activeBoxIndex.value - 1
            _activeBoxIndex.value = prev
            persistProgressSnapshot(prev)
        }
    }

    fun jumpToBoxFromReview(boxIndex: Int) {
        val total = _activeAnalysis.value?.validatedFields()?.size ?: 0
        if (total == 0) return
        val safeIndex = boxIndex.coerceIn(0, total - 1)
        _activeBoxIndex.value = safeIndex
        persistProgressSnapshot(safeIndex)
    }

    fun finishFormAndClearVolatileMemory() {
        stopVoice()
        container.sensitiveVault.clearAll()
        val fieldById = _activeAnalysis.value?.fields?.associateBy { it.fieldId }.orEmpty()
        _guidedAnswers.update { current ->
            current.filterKeys { fid ->
                val f = fieldById[fid]
                SensitiveFieldPolicy.classifyFieldLabel(
                    f?.fieldName ?: fid,
                    f?.inputKind ?: "text"
                ) == SensitiveFieldPolicy.Classification.PERSISTABLE_NON_SECRET
            }
        }
    }

    private fun persistCurrentDraft(
        scan: ScanSessionState,
        boxIndex: Int,
        safeAnswersById: Map<String, String> = emptyMap(),
        labeledAnswers: Map<String, String> = emptyMap()
    ) {
        val payload = FormDraftCodec.buildDraftPayload(
            pages = scan.pages,
            analysis = _activeAnalysis.value,
            safeAnswersById = safeAnswersById,
            labeledAnswers = labeledAnswers
        )

        viewModelScope.launch(Dispatchers.IO) {
            container.draftRepository.saveDraftFiltered(
                draftId = scan.sessionId,
                serviceCode = scan.serviceCode,
                formName = scan.formDisplayName.ifBlank { "Paper Form" },
                currentBoxIndex = boxIndex,
                totalBoxes = (_activeAnalysis.value?.validatedFields()?.size ?: scan.pages.size).coerceAtLeast(1),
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

    fun speakReadAllAloud(text: String, language: AppLanguage, onDone: () -> Unit) {
        container.voiceSpeaker.speak(text, language, onDone)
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

    private fun hasNetworkConnection(): Boolean = runCatching {
        val cm = getApplication<Application>().getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return@runCatching true
        val active = cm.activeNetwork ?: return@runCatching false
        val caps = cm.getNetworkCapabilities(active) ?: return@runCatching false
        caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }.getOrDefault(true)

    fun testBackendConnection() {
        val lang = prefs.value?.language ?: AppLanguage.ENGLISH
        _backendStatus.value = "Checking..."
        viewModelScope.launch(Dispatchers.IO) {
            val result = container.backendClient.fetchConfigSync()
            _backendStatus.value = result.fold(
                onSuccess = { cfg ->
                    "Connected: primary=${cfg.primaryVisionModel}, live=${cfg.liveAudioModel}, backup=${cfg.backupReasoningModel}, ZDR=${cfg.openrouterZdrEnforced}, realDataAllowed=${cfg.realUserDataAllowed}"
                },
                onFailure = { err ->
                    val kind = BackendErrorMapper.mapErrorKind(err, hasNetworkConnection())
                    val recovery = AppErrorCatalog.build(kind, lang)
                    "${recovery.title}: ${recovery.message}"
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
            _showBlanksDialog.value = false
            _readyToNavigateDestination.value = null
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
