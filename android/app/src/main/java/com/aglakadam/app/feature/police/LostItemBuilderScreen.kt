package com.aglakadam.app.feature.police

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.aglakadam.app.core.i18n.AppStrings
import com.aglakadam.app.core.pdf.ComplaintPdfGenerator
import com.aglakadam.app.core.ui.components.ThinOutlinedButton
import com.aglakadam.app.core.ui.theme.LocalAglaKadamPalette

@Composable
fun LostItemBuilderScreen(
    strings: AppStrings,
    onSpeakText: (String) -> Unit
) {
    val context = LocalContext.current
    val palette = LocalAglaKadamPalette.current

    val itemKinds = listOf("Mobile Phone (need IMEI)", "Documents / ID Cards", "Wallet / Keys / Bag")
    var selectedKind by remember { mutableIntStateOf(0) }
    var itemDetails by remember { mutableStateOf("") }
    var lostPlace by remember { mutableStateOf("") }
    var lostDateTime by remember { mutableStateOf("") }
    var savedPath by remember { mutableStateOf<String?>(null) }

    val certificateExplainer =
        "How police issue Lost Item Certificates: For non-theft loss, most state police issue a digital Lost Article Report via their State Citizen Portal (or GD entry at your local station). It is NOT an FIR, and is accepted for duplicate SIM, RC, or document replacement. If stolen, tell the duty officer or call 112."

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = strings.policeLostItem,
            color = palette.text,
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.semantics { heading() }
        )

        Surface(
            color = Color.Transparent,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.5.dp, palette.accent)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = certificateExplainer,
                    color = palette.text,
                    fontSize = 20.sp,
                    lineHeight = 28.sp
                )
                ThinOutlinedButton(
                    label = "Hear Certificate Steps",
                    icon = Icons.AutoMirrored.Outlined.VolumeUp,
                    onClick = { onSpeakText(certificateExplainer) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        itemKinds.forEachIndexed { idx, label ->
            ThinOutlinedButton(
                label = label,
                icon = if (selectedKind == idx) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                onClick = { selectedKind = idx },
                modifier = Modifier.fillMaxWidth(),
                accentBorder = selectedKind == idx,
                accentText = selectedKind == idx
            )
        }

        OutlinedTextField(
            value = itemDetails,
            onValueChange = { itemDetails = it },
            label = {
                Text(
                    text = if (selectedKind == 0) "Phone Model, Color & IMEI (from box/bill)" else "Item Description",
                    fontSize = 20.sp
                )
            },
            textStyle = TextStyle(fontSize = 22.sp, color = palette.text),
            minLines = 2,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = lostPlace,
            onValueChange = { lostPlace = it },
            label = { Text("Where it was lost", fontSize = 20.sp) },
            textStyle = TextStyle(fontSize = 22.sp, color = palette.text),
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = lostDateTime,
            onValueChange = { lostDateTime = it },
            label = { Text("Date & approximate time", fontSize = 20.sp) },
            textStyle = TextStyle(fontSize = 22.sp, color = palette.text),
            modifier = Modifier.fillMaxWidth()
        )

        val summary = buildString {
            appendLine("LOST ITEM REPORT SUMMARY (FOR POLICE PORTAL / DESK)")
            appendLine("Category: ${itemKinds[selectedKind]}")
            appendLine("Details: ${itemDetails.ifBlank { "[To be added]" }}")
            appendLine("Place Lost: ${lostPlace.ifBlank { "[To be added]" }}")
            appendLine("Date & Time: ${lostDateTime.ifBlank { "[To be added]" }}")
        }

        ThinOutlinedButton(
            label = "Read Summary Aloud",
            icon = Icons.AutoMirrored.Outlined.VolumeUp,
            onClick = { onSpeakText(summary) },
            modifier = Modifier.fillMaxWidth()
        )

        ThinOutlinedButton(
            label = "Save Lost Report PDF",
            icon = Icons.Outlined.PictureAsPdf,
            onClick = {
                val file = ComplaintPdfGenerator.generateComplaintPdf(
                    context = context,
                    title = "Lost Item Article Summary",
                    bodyText = summary,
                    disclaimerText = strings.notOfficialBanner
                )
                savedPath = file.name
                val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                val share = Intent(Intent.ACTION_SEND).apply {
                    type = "application/pdf"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(share, "Save / Print Lost Report PDF"))
            },
            modifier = Modifier.fillMaxWidth(),
            accentBorder = true,
            accentText = true
        )

        savedPath?.let { name ->
            Text(
                text = "Saved PDF: $name",
                color = palette.readableAccentText,
                fontSize = 20.sp
            )
        }
    }
}
