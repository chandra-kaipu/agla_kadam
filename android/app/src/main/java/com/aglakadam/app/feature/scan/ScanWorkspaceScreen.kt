package com.aglakadam.app.feature.scan

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aglakadam.app.core.i18n.AppStrings
import com.aglakadam.app.core.model.AppErrorRecovery
import com.aglakadam.app.core.model.BlanksSummaryBuilder
import com.aglakadam.app.core.scanning.DeviceScannerCapability
import com.aglakadam.app.core.scanning.ScanFlowUiState
import com.aglakadam.app.core.scanning.SampleBlankFormGenerator
import com.aglakadam.app.core.scanning.ScanSessionState
import com.aglakadam.app.core.scanning.ScanStorage
import com.aglakadam.app.core.scanning.ScannedFormPage
import com.aglakadam.app.core.ui.components.ErrorRecoveryCard
import com.aglakadam.app.core.ui.components.ThinOutlinedButton
import com.aglakadam.app.core.ui.theme.LocalAglaKadamPalette
import com.google.mlkit.vision.documentscanner.GmsDocumentScannerOptions
import com.google.mlkit.vision.documentscanner.GmsDocumentScanning
import com.google.mlkit.vision.documentscanner.GmsDocumentScanningResult
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScanWorkspaceScreen(
    scanState: ScanSessionState,
    scanFlowState: ScanFlowUiState,
    strings: AppStrings,
    scanStorage: ScanStorage,
    isAnalyzing: Boolean,
    analysisError: AppErrorRecovery?,
    aiConsentGranted: Boolean,
    readyBlanksCount: Int,
    onProcessCapturedUris: (List<Uri>) -> Unit,
    onAddCapturedBitmaps: (List<Bitmap>) -> Unit,
    onAddPracticeBlankBitmap: (Bitmap) -> Unit,
    onSelectPageIndex: (Int) -> Unit,
    onConfirmPageBlank: (String) -> Unit,
    onRemovePage: (ScannedFormPage) -> Unit,
    onFormNameChange: (String) -> Unit,
    onConfirmAndSaveScan: () -> Unit,
    onOpenBlanksDialog: () -> Unit,
    onCancelCountdown: () -> Unit,
    onCancelReading: () -> Unit,
    onFallbackOfflineTemplate: () -> Unit,
    onSpeakMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val palette = LocalAglaKadamPalette.current
    val capability = remember { DeviceScannerCapability.inspect(context) }

    var showScanPanel by remember(scanState.sessionId) { mutableStateOf(scanState.pages.isEmpty()) }
    var useCameraXFallback by remember { mutableStateOf(false) }
    var showMaskedUploadView by remember { mutableStateOf(false) }
    var statusNotice by remember { mutableStateOf<String?>(null) }

    val activePage = scanState.pages.getOrNull(scanState.activePageIndex)
    var displayedBitmap by remember { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(activePage?.pageId, showMaskedUploadView) {
        if (activePage == null) {
            displayedBitmap = null
        } else {
            val targetPath = if (showMaskedUploadView) {
                activePage.uploadMaskedImagePath
            } else {
                activePage.previewImagePath
            }
            displayedBitmap = withContext(Dispatchers.IO) {
                scanStorage.decodeBoundedBitmapFromFile(File(targetPath), maxEdgePx = 1600)
            }
        }
    }

    val mlKitLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val scanResult = GmsDocumentScanningResult.fromActivityResultIntent(result.data)
            val uris = scanResult?.pages.orEmpty().map { it.imageUri }
            if (uris.isNotEmpty()) {
                onProcessCapturedUris(uris)
            }
        }
    }

    fun launchMlKitOrFallback() {
        val activity = context.findActivity()
        if (!capability.supportsMlKitDocScanner || activity == null) {
            statusNotice = strings.lowRamFallbackNotice
            onSpeakMessage(strings.lowRamFallbackNotice)
            showScanPanel = false
            useCameraXFallback = true
            return
        }
        val options = GmsDocumentScannerOptions.Builder()
            .setGalleryImportAllowed(false)
            .setPageLimit(6)
            .setResultFormats(GmsDocumentScannerOptions.RESULT_FORMAT_JPEG)
            .setScannerMode(GmsDocumentScannerOptions.SCANNER_MODE_FULL)
            .build()
        val scanner = GmsDocumentScanning.getClient(options)
        scanner.getStartScanIntent(activity)
            .addOnSuccessListener { intentSender ->
                showScanPanel = false
                mlKitLauncher.launch(IntentSenderRequest.Builder(intentSender).build())
            }
            .addOnFailureListener {
                statusNotice = strings.lowRamFallbackNotice
                onSpeakMessage(strings.lowRamFallbackNotice)
                showScanPanel = false
                useCameraXFallback = true
            }
    }

    if (useCameraXFallback) {
        CameraXFallbackScreen(
            strings = strings,
            scanStorage = scanStorage,
            onSpeakGuidance = onSpeakMessage,
            onCapturedBitmap = { bitmap ->
                useCameraXFallback = false
                onAddCapturedBitmaps(listOf(bitmap))
            },
            onCancel = { useCameraXFallback = false }
        )
        return
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = strings.scanPanelTitle,
            color = palette.text,
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.semantics { heading() }
        )

        statusNotice?.let { notice ->
            Surface(
                color = Color.Transparent,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, palette.accent)
            ) {
                Text(
                    text = notice,
                    color = palette.readableAccentText,
                    fontSize = 20.sp,
                    lineHeight = 26.sp,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        val isChecking = scanFlowState.isCheckingPaper
        val isReading = scanFlowState.isReadingForm || isAnalyzing
        val countdownSec = scanFlowState.autoReadCountdownSeconds

        // Top-of-screen progress, error, and primary action zone (always visible without scrolling)
        if (isChecking) {
            Surface(
                color = Color.Transparent,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.5.dp, palette.accent)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(color = palette.accent)
                    Text(
                        text = strings.checkingPaperMessage,
                        color = palette.text,
                        fontSize = 22.sp,
                        lineHeight = 28.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        } else if (isReading) {
            Surface(
                color = Color.Transparent,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.5.dp, palette.accent)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(color = palette.accent)
                        Text(
                            text = strings.readingFormMessage,
                            color = palette.text,
                            fontSize = 22.sp,
                            lineHeight = 28.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    ThinOutlinedButton(
                        label = strings.cancel,
                        icon = Icons.Outlined.WarningAmber,
                        onClick = onCancelReading,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        analysisError?.let { err ->
            ErrorRecoveryCard(
                error = err,
                repeatLabel = strings.repeat,
                primaryActionLabel = if (scanState.isPracticeDummySession) {
                    strings.continuePracticeGuideButton
                } else {
                    strings.continueGeneralGuideButton
                },
                onPrimaryAction = onFallbackOfflineTemplate,
                onSpeakNextStep = onSpeakMessage
            )
        }

        if (scanState.pages.isEmpty() && !isChecking) {
            Text(
                text = strings.scanPanelSubtitle,
                color = palette.text,
                fontSize = 20.sp,
                lineHeight = 28.sp
            )
            ThinOutlinedButton(
                label = strings.scanBlankFormButton,
                icon = Icons.Outlined.DocumentScanner,
                onClick = { showScanPanel = true },
                modifier = Modifier.fillMaxWidth(),
                accentBorder = true,
                accentText = true
            )
        } else if (scanState.pages.isNotEmpty()) {
            // Primary warning / next-step controls pinned ABOVE image viewer so zero scrolling is needed
            activePage?.let { page ->
                val isApproved = page.isClearedToProceed
                val verdictText = when {
                    page.isHardBlocked -> strings.scanBlockedIdCardMessage
                    page.needsBlankConfirmation -> strings.scanBlockedFilledMessage
                    countdownSec != null ->
                        strings.autoReadCountdownTemplate.replace("{sec}", countdownSec.toString())
                    page.inspection.maskedSensitiveRegionsCount > 0 ->
                        "${strings.scanApprovedMessage} (${page.inspection.maskedSensitiveRegionsCount} masked)"
                    else -> strings.scanApprovedMessage
                }

                Surface(
                    color = Color.Transparent,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(
                        1.5.dp,
                        if (isApproved && countdownSec == null) palette.interactiveBorder else palette.accent
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (isApproved) Icons.Outlined.Shield else Icons.Outlined.WarningAmber,
                                contentDescription = null,
                                tint = if (isApproved) palette.text else palette.readableAccentText
                            )
                            Text(
                                text = verdictText,
                                color = if (isApproved && countdownSec == null) palette.text else palette.readableAccentText,
                                fontSize = 20.sp,
                                lineHeight = 26.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        if (!isChecking && !isReading) {
                            if (page.needsBlankConfirmation) {
                                ThinOutlinedButton(
                                    label = strings.scanConfirmBlankYes,
                                    icon = Icons.Outlined.CheckCircle,
                                    onClick = { onConfirmPageBlank(page.pageId) },
                                    modifier = Modifier.fillMaxWidth(),
                                    accentBorder = true,
                                    accentText = true
                                )
                                ThinOutlinedButton(
                                    label = strings.scanAgainButton,
                                    icon = Icons.Outlined.DocumentScanner,
                                    onClick = {
                                        onRemovePage(page)
                                        showScanPanel = true
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            } else if (page.isHardBlocked) {
                                ThinOutlinedButton(
                                    label = strings.scanAgainButton,
                                    icon = Icons.Outlined.DocumentScanner,
                                    onClick = {
                                        onRemovePage(page)
                                        showScanPanel = true
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    accentBorder = true,
                                    accentText = true
                                )
                            } else if (scanState.canProceedToReading) {
                                if (readyBlanksCount > 0) {
                                    ThinOutlinedButton(
                                        label = BlanksSummaryBuilder.formatViewAllLabel(strings, readyBlanksCount),
                                        icon = Icons.Outlined.EditNote,
                                        onClick = onOpenBlanksDialog,
                                        modifier = Modifier.fillMaxWidth(),
                                        accentBorder = true,
                                        accentText = true
                                    )
                                }
                                val actionLabel = when {
                                    aiConsentGranted -> strings.readMyFormButton
                                    scanState.isPracticeDummySession -> strings.continuePracticeGuideButton
                                    else -> strings.viewGeneralChecklistAiOffButton
                                }
                                ThinOutlinedButton(
                                    label = actionLabel,
                                    icon = Icons.Outlined.CheckCircle,
                                    onClick = onConfirmAndSaveScan,
                                    modifier = Modifier.fillMaxWidth(),
                                    accentBorder = readyBlanksCount == 0,
                                    accentText = readyBlanksCount == 0
                                )
                                ThinOutlinedButton(
                                    label = strings.addAnotherPageButton,
                                    icon = Icons.Outlined.Add,
                                    onClick = {
                                        onCancelCountdown()
                                        showScanPanel = true
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                if (countdownSec != null) {
                                    ThinOutlinedButton(
                                        label = strings.cancel,
                                        icon = Icons.Outlined.WarningAmber,
                                        onClick = onCancelCountdown,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Multi-page selector strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                scanState.pages.forEachIndexed { idx, page ->
                    val active = idx == scanState.activePageIndex
                    ThinOutlinedButton(
                        label = "Page ${page.pageNumber}",
                        icon = if (page.isClearedToProceed) {
                            Icons.Outlined.CheckCircle
                        } else {
                            Icons.Outlined.WarningAmber
                        },
                        onClick = { onSelectPageIndex(idx) },
                        accentBorder = active,
                        accentText = active
                    )
                }
                ThinOutlinedButton(
                    label = strings.addAnotherPageButton,
                    icon = Icons.Outlined.Add,
                    onClick = {
                        onCancelCountdown()
                        showScanPanel = true
                    }
                )
            }

            // Zoomable image viewer
            ZoomableFormPageViewer(
                bitmap = displayedBitmap,
                strings = strings
            )

            // View Original vs Masked Copy + Remove Page
            ThinOutlinedButton(
                label = if (showMaskedUploadView) strings.viewOriginalScanToggle else strings.viewMaskedCopyToggle,
                icon = Icons.Outlined.Visibility,
                onClick = { showMaskedUploadView = !showMaskedUploadView },
                modifier = Modifier.fillMaxWidth()
            )
            activePage?.let { page ->
                ThinOutlinedButton(
                    label = strings.removePageButton,
                    icon = Icons.Outlined.DeleteOutline,
                    onClick = { onRemovePage(page) },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Editable Form Name below preview
            OutlinedTextField(
                value = scanState.formDisplayName,
                onValueChange = onFormNameChange,
                label = { Text(strings.confirmFormNameLabel, fontSize = 20.sp) },
                textStyle = TextStyle(fontSize = 22.sp, color = palette.text),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    if (showScanPanel) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showScanPanel = false },
            sheetState = sheetState,
            containerColor = palette.background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = strings.scanPanelTitle,
                    color = palette.text,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = strings.scanPanelSubtitle,
                    color = palette.text,
                    fontSize = 20.sp,
                    lineHeight = 26.sp
                )
                ThinOutlinedButton(
                    label = strings.scanAutoMlKitButton,
                    icon = Icons.Outlined.DocumentScanner,
                    onClick = { launchMlKitOrFallback() },
                    modifier = Modifier.fillMaxWidth(),
                    accentBorder = true,
                    accentText = true
                )
                ThinOutlinedButton(
                    label = strings.scanSimpleCameraButton,
                    icon = Icons.Outlined.PhotoCamera,
                    onClick = {
                        showScanPanel = false
                        useCameraXFallback = true
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                ThinOutlinedButton(
                    label = strings.scanPracticeBlankButton,
                    icon = Icons.Outlined.School,
                    onClick = {
                        showScanPanel = false
                        val nextPageNum = scanState.pages.size + 1
                        onAddPracticeBlankBitmap(
                            SampleBlankFormGenerator.createPracticeBlankBankSlip(nextPageNum)
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                ThinOutlinedButton(
                    label = strings.scanTestFilledRejectButton,
                    icon = Icons.Outlined.WarningAmber,
                    onClick = {
                        showScanPanel = false
                        onAddCapturedBitmaps(
                            listOf(SampleBlankFormGenerator.createSampleFilledRejectionTestSheet())
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
