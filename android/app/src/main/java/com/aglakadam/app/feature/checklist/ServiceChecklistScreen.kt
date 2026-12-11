package com.aglakadam.app.feature.checklist

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.automirrored.outlined.VolumeOff
import androidx.compose.material.icons.outlined.BrightnessHigh
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aglakadam.app.core.data.catalog.ServiceChecklistCatalog
import com.aglakadam.app.core.format.IndianAmountFormatter
import com.aglakadam.app.core.i18n.AppStrings
import com.aglakadam.app.core.model.AppLanguage
import com.aglakadam.app.core.model.ServiceDestination
import com.aglakadam.app.core.safety.SensitiveFieldPolicy
import com.aglakadam.app.core.ui.components.ThinOutlinedButton
import com.aglakadam.app.core.ui.theme.LocalAglaKadamPalette

@Composable
fun ServiceChecklistScreen(
    destination: ServiceDestination,
    language: AppLanguage,
    selectedState: String,
    strings: AppStrings,
    counterBrightMode: Boolean,
    voiceMuted: Boolean,
    onToggleBrightMode: () -> Unit,
    onToggleMute: () -> Unit,
    onOpenScanner: (defaultFormName: String) -> Unit,
    onSpeakText: (String) -> Unit
) {
    val palette = LocalAglaKadamPalette.current
    val guidance = remember(destination, language, selectedState) {
        ServiceChecklistCatalog.getGuidance(destination, language, selectedState)
    }

    var selectedLoanTypeIndex by remember { mutableStateOf(0) }
    var amountInput by remember { mutableStateOf("150000") }
    var ifscInput by remember { mutableStateOf("SBIN0001234") }
    var isBuyerSelected by remember { mutableStateOf(true) }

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

        ThinOutlinedButton(
            label = strings.scanBlankFormButton,
            icon = Icons.Outlined.DocumentScanner,
            onClick = { onOpenScanner(guidance.title) },
            modifier = Modifier.fillMaxWidth(),
            accentBorder = true,
            accentText = true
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

        // Borrow Money: Loan Type + Indian Rupee-to-Words Converter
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

            OutlinedTextField(
                value = amountInput,
                onValueChange = { raw -> amountInput = raw.filter { it.isDigit() }.take(10) },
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
                        Text(
                            text = rupees,
                            color = palette.text,
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Bold
                        )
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
                            modifier = Modifier.fillMaxWidth(),
                            accentBorder = true,
                            accentText = true
                        )
                    }
                }
            }
        }

        // Bank Transfer: Interactive IFSC Format Checker
        if (destination == ServiceDestination.BANK_TRANSFER) {
            Text(
                text = strings.ifscCheckerTitle,
                color = palette.text,
                fontSize = 24.sp,
                fontWeight = FontWeight.SemiBold
            )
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
                Text(
                    text = guidance.upcomingStageNote,
                    color = palette.text,
                    fontSize = 20.sp,
                    lineHeight = 26.sp
                )
            }
        }
    }
}
