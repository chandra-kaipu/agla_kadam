package com.aglakadam.app.feature.car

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
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aglakadam.app.core.data.catalog.ServiceChecklistCatalog
import com.aglakadam.app.core.i18n.AppStrings
import com.aglakadam.app.core.model.AppLanguage
import com.aglakadam.app.core.model.ServiceDestination
import com.aglakadam.app.core.ui.components.ThinOutlinedButton
import com.aglakadam.app.core.ui.theme.LocalAglaKadamPalette
import java.time.Year

@Composable
fun DlRenewalExpiryScreen(
    language: AppLanguage,
    selectedState: String,
    strings: AppStrings,
    onSpeakText: (String) -> Unit,
    onOpenScanner: () -> Unit
) {
    val palette = LocalAglaKadamPalette.current
    val currentYear = Year.now().value
    var expiryYearInput by remember { mutableStateOf(currentYear.toString()) }
    var ageFortyOrAbove by remember { mutableStateOf(true) }

    val parsedYear = expiryYearInput.toIntOrNull()
    val yearsExpired = parsedYear?.let { currentYear - it }

    val statusText = when {
        parsedYear == null || parsedYear !in 1970..2060 ->
            "Enter the 4-digit expiry year printed on your Driving License (e.g. $currentYear)."
        yearsExpired!! < 0 ->
            "Your license is still active (expires in $parsedYear). You can apply for renewal up to 1 year before expiry."
        yearsExpired <= 1 ->
            "Within 1 year of expiry: Standard Form 2 renewal applies — normally no driving re-test is required."
        yearsExpired <= 5 ->
            "Expired $yearsExpired years ago (1–5 years): Renewal requires Form 2 + late penalty; check your state RTO if a driving re-test is required."
        else ->
            "Expired more than 5 years ago: Under Central Motor Vehicles rules, you must apply for a fresh Learner License and Driving Test."
    }

    val medicalRule = if (ageFortyOrAbove) {
        "Age 40+: Form 1A Medical Certificate signed by a registered doctor is MANDATORY."
    } else {
        "Under 40: Form 1 physical fitness self-declaration is normally sufficient (unless medical condition applies)."
    }

    val guidance = remember(language, selectedState) {
        ServiceChecklistCatalog.getGuidance(ServiceDestination.CAR_DL_RENEWAL, language, selectedState)
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = guidance.title,
            color = palette.text,
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.semantics { heading() }
        )

        OutlinedTextField(
            value = expiryYearInput,
            onValueChange = { expiryYearInput = it.filter { ch -> ch.isDigit() }.take(4) },
            label = { Text("DL Expiry Year (YYYY)", fontSize = 20.sp) },
            textStyle = TextStyle(fontSize = 24.sp, color = palette.text),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ThinOutlinedButton(
                label = "Age 40+",
                icon = if (ageFortyOrAbove) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                onClick = { ageFortyOrAbove = true },
                modifier = Modifier.weight(1f),
                accentBorder = ageFortyOrAbove,
                accentText = ageFortyOrAbove
            )
            ThinOutlinedButton(
                label = "Under 40",
                icon = if (!ageFortyOrAbove) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                onClick = { ageFortyOrAbove = false },
                modifier = Modifier.weight(1f),
                accentBorder = !ageFortyOrAbove,
                accentText = !ageFortyOrAbove
            )
        }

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
                Text(text = statusText, color = palette.text, fontSize = 20.sp, lineHeight = 28.sp)
                Text(
                    text = medicalRule,
                    color = palette.readableAccentText,
                    fontSize = 20.sp,
                    lineHeight = 28.sp,
                    fontWeight = FontWeight.SemiBold
                )
                ThinOutlinedButton(
                    label = strings.repeat,
                    icon = Icons.AutoMirrored.Outlined.VolumeUp,
                    onClick = { onSpeakText("$statusText $medicalRule") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        ThinOutlinedButton(
            label = strings.scanBlankFormButton,
            icon = Icons.Outlined.DocumentScanner,
            onClick = onOpenScanner,
            modifier = Modifier.fillMaxWidth(),
            accentBorder = true,
            accentText = true
        )
    }
}
