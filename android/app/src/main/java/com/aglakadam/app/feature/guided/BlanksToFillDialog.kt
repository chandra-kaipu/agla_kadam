package com.aglakadam.app.feature.guided

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.StopCircle
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.aglakadam.app.core.i18n.AppStrings
import com.aglakadam.app.core.model.BlankRowStatus
import com.aglakadam.app.core.model.BlanksSummaryBuilder
import com.aglakadam.app.core.model.FormAnalysisResponse
import com.aglakadam.app.core.model.FormBlankRow
import com.aglakadam.app.core.ui.components.ThinOutlinedButton
import com.aglakadam.app.core.ui.theme.LocalAglaKadamPalette

@Composable
fun BlanksToFillDialog(
    analysis: FormAnalysisResponse,
    fallbackFormName: String,
    answersByFieldId: Map<String, String>,
    strings: AppStrings,
    onReadAllAloud: (spokenText: String, onFinished: () -> Unit) -> Unit,
    onStopVoice: () -> Unit,
    onStartFilling: () -> Unit,
    onSelectBlank: (boxIndex: Int) -> Unit,
    onScanAgain: () -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalAglaKadamPalette.current
    val isGeneralGuidanceOnly = analysis.isGeneralGuidanceOnly
    val rows = remember(analysis, answersByFieldId) {
        BlanksSummaryBuilder.buildRows(analysis, answersByFieldId)
    }
    val resolvedFormName = remember(analysis.formName, fallbackFormName, strings) {
        analysis.formName.trim().ifBlank {
            fallbackFormName.trim().ifBlank { strings.blanksDialogTitle }
        }
    }
    val countHeading = remember(rows.size, strings, isGeneralGuidanceOnly) {
        if (isGeneralGuidanceOnly) {
            BlanksSummaryBuilder.formatGeneralChecklistCountText(strings, rows.size)
        } else {
            BlanksSummaryBuilder.formatCountText(strings, rows.size)
        }
    }
    var isReadingAloud by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        onDispose {
            onStopVoice()
        }
    }

    Dialog(
        onDismissRequest = {
            isReadingAloud = false
            onStopVoice()
            onDismiss()
        },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = true
        )
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.background)
                .safeDrawingPadding()
                .padding(bottom = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            val isCompactPhone = maxWidth < 600.dp
            val isShortViewport = maxHeight < 520.dp

            Surface(
                modifier = if (isCompactPhone) {
                    Modifier.fillMaxSize()
                } else {
                    Modifier
                        .fillMaxWidth()
                        .widthIn(max = 680.dp)
                        .fillMaxHeight(0.92f)
                },
                color = palette.background,
                shape = RoundedCornerShape(if (isCompactPhone) 0.dp else 20.dp),
                border = if (isCompactPhone) null else BorderStroke(1.5.dp, palette.subtleBorder)
            ) {
                if (isShortViewport) {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            BlanksDialogHeader(
                                dialogTitle = if (isGeneralGuidanceOnly) strings.generalGuidanceBadgeTitle else strings.blanksDialogTitle,
                                formName = resolvedFormName,
                                countHeading = countHeading,
                                generalGuidanceNote = if (isGeneralGuidanceOnly) strings.generalGuidanceNotReadBody else null
                            )
                        }
                        item {
                            ReadAllToggleButton(
                                isReadingAloud = isReadingAloud,
                                strings = strings,
                                onToggle = {
                                    if (isReadingAloud) {
                                        isReadingAloud = false
                                        onStopVoice()
                                    } else {
                                        val script = BlanksSummaryBuilder.buildReadAllSpeech(
                                            formName = resolvedFormName,
                                            rows = rows,
                                            strings = strings,
                                            isGeneralGuidanceOnly = isGeneralGuidanceOnly
                                        )
                                        isReadingAloud = true
                                        onReadAllAloud(script) { isReadingAloud = false }
                                    }
                                }
                            )
                        }
                        items(
                            items = rows,
                            key = { "${it.index}_${it.field.fieldId}" }
                        ) { row ->
                            BlankRowCard(
                                row = row,
                                isGeneralGuidanceOnly = isGeneralGuidanceOnly,
                                strings = strings,
                                onClick = {
                                    isReadingAloud = false
                                    onStopVoice()
                                    onSelectBlank(row.index)
                                }
                            )
                        }
                        item {
                            BlanksDialogFooterActions(
                                strings = strings,
                                onStartFilling = {
                                    isReadingAloud = false
                                    onStopVoice()
                                    onStartFilling()
                                },
                                onScanAgain = {
                                    isReadingAloud = false
                                    onStopVoice()
                                    onScanAgain()
                                }
                            )
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        BlanksDialogHeader(
                            dialogTitle = if (isGeneralGuidanceOnly) strings.generalGuidanceBadgeTitle else strings.blanksDialogTitle,
                            formName = resolvedFormName,
                            countHeading = countHeading,
                            generalGuidanceNote = if (isGeneralGuidanceOnly) strings.generalGuidanceNotReadBody else null
                        )
                        ReadAllToggleButton(
                            isReadingAloud = isReadingAloud,
                            strings = strings,
                            onToggle = {
                                if (isReadingAloud) {
                                    isReadingAloud = false
                                    onStopVoice()
                                } else {
                                    val script = BlanksSummaryBuilder.buildReadAllSpeech(
                                        formName = resolvedFormName,
                                        rows = rows,
                                        strings = strings,
                                        isGeneralGuidanceOnly = isGeneralGuidanceOnly
                                    )
                                    isReadingAloud = true
                                    onReadAllAloud(script) { isReadingAloud = false }
                                }
                            }
                        )
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(
                                items = rows,
                                key = { "${it.index}_${it.field.fieldId}" }
                            ) { row ->
                                BlankRowCard(
                                    row = row,
                                    isGeneralGuidanceOnly = isGeneralGuidanceOnly,
                                    strings = strings,
                                    onClick = {
                                        isReadingAloud = false
                                        onStopVoice()
                                        onSelectBlank(row.index)
                                    }
                                )
                            }
                        }
                        BlanksDialogFooterActions(
                            strings = strings,
                            onStartFilling = {
                                isReadingAloud = false
                                onStopVoice()
                                onStartFilling()
                            },
                            onScanAgain = {
                                isReadingAloud = false
                                onStopVoice()
                                onScanAgain()
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BlanksDialogHeader(
    dialogTitle: String,
    formName: String,
    countHeading: String,
    generalGuidanceNote: String? = null
) {
    val palette = LocalAglaKadamPalette.current
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = dialogTitle,
            color = palette.readableAccentText,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = formName,
            color = palette.text,
            fontSize = 25.sp,
            lineHeight = 31.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.semantics { heading() }
        )
        Text(
            text = countHeading,
            color = palette.readableAccentText,
            fontSize = 21.sp,
            lineHeight = 27.sp,
            fontWeight = FontWeight.SemiBold
        )
        if (!generalGuidanceNote.isNullOrBlank()) {
            Surface(
                color = Color.Transparent,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.5.dp, palette.accent)
            ) {
                Text(
                    text = generalGuidanceNote,
                    color = palette.text,
                    fontSize = 20.sp,
                    lineHeight = 26.sp,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }
    }
}

@Composable
private fun ReadAllToggleButton(
    isReadingAloud: Boolean,
    strings: AppStrings,
    onToggle: () -> Unit
) {
    ThinOutlinedButton(
        label = if (isReadingAloud) strings.stopReadingAloudButton else strings.readAllAloudButton,
        icon = if (isReadingAloud) Icons.Outlined.StopCircle else Icons.AutoMirrored.Outlined.VolumeUp,
        onClick = onToggle,
        modifier = Modifier.fillMaxWidth(),
        accentBorder = isReadingAloud,
        accentText = isReadingAloud
    )
}

@Composable
private fun BlankRowCard(
    row: FormBlankRow,
    isGeneralGuidanceOnly: Boolean,
    strings: AppStrings,
    onClick: () -> Unit
) {
    val palette = LocalAglaKadamPalette.current
    val statusText = BlanksSummaryBuilder.formatStatusLabel(strings, row.status)
    val pageText = BlanksSummaryBuilder.formatPageNumber(strings, row.page)
    val showLowConfidence = !isGeneralGuidanceOnly && row.isLowConfidence
    val lowConfidenceNote = if (showLowConfidence) ", ${strings.blanksCheckWithCounterStaff}" else ""
    val rowAccessibilityLabel = if (isGeneralGuidanceOnly) {
        "${row.number}. ${row.field.fieldName}. ${row.oneSentenceInstruction}. $statusText"
    } else {
        "${row.number}. ${row.field.fieldName}. ${row.oneSentenceInstruction}. $pageText. $statusText$lowConfidenceNote"
    }

    val borderColor = if (showLowConfidence) palette.accent else palette.interactiveBorder
    val statusIcon = when (row.status) {
        BlankRowStatus.DONE -> Icons.Outlined.CheckCircle
        BlankRowStatus.SIGN_AT_COUNTER -> Icons.Outlined.EditNote
        BlankRowStatus.TO_FILL -> Icons.Outlined.RadioButtonUnchecked
    }

    Surface(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 72.dp)
            .semantics(mergeDescendants = true) {
                contentDescription = rowAccessibilityLabel
            },
        color = Color.Transparent,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.5.dp, borderColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "${row.number}. ${row.field.fieldName}",
                color = palette.text,
                fontSize = 22.sp,
                lineHeight = 28.sp,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = row.oneSentenceInstruction,
                color = palette.text,
                fontSize = 20.sp,
                lineHeight = 27.sp
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!isGeneralGuidanceOnly) {
                    Surface(
                        color = Color.Transparent,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, palette.subtleBorder)
                    ) {
                        Text(
                            text = pageText,
                            color = palette.text,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                Surface(
                    color = Color.Transparent,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(
                        1.dp,
                        if (row.status == BlankRowStatus.SIGN_AT_COUNTER) palette.accent else palette.subtleBorder
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = statusIcon,
                            contentDescription = null,
                            tint = if (row.status == BlankRowStatus.SIGN_AT_COUNTER) {
                                palette.readableAccentText
                            } else {
                                palette.text
                            },
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = statusText,
                            color = if (row.status == BlankRowStatus.SIGN_AT_COUNTER) {
                                palette.readableAccentText
                            } else {
                                palette.text
                            },
                            fontSize = 20.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            if (showLowConfidence) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.WarningAmber,
                        contentDescription = null,
                        tint = palette.readableAccentText,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = strings.blanksCheckWithCounterStaff,
                        color = palette.readableAccentText,
                        fontSize = 20.sp,
                        lineHeight = 26.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun BlanksDialogFooterActions(
    strings: AppStrings,
    onStartFilling: () -> Unit,
    onScanAgain: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        ThinOutlinedButton(
            label = strings.startFillingButton,
            icon = Icons.AutoMirrored.Outlined.ArrowForward,
            onClick = onStartFilling,
            modifier = Modifier.fillMaxWidth(),
            accentBorder = true,
            accentText = true
        )
        ThinOutlinedButton(
            label = strings.scanAgainButton,
            icon = Icons.Outlined.DocumentScanner,
            onClick = onScanAgain,
            modifier = Modifier.fillMaxWidth()
        )
    }
}
