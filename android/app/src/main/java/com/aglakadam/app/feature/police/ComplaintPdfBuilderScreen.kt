package com.aglakadam.app.feature.police

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.StopCircle
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.aglakadam.app.core.data.local.LocalProfileEntity
import com.aglakadam.app.core.i18n.AppStrings
import com.aglakadam.app.core.model.AppLanguage
import com.aglakadam.app.core.network.BackendClient
import com.aglakadam.app.core.pdf.ComplaintPdfGenerator
import com.aglakadam.app.core.ui.components.ThinOutlinedButton
import com.aglakadam.app.core.ui.theme.LocalAglaKadamPalette
import com.aglakadam.app.core.voice.StageOneVoiceSpeaker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun ComplaintPdfBuilderScreen(
    language: AppLanguage,
    localProfile: LocalProfileEntity?,
    strings: AppStrings,
    aiConsentGranted: Boolean,
    backendClient: BackendClient,
    voiceSpeaker: StageOneVoiceSpeaker
) {
    val context = LocalContext.current
    val palette = LocalAglaKadamPalette.current
    val scope = rememberCoroutineScope()

    var stationName by remember { mutableStateOf("") }
    var applicantName by remember(localProfile) { mutableStateOf(localProfile?.fullName.orEmpty()) }
    var applicantAddress by remember(localProfile) { mutableStateOf(localProfile?.address.orEmpty()) }
    var incidentDate by remember { mutableStateOf("") }
    var incidentPlace by remember { mutableStateOf("") }
    var spokenWords by remember { mutableStateOf("") }
    var draftLetter by remember { mutableStateOf("") }
    var isListening by remember { mutableStateOf(false) }
    var savedFileName by remember { mutableStateOf<String?>(null) }
    var voiceStatus by remember { mutableStateOf<String?>(null) }

    val micPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (!granted) {
            voiceStatus = strings.cameraPermissionDeniedMsg
        }
    }

    fun buildVerbatimOfflineDraft(): String {
        val st = stationName.ifBlank { "[Police Station Name]" }
        val name = applicantName.ifBlank { "[Applicant Name]" }
        val addr = applicantAddress.ifBlank { "[Applicant Address]" }
        val dt = incidentDate.ifBlank { "[Date]" }
        val pl = incidentPlace.ifBlank { "[Place]" }
        return """
To,
The Station House Officer,
$st

Subject: Written Complaint / Application

Respected Sir/Madam,

I, $name, residing at $addr, submit the following facts in my own words:

Date: $dt
Place: $pl

Details:
${spokenWords.trim()}

Kindly receive this application and take necessary action as per law.

Yours faithfully,
$name
        """.trim()
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = strings.policeComplaint,
            color = palette.text,
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.semantics { heading() }
        )
        Text(
            text = "Only your exact words are used — we never invent facts. Saving a PDF does not submit it to police.",
            color = palette.readableAccentText,
            fontSize = 20.sp,
            lineHeight = 26.sp
        )

        OutlinedTextField(
            value = stationName,
            onValueChange = { stationName = it },
            label = { Text("Police Station Name", fontSize = 20.sp) },
            textStyle = TextStyle(fontSize = 22.sp, color = palette.text),
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = applicantName,
            onValueChange = { applicantName = it },
            label = { Text("Your Full Name", fontSize = 20.sp) },
            textStyle = TextStyle(fontSize = 22.sp, color = palette.text),
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = applicantAddress,
            onValueChange = { applicantAddress = it },
            label = { Text("Your Address", fontSize = 20.sp) },
            textStyle = TextStyle(fontSize = 22.sp, color = palette.text),
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = incidentDate,
            onValueChange = { incidentDate = it },
            label = { Text("Date & Time of Incident", fontSize = 20.sp) },
            textStyle = TextStyle(fontSize = 22.sp, color = palette.text),
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = incidentPlace,
            onValueChange = { incidentPlace = it },
            label = { Text("Place of Incident", fontSize = 20.sp) },
            textStyle = TextStyle(fontSize = 22.sp, color = palette.text),
            modifier = Modifier.fillMaxWidth()
        )

        ThinOutlinedButton(
            label = if (isListening) "Listening... Tap to Stop" else "Speak Your Complaint",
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
                voiceStatus = null
                isListening = true
                voiceSpeaker.startListening(
                    language = language,
                    onPartialResult = { partial ->
                        if (partial.isNotBlank()) spokenWords = partial
                    },
                    onFinalResult = { spoken ->
                        isListening = false
                        spokenWords = if (spokenWords.isBlank()) spoken else "$spokenWords $spoken"
                    },
                    onError = { err ->
                        isListening = false
                        voiceStatus = err.message
                    }
                )
            },
            modifier = Modifier.fillMaxWidth(),
            accentBorder = true,
            accentText = true
        )

        voiceStatus?.let { msg ->
            Text(text = msg, color = palette.readableAccentText, fontSize = 20.sp)
        }

        OutlinedTextField(
            value = spokenWords,
            onValueChange = { spokenWords = it },
            label = { Text("What Happened (Your Exact Words)", fontSize = 20.sp) },
            textStyle = TextStyle(fontSize = 22.sp, color = palette.text),
            minLines = 4,
            modifier = Modifier.fillMaxWidth()
        )

        if (spokenWords.isNotBlank()) {
            ThinOutlinedButton(
                label = "Prepare Draft From My Words",
                icon = Icons.Outlined.CheckCircle,
                onClick = {
                    if (!aiConsentGranted) {
                        draftLetter = buildVerbatimOfflineDraft()
                        voiceSpeaker.speak(draftLetter, language)
                    } else {
                        scope.launch(Dispatchers.IO) {
                            val res = backendClient.organizeComplaintSync(
                                languageCode = language.code,
                                stationName = stationName,
                                applicantName = applicantName,
                                applicantAddress = applicantAddress,
                                incidentDate = incidentDate,
                                incidentPlace = incidentPlace,
                                userSpokenWords = spokenWords
                            )
                            val finalText = res.getOrNull()?.draftText?.takeIf { it.isNotBlank() }
                                ?: buildVerbatimOfflineDraft()
                            withContext(Dispatchers.Main) {
                                draftLetter = finalText
                                voiceSpeaker.speak(finalText, language)
                            }
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                accentBorder = true,
                accentText = true
            )
        }

        if (draftLetter.isNotBlank()) {
            Surface(
                color = Color.Transparent,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.5.dp, palette.interactiveBorder)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = draftLetter,
                        color = palette.text,
                        fontSize = 20.sp,
                        lineHeight = 28.sp
                    )
                    ThinOutlinedButton(
                        label = "Read Draft Back Aloud",
                        icon = Icons.AutoMirrored.Outlined.VolumeUp,
                        onClick = { voiceSpeaker.speak(draftLetter, language) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    ThinOutlinedButton(
                        label = "Save & Share Complaint PDF",
                        icon = Icons.Outlined.PictureAsPdf,
                        onClick = {
                            val file = ComplaintPdfGenerator.generateComplaintPdf(
                                context = context,
                                title = "Written Complaint Draft",
                                bodyText = draftLetter,
                                disclaimerText = strings.notOfficialBanner
                            )
                            savedFileName = file.name
                            val uri = FileProvider.getUriForFile(
                                context,
                                "${context.packageName}.fileprovider",
                                file
                            )
                            val share = Intent(Intent.ACTION_SEND).apply {
                                type = "application/pdf"
                                putExtra(Intent.EXTRA_STREAM, uri)
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            context.startActivity(Intent.createChooser(share, "Save / Print Complaint PDF"))
                        },
                        modifier = Modifier.fillMaxWidth(),
                        accentBorder = true,
                        accentText = true
                    )
                }
            }
        }

        savedFileName?.let { fname ->
            Text(
                text = "Saved PDF: $fname",
                color = palette.readableAccentText,
                fontSize = 20.sp
            )
        }
    }
}
