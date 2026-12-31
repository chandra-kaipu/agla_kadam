package com.aglakadam.app.core.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aglakadam.app.core.model.AppErrorRecovery
import com.aglakadam.app.core.ui.theme.LocalAglaKadamPalette

@Composable
fun ErrorRecoveryCard(
    error: AppErrorRecovery,
    repeatLabel: String,
    primaryActionLabel: String?,
    onPrimaryAction: (() -> Unit)?,
    onSpeakNextStep: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalAglaKadamPalette.current

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = Color.Transparent,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.75.dp, palette.accent)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Outlined.WarningAmber,
                    contentDescription = null,
                    tint = palette.readableAccentText
                )
                Text(
                    text = error.title,
                    color = palette.readableAccentText,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                text = error.message,
                color = palette.text,
                fontSize = 20.sp,
                lineHeight = 28.sp
            )
            ThinOutlinedButton(
                label = repeatLabel,
                icon = Icons.AutoMirrored.Outlined.VolumeUp,
                onClick = { onSpeakNextStep(error.spokenNextStep) },
                modifier = Modifier.fillMaxWidth()
            )
            if (primaryActionLabel != null && onPrimaryAction != null) {
                ThinOutlinedButton(
                    label = primaryActionLabel,
                    icon = null,
                    onClick = onPrimaryAction,
                    modifier = Modifier.fillMaxWidth(),
                    accentBorder = true,
                    accentText = true
                )
            }
        }
    }
}
