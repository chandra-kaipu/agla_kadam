package com.aglakadam.app.feature.help

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aglakadam.app.core.i18n.AppStrings
import com.aglakadam.app.core.ui.components.ThinOutlinedButton
import com.aglakadam.app.core.ui.theme.LocalAglaKadamPalette

@Composable
fun HelpScreen(
    strings: AppStrings,
    onSpeakTutorial: (String) -> Unit
) {
    val palette = LocalAglaKadamPalette.current
    val context = LocalContext.current

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = strings.help,
            color = palette.text,
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.semantics { heading() }
        )

        Text(
            text = strings.helpIntro,
            color = palette.text,
            fontSize = 20.sp,
            lineHeight = 28.sp
        )

        Surface(
            color = Color.Transparent,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.5.dp, palette.accent)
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
                ThinOutlinedButton(
                    label = strings.listenTutorial,
                    icon = Icons.AutoMirrored.Outlined.VolumeUp,
                    onClick = { onSpeakTutorial(strings.tutorialBody) },
                    modifier = Modifier.fillMaxWidth(),
                    accentBorder = true,
                    accentText = true
                )
            }
        }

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
                    text = strings.importantRulesTitle,
                    color = palette.readableAccentText,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold
                )
                strings.helpSafetyList.forEachIndexed { idx, tip ->
                    Text(
                        text = "${idx + 1}. $tip",
                        color = palette.text,
                        fontSize = 20.sp,
                        lineHeight = 28.sp
                    )
                }
            }
        }

        ThinOutlinedButton(
            label = strings.emergency112,
            icon = Icons.Outlined.Call,
            onClick = {
                context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:112")))
            },
            modifier = Modifier.fillMaxWidth(),
            accentBorder = true,
            accentText = true
        )

        ThinOutlinedButton(
            label = strings.cyber1930,
            icon = Icons.Outlined.Call,
            onClick = {
                context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:1930")))
            },
            modifier = Modifier.fillMaxWidth()
        )
    }
}
