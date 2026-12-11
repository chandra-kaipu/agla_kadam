package com.aglakadam.app.core.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aglakadam.app.core.i18n.AppStrings
import com.aglakadam.app.core.ui.theme.LocalAglaKadamPalette

/**
 * Elderly-friendly thin-outlined button with no color fill, 56dp+ touch target, icon + label.
 */
@Composable
fun ThinOutlinedButton(
    label: String,
    icon: ImageVector?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accentBorder: Boolean = false,
    accentText: Boolean = false
) {
    val palette = LocalAglaKadamPalette.current
    val borderColor = if (accentBorder) palette.accent else palette.interactiveBorder
    val contentColor = if (accentText) palette.readableAccentText else palette.text

    OutlinedButton(
        onClick = onClick,
        modifier = modifier.heightIn(min = 56.dp),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.5.dp, borderColor),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (accentBorder) palette.readableAccentText else palette.text,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(
            text = label,
            color = contentColor,
            fontSize = 20.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center
        )
    }
}

/**
 * Centered thin-outlined service card matching the airy Home / Bank / Car / Police mockups.
 */
@Composable
fun ServiceCategoryCard(
    title: String,
    subtitle: String?,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    badgeText: String? = null
) {
    val palette = LocalAglaKadamPalette.current

    Surface(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 104.dp),
        color = Color.Transparent,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.75.dp, palette.accent)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (badgeText != null) {
                Text(
                    text = badgeText,
                    color = palette.readableAccentText,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold
                )
            } else {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = palette.readableAccentText,
                    modifier = Modifier.size(44.dp)
                )
            }
            Text(
                text = title,
                color = palette.text,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { heading() }
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    color = palette.text.copy(alpha = 0.85f),
                    fontSize = 20.sp,
                    lineHeight = 26.sp,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
fun PersistentTopBar(
    strings: AppStrings,
    canGoBack: Boolean,
    onBack: () -> Unit,
    onSettings: () -> Unit,
    onHelp: () -> Unit
) {
    val palette = LocalAglaKadamPalette.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (canGoBack) {
                ThinOutlinedButton(
                    label = strings.back,
                    icon = Icons.AutoMirrored.Outlined.ArrowBack,
                    onClick = onBack
                )
            } else {
                ThinOutlinedButton(
                    label = strings.settings,
                    icon = Icons.Outlined.Settings,
                    onClick = onSettings
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (canGoBack) {
                    OutlinedButton(
                        onClick = onSettings,
                        modifier = Modifier.heightIn(min = 56.dp),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.5.dp, palette.interactiveBorder)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Settings,
                            contentDescription = strings.settings,
                            tint = palette.text,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
                ThinOutlinedButton(
                    label = strings.help,
                    icon = Icons.AutoMirrored.Outlined.HelpOutline,
                    onClick = onHelp,
                    accentBorder = true,
                    accentText = true
                )
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = Color.Transparent,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, palette.subtleBorder)
        ) {
            Text(
                text = strings.notOfficialBanner,
                color = palette.readableAccentText,
                fontSize = 20.sp,
                lineHeight = 26.sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
            )
        }
    }
}

@Composable
fun PersistentBottomBar(
    strings: AppStrings,
    onRepeat: () -> Unit,
    emergencyAction: (@Composable () -> Unit)? = null
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        emergencyAction?.invoke()
        ThinOutlinedButton(
            label = strings.repeat,
            icon = Icons.AutoMirrored.Outlined.VolumeUp,
            onClick = onRepeat,
            modifier = Modifier.fillMaxWidth(),
            accentBorder = true,
            accentText = true
        )
    }
}
