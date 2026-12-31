package com.aglakadam.app.feature.guided

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.material3.Text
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aglakadam.app.core.i18n.AppStrings
import com.aglakadam.app.core.model.NormalizedBox
import com.aglakadam.app.core.ui.components.ThinOutlinedButton
import com.aglakadam.app.core.ui.components.smartZoomPan
import com.aglakadam.app.core.ui.theme.LocalAglaKadamPalette
import com.aglakadam.app.feature.scan.ZoomableFormPageViewer
import kotlin.math.min

@Composable
fun GuidedBoxCanvas(
    bitmap: Bitmap?,
    activeBox: NormalizedBox?,
    boxNumber: Int,
    strings: AppStrings,
    modifier: Modifier = Modifier
) {
    val palette = LocalAglaKadamPalette.current
    var scale by remember(bitmap, boxNumber) { mutableFloatStateOf(1f) }
    var offset by remember(bitmap, boxNumber) { mutableStateOf(Offset.Zero) }

    if (bitmap == null) {
        Surface(
            modifier = modifier.fillMaxWidth(),
            color = Color.Transparent,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.75.dp, if (activeBox != null) palette.accent else palette.subtleBorder)
        ) {
            Text(
                text = if (activeBox != null) {
                    "Box #$boxNumber"
                } else {
                    strings.generalGuidanceBadgeTitle
                },
                color = palette.readableAccentText,
                fontSize = 20.sp,
                lineHeight = 26.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(18.dp)
            )
        }
        return
    }

    if (activeBox == null) {
        ZoomableFormPageViewer(
            bitmap = bitmap,
            strings = strings,
            modifier = modifier
        )
        return
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(310.dp)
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
                            val next = (scale * zoom).coerceIn(1f, 4f)
                            scale = next
                            offset = if (next <= 1.02f) {
                                Offset.Zero
                            } else {
                                Offset(
                                    (offset.x + pan.x).coerceIn(-600f, 600f),
                                    (offset.y + pan.y).coerceIn(-700f, 700f)
                                )
                            }
                        }
                    )
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer(
                            scaleX = scale,
                            scaleY = scale,
                            translationX = offset.x,
                            translationY = offset.y
                        )
                ) {
                    Image(
                        bitmap = bitmap.asImageBitmap(),
                        contentDescription = "Blank form highlighting box $boxNumber",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val imgRatio = bitmap.width.toFloat() / bitmap.height.toFloat().coerceAtLeast(1f)
                        val canvasRatio = size.width / size.height.coerceAtLeast(1f)
                        val drawnW: Float
                        val drawnH: Float
                        val leftPad: Float
                        val topPad: Float
                        if (imgRatio > canvasRatio) {
                            drawnW = size.width
                            drawnH = size.width / imgRatio
                            leftPad = 0f
                            topPad = (size.height - drawnH) / 2f
                        } else {
                            drawnH = size.height
                            drawnW = size.height * imgRatio
                            topPad = 0f
                            leftPad = (size.width - drawnW) / 2f
                        }

                        val boxLeft = leftPad + (activeBox.xmin / 1000f) * drawnW
                        val boxTop = topPad + (activeBox.ymin / 1000f) * drawnH
                        val boxRight = leftPad + (activeBox.xmax / 1000f) * drawnW
                        val boxBottom = topPad + (activeBox.ymax / 1000f) * drawnH
                        val boxW = (boxRight - boxLeft).coerceAtLeast(12f)
                        val boxH = (boxBottom - boxTop).coerceAtLeast(12f)

                        // Subtle dim above & below active row so elderly eyes snap to target box
                        drawRect(
                            color = Color.Black.copy(alpha = 0.16f),
                            topLeft = Offset(leftPad, topPad),
                            size = Size(drawnW, (boxTop - topPad).coerceAtLeast(0f))
                        )
                        drawRect(
                            color = Color.Black.copy(alpha = 0.16f),
                            topLeft = Offset(leftPad, boxBottom),
                            size = Size(drawnW, (topPad + drawnH - boxBottom).coerceAtLeast(0f))
                        )

                        // High-visibility accent highlight around target box
                        drawRect(
                            color = Color(0xFFD97757),
                            topLeft = Offset(boxLeft, boxTop),
                            size = Size(boxW, boxH),
                            style = Stroke(width = 6f)
                        )

                        // Numbered circular badge placed to the left of the box so labels above stay uncovered
                        val radius = min(20f, size.minDimension * 0.055f)
                        val badgeCenter = Offset(
                            x = (boxLeft - radius - 6f).coerceAtLeast(radius + 4f),
                            y = boxTop + (boxH * 0.5f)
                        )
                        drawCircle(
                            color = Color(0xFFA8492B),
                            radius = radius,
                            center = badgeCenter
                        )
                        drawContext.canvas.nativeCanvas.drawText(
                            boxNumber.toString(),
                            badgeCenter.x,
                            badgeCenter.y + 9f,
                            android.graphics.Paint().apply {
                                color = android.graphics.Color.WHITE
                                textSize = 26f
                                textAlign = android.graphics.Paint.Align.CENTER
                                isFakeBoldText = true
                                isAntiAlias = true
                            }
                        )
                    }
                }
            }
        }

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
