package com.aglakadam.app.feature.guided

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.StopCircle
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.aglakadam.app.core.data.local.LocalProfileEntity
import com.aglakadam.app.core.format.IndianAmountFormatter
import com.aglakadam.app.core.i18n.AppStrings
import com.aglakadam.app.core.model.AppErrorCatalog
import com.aglakadam.app.core.model.AppErrorKind
import com.aglakadam.app.core.model.AppErrorRecovery
import com.aglakadam.app.core.model.AppLanguage
import com.aglakadam.app.core.model.BlanksSummaryBuilder
import com.aglakadam.app.core.model.DetectedFormField
import com.aglakadam.app.core.model.FormAnalysisResponse
import com.aglakadam.app.core.safety.SensitiveFieldPolicy
import com.aglakadam.app.core.scanning.ScanStorage
import com.aglakadam.app.core.scanning.ScannedFormPage
import com.aglakadam.app.core.ui.components.ErrorRecoveryCard
import com.aglakadam.app.core.ui.components.ThinOutlinedButton
import com.aglakadam.app.core.ui.theme.LocalAglaKadamPalette
import com.aglakadam.app.core.voice.StageOneVoiceSpeaker
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun GuidedFormFillScreen(
    analysis: FormAnalysisResponse,
    pages: List<ScannedFormPage>,
    activeBoxIndex: Int,
    answersByFieldId: Map<String, String>,
    localProfile: LocalProfileEntity?,
    language: AppLanguage,
    strings: AppStrings,
    scanStorage: ScanStorage,
    voiceSpeaker: StageOneVoiceSpeaker,
    onSaveBoxAnswer: (field: DetectedFormField, answer: String) -> Unit,
    onNextBox: () -> Unit,
    onPrevBox: () -> Unit,
    onOpenAllBlanks: () -> Unit,
    onRescanRequested: () -> Unit,
    onFinishToReview: () -> Unit
) {
    val context = LocalContext.current
    val palette = LocalAglaKadamPalette.current

    val fields = remember(analysis) { analysis.validatedFields() }
    val safeIndex = activeBoxIndex.coerceIn(0, (fields.size - 1).coerceAtLeast(0))
    val activeField = fields.getOrNull(safeIndex)

    if (activeField == null) {
        ErrorRecoveryCard(
            error = AppErrorCatalog.build(AppErrorKind.BAD_PHOTO, language),
            repeatLabel = strings.repeat,
            primaryActionLabel = strings.scanBlankFormButton,
            onPrimaryAction = onRescanRequested,
            onSpeakNextStep = { voiceSpeaker.speak(it, language) }
        )
        return
    }

    var pageBitmap by remember { mutableStateOf<Bitmap?>(null) }
    val matchingPage = pages.firstOrNull { it.pageNumber == activeField.page }
    val highlightAllowed = analysis.shouldHighlightBoxOnPage(activeField, matchingPage)
    val isGeneralGuide = analysis.isGeneralGuidanceOnly || !highlightAllowed
    val displayPageForImage = matchingPage ?: pages.firstOrNull()
    LaunchedEffect(displayPageForImage?.previewImagePath) {
        pageBitmap = if (displayPageForImage != null) {
            withContext(Dispatchers.IO) {
                scanStorage.decodeBoundedBitmapFromFile(File(displayPageForImage.previewImagePath), maxEdgePx = 1500)
            }
        } else {
            null
        }
    }

    var draftValue by remember(safeIndex, activeField.fieldId) {
        mutableStateOf(answersByFieldId[activeField.fieldId].orEmpty())
    }
    var isConfirmedForCopy by remember(safeIndex, activeField.fieldId) {
        mutableStateOf(!answersByFieldId[activeField.fieldId].isNullOrBlank())
    }
    var isListening by remember { mutableStateOf(false) }
    var voiceError by remember { mutableStateOf<AppErrorRecovery?>(null) }

    val micPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (!granted) {
            val err = AppErrorCatalog.build(AppErrorKind.PERMISSION_DENIED, language)
            voiceError = err
            voiceSpeaker.speak(err.spokenNextStep, language)
        }
    }

    LaunchedEffect(safeIndex, activeField.fieldId, isGeneralGuide) {
        val spokenPrefix = if (isGeneralGuide) {
            "${strings.generalChecklistItemTemplate.replace("{num}", (safeIndex + 1).toString()).replace("{total}", fields.size.toString())}."
        } else {
            "Box ${safeIndex + 1} of ${fields.size}."
        }
        voiceSpeaker.speak(
            "$spokenPrefix ${activeField.fieldName}. ${activeField.instruction}",
            language
        )
    }

    val isSignature = activeField.inputKind == "signature"
    val isBorrowAmount = activeField.inputKind == "amount_rupees"
    val isAccountOrIfsc = activeField.inputKind == "account_number" || activeField.inputKind == "ifsc"

    val matchingProfileSuggestion = remember(activeField.fieldName, localProfile) {
        if (localProfile == null) return@remember null
        val lower = activeField.fieldName.lowercase()
        when {
            lower.contains("father") || lower.contains("spouse") || lower.contains("guardian") ->
                localProfile.guardianName.takeIf { it.isNotBlank() }
            lower.contains("birth") || lower.contains("dob") ->
                localProfile.dateOfBirth.takeIf { it.isNotBlank() }
            lower.contains("address") ->
                localProfile.address.takeIf { it.isNotBlank() }
            lower.contains("pin") && !lower.contains("atm") && !lower.contains("upi") ->
                localProfile.pinCode.takeIf { it.isNotBlank() }
            lower.contains("name") && !lower.contains("branch") && !lower.contains("station") && !lower.contains("beneficiary") && !lower.contains("seller") ->
                localProfile.fullName.takeIf { it.isNotBlank() }
            else -> null
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = if (isGeneralGuide) {
                "${analysis.formName} — ${strings.generalChecklistItemTemplate.replace("{num}", (safeIndex + 1).toString()).replace("{total}", fields.size.toString())}"
            } else {
                "${analysis.formName} — Box ${safeIndex + 1} / ${fields.size}"
            },
            color = palette.readableAccentText,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = activeField.fieldName,
            color = palette.text,
            fontSize = 25.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.semantics { heading() }
        )

        if (isGeneralGuide) {
            Surface(
                color = Color.Transparent,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.5.dp, palette.accent)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = strings.generalGuidanceBadgeTitle,
                        color = palette.readableAccentText,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = strings.generalGuidanceNotReadBody,
                        color = palette.text,
                        fontSize = 20.sp,
                        lineHeight = 26.sp
                    )
                }
            }
        }

        ThinOutlinedButton(
            label = BlanksSummaryBuilder.formatViewAllLabel(strings, fields.size),
            icon = Icons.Outlined.EditNote,
            onClick = onOpenAllBlanks,
            modifier = Modifier.fillMaxWidth()
        )

        GuidedBoxCanvas(
            bitmap = pageBitmap,
            activeBox = if (highlightAllowed) activeField.box else null,
            boxNumber = safeIndex + 1,
            strings = strings
        )

        // Low-confidence warning (only for real AI box readings, never synthetic general guide)
        if (highlightAllowed && (!activeField.isHighConfidence || analysis.needsRescan)) {
            Surface(
                color = Color.Transparent,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.5.dp, palette.accent)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        androidx.compose.material3.Icon(
                            imageVector = Icons.Outlined.WarningAmber,
                            contentDescription = null,
                            tint = palette.readableAccentText
                        )
                        Text(
                            text = "Low clarity on this box (${(activeField.confidence * 100).toInt()}%). Rescan in brighter light or ask counter staff before writing.",
                            color = palette.readableAccentText,
                            fontSize = 20.sp,
                            lineHeight = 26.sp
                        )
                    }
                    ThinOutlinedButton(
                        label = "Rescan Form",
                        icon = Icons.Outlined.Refresh,
                        onClick = onRescanRequested,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // Voice explanation card
        Surface(
            color = Color.Transparent,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.5.dp, palette.subtleBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = activeField.instruction,
                    color = palette.text,
                    fontSize = 20.sp,
                    lineHeight = 28.sp
                )
                ThinOutlinedButton(
                    label = "Hear Box Explanation",
                    icon = Icons.AutoMirrored.Outlined.VolumeUp,
                    onClick = {
                        voiceSpeaker.speak(
                            "Box ${safeIndex + 1}: ${activeField.fieldName}. ${activeField.instruction}",
                            language
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        if (isSignature) {
            Surface(
                color = Color.Transparent,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.75.dp, palette.accent)
            ) {
                Text(
                    text = "Signature Box: Sign with your own pen (or put thumb impression) ONLY when you are ready at the counter.",
                    color = palette.text,
                    fontSize = 22.sp,
                    lineHeight = 30.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(16.dp)
                )
            }
            ThinOutlinedButton(
                label = if (safeIndex == fields.lastIndex) "Review, Documents & Counter" else "I Noted Signature Box — Next",
                icon = Icons.AutoMirrored.Outlined.ArrowForward,
                onClick = {
                    onSaveBoxAnswer(activeField, "[Signature at counter]")
                    if (safeIndex == fields.lastIndex) onFinishToReview() else onNextBox()
                },
                modifier = Modifier.fillMaxWidth(),
                accentBorder = true,
                accentText = true
            )
        } else if (isConfirmedForCopy && draftValue.isNotBlank()) {
            // GIANT LETTERS MODE: "Copy onto Box X on your paper"
            Surface(
                color = Color.Transparent,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(2.dp, palette.accent)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = if (isGeneralGuide) {
                            "Copy onto the matching line (${activeField.fieldName}) on your paper:"
                        } else {
                            "Copy this onto Box #${safeIndex + 1} on your paper:"
                        },
                        color = palette.readableAccentText,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = draftValue,
                        color = palette.text,
                        fontSize = 32.sp,
                        lineHeight = 40.sp,
                        fontWeight = FontWeight.Bold
                    )
                    if (isBorrowAmount) {
                        IndianAmountFormatter.parseDigits(draftValue)?.let { amt ->
                            Text(
                                text = "${IndianAmountFormatter.formatRupees(amt)} = ${IndianAmountFormatter.toEnglishWords(amt)}",
                                color = palette.readableAccentText,
                                fontSize = 22.sp,
                                lineHeight = 30.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    ThinOutlinedButton(
                        label = "Spell Letter by Letter",
                        icon = Icons.AutoMirrored.Outlined.VolumeUp,
                        onClick = { voiceSpeaker.speakLetterByLetter(draftValue, language) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    ThinOutlinedButton(
                        label = "Change Answer",
                        icon = Icons.Outlined.Edit,
                        onClick = { isConfirmedForCopy = false },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            ThinOutlinedButton(
                label = if (safeIndex == fields.lastIndex) "Review, Documents & Counter" else "I Wrote It — Next Box",
                icon = Icons.AutoMirrored.Outlined.ArrowForward,
                onClick = {
                    if (safeIndex == fields.lastIndex) onFinishToReview() else onNextBox()
                },
                modifier = Modifier.fillMaxWidth(),
                accentBorder = true,
                accentText = true
            )
        } else {
            // INPUT & VOICE CONFIRMATION MODE
            matchingProfileSuggestion?.let { suggestion ->
                ThinOutlinedButton(
                    label = "Use Saved: $suggestion",
                    icon = Icons.Outlined.PersonOutline,
                    onClick = {
                        draftValue = suggestion
                        voiceSpeaker.speak("Filled $suggestion. Please confirm.", language)
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            ThinOutlinedButton(
                label = when {
                    isListening -> "Listening... Tap to Stop"
                    isBorrowAmount -> "Say Amount"
                    else -> "Tap & Speak Answer"
                },
                icon = if (isListening) Icons.Outlined.StopCircle else Icons.Outlined.Mic,
                onClick = {
                    if (isListening) {
                        isListening = false
                        voiceSpeaker.stopListening()
                        return@ThinOutlinedButton
                    }
                    val hasMic = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                        PackageManager.PERMISSION_GRANTED
                    if (!hasMic) {
                        micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        return@ThinOutlinedButton
                    }
                    voiceError = null
                    isListening = true
                    voiceSpeaker.startListening(
                        language = language,
                        onPartialResult = { partial -> draftValue = partial },
                        onFinalResult = { spoken ->
                            isListening = false
                            val normalized = when (activeField.inputKind) {
                                "ifsc" -> spoken.uppercase().replace(" ", "")
                                "account_number", "number", "amount_rupees" ->
                                    spoken.filter { it.isDigit() }.ifBlank { spoken }
                                else -> spoken
                            }
                            draftValue = normalized
                            if (isAccountOrIfsc) {
                                voiceSpeaker.speakLetterByLetter(normalized, language)
                            } else {
                                voiceSpeaker.speak("I heard $normalized. Tap Confirm if correct.", language)
                            }
                        },
                        onError = { err ->
                            isListening = false
                            voiceError = err
                        }
                    )
                },
                modifier = Modifier.fillMaxWidth(),
                accentBorder = true,
                accentText = true
            )

            voiceError?.let { err ->
                ErrorRecoveryCard(
                    error = err,
                    repeatLabel = strings.repeat,
                    primaryActionLabel = if (err.kind == AppErrorKind.PERMISSION_DENIED) strings.openSettingsButton else null,
                    onPrimaryAction = if (err.kind == AppErrorKind.PERMISSION_DENIED) {
                        {
                            context.startActivity(
                                Intent(
                                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                    Uri.fromParts("package", context.packageName, null)
                                )
                            )
                        }
                    } else null,
                    onSpeakNextStep = { voiceSpeaker.speak(it, language) }
                )
            }

            OutlinedTextField(
                value = draftValue,
                onValueChange = { raw ->
                    draftValue = when (activeField.inputKind) {
                        "ifsc" -> raw.uppercase().filter { it.isLetterOrDigit() }.take(11)
                        "account_number", "amount_rupees", "number" -> raw.filter { it.isDigit() }.take(18)
                        else -> raw
                    }
                },
                label = { Text("Or type here (${activeField.fieldName})", fontSize = 20.sp) },
                textStyle = TextStyle(fontSize = 24.sp, color = palette.text),
                keyboardOptions = when (activeField.inputKind) {
                    "account_number", "amount_rupees", "number" ->
                        KeyboardOptions(keyboardType = KeyboardType.Number)
                    "ifsc" ->
                        KeyboardOptions(capitalization = KeyboardCapitalization.Characters)
                    else ->
                        KeyboardOptions(capitalization = KeyboardCapitalization.Words)
                },
                modifier = Modifier.fillMaxWidth()
            )

            if (isBorrowAmount) {
                IndianAmountFormatter.parseDigits(draftValue)?.let { amt ->
                    Text(
                        text = "${IndianAmountFormatter.formatRupees(amt)} — ${IndianAmountFormatter.toEnglishWords(amt)}",
                        color = palette.readableAccentText,
                        fontSize = 20.sp,
                        lineHeight = 26.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            if (activeField.inputKind == "ifsc" && draftValue.isNotBlank()) {
                val valid = SensitiveFieldPolicy.isValidIfsc(draftValue)
                Text(
                    text = if (valid) strings.ifscValidText else strings.ifscInvalidText,
                    color = if (valid) palette.text else palette.readableAccentText,
                    fontSize = 20.sp
                )
            }

            if (isAccountOrIfsc && draftValue.isNotBlank()) {
                ThinOutlinedButton(
                    label = "Read Character by Character",
                    icon = Icons.AutoMirrored.Outlined.VolumeUp,
                    onClick = { voiceSpeaker.speakLetterByLetter(draftValue, language) },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (draftValue.isNotBlank()) {
                ThinOutlinedButton(
                    label = "Confirm & Show Large Letters",
                    icon = Icons.Outlined.CheckCircle,
                    onClick = {
                        if (SensitiveFieldPolicy.isForbiddenCredentialRequest(activeField.fieldName)) {
                            return@ThinOutlinedButton
                        }
                        onSaveBoxAnswer(activeField, draftValue)
                        isConfirmedForCopy = true
                        voiceSpeaker.speak(
                            if (isGeneralGuide) {
                                "Confirmed. Copy the large letters onto the matching line on your paper."
                            } else {
                                "Confirmed. Copy the large letters onto Box ${safeIndex + 1}."
                            },
                            language
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                    accentBorder = true,
                    accentText = true
                )
            }
        }

        if (safeIndex > 0) {
            ThinOutlinedButton(
                label = "Previous Box",
                icon = null,
                onClick = onPrevBox,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
