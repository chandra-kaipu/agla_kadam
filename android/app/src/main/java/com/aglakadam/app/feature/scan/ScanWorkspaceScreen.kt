package com.aglakadam.app.feature.scan

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.graphics.Bitmap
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
import com.aglakadam.app.core.scanning.DeviceScannerCapability
import com.aglakadam.app.core.scanning.PrivacyScanVerdict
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
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScanWorkspaceScreen(
    scanState: ScanSessionState,
    strings: AppStrings,
    scanStorage: ScanStorage,
    isAnalyzing: Boolean,
    analysisError: AppErrorRecovery?,
    onAddCapturedBitmaps: (List<Bitmap>) -> Unit,
    onSelectPageIndex: (Int) -> Unit,
    onRemovePage: (ScannedFormPage) -> Unit,
    onFormNameChange: (String) -> Unit,
    onConfirmAndSaveScan: () -> Unit,
    onFallbackOfflineTemplate: () -> Unit,
    onSpeakMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val palette = LocalAglaKadamPalette.current
    val coroutineScope = rememberCoroutineScope()
    val capability = remember { DeviceScannerCapability.inspect(context) }

    var showScanPanel by remember(scanState.sessionId) { mutableStateOf(scanState.pages.isEmpty()) }
    var useCameraXFallback by remember { mutableStateOf(false) }
    var showMaskedUploadView by remember { mutableStateOf(false) }
    var statusNotice by remember { mutableStateOf<String?>(null) }
    var isProcessingScan by remember { mutableStateOf(false) }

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
            val pages = scanResult?.pages.orEmpty()
            if (pages.isNotEmpty()) {
                isProcessingScan = true
                coroutineScope.launch(Dispatchers.IO) {
                    val bitmaps = pages.mapNotNull { page ->
                        scanStorage.decodeBoundedBitmapFromUri(page.imageUri, maxEdgePx = 1800)
                    }
                    withContext(Dispatchers.Main) {
                        isProcessingScan = false
                        if (bitmaps.isNotEmpty()) {
                            onAddCapturedBitmaps(bitmaps)
                        }
                    }
                }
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

        if (isProcessingScan) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CircularProgressIndicator(color = palette.accent)
            }
        }

        if (scanState.pages.isEmpty()) {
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
        } else {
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
                        icon = if (page.inspection.verdict == PrivacyScanVerdict.APPROVED_BLANK_FORM) {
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
                    onClick = { showScanPanel = true }
                )
            }

            // Zoomable image viewer
            ZoomableFormPageViewer(
                bitmap = displayedBitmap,
                strings = strings
            )

            // View Original vs Masked Copy + Remove Page (full-width stacked to avoid mid-word wrap)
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

            // On-device privacy & blank-form inspection card
            activePage?.let { page ->
                val isApproved = page.inspection.verdict == PrivacyScanVerdict.APPROVED_BLANK_FORM
                val verdictText = when (page.inspection.verdict) {
                    PrivacyScanVerdict.APPROVED_BLANK_FORM ->
                        if (page.inspection.maskedSensitiveRegionsCount > 0) {
                            "${strings.scanApprovedMessage} (${page.inspection.maskedSensitiveRegionsCount} masked)"
                        } else {
                            strings.scanApprovedMessage
                        }
                    PrivacyScanVerdict.BLOCKED_FILLED_FORM -> strings.scanBlockedFilledMessage
                    PrivacyScanVerdict.BLOCKED_PERSONAL_ID_CARD -> strings.scanBlockedIdCardMessage
                    PrivacyScanVerdict.BLOCKED_FORBIDDEN_CREDENTIAL -> strings.scanBlockedCredentialMessage
                }

                Surface(
                    color = Color.Transparent,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.5.dp, if (isApproved) palette.interactiveBorder else palette.accent)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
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
                            color = if (isApproved) palette.text else palette.readableAccentText,
                            fontSize = 20.sp,
                            lineHeight = 26.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            // Confirm Form Name & Save Draft
            OutlinedTextField(
                value = scanState.formDisplayName,
                onValueChange = onFormNameChange,
                label = { Text(strings.confirmFormNameLabel, fontSize = 20.sp) },
                textStyle = TextStyle(fontSize = 22.sp, color = palette.text),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            if (scanState.canProceedToReading) {
                if (isAnalyzing) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(color = palette.accent)
                    }
                } else {
                    ThinOutlinedButton(
                        label = strings.confirmAndSaveScanButton,
                        icon = Icons.Outlined.CheckCircle,
                        onClick = onConfirmAndSaveScan,
                        modifier = Modifier.fillMaxWidth(),
                        accentBorder = true,
                        accentText = true
                    )
                }
            }

            analysisError?.let { err ->
                ErrorRecoveryCard(
                    error = err,
                    repeatLabel = strings.repeat,
                    primaryActionLabel = "Continue with Built-In Offline Guide",
                    onPrimaryAction = onFallbackOfflineTemplate,
                    onSpeakNextStep = onSpeakMessage
                )
            }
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
                        onAddCapturedBitmaps(
                            listOf(SampleBlankFormGenerator.createPracticeBlankBankSlip(nextPageNum))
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
