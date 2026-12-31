package com.aglakadam.app.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.aglakadam.app.core.i18n.StringCatalog
import com.aglakadam.app.core.model.ServiceDestination
import com.aglakadam.app.core.model.ThemeMode
import com.aglakadam.app.core.navigation.AglaKadamRoutes
import com.aglakadam.app.core.ui.components.PersistentBottomBar
import com.aglakadam.app.core.ui.components.PersistentTopBar
import com.aglakadam.app.core.ui.components.ThinOutlinedButton
import com.aglakadam.app.core.ui.theme.AglaKadamTheme
import com.aglakadam.app.core.ui.theme.LocalAglaKadamPalette
import com.aglakadam.app.feature.bank.BankScreen
import com.aglakadam.app.feature.car.CarScreen
import com.aglakadam.app.feature.car.DlRenewalExpiryScreen
import com.aglakadam.app.feature.car.LearnerLicenseMockTestScreen
import com.aglakadam.app.feature.checklist.ServiceChecklistScreen
import com.aglakadam.app.feature.guided.BlanksToFillDialog
import com.aglakadam.app.feature.guided.GuidedFormFillScreen
import com.aglakadam.app.feature.guided.ReviewAndCounterScreen
import com.aglakadam.app.feature.help.HelpScreen
import com.aglakadam.app.feature.home.HomeScreen
import com.aglakadam.app.feature.police.ComplaintPdfBuilderScreen
import com.aglakadam.app.feature.police.LostItemBuilderScreen
import com.aglakadam.app.feature.police.PoliceScreen
import com.aglakadam.app.feature.profile.LocalProfileScreen
import com.aglakadam.app.feature.scan.ScanWorkspaceScreen
import com.aglakadam.app.feature.settings.SettingsScreen
import com.aglakadam.app.feature.setup.SetupScreen

@Composable
fun AglaKadamNavHost(
    viewModel: AglaKadamAppViewModel,
    onCounterModeWindowUpdate: (brightAndAwake: Boolean) -> Unit
) {
    val loadedPrefs by viewModel.prefs.collectAsStateWithLifecycle()
    val prefs = loadedPrefs
    if (prefs == null) {
        AglaKadamTheme(themeMode = ThemeMode.SYSTEM) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(LocalAglaKadamPalette.current.background)
            )
        }
        return
    }

    val localProfile by viewModel.localProfile.collectAsStateWithLifecycle()
    val savedDrafts by viewModel.savedDrafts.collectAsStateWithLifecycle()
    val scanState by viewModel.scanState.collectAsStateWithLifecycle()
    val activeAnalysis by viewModel.activeAnalysis.collectAsStateWithLifecycle()
    val activeBoxIndex by viewModel.activeBoxIndex.collectAsStateWithLifecycle()
    val guidedAnswers by viewModel.guidedAnswers.collectAsStateWithLifecycle()
    val isAnalyzingForm by viewModel.isAnalyzingForm.collectAsStateWithLifecycle()
    val scanFlowState by viewModel.scanFlowState.collectAsStateWithLifecycle()
    val readyToNavigateDestination by viewModel.readyToNavigateDestination.collectAsStateWithLifecycle()
    val showBlanksDialog by viewModel.showBlanksDialog.collectAsStateWithLifecycle()
    val analysisError by viewModel.analysisError.collectAsStateWithLifecycle()
    val voiceMuted by viewModel.voiceMuted.collectAsStateWithLifecycle()
    val counterBrightMode by viewModel.counterBrightMode.collectAsStateWithLifecycle()
    val backendStatus by viewModel.backendStatus.collectAsStateWithLifecycle()
    val bannerMessage by viewModel.statusBannerMessage.collectAsStateWithLifecycle()

    val strings = StringCatalog.forLanguage(prefs.language)
    val startDestination = remember {
        if (prefs.onboardingCompleted) AglaKadamRoutes.HOME else AglaKadamRoutes.SETUP
    }
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: startDestination

    val autoAwakeOnGuided = currentRoute == AglaKadamRoutes.GUIDED_FILL_PATTERN
    LaunchedEffect(counterBrightMode, autoAwakeOnGuided) {
        onCounterModeWindowUpdate(counterBrightMode || autoAwakeOnGuided)
    }

    val canGoBack = navController.previousBackStackEntry != null
    val isPoliceContext = currentRoute == AglaKadamRoutes.POLICE ||
        currentRoute == AglaKadamRoutes.LOST_ITEM ||
        currentRoute == AglaKadamRoutes.COMPLAINT_PDF ||
        ((currentRoute == AglaKadamRoutes.CHECKLIST_PATTERN ||
            currentRoute == AglaKadamRoutes.GUIDED_FILL_PATTERN ||
            currentRoute == AglaKadamRoutes.REVIEW_COUNTER_PATTERN) &&
            backStackEntry?.arguments?.getString("serviceCode")?.startsWith("POLICE_") == true)

    val spokenForScreen = remember(currentRoute, backStackEntry, strings) {
        when (currentRoute) {
            AglaKadamRoutes.SETUP -> "${strings.chooseLanguageTitle}. ${strings.tutorialBody}"
            AglaKadamRoutes.HOME -> "${strings.homeTitle}. ${strings.bankLabel}, ${strings.carLabel}, ${strings.policeStationLabel}."
            AglaKadamRoutes.BANK -> "${strings.bankLabel}. ${strings.bankDeposit}, ${strings.bankBorrow}, ${strings.bankTransfer}, ${strings.bankCamera}."
            AglaKadamRoutes.CAR -> "${strings.carLabel}. ${strings.carLearnerLicense}, ${strings.carRenewal}, ${strings.carOwnership}."
            AglaKadamRoutes.POLICE -> "${strings.policeStationLabel}. ${strings.policeLostItem}, ${strings.policeComplaint}. ${strings.emergency112}."
            AglaKadamRoutes.SETTINGS -> "${strings.settings}. ${strings.themeLabel}. ${strings.deleteMyData}."
            AglaKadamRoutes.HELP -> "${strings.help}. ${strings.helpIntro}"
            AglaKadamRoutes.PROFILE -> "${strings.localProfileTitle}. ${strings.localProfilePrivacyNote}"
            AglaKadamRoutes.SCAN_PATTERN -> "${strings.scanPanelTitle}. ${strings.scanPanelSubtitle}"
            AglaKadamRoutes.LL_MOCK_TEST -> "Learner License Mock Test."
            AglaKadamRoutes.DL_EXPIRY -> "Driving License Expiry Checker."
            AglaKadamRoutes.LOST_ITEM -> strings.policeLostItem
            AglaKadamRoutes.COMPLAINT_PDF -> strings.policeComplaint
            else -> {
                val code = backStackEntry?.arguments?.getString("serviceCode")
                val dest = AglaKadamRoutes.parseDestination(code)
                "${dest.name.replace('_', ' ')}. ${strings.documentsToCarryTitle}."
            }
        }
    }

    AglaKadamTheme(themeMode = prefs.themeMode) {
        val palette = LocalAglaKadamPalette.current
        val context = LocalContext.current

        Scaffold(
            containerColor = palette.background,
            topBar = {
                PersistentTopBar(
                    strings = strings,
                    canGoBack = canGoBack,
                    onBack = { navController.popBackStack() },
                    onSettings = {
                        if (currentRoute != AglaKadamRoutes.SETTINGS) {
                            navController.navigate(AglaKadamRoutes.SETTINGS)
                        }
                    },
                    onHelp = {
                        if (currentRoute != AglaKadamRoutes.HELP) {
                            navController.navigate(AglaKadamRoutes.HELP)
                        }
                        viewModel.speak(strings.tutorialBody, prefs.language)
                    }
                )
            },
            bottomBar = {
                PersistentBottomBar(
                    strings = strings,
                    onRepeat = { viewModel.speak(spokenForScreen, prefs.language) },
                    emergencyAction = if (isPoliceContext) {
                        {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                ThinOutlinedButton(
                                    label = strings.emergency112,
                                    icon = Icons.Outlined.Call,
                                    onClick = {
                                        context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:112")))
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    accentBorder = true,
                                    accentText = true
                                )
                                ThinOutlinedButton(
                                    label = strings.cyber1930,
                                    icon = Icons.Outlined.Call,
                                    onClick = {
                                        context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:1930")))
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    } else null
                )
            }
        ) { innerPadding ->
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                val minViewportHeight = maxHeight
                NavHost(
                    navController = navController,
                    startDestination = startDestination,
                    modifier = Modifier.fillMaxSize()
                ) {
                    composable(AglaKadamRoutes.SETUP) {
                        ScrollCenteredCanvas(minViewportHeight) {
                            SetupScreen(
                                prefs = prefs,
                                strings = strings,
                                onLanguageSelect = { viewModel.selectLanguage(it) },
                                onListenTutorial = { viewModel.speak(strings.tutorialBody, prefs.language) },
                                onStopVoice = { viewModel.stopVoice() },
                                onContinue = { cam, mic, ai, stateName ->
                                    viewModel.saveConsentSetup(prefs.language, cam, mic, ai, stateName)
                                    navController.navigate(AglaKadamRoutes.HOME) {
                                        popUpTo(AglaKadamRoutes.SETUP) { inclusive = true }
                                    }
                                }
                            )
                        }
                    }

                    composable(AglaKadamRoutes.HOME) {
                        ScrollCenteredCanvas(minViewportHeight) {
                            HomeScreen(
                                strings = strings,
                                latestDraft = savedDrafts.firstOrNull(),
                                onResumeDraft = { draft ->
                                    viewModel.resumeScanDraft(draft)
                                    val dest = AglaKadamRoutes.parseDestination(draft.serviceCode)
                                    navController.navigate(AglaKadamRoutes.guidedFill(dest))
                                },
                                onBank = { navController.navigate(AglaKadamRoutes.BANK) },
                                onCar = { navController.navigate(AglaKadamRoutes.CAR) },
                                onPolice = { navController.navigate(AglaKadamRoutes.POLICE) },
                                onOpenProfile = { navController.navigate(AglaKadamRoutes.PROFILE) }
                            )
                        }
                    }

                    composable(AglaKadamRoutes.BANK) {
                        ScrollCenteredCanvas(minViewportHeight) {
                            BankScreen(
                                strings = strings,
                                onSelect = { dest ->
                                    if (dest == ServiceDestination.BANK_CAMERA) {
                                        viewModel.startNewScanSession(dest.name, strings.bankCamera)
                                        navController.navigate(AglaKadamRoutes.scan(dest))
                                    } else {
                                        navController.navigate(AglaKadamRoutes.checklist(dest))
                                    }
                                }
                            )
                        }
                    }

                    composable(AglaKadamRoutes.CAR) {
                        ScrollCenteredCanvas(minViewportHeight) {
                            CarScreen(
                                strings = strings,
                                onSelect = { dest -> navController.navigate(AglaKadamRoutes.checklist(dest)) }
                            )
                        }
                    }

                    composable(AglaKadamRoutes.POLICE) {
                        ScrollCenteredCanvas(minViewportHeight) {
                            PoliceScreen(
                                strings = strings,
                                onSelect = { dest -> navController.navigate(AglaKadamRoutes.checklist(dest)) }
                            )
                        }
                    }

                    composable(
                        route = AglaKadamRoutes.CHECKLIST_PATTERN,
                        arguments = listOf(navArgument("serviceCode") { type = NavType.StringType })
                    ) { entry ->
                        val dest = AglaKadamRoutes.parseDestination(entry.arguments?.getString("serviceCode"))
                        ScrollCenteredCanvas(minViewportHeight) {
                            ServiceChecklistScreen(
                                destination = dest,
                                language = prefs.language,
                                selectedState = prefs.selectedState,
                                strings = strings,
                                counterBrightMode = counterBrightMode,
                                voiceMuted = voiceMuted,
                                voiceSpeaker = viewModel.voiceSpeaker,
                                onToggleBrightMode = { viewModel.toggleCounterBrightMode() },
                                onToggleMute = { viewModel.toggleVoiceMute() },
                                onOpenScanner = { formName ->
                                    viewModel.startNewScanSession(dest.name, formName)
                                    navController.navigate(AglaKadamRoutes.scan(dest))
                                },
                                onStartGuidedOfflineTemplate = { formName ->
                                    viewModel.startNewScanSession(dest.name, formName)
                                    viewModel.startOfflineTemplateSession(dest, formName)
                                    navController.navigate(AglaKadamRoutes.guidedFill(dest))
                                },
                                onOpenLearnerMockTest = { navController.navigate(AglaKadamRoutes.LL_MOCK_TEST) },
                                onOpenDlExpiryChecker = { navController.navigate(AglaKadamRoutes.DL_EXPIRY) },
                                onOpenLostItemBuilder = { navController.navigate(AglaKadamRoutes.LOST_ITEM) },
                                onOpenComplaintPdfBuilder = { navController.navigate(AglaKadamRoutes.COMPLAINT_PDF) },
                                onCacheVolatileTransferAccount = { acc ->
                                    viewModel.putVolatileBankTransferValue("Beneficiary Account Number", acc)
                                },
                                onSpeakText = { text -> viewModel.speak(text, prefs.language) }
                            )
                        }
                    }

                    composable(
                        route = AglaKadamRoutes.SCAN_PATTERN,
                        arguments = listOf(navArgument("serviceCode") { type = NavType.StringType })
                    ) {
                        LaunchedEffect(readyToNavigateDestination) {
                            val dest = readyToNavigateDestination
                            if (dest != null) {
                                viewModel.consumeReadyNavigation()
                                navController.navigate(AglaKadamRoutes.guidedFill(dest))
                            }
                        }
                        ScrollCenteredCanvas(minViewportHeight) {
                            ScanWorkspaceScreen(
                                scanState = scanState,
                                scanFlowState = scanFlowState,
                                strings = strings,
                                scanStorage = viewModel.scanStorage,
                                isAnalyzing = isAnalyzingForm,
                                analysisError = analysisError,
                                aiConsentGranted = prefs.aiConsentGranted,
                                readyBlanksCount = activeAnalysis?.validatedFields()?.size ?: 0,
                                onProcessCapturedUris = { uris ->
                                    viewModel.processCapturedUris(uris, strings)
                                },
                                onAddCapturedBitmaps = { bitmaps ->
                                    viewModel.addCapturedBitmaps(bitmaps, strings)
                                },
                                onAddPracticeBlankBitmap = { bitmap ->
                                    viewModel.addPracticeBlankBitmap(bitmap, strings)
                                },
                                onSelectPageIndex = { idx -> viewModel.selectScanPage(idx) },
                                onConfirmPageBlank = { pageId ->
                                    viewModel.confirmPageIsBlank(pageId, strings)
                                },
                                onRemovePage = { page -> viewModel.removeScanPage(page) },
                                onFormNameChange = { name -> viewModel.updateScanFormName(name) },
                                onConfirmAndSaveScan = {
                                    viewModel.analyzeAndStartGuidedFill(strings = strings)
                                },
                                onOpenBlanksDialog = {
                                    viewModel.openBlanksDialog()
                                },
                                onCancelCountdown = {
                                    viewModel.cancelCountdown(strings)
                                },
                                onCancelReading = {
                                    viewModel.cancelReading(strings)
                                },
                                onFallbackOfflineTemplate = {
                                    viewModel.fallbackToOfflineTemplateAndStart()
                                },
                                onSpeakMessage = { text -> viewModel.speak(text, prefs.language) }
                            )
                        }
                    }

                    composable(
                        route = AglaKadamRoutes.GUIDED_FILL_PATTERN,
                        arguments = listOf(navArgument("serviceCode") { type = NavType.StringType })
                    ) { entry ->
                        val dest = AglaKadamRoutes.parseDestination(entry.arguments?.getString("serviceCode"))
                        val currentAnalysis = activeAnalysis
                        if (currentAnalysis != null) {
                            ScrollCenteredCanvas(minViewportHeight) {
                                GuidedFormFillScreen(
                                    analysis = currentAnalysis,
                                    pages = scanState.pages,
                                    activeBoxIndex = activeBoxIndex,
                                    answersByFieldId = guidedAnswers,
                                    localProfile = localProfile,
                                    language = prefs.language,
                                    strings = strings,
                                    scanStorage = viewModel.scanStorage,
                                    voiceSpeaker = viewModel.voiceSpeaker,
                                    onSaveBoxAnswer = { field, answer ->
                                        viewModel.saveBoxAnswer(field, answer)
                                    },
                                    onNextBox = { viewModel.nextBox() },
                                    onPrevBox = { viewModel.previousBox() },
                                    onOpenAllBlanks = { viewModel.openBlanksDialog() },
                                    onRescanRequested = {
                                        if (navController.previousBackStackEntry?.destination?.route == AglaKadamRoutes.SCAN_PATTERN) {
                                            navController.popBackStack()
                                        } else {
                                            navController.navigate(AglaKadamRoutes.scan(dest)) {
                                                popUpTo(AglaKadamRoutes.GUIDED_FILL_PATTERN) { inclusive = true }
                                            }
                                        }
                                    },
                                    onFinishToReview = {
                                        navController.navigate(AglaKadamRoutes.reviewCounter(dest))
                                    }
                                )
                            }
                        }
                    }

                    composable(
                        route = AglaKadamRoutes.REVIEW_COUNTER_PATTERN,
                        arguments = listOf(navArgument("serviceCode") { type = NavType.StringType })
                    ) { entry ->
                        val dest = AglaKadamRoutes.parseDestination(entry.arguments?.getString("serviceCode"))
                        val currentAnalysis = activeAnalysis
                        if (currentAnalysis != null) {
                            ScrollCenteredCanvas(minViewportHeight) {
                                ReviewAndCounterScreen(
                                    destination = dest,
                                    analysis = currentAnalysis,
                                    answersByFieldId = guidedAnswers,
                                    language = prefs.language,
                                    selectedState = prefs.selectedState,
                                    strings = strings,
                                    onEditBox = { boxIndex ->
                                        viewModel.jumpToBoxFromReview(boxIndex)
                                        navController.popBackStack()
                                    },
                                    onSpeakSummary = { text -> viewModel.speak(text, prefs.language) },
                                    onFinishHome = {
                                        viewModel.finishFormAndClearVolatileMemory()
                                        navController.navigate(AglaKadamRoutes.HOME) {
                                            popUpTo(AglaKadamRoutes.HOME) { inclusive = true }
                                        }
                                    }
                                )
                            }
                        }
                    }

                    composable(AglaKadamRoutes.LL_MOCK_TEST) {
                        ScrollCenteredCanvas(minViewportHeight) {
                            LearnerLicenseMockTestScreen(
                                language = prefs.language,
                                onSpeakText = { text -> viewModel.speak(text, prefs.language) },
                                onBackToGuidance = { navController.popBackStack() }
                            )
                        }
                    }

                    composable(AglaKadamRoutes.DL_EXPIRY) {
                        ScrollCenteredCanvas(minViewportHeight) {
                            DlRenewalExpiryScreen(
                                language = prefs.language,
                                selectedState = prefs.selectedState,
                                strings = strings,
                                onSpeakText = { text -> viewModel.speak(text, prefs.language) },
                                onOpenScanner = {
                                    viewModel.startNewScanSession(
                                        ServiceDestination.CAR_DL_RENEWAL.name,
                                        "RTO Form 2 (DL Renewal)"
                                    )
                                    navController.navigate(AglaKadamRoutes.scan(ServiceDestination.CAR_DL_RENEWAL))
                                }
                            )
                        }
                    }

                    composable(AglaKadamRoutes.LOST_ITEM) {
                        ScrollCenteredCanvas(minViewportHeight) {
                            LostItemBuilderScreen(
                                strings = strings,
                                onSpeakText = { text -> viewModel.speak(text, prefs.language) }
                            )
                        }
                    }

                    composable(AglaKadamRoutes.COMPLAINT_PDF) {
                        ScrollCenteredCanvas(minViewportHeight) {
                            ComplaintPdfBuilderScreen(
                                language = prefs.language,
                                localProfile = localProfile,
                                strings = strings,
                                aiConsentGranted = prefs.aiConsentGranted,
                                backendClient = viewModel.backendClient,
                                voiceSpeaker = viewModel.voiceSpeaker
                            )
                        }
                    }

                    composable(AglaKadamRoutes.PROFILE) {
                        ScrollCenteredCanvas(minViewportHeight) {
                            LocalProfileScreen(
                                profile = localProfile,
                                defaultState = prefs.selectedState,
                                strings = strings,
                                onSaveProfile = { name, guardian, dob, address, pin, st ->
                                    viewModel.saveLocalProfile(
                                        fullName = name,
                                        guardianName = guardian,
                                        dateOfBirth = dob,
                                        address = address,
                                        pinCode = pin,
                                        homeState = st,
                                        savedNotice = strings.profileSavedNotice
                                    )
                                },
                                onClearProfile = {
                                    viewModel.clearLocalProfile(strings.deleteMyDataDone)
                                },
                                onSpeakDetails = { summary -> viewModel.speak(summary, prefs.language) }
                            )
                        }
                    }

                    composable(AglaKadamRoutes.SETTINGS) {
                        ScrollCenteredCanvas(minViewportHeight) {
                            SettingsScreen(
                                prefs = prefs,
                                strings = strings,
                                counterBrightMode = counterBrightMode,
                                voiceMuted = voiceMuted,
                                backendStatus = backendStatus,
                                onLanguageSelect = { viewModel.selectLanguage(it) },
                                onThemeSelect = { viewModel.setThemeMode(it) },
                                onStateSelect = { viewModel.setSelectedState(it) },
                                onConsentChange = { cam, mic, ai ->
                                    viewModel.updateConsentToggles(cam, mic, ai)
                                },
                                onToggleBrightMode = { viewModel.toggleCounterBrightMode() },
                                onToggleMute = { viewModel.toggleVoiceMute() },
                                onTestBackend = { viewModel.testBackendConnection() },
                                onConfirmDeleteAll = {
                                    viewModel.deleteAllUserData(strings.deleteMyDataDone) {
                                        navController.navigate(AglaKadamRoutes.SETUP) {
                                            popUpTo(0) { inclusive = true }
                                        }
                                    }
                                }
                            )
                        }
                    }

                    composable(AglaKadamRoutes.HELP) {
                        ScrollCenteredCanvas(minViewportHeight) {
                            HelpScreen(
                                strings = strings,
                                onSpeakTutorial = { txt -> viewModel.speak(txt, prefs.language) }
                            )
                        }
                    }
                }
            }
        }

        val dialogAnalysis = activeAnalysis
        val isOnScanScreen = currentRoute == AglaKadamRoutes.SCAN_PATTERN
        if (showBlanksDialog && dialogAnalysis != null && dialogAnalysis.validatedFields().isNotEmpty()) {
            BlanksToFillDialog(
                analysis = dialogAnalysis,
                fallbackFormName = scanState.formDisplayName,
                answersByFieldId = guidedAnswers,
                strings = strings,
                onReadAllAloud = { spokenText, onFinished ->
                    viewModel.speakReadAllAloud(spokenText, prefs.language, onFinished)
                },
                onStopVoice = { viewModel.stopVoice() },
                onStartFilling = {
                    viewModel.startFillingFromDialog(isCurrentlyOnScanScreen = isOnScanScreen)
                },
                onSelectBlank = { boxIndex ->
                    viewModel.openBlankBoxFromDialog(boxIndex, isCurrentlyOnScanScreen = isOnScanScreen)
                },
                onScanAgain = {
                    val dest = AglaKadamRoutes.parseDestination(scanState.serviceCode)
                    viewModel.restartScanFromBlanksDialog()
                    if (!isOnScanScreen) {
                        if (navController.previousBackStackEntry?.destination?.route == AglaKadamRoutes.SCAN_PATTERN) {
                            navController.popBackStack()
                        } else {
                            navController.navigate(AglaKadamRoutes.scan(dest)) {
                                popUpTo(AglaKadamRoutes.GUIDED_FILL_PATTERN) { inclusive = true }
                            }
                        }
                    }
                },
                onDismiss = { viewModel.closeBlanksDialog() }
            )
        }

        bannerMessage?.let { msg ->
            AlertDialog(
                onDismissRequest = { viewModel.clearBannerMessage() },
                containerColor = palette.background,
                title = {
                    Text(
                        text = strings.appTitle,
                        color = palette.text,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold
                    )
                },
                text = {
                    Text(
                        text = msg,
                        color = palette.text,
                        fontSize = 20.sp,
                        lineHeight = 28.sp
                    )
                },
                confirmButton = {
                    ThinOutlinedButton(
                        label = strings.continueButton,
                        icon = null,
                        onClick = { viewModel.clearBannerMessage() },
                        accentBorder = true,
                        accentText = true
                    )
                }
            )
        }
    }
}

@Composable
private fun ScrollCenteredCanvas(
    minViewportHeight: androidx.compose.ui.unit.Dp,
    content: @Composable () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .heightIn(min = minViewportHeight)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        content()
    }
}
