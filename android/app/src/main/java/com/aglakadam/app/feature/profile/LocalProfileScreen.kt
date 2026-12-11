package com.aglakadam.app.feature.profile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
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
import com.aglakadam.app.core.data.local.LocalProfileEntity
import com.aglakadam.app.core.i18n.AppStrings
import com.aglakadam.app.core.ui.components.ThinOutlinedButton
import com.aglakadam.app.core.ui.theme.LocalAglaKadamPalette

@Composable
fun LocalProfileScreen(
    profile: LocalProfileEntity?,
    defaultState: String,
    strings: AppStrings,
    onSaveProfile: (
        fullName: String,
        guardianName: String,
        dob: String,
        address: String,
        pinCode: String,
        homeState: String
    ) -> Unit,
    onClearProfile: () -> Unit,
    onSpeakDetails: (String) -> Unit
) {
    val palette = LocalAglaKadamPalette.current

    var fullName by remember(profile) { mutableStateOf(profile?.fullName.orEmpty()) }
    var guardianName by remember(profile) { mutableStateOf(profile?.guardianName.orEmpty()) }
    var dob by remember(profile) { mutableStateOf(profile?.dateOfBirth.orEmpty()) }
    var address by remember(profile) { mutableStateOf(profile?.address.orEmpty()) }
    var pinCode by remember(profile) { mutableStateOf(profile?.pinCode.orEmpty()) }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = strings.localProfileTitle,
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
            Text(
                text = strings.localProfilePrivacyNote,
                color = palette.readableAccentText,
                fontSize = 20.sp,
                lineHeight = 26.sp,
                modifier = Modifier.padding(14.dp)
            )
        }

        OutlinedTextField(
            value = fullName,
            onValueChange = { fullName = it },
            label = { Text(strings.fullNameLabel, fontSize = 20.sp) },
            textStyle = TextStyle(fontSize = 22.sp, color = palette.text),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = guardianName,
            onValueChange = { guardianName = it },
            label = { Text(strings.guardianNameLabel, fontSize = 20.sp) },
            textStyle = TextStyle(fontSize = 22.sp, color = palette.text),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = dob,
            onValueChange = { dob = it },
            label = { Text(strings.dobLabel, fontSize = 20.sp) },
            textStyle = TextStyle(fontSize = 22.sp, color = palette.text),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = address,
            onValueChange = { address = it },
            label = { Text(strings.addressLabel, fontSize = 20.sp) },
            textStyle = TextStyle(fontSize = 22.sp, color = palette.text),
            minLines = 2,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = pinCode,
            onValueChange = { pinCode = it.filter { ch -> ch.isDigit() }.take(6) },
            label = { Text(strings.pinCodeLabel, fontSize = 20.sp) },
            textStyle = TextStyle(fontSize = 22.sp, color = palette.text),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        ThinOutlinedButton(
            label = strings.saveProfileButton,
            icon = Icons.Outlined.CheckCircle,
            onClick = {
                onSaveProfile(fullName, guardianName, dob, address, pinCode, defaultState)
            },
            modifier = Modifier.fillMaxWidth(),
            accentBorder = true,
            accentText = true
        )

        ThinOutlinedButton(
            label = strings.speakMyDetailsButton,
            icon = Icons.AutoMirrored.Outlined.VolumeUp,
            onClick = {
                val summary = listOf(fullName, guardianName, dob, address, pinCode)
                    .filter { it.isNotBlank() }
                    .joinToString(". ")
                if (summary.isNotBlank()) onSpeakDetails(summary)
            },
            modifier = Modifier.fillMaxWidth()
        )

        ThinOutlinedButton(
            label = strings.clearProfileButton,
            icon = Icons.Outlined.DeleteOutline,
            onClick = {
                fullName = ""
                guardianName = ""
                dob = ""
                address = ""
                pinCode = ""
                onClearProfile()
            },
            modifier = Modifier.fillMaxWidth()
        )
    }
}
