package com.aglakadam.app.feature.scan

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CenterFocusStrong
import androidx.compose.material.icons.outlined.ZoomIn
import androidx.compose.material.icons.outlined.ZoomOut
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import com.aglakadam.app.core.i18n.AppStrings
import com.aglakadam.app.core.ui.components.ThinOutlinedButton
import com.aglakadam.app.core.ui.components.smartZoomPan
import com.aglakadam.app.core.ui.theme.LocalAglaKadamPalette

@Composable
fun ZoomableFormPageViewer(
    bitmap: Bitmap?,
    strings: AppStrings,
    modifier: Modifier = Modifier
) {
    val palette = LocalAglaKadamPalette.current
    var scale by remember(bitmap) { mutableFloatStateOf(1f) }
    var offset by remember(bitmap) { mutableStateOf(Offset.Zero) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(380.dp)
                .clip(RoundedCornerShape(16.dp)),
            color = Color.Transparent,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.5.dp, palette.interactiveBorder)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(palette.subtleBorder.copy(alpha = 0.25f))
                    .smartZoomPan(
                        key = bitmap,
                        currentScale = { scale },
                        onTransform = { zoom, pan ->
                            val nextScale = (scale * zoom).coerceIn(1f, 4f)
                            scale = nextScale
                            offset = if (nextScale <= 1.02f) {
                                Offset.Zero
                            } else {
                                Offset(
                                    x = (offset.x + pan.x).coerceIn(-600f, 600f),
                                    y = (offset.y + pan.y).coerceIn(-800f, 800f)
                                )
                            }
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (bitmap != null) {
                    Image(
                        bitmap = bitmap.asImageBitmap(),
                        contentDescription = "Scanned blank form page",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(6.dp)
                            .graphicsLayer(
                                scaleX = scale,
                                scaleY = scale,
                                translationX = offset.x,
                                translationY = offset.y
                            )
                    )
                }
            }
        }

        // Large one-tap zoom controls for elderly users who find pinching difficult
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ThinOutlinedButton(
                label = strings.zoomOutLabel,
                icon = Icons.Outlined.ZoomOut,
                onClick = {
                    val next = (scale - 0.5f).coerceAtLeast(1f)
                    scale = next
                    if (next == 1f) offset = Offset.Zero
                },
                modifier = Modifier.weight(1f)
            )
            ThinOutlinedButton(
                label = strings.zoomResetLabel,
                icon = Icons.Outlined.CenterFocusStrong,
                onClick = {
                    scale = 1f
                    offset = Offset.Zero
                },
                modifier = Modifier.weight(1f)
            )
            ThinOutlinedButton(
                label = strings.zoomInLabel,
                icon = Icons.Outlined.ZoomIn,
                onClick = { scale = (scale + 0.5f).coerceAtMost(4f) },
                modifier = Modifier.weight(1f),
                accentBorder = true,
                accentText = true
            )
        }
    }
}
