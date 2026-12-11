package com.aglakadam.app.feature.setup

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.StopCircle
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aglakadam.app.core.data.catalog.IndianStates
import com.aglakadam.app.core.i18n.AppStrings
import com.aglakadam.app.core.model.AppLanguage
import com.aglakadam.app.core.preferences.UserPreferencesState
import com.aglakadam.app.core.ui.components.ThinOutlinedButton
import com.aglakadam.app.core.ui.theme.LocalAglaKadamPalette

@Composable
fun SetupScreen(
    prefs: UserPreferencesState,
    strings: AppStrings,
    onLanguageSelect: (AppLanguage) -> Unit,
    onListenTutorial: () -> Unit,
    onStopVoice: () -> Unit,
    onContinue: (camera: Boolean, mic: Boolean, ai: Boolean, selectedState: String) -> Unit
) {
    val palette = LocalAglaKadamPalette.current
    var cameraConsent by remember(prefs.cameraConsentGranted) { mutableStateOf(prefs.cameraConsentGranted) }
    var micConsent by remember(prefs.micConsentGranted) { mutableStateOf(prefs.micConsentGranted) }
    var aiConsent by remember(prefs.aiConsentGranted) { mutableStateOf(prefs.aiConsentGranted) }
    var selectedState by remember(prefs.selectedState) { mutableStateOf(prefs.selectedState) }
    var stateMenuOpen by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = strings.chooseLanguageTitle,
            color = palette.text,
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.semantics { heading() }
        )
        Text(
            text = strings.chooseLanguageSubtitle,
            color = palette.text,
            fontSize = 20.sp,
            lineHeight = 28.sp
        )

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            AppLanguage.entries.forEach { lang ->
                val selected = lang == prefs.language
                ThinOutlinedButton(
                    label = "${lang.nativeLabel} (${lang.englishLabel})",
                    icon = if (selected) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                    onClick = { onLanguageSelect(lang) },
                    modifier = Modifier.fillMaxWidth(),
                    accentBorder = selected,
                    accentText = selected
                )
            }
        }

        // Optional State selector (helps tailor RTO & Police info with zero login)
        Text(
            text = strings.stateOptionalTitle,
            color = palette.text,
            fontSize = 22.sp,
            fontWeight = FontWeight.SemiBold
        )
        Box(modifier = Modifier.fillMaxWidth()) {
            ThinOutlinedButton(
                label = selectedState.ifBlank { strings.stateNotSelected },
                icon = Icons.Outlined.ArrowDropDown,
                onClick = { stateMenuOpen = true },
                modifier = Modifier.fillMaxWidth()
            )
            DropdownMenu(
                expanded = stateMenuOpen,
                onDismissRequest = { stateMenuOpen = false }
            ) {
                DropdownMenuItem(
                    text = { Text(strings.stateNotSelected, fontSize = 20.sp) },
                    onClick = {
                        selectedState = ""
                        stateMenuOpen = false
                    }
                )
                IndianStates.allStatesAndUTs.forEach { st ->
                    DropdownMenuItem(
                        text = { Text(st, fontSize = 20.sp) },
                        onClick = {
                            selectedState = st
                            stateMenuOpen = false
                        }
                    )
                }
            }
        }

        Surface(
            color = Color.Transparent,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.5.dp, palette.subtleBorder)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = strings.tutorialTitle,
                    color = palette.text,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = strings.tutorialBody,
                    color = palette.text,
                    fontSize = 20.sp,
                    lineHeight = 28.sp
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ThinOutlinedButton(
                        label = strings.listenTutorial,
                        icon = Icons.AutoMirrored.Outlined.VolumeUp,
                        onClick = onListenTutorial,
                        modifier = Modifier.weight(1f),
                        accentBorder = true,
                        accentText = true
                    )
                    ThinOutlinedButton(
                        label = strings.stopVoice,
                        icon = Icons.Outlined.StopCircle,
                        onClick = onStopVoice,
                        modifier = Modifier.weight(0.8f)
                    )
                }
            }
        }

        Text(
            text = strings.consentSectionTitle,
            color = palette.text,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.semantics { heading() }
        )

        ConsentCheckRow(
            label = strings.cameraConsentLabel,
            checked = cameraConsent,
            onToggle = { cameraConsent = !cameraConsent }
        )
        ConsentCheckRow(
            label = strings.micConsentLabel,
            checked = micConsent,
            onToggle = { micConsent = !micConsent }
        )
        ConsentCheckRow(
            label = strings.aiConsentLabel,
            checked = aiConsent,
            onToggle = { aiConsent = !aiConsent }
        )

        Text(
            text = strings.offlineModeNote,
            color = palette.readableAccentText,
            fontSize = 20.sp,
            lineHeight = 26.sp
        )

        ThinOutlinedButton(
            label = strings.continueButton,
            icon = Icons.Outlined.CheckCircle,
            onClick = { onContinue(cameraConsent, micConsent, aiConsent, selectedState) },
            modifier = Modifier.fillMaxWidth(),
            accentBorder = true,
            accentText = true
        )
    }
}

@Composable
private fun ConsentCheckRow(
    label: String,
    checked: Boolean,
    onToggle: () -> Unit
) {
    ThinOutlinedButton(
        label = label,
        icon = if (checked) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
        onClick = onToggle,
        modifier = Modifier.fillMaxWidth(),
        accentBorder = checked,
        accentText = checked
    )
}
