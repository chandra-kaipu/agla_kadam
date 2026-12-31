package com.aglakadam.app.feature.car

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aglakadam.app.core.data.catalog.LearnerLicenseQuestionBank
import com.aglakadam.app.core.data.catalog.RoadSignKind
import com.aglakadam.app.core.model.AppLanguage
import com.aglakadam.app.core.ui.components.ThinOutlinedButton
import com.aglakadam.app.core.ui.theme.LocalAglaKadamPalette
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun LearnerLicenseMockTestScreen(
    language: AppLanguage,
    onSpeakText: (String) -> Unit,
    onBackToGuidance: () -> Unit
) {
    val palette = LocalAglaKadamPalette.current
    val questions = remember(language) { LearnerLicenseQuestionBank.getQuestions(language) }

    var currentIndex by remember(language) { mutableIntStateOf(0) }
    var selectedOption by remember(language, currentIndex) { mutableStateOf<Int?>(null) }
    var correctCount by remember(language) { mutableIntStateOf(0) }
    var testFinished by remember(language) { mutableStateOf(false) }

    if (testFinished) {
        val passed = correctCount >= LearnerLicenseQuestionBank.PASS_THRESHOLD_OUT_OF_15
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Mock Test Result: $correctCount / ${questions.size}",
                color = palette.text,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Surface(
                color = Color.Transparent,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.75.dp, palette.accent)
            ) {
                Text(
                    text = if (passed) {
                        "Passed! (${LearnerLicenseQuestionBank.PASS_THRESHOLD_OUT_OF_15}/15 required on Parivahan LL test)"
                    } else {
                        "Needs ${LearnerLicenseQuestionBank.PASS_THRESHOLD_OUT_OF_15}/15 to pass. Practice again anytime."
                    },
                    color = palette.readableAccentText,
                    fontSize = 22.sp,
                    lineHeight = 30.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(16.dp)
                )
            }
            ThinOutlinedButton(
                label = "Restart Mock Test",
                icon = Icons.Outlined.Refresh,
                onClick = {
                    currentIndex = 0
                    correctCount = 0
                    selectedOption = null
                    testFinished = false
                },
                modifier = Modifier.fillMaxWidth(),
                accentBorder = true,
                accentText = true
            )
            ThinOutlinedButton(
                label = "Back to LL Guide",
                icon = null,
                onClick = onBackToGuidance,
                modifier = Modifier.fillMaxWidth()
            )
        }
        return
    }

    val q = questions[currentIndex]

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "LL Practice Test — Question ${currentIndex + 1} / ${questions.size}",
            color = palette.readableAccentText,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = q.question,
            color = palette.text,
            fontSize = 24.sp,
            lineHeight = 32.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.semantics { heading() }
        )

        if (q.sign != RoadSignKind.NONE) {
            RoadSignCanvas(sign = q.sign)
        }

        ThinOutlinedButton(
            label = "Hear Question",
            icon = Icons.AutoMirrored.Outlined.VolumeUp,
            onClick = {
                val full = "${q.question}. " + q.options.mapIndexed { i, opt -> "${i + 1}: $opt" }.joinToString(". ")
                onSpeakText(full)
            },
            modifier = Modifier.fillMaxWidth()
        )

        q.options.forEachIndexed { idx, opt ->
            val picked = selectedOption == idx
            val isCorrect = idx == q.correctIndex
            val highlight = when {
                selectedOption == null -> false
                picked || isCorrect -> true
                else -> false
            }
            ThinOutlinedButton(
                label = "${idx + 1}. $opt",
                icon = if (picked) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                onClick = {
                    if (selectedOption == null) {
                        selectedOption = idx
                        if (idx == q.correctIndex) correctCount++
                        onSpeakText(q.explanation)
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                accentBorder = highlight,
                accentText = picked && !isCorrect
            )
        }

        if (selectedOption != null) {
            val wasRight = selectedOption == q.correctIndex
            Surface(
                color = Color.Transparent,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.5.dp, palette.accent)
            ) {
                Text(
                    text = "${if (wasRight) "Correct!" else "Answer: Option ${q.correctIndex + 1}"} — ${q.explanation}",
                    color = palette.text,
                    fontSize = 20.sp,
                    lineHeight = 28.sp,
                    modifier = Modifier.padding(14.dp)
                )
            }
            ThinOutlinedButton(
                label = if (currentIndex == questions.lastIndex) "See Score" else "Next Question",
                icon = Icons.AutoMirrored.Outlined.ArrowForward,
                onClick = {
                    if (currentIndex == questions.lastIndex) {
                        testFinished = true
                    } else {
                        currentIndex++
                        selectedOption = null
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                accentBorder = true,
                accentText = true
            )
        }

        Text(
            text = "Source: ${LearnerLicenseQuestionBank.SOURCE_URL} • Checked ${LearnerLicenseQuestionBank.LAST_CHECKED_DATE}",
            color = palette.text.copy(alpha = 0.8f),
            fontSize = 20.sp
        )
    }
}

@Composable
private fun RoadSignCanvas(sign: RoadSignKind) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(170.dp),
        color = Color.White,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.5.dp, Color(0xFF6E6C64))
    ) {
        Canvas(modifier = Modifier.fillMaxWidth().height(170.dp)) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val r = size.minDimension * 0.36f
            val red = Color(0xFFC62828)
            val blue = Color(0xFF1565C0)
            val black = Color(0xFF141413)

            when (sign) {
                RoadSignKind.STOP -> {
                    val oct = Path()
                    for (i in 0 until 8) {
                        val angle = Math.toRadians((22.5 + i * 45.0))
                        val x = cx + r * cos(angle).toFloat()
                        val y = cy + r * sin(angle).toFloat()
                        if (i == 0) oct.moveTo(x, y) else oct.lineTo(x, y)
                    }
                    oct.close()
                    drawPath(oct, color = red)
                    drawContext.canvas.nativeCanvas.drawText(
                        "STOP",
                        cx,
                        cy + 14f,
                        android.graphics.Paint().apply {
                            color = android.graphics.Color.WHITE
                            textSize = 38f
                            textAlign = android.graphics.Paint.Align.CENTER
                            isFakeBoldText = true
                        }
                    )
                }

                RoadSignKind.NO_ENTRY -> {
                    drawCircle(color = red, radius = r, center = Offset(cx, cy))
                    drawRect(
                        color = Color.White,
                        topLeft = Offset(cx - r * 0.65f, cy - r * 0.16f),
                        size = Size(r * 1.3f, r * 0.32f)
                    )
                }

                RoadSignKind.SPEED_LIMIT_50 -> {
                    drawCircle(color = red, radius = r, center = Offset(cx, cy), style = Stroke(width = 16f))
                    drawContext.canvas.nativeCanvas.drawText(
                        "50",
                        cx,
                        cy + 18f,
                        android.graphics.Paint().apply {
                            color = android.graphics.Color.BLACK
                            textSize = 52f
                            textAlign = android.graphics.Paint.Align.CENTER
                            isFakeBoldText = true
                        }
                    )
                }

                RoadSignKind.SCHOOL_AHEAD,
                RoadSignKind.NARROW_BRIDGE -> {
                    val tri = Path().apply {
                        moveTo(cx, cy - r)
                        lineTo(cx + r, cy + r * 0.85f)
                        lineTo(cx - r, cy + r * 0.85f)
                        close()
                    }
                    drawPath(tri, color = red, style = Stroke(width = 14f))
                    val symbol = if (sign == RoadSignKind.SCHOOL_AHEAD) "SCHOOL" else "BRIDGE"
                    drawContext.canvas.nativeCanvas.drawText(
                        symbol,
                        cx,
                        cy + r * 0.45f,
                        android.graphics.Paint().apply {
                            color = android.graphics.Color.BLACK
                            textSize = 24f
                            textAlign = android.graphics.Paint.Align.CENTER
                            isFakeBoldText = true
                        }
                    )
                }

                RoadSignKind.ZEBRA_CROSSING -> {
                    val tri = Path().apply {
                        moveTo(cx, cy - r)
                        lineTo(cx + r, cy + r * 0.85f)
                        lineTo(cx - r, cy + r * 0.85f)
                        close()
                    }
                    drawPath(tri, color = red, style = Stroke(width = 14f))
                    for (i in -2..2) {
                        drawRect(
                            color = black,
                            topLeft = Offset(cx + i * 18f - 5f, cy + 12f),
                            size = Size(10f, 34f)
                        )
                    }
                }

                RoadSignKind.U_TURN_PROHIBITED -> {
                    drawCircle(color = red, radius = r, center = Offset(cx, cy), style = Stroke(width = 14f))
                    drawContext.canvas.nativeCanvas.drawText(
                        "NO U",
                        cx,
                        cy + 14f,
                        android.graphics.Paint().apply {
                            color = android.graphics.Color.BLACK
                            textSize = 36f
                            textAlign = android.graphics.Paint.Align.CENTER
                            isFakeBoldText = true
                        }
                    )
                    drawLine(red, Offset(cx - r * 0.65f, cy + r * 0.65f), Offset(cx + r * 0.65f, cy - r * 0.65f), strokeWidth = 10f)
                }

                RoadSignKind.NO_PARKING -> {
                    drawCircle(color = red, radius = r, center = Offset(cx, cy), style = Stroke(width = 14f))
                    drawContext.canvas.nativeCanvas.drawText(
                        "P",
                        cx,
                        cy + 18f,
                        android.graphics.Paint().apply {
                            color = android.graphics.Color.BLACK
                            textSize = 54f
                            textAlign = android.graphics.Paint.Align.CENTER
                            isFakeBoldText = true
                        }
                    )
                    drawLine(red, Offset(cx - r * 0.65f, cy - r * 0.65f), Offset(cx + r * 0.65f, cy + r * 0.65f), strokeWidth = 10f)
                }

                RoadSignKind.ONE_WAY -> {
                    drawRect(color = blue, topLeft = Offset(cx - r * 0.8f, cy - r * 0.9f), size = Size(r * 1.6f, r * 1.8f))
                    drawLine(Color.White, Offset(cx, cy + r * 0.55f), Offset(cx, cy - r * 0.55f), strokeWidth = 12f)
                    drawLine(Color.White, Offset(cx, cy - r * 0.55f), Offset(cx - 22f, cy - r * 0.2f), strokeWidth = 12f)
                    drawLine(Color.White, Offset(cx, cy - r * 0.55f), Offset(cx + 22f, cy - r * 0.2f), strokeWidth = 12f)
                }

                RoadSignKind.HOSPITAL -> {
                    drawRect(color = blue, topLeft = Offset(cx - r * 0.85f, cy - r * 0.85f), size = Size(r * 1.7f, r * 1.7f))
                    drawRect(color = Color.White, topLeft = Offset(cx - 10f, cy - 36f), size = Size(20f, 72f))
                    drawRect(color = Color.White, topLeft = Offset(cx - 36f, cy - 10f), size = Size(72f, 20f))
                }

                RoadSignKind.NONE -> Unit
            }
        }
    }
}
