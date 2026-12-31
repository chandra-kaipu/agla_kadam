package com.aglakadam.app.feature.checklist

import android.Manifest
import android.content.pm.PackageManager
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
import androidx.compose.material.icons.automirrored.outlined.VolumeOff
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.BrightnessHigh
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.aglakadam.app.core.data.catalog.ServiceChecklistCatalog
import com.aglakadam.app.core.format.IndianAmountFormatter
import com.aglakadam.app.core.i18n.AppStrings
import com.aglakadam.app.core.model.AppLanguage
import com.aglakadam.app.core.model.ServiceDestination
import com.aglakadam.app.core.safety.SensitiveFieldPolicy
import com.aglakadam.app.core.ui.components.ThinOutlinedButton
import com.aglakadam.app.core.ui.theme.LocalAglaKadamPalette
import com.aglakadam.app.core.voice.StageOneVoiceSpeaker

@Composable
fun ServiceChecklistScreen(
    destination: ServiceDestination,
    language: AppLanguage,
    selectedState: String,
    strings: AppStrings,
    counterBrightMode: Boolean,
    voiceMuted: Boolean,
    voiceSpeaker: StageOneVoiceSpeaker,
    onToggleBrightMode: () -> Unit,
    onToggleMute: () -> Unit,
    onOpenScanner: (defaultFormName: String) -> Unit,
    onStartGuidedOfflineTemplate: (defaultFormName: String) -> Unit,
    onOpenLearnerMockTest: () -> Unit,
    onOpenDlExpiryChecker: () -> Unit,
    onOpenLostItemBuilder: () -> Unit,
    onOpenComplaintPdfBuilder: () -> Unit,
    onCacheVolatileTransferAccount: (String) -> Unit,
    onSpeakText: (String) -> Unit
) {
    val context = LocalContext.current
    val palette = LocalAglaKadamPalette.current
    val guidance = remember(destination, language, selectedState) {
        ServiceChecklistCatalog.getGuidance(destination, language, selectedState)
    }

    var selectedLoanTypeIndex by remember { mutableIntStateOf(0) }
    var loanPurpose by remember { mutableStateOf("") }
    var amountInput by remember { mutableStateOf("150000") }
    var amountConfirmed by remember { mutableStateOf(false) }
    var isListeningAmount by remember { mutableStateOf(false) }

    var transferAccountInput by remember { mutableStateOf("") }
    var ifscInput by remember { mutableStateOf("SBIN0001234") }
    var isBuyerSelected by remember { mutableStateOf(true) }

    // Cash Deposit denomination counter
    var notes500 by remember { mutableStateOf("") }
    var notes200 by remember { mutableStateOf("") }
    var notes100 by remember { mutableStateOf("") }

    val micPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = guidance.title,
            color = palette.text,
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.semantics { heading() }
        )
        Text(
            text = guidance.summary,
            color = palette.text,
            fontSize = 20.sp,
            lineHeight = 28.sp
        )

        // Primary service-specific action buttons
        when (destination) {
            ServiceDestination.CAR_LEARNER_LICENSE -> {
                ThinOutlinedButton(
                    label = "Take Official LL Mock Test (15 Questions)",
                    icon = Icons.Outlined.Quiz,
                    onClick = onOpenLearnerMockTest,
                    modifier = Modifier.fillMaxWidth(),
                    accentBorder = true,
                    accentText = true
                )
            }
            ServiceDestination.CAR_DL_RENEWAL -> {
                ThinOutlinedButton(
                    label = "Check Expiry Date & Age 40+ Form 1A",
                    icon = Icons.Outlined.EventAvailable,
                    onClick = onOpenDlExpiryChecker,
                    modifier = Modifier.fillMaxWidth(),
                    accentBorder = true,
                    accentText = true
                )
            }
            ServiceDestination.POLICE_LOST_ITEM -> {
                ThinOutlinedButton(
                    label = "Prepare Lost Item Report",
                    icon = Icons.Outlined.EditNote,
                    onClick = onOpenLostItemBuilder,
                    modifier = Modifier.fillMaxWidth(),
                    accentBorder = true,
                    accentText = true
                )
            }
            ServiceDestination.POLICE_WRITTEN_COMPLAINT -> {
                ThinOutlinedButton(
                    label = "Draft Written Complaint & Save PDF",
                    icon = Icons.Outlined.EditNote,
                    onClick = onOpenComplaintPdfBuilder,
                    modifier = Modifier.fillMaxWidth(),
                    accentBorder = true,
                    accentText = true
                )
            }
            else -> Unit
        }

        ThinOutlinedButton(
            label = strings.scanBlankFormButton,
            icon = Icons.Outlined.DocumentScanner,
            onClick = { onOpenScanner(guidance.title) },
            modifier = Modifier.fillMaxWidth(),
            accentBorder = true,
            accentText = true
        )

        ThinOutlinedButton(
            label = "Guided Box-by-Box Guide (Offline Template)",
            icon = Icons.AutoMirrored.Outlined.ArrowForward,
            onClick = { onStartGuidedOfflineTemplate(guidance.title) },
            modifier = Modifier.fillMaxWidth()
        )

        // Counter Mode quick switches (Bright Screen + Mute)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ThinOutlinedButton(
                label = strings.counterBrightLabel,
                icon = if (counterBrightMode) Icons.Outlined.BrightnessHigh else Icons.Outlined.WbSunny,
                onClick = onToggleBrightMode,
                modifier = Modifier.weight(1f),
                accentBorder = counterBrightMode,
                accentText = counterBrightMode
            )
            ThinOutlinedButton(
                label = strings.counterMuteLabel,
                icon = if (voiceMuted) Icons.AutoMirrored.Outlined.VolumeOff else Icons.AutoMirrored.Outlined.VolumeUp,
                onClick = onToggleMute,
                modifier = Modifier.weight(1f),
                accentBorder = voiceMuted,
                accentText = voiceMuted
            )
        }

        // Cash Deposit Denomination Helper
        if (destination == ServiceDestination.BANK_DEPOSIT) {
            Surface(
                color = Color.Transparent,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.5.dp, palette.subtleBorder)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Cash Note Counter (Optional)",
                        color = palette.text,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = notes500,
                            onValueChange = { notes500 = it.filter { c -> c.isDigit() }.take(4) },
                            label = { Text("₹500 ×", fontSize = 18.sp) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = notes200,
                            onValueChange = { notes200 = it.filter { c -> c.isDigit() }.take(4) },
                            label = { Text("₹200 ×", fontSize = 18.sp) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = notes100,
                            onValueChange = { notes100 = it.filter { c -> c.isDigit() }.take(4) },
                            label = { Text("₹100 ×", fontSize = 18.sp) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    val total = (notes500.toLongOrNull() ?: 0L) * 500L +
                        (notes200.toLongOrNull() ?: 0L) * 200L +
                        (notes100.toLongOrNull() ?: 0L) * 100L
                    if (total > 0L) {
                        val rupees = IndianAmountFormatter.formatRupees(total)
                        val words = IndianAmountFormatter.toEnglishWords(total)
                        Text(
                            text = "Total: $rupees\n$words",
                            color = palette.readableAccentText,
                            fontSize = 20.sp,
                            lineHeight = 28.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        // Borrow Money: "Say Amount" + Digits/Words + Confirm + Purpose + Never Promise Approval
        if (destination == ServiceDestination.BANK_BORROW) {
            Text(
                text = strings.loanTypeTitle,
                color = palette.text,
                fontSize = 24.sp,
                fontWeight = FontWeight.SemiBold
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                strings.loanTypes.forEachIndexed { idx, loanName ->
                    val chosen = idx == selectedLoanTypeIndex
                    ThinOutlinedButton(
                        label = loanName,
                        icon = if (chosen) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                        onClick = { selectedLoanTypeIndex = idx },
                        modifier = Modifier.fillMaxWidth(),
                        accentBorder = chosen,
                        accentText = chosen
                    )
                }
            }

            ThinOutlinedButton(
                label = if (isListeningAmount) "Listening... Speak Amount" else "Say Amount",
                icon = Icons.Outlined.Mic,
                onClick = {
                    val hasMic = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                        PackageManager.PERMISSION_GRANTED
                    if (!hasMic) {
                        micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        return@ThinOutlinedButton
                    }
                    isListeningAmount = true
                    voiceSpeaker.startListening(
                        language = language,
                        onPartialResult = {},
                        onFinalResult = { spoken ->
                            isListeningAmount = false
                            val digits = spoken.filter { it.isDigit() }
                            if (digits.isNotBlank()) {
                                amountInput = digits.take(10)
                                amountConfirmed = false
                            }
                        },
                        onError = { isListeningAmount = false }
                    )
                },
                modifier = Modifier.fillMaxWidth(),
                accentBorder = true,
                accentText = true
            )

            OutlinedTextField(
                value = amountInput,
                onValueChange = { raw ->
                    amountInput = raw.filter { it.isDigit() }.take(10)
                    amountConfirmed = false
                },
                label = { Text(strings.amountInputLabel, fontSize = 20.sp) },
                textStyle = TextStyle(fontSize = 24.sp, color = palette.text),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            val parsed = IndianAmountFormatter.parseDigits(amountInput)
            if (parsed != null) {
                val rupees = IndianAmountFormatter.formatRupees(parsed)
                val words = IndianAmountFormatter.toEnglishWords(parsed)
                Surface(
                    color = Color.Transparent,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.5.dp, palette.accent)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(text = rupees, color = palette.text, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                        Text(
                            text = words,
                            color = palette.readableAccentText,
                            fontSize = 22.sp,
                            lineHeight = 30.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        ThinOutlinedButton(
                            label = strings.speakAmountWords,
                            icon = Icons.AutoMirrored.Outlined.VolumeUp,
                            onClick = { onSpeakText("$rupees. $words") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        ThinOutlinedButton(
                            label = if (amountConfirmed) "Amount Confirmed" else "Confirm Amount",
                            icon = Icons.Outlined.CheckCircle,
                            onClick = {
                                amountConfirmed = true
                                onSpeakText("Confirmed $rupees, $words. Please write your loan purpose.")
                            },
                            modifier = Modifier.fillMaxWidth(),
                            accentBorder = amountConfirmed,
                            accentText = amountConfirmed
                        )
                    }
                }
            }

            OutlinedTextField(
                value = loanPurpose,
                onValueChange = { loanPurpose = it },
                label = { Text("Purpose of Loan (e.g. Medical, Home repair)", fontSize = 20.sp) },
                textStyle = TextStyle(fontSize = 22.sp, color = palette.text),
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Bank Transfer: Account Number & IFSC Character-by-Character Confirmation
        if (destination == ServiceDestination.BANK_TRANSFER) {
            Text(
                text = strings.ifscCheckerTitle,
                color = palette.text,
                fontSize = 24.sp,
                fontWeight = FontWeight.SemiBold
            )
            OutlinedTextField(
                value = transferAccountInput,
                onValueChange = { raw ->
                    transferAccountInput = raw.filter { it.isDigit() }.take(18)
                    if (transferAccountInput.isNotBlank()) {
                        onCacheVolatileTransferAccount(transferAccountInput)
                    }
                },
                label = { Text("Beneficiary Account No. (RAM only)", fontSize = 20.sp) },
                textStyle = TextStyle(fontSize = 24.sp, color = palette.text),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            if (transferAccountInput.isNotBlank()) {
                val grouped = transferAccountInput.chunked(4).joinToString("  ")
                Text(
                    text = "Check digits: $grouped",
                    color = palette.readableAccentText,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold
                )
                ThinOutlinedButton(
                    label = "Read Account Number Digit by Digit",
                    icon = Icons.AutoMirrored.Outlined.VolumeUp,
                    onClick = { voiceSpeaker.speakLetterByLetter(transferAccountInput, language) },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            OutlinedTextField(
                value = ifscInput,
                onValueChange = { raw ->
                    ifscInput = raw.uppercase().filter { it.isLetterOrDigit() }.take(11)
                },
                label = { Text(strings.ifscInputLabel, fontSize = 20.sp) },
                textStyle = TextStyle(fontSize = 24.sp, color = palette.text),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            val validIfsc = SensitiveFieldPolicy.isValidIfsc(ifscInput)
            Text(
                text = if (validIfsc) strings.ifscValidText else strings.ifscInvalidText,
                color = if (validIfsc) palette.text else palette.readableAccentText,
                fontSize = 20.sp,
                lineHeight = 26.sp
            )
            if (ifscInput.isNotBlank()) {
                ThinOutlinedButton(
                    label = "Read IFSC Character by Character",
                    icon = Icons.AutoMirrored.Outlined.VolumeUp,
                    onClick = { voiceSpeaker.speakLetterByLetter(ifscInput, language) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Ownership Transfer: Buyer vs Seller Role Switch
        if (destination == ServiceDestination.CAR_OWNERSHIP_TRANSFER) {
            Text(
                text = strings.roleSelectorTitle,
                color = palette.text,
                fontSize = 24.sp,
                fontWeight = FontWeight.SemiBold
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ThinOutlinedButton(
                    label = strings.roleBuyer,
                    icon = if (isBuyerSelected) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                    onClick = { isBuyerSelected = true },
                    modifier = Modifier.weight(1f),
                    accentBorder = isBuyerSelected,
                    accentText = isBuyerSelected
                )
                ThinOutlinedButton(
                    label = strings.roleSeller,
                    icon = if (!isBuyerSelected) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                    onClick = { isBuyerSelected = false },
                    modifier = Modifier.weight(1f),
                    accentBorder = !isBuyerSelected,
                    accentText = !isBuyerSelected
                )
            }
            Surface(
                color = Color.Transparent,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.5.dp, palette.accent)
            ) {
                Text(
                    text = if (isBuyerSelected) strings.buyerChecklistExtra else strings.sellerChecklistExtra,
                    color = palette.text,
                    fontSize = 20.sp,
                    lineHeight = 28.sp,
                    modifier = Modifier.padding(14.dp)
                )
            }
        }

        // What to Carry Before Leaving Home
        Surface(
            color = Color.Transparent,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.5.dp, palette.interactiveBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = strings.documentsToCarryTitle,
                    color = palette.text,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold
                )
                guidance.documentsToCarry.forEachIndexed { idx, doc ->
                    Text(
                        text = "${idx + 1}. $doc",
                        color = palette.text,
                        fontSize = 20.sp,
                        lineHeight = 28.sp
                    )
                }
                ThinOutlinedButton(
                    label = strings.readChecklistAloud,
                    icon = Icons.AutoMirrored.Outlined.VolumeUp,
                    onClick = {
                        val fullSpoken = "${guidance.title}. ${strings.documentsToCarryTitle}: " +
                            guidance.documentsToCarry.joinToString(". ")
                        onSpeakText(fullSpoken)
                    },
                    modifier = Modifier.fillMaxWidth(),
                    accentBorder = true,
                    accentText = true
                )
            }
        }

        // Important Rules & Safety
        Surface(
            color = Color.Transparent,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.5.dp, palette.accent)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    androidx.compose.material3.Icon(
                        imageVector = Icons.Outlined.VerifiedUser,
                        contentDescription = null,
                        tint = palette.readableAccentText
                    )
                    Text(
                        text = strings.importantRulesTitle,
                        color = palette.readableAccentText,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                guidance.keyRulesAndWarnings.forEach { rule ->
                    Text(
                        text = "• $rule",
                        color = palette.text,
                        fontSize = 20.sp,
                        lineHeight = 28.sp
                    )
                }
            }
        }

        // Official Source & Last Checked Date
        Surface(
            color = Color.Transparent,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, palette.subtleBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    androidx.compose.material3.Icon(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = null,
                        tint = palette.readableAccentText
                    )
                    Text(
                        text = "${strings.officialSourcePrefix} ${guidance.officialSourceLabel} (${guidance.officialSourceUrl})",
                        color = palette.text,
                        fontSize = 20.sp,
                        lineHeight = 26.sp
                    )
                }
                Text(
                    text = "${strings.lastCheckedPrefix} ${guidance.lastCheckedDate}",
                    color = palette.readableAccentText,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}
