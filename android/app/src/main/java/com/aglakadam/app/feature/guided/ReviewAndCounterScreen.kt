package com.aglakadam.app.feature.guided

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aglakadam.app.core.data.catalog.ServiceChecklistCatalog
import com.aglakadam.app.core.i18n.AppStrings
import com.aglakadam.app.core.model.AppLanguage
import com.aglakadam.app.core.model.FormAnalysisResponse
import com.aglakadam.app.core.model.ServiceDestination
import com.aglakadam.app.core.safety.SensitiveFieldPolicy
import com.aglakadam.app.core.ui.components.ThinOutlinedButton
import com.aglakadam.app.core.ui.theme.LocalAglaKadamPalette

@Composable
fun ReviewAndCounterScreen(
    destination: ServiceDestination,
    analysis: FormAnalysisResponse,
    answersByFieldId: Map<String, String>,
    language: AppLanguage,
    selectedState: String,
    strings: AppStrings,
    onSpeakSummary: (String) -> Unit,
    onFinishHome: () -> Unit
) {
    val palette = LocalAglaKadamPalette.current
    val guidance = remember(destination, language, selectedState) {
        ServiceChecklistCatalog.getGuidance(destination, language, selectedState)
    }

    val counterDirection = when (destination) {
        ServiceDestination.BANK_DEPOSIT -> "Take this filled slip + cash/cheque + Passbook to the Cash / Deposit Counter and keep the stamped counterfoil."
        ServiceDestination.BANK_BORROW -> "Take this form + Passbook + ID proof to the Loans / Advances Desk. Only the bank officer can confirm approval and interest terms."
        ServiceDestination.BANK_TRANSFER -> "Take this NEFT/RTGS slip + cheque/passbook to the Remittance / Transfer Counter."
        ServiceDestination.BANK_CAMERA -> "Show this form + your passbook/ID to the Bank Customer Help Desk."
        ServiceDestination.CAR_LEARNER_LICENSE -> "Submit Form 2 + Form 1/1A (40+ medical) at the RTO Learner License Counter or upload on sarathi.parivahan.gov.in."
        ServiceDestination.CAR_DL_RENEWAL -> "Submit Form 2 + old DL + Form 1A (40+ medical) at the RTO DL Renewal Counter."
        ServiceDestination.CAR_OWNERSHIP_TRANSFER -> "Submit Form 29 (2 copies) + Form 30 + RC + Insurance + PUC at the RTO Vehicle Transfer Counter."
        ServiceDestination.POLICE_LOST_ITEM -> "Submit at the Police Station Duty Officer / Lost Article Desk or your State Citizen Portal and collect your acknowledgment."
        ServiceDestination.POLICE_WRITTEN_COMPLAINT -> "Submit 2 copies to the Station House Officer (SHO) / Duty Officer and ask for a stamped receiving copy."
    }

    val signatureFields = analysis.fields.filter { it.inputKind == "signature" }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "Final Review, Documents & Counter",
            color = palette.text,
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.semantics { heading() }
        )

        ThinOutlinedButton(
            label = "Read Full Review Aloud",
            icon = Icons.AutoMirrored.Outlined.VolumeUp,
            onClick = {
                val msg = buildString {
                    append("${analysis.formName} complete. ")
                    append("Signature place: ${signatureFields.firstOrNull()?.fieldName ?: "bottom of form"}. ")
                    append("Counter step: $counterDirection")
                }
                onSpeakSummary(msg)
            },
            modifier = Modifier.fillMaxWidth(),
            accentBorder = true,
            accentText = true
        )

        // Box-by-box review with sensitive values masked
        analysis.fields.forEachIndexed { idx, field ->
            val rawAnswer = answersByFieldId[field.fieldId].orEmpty()
            val displayAnswer = when {
                rawAnswer.isBlank() -> "[Check on paper]"
                SensitiveFieldPolicy.classifyFieldLabel(field.fieldName) ==
                    SensitiveFieldPolicy.Classification.VOLATILE_RAM_ONLY ->
                    SensitiveFieldPolicy.maskValueForDisplay(rawAnswer)
                else -> rawAnswer
            }

            Surface(
                color = Color.Transparent,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, palette.subtleBorder)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Box ${idx + 1}: ${field.fieldName}",
                        color = palette.readableAccentText,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = displayAnswer,
                        color = palette.text,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        // Signature place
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
                    text = "Where to Sign",
                    color = palette.readableAccentText,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = signatureFields.firstOrNull()?.instruction
                        ?: "Sign or place thumb impression in the applicant signature box at the counter.",
                    color = palette.text,
                    fontSize = 20.sp,
                    lineHeight = 28.sp
                )
            }
        }

        // Counter guidance
        Surface(
            color = Color.Transparent,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.5.dp, palette.interactiveBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Which Counter to Visit",
                    color = palette.text,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = counterDirection,
                    color = palette.text,
                    fontSize = 20.sp,
                    lineHeight = 28.sp
                )
            }
        }

        // Documents to attach
        Surface(
            color = Color.Transparent,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, palette.subtleBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = strings.documentsToCarryTitle,
                    color = palette.text,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold
                )
                guidance.documentsToCarry.forEachIndexed { idx, doc ->
                    Text(
                        text = "${idx + 1}. $doc",
                        color = palette.text,
                        fontSize = 20.sp,
                        lineHeight = 26.sp
                    )
                }
            }
        }

        ThinOutlinedButton(
            label = "Done — Back to Home",
            icon = Icons.Outlined.Home,
            onClick = onFinishHome,
            modifier = Modifier.fillMaxWidth(),
            accentBorder = true,
            accentText = true
        )
    }
}
