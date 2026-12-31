package com.aglakadam.app.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.VolumeOff
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.BrightnessAuto
import androidx.compose.material.icons.outlined.BrightnessHigh
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aglakadam.app.core.data.catalog.IndianStates
import com.aglakadam.app.core.i18n.AppStrings
import com.aglakadam.app.core.model.AppLanguage
import com.aglakadam.app.core.model.ThemeMode
import com.aglakadam.app.core.preferences.UserPreferencesState
import com.aglakadam.app.core.ui.components.ThinOutlinedButton
import com.aglakadam.app.core.ui.theme.LocalAglaKadamPalette

@Composable
fun SettingsScreen(
    prefs: UserPreferencesState,
    strings: AppStrings,
    counterBrightMode: Boolean,
    voiceMuted: Boolean,
    backendStatus: String?,
    onLanguageSelect: (AppLanguage) -> Unit,
    onThemeSelect: (ThemeMode) -> Unit,
    onStateSelect: (String) -> Unit,
    onConsentChange: (camera: Boolean, mic: Boolean, ai: Boolean) -> Unit,
    onToggleBrightMode: () -> Unit,
    onToggleMute: () -> Unit,
    onTestBackend: () -> Unit,
    onConfirmDeleteAll: () -> Unit
) {
    val palette = LocalAglaKadamPalette.current
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var stateMenuOpen by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = strings.settings,
            color = palette.text,
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.semantics { heading() }
        )

        Text(
            text = strings.themeLabel,
            color = palette.text,
            fontSize = 24.sp,
            fontWeight = FontWeight.SemiBold
        )
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ThinOutlinedButton(
                label = strings.themeSystem,
                icon = Icons.Outlined.BrightnessAuto,
                onClick = { onThemeSelect(ThemeMode.SYSTEM) },
                modifier = Modifier.fillMaxWidth(),
                accentBorder = prefs.themeMode == ThemeMode.SYSTEM,
                accentText = prefs.themeMode == ThemeMode.SYSTEM
            )
            ThinOutlinedButton(
                label = strings.themeLight,
                icon = Icons.Outlined.LightMode,
                onClick = { onThemeSelect(ThemeMode.LIGHT) },
                modifier = Modifier.fillMaxWidth(),
                accentBorder = prefs.themeMode == ThemeMode.LIGHT,
                accentText = prefs.themeMode == ThemeMode.LIGHT
            )
            ThinOutlinedButton(
                label = strings.themeNight,
                icon = Icons.Outlined.DarkMode,
                onClick = { onThemeSelect(ThemeMode.NIGHT) },
                modifier = Modifier.fillMaxWidth(),
                accentBorder = prefs.themeMode == ThemeMode.NIGHT,
                accentText = prefs.themeMode == ThemeMode.NIGHT
            )
        }

        Text(
            text = strings.counterModeTitle,
            color = palette.text,
            fontSize = 24.sp,
            fontWeight = FontWeight.SemiBold
        )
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

        Text(
            text = strings.chooseLanguageTitle,
            color = palette.text,
            fontSize = 24.sp,
            fontWeight = FontWeight.SemiBold
        )
        AppLanguage.entries.forEach { lang ->
            val selected = prefs.language == lang
            ThinOutlinedButton(
                label = "${lang.nativeLabel} (${lang.englishLabel})",
                icon = if (selected) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                onClick = { onLanguageSelect(lang) },
                modifier = Modifier.fillMaxWidth(),
                accentBorder = selected,
                accentText = selected
            )
        }

        Text(
            text = strings.stateOptionalTitle,
            color = palette.text,
            fontSize = 22.sp,
            fontWeight = FontWeight.SemiBold
        )
        Box(modifier = Modifier.fillMaxWidth()) {
            ThinOutlinedButton(
                label = prefs.selectedState.ifBlank { strings.stateNotSelected },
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
                        onStateSelect("")
                        stateMenuOpen = false
                    }
                )
                IndianStates.allStatesAndUTs.forEach { st ->
                    DropdownMenuItem(
                        text = { Text(st, fontSize = 20.sp) },
                        onClick = {
                            onStateSelect(st)
                            stateMenuOpen = false
                        }
                    )
                }
            }
        }

        Text(
            text = strings.consentSectionTitle,
            color = palette.text,
            fontSize = 24.sp,
            fontWeight = FontWeight.SemiBold
        )
        ThinOutlinedButton(
            label = strings.cameraConsentLabel,
            icon = if (prefs.cameraConsentGranted) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
            onClick = {
                onConsentChange(!prefs.cameraConsentGranted, prefs.micConsentGranted, prefs.aiConsentGranted)
            },
            modifier = Modifier.fillMaxWidth(),
            accentBorder = prefs.cameraConsentGranted,
            accentText = prefs.cameraConsentGranted
        )
        ThinOutlinedButton(
            label = strings.micConsentLabel,
            icon = if (prefs.micConsentGranted) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
            onClick = {
                onConsentChange(prefs.cameraConsentGranted, !prefs.micConsentGranted, prefs.aiConsentGranted)
            },
            modifier = Modifier.fillMaxWidth(),
            accentBorder = prefs.micConsentGranted,
            accentText = prefs.micConsentGranted
        )
        ThinOutlinedButton(
            label = strings.aiConsentLabel,
            icon = if (prefs.aiConsentGranted) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
            onClick = {
                onConsentChange(prefs.cameraConsentGranted, prefs.micConsentGranted, !prefs.aiConsentGranted)
            },
            modifier = Modifier.fillMaxWidth(),
            accentBorder = prefs.aiConsentGranted,
            accentText = prefs.aiConsentGranted
        )

        ThinOutlinedButton(
            label = strings.checkBackendButton,
            icon = null,
            onClick = onTestBackend,
            modifier = Modifier.fillMaxWidth()
        )
        backendStatus?.let { status ->
            Text(
                text = status,
                color = palette.text,
                fontSize = 20.sp,
                lineHeight = 26.sp
            )
        }

        ThinOutlinedButton(
            label = strings.deleteMyData,
            icon = Icons.Outlined.DeleteForever,
            onClick = { showDeleteConfirm = true },
            modifier = Modifier.fillMaxWidth(),
            accentBorder = true,
            accentText = true
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = palette.background,
            title = {
                Text(
                    text = strings.deleteConfirmTitle,
                    color = palette.text,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = strings.deleteConfirmBody,
                    color = palette.text,
                    fontSize = 20.sp,
                    lineHeight = 28.sp
                )
            },
            confirmButton = {
                ThinOutlinedButton(
                    label = strings.deleteConfirmYes,
                    icon = Icons.Outlined.DeleteForever,
                    onClick = {
                        showDeleteConfirm = false
                        onConfirmDeleteAll()
                    },
                    accentBorder = true,
                    accentText = true
                )
            },
            dismissButton = {
                ThinOutlinedButton(
                    label = strings.cancel,
                    icon = null,
                    onClick = { showDeleteConfirm = false }
                )
            }
        )
    }
}
