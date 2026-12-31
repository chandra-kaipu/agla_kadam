package com.aglakadam.app.core.model

import com.aglakadam.app.core.i18n.AppStrings

enum class BlankRowStatus {
    TO_FILL,
    DONE,
    SIGN_AT_COUNTER
}

data class FormBlankRow(
    val number: Int,
    val index: Int,
    val field: DetectedFormField,
    val oneSentenceInstruction: String,
    val page: Int,
    val status: BlankRowStatus,
    val isLowConfidence: Boolean
)

/**
 * Pure domain helpers for building the Stage 5 "Blanks to fill" overview dialog
 * strictly from FormAnalysisResponse.validatedFields() without inventing fields.
 */
object BlanksSummaryBuilder {

    private val abbreviations = setOf("e.g.", "i.e.", "rs.", "no.", "st.", "dr.", "mr.", "ms.", "sr.", "jr.")

    fun buildRows(
        analysis: FormAnalysisResponse,
        answersByFieldId: Map<String, String>
    ): List<FormBlankRow> {
        val validated = analysis.validatedFields()
        return validated.mapIndexed { idx, field ->
            val status = when {
                field.inputKind == "signature" -> BlankRowStatus.SIGN_AT_COUNTER
                !answersByFieldId[field.fieldId].isNullOrBlank() -> BlankRowStatus.DONE
                else -> BlankRowStatus.TO_FILL
            }
            FormBlankRow(
                number = idx + 1,
                index = idx,
                field = field,
                oneSentenceInstruction = toSingleSimpleSentence(field.instruction, field.fieldName),
                page = field.page,
                status = status,
                isLowConfidence = !field.isHighConfidence
            )
        }
    }

    fun firstUnfilledIndex(rows: List<FormBlankRow>): Int =
        rows.firstOrNull { it.status == BlankRowStatus.TO_FILL }?.index ?: 0

    fun formatCountText(strings: AppStrings, count: Int): String =
        if (count == 1) {
            strings.blanksCountSingular
        } else {
            strings.blanksCountPluralTemplate.replace("{count}", count.toString())
        }

    fun formatPageNumber(strings: AppStrings, page: Int): String =
        strings.blankPageNumberTemplate.replace("{page}", page.toString())

    fun formatStatusLabel(strings: AppStrings, status: BlankRowStatus): String =
        when (status) {
            BlankRowStatus.TO_FILL -> strings.blankStatusToFill
            BlankRowStatus.DONE -> strings.blankStatusDone
            BlankRowStatus.SIGN_AT_COUNTER -> strings.blankStatusSignAtCounter
        }

    fun formatGeneralChecklistCountText(strings: AppStrings, count: Int): String =
        strings.generalChecklistCountTemplate.replace("{count}", count.toString())

    fun formatViewAllLabel(strings: AppStrings, count: Int): String =
        strings.viewAllBlanksTemplate.replace("{count}", count.toString())

    fun buildReadAllSpeech(
        formName: String,
        rows: List<FormBlankRow>,
        strings: AppStrings,
        isGeneralGuidanceOnly: Boolean = false
    ): String {
        val title = formName.trim().ifBlank { strings.blanksDialogTitle }
        val countSentence = if (isGeneralGuidanceOnly) {
            formatGeneralChecklistCountText(strings, rows.size)
        } else {
            formatCountText(strings, rows.size)
        }
        val prefix = if (isGeneralGuidanceOnly) {
            "${strings.generalGuidanceBadgeTitle}. "
        } else {
            ""
        }
        val intro = "$prefix$title. $countSentence."
        if (rows.isEmpty()) return intro

        val items = rows.joinToString(" ") { row ->
            val base = "${row.number}. ${row.field.fieldName}. ${ensureTerminalPunctuation(row.oneSentenceInstruction)}"
            if (!isGeneralGuidanceOnly && row.isLowConfidence) {
                "$base ${ensureTerminalPunctuation(strings.blanksCheckWithCounterStaff)}"
            } else {
                base
            }
        }
        return "$intro $items"
    }

    fun toSingleSimpleSentence(instruction: String, fallbackFieldName: String): String {
        val cleaned = instruction
            .replace("\r", " ")
            .replace("\n", " ")
            .replace(Regex("\\s+"), " ")
            .trim()
        if (cleaned.isBlank()) return fallbackFieldName.trim()

        var i = 0
        while (i < cleaned.length) {
            val ch = cleaned[i]
            if (ch == '।' || ch == '?' || ch == '!') {
                return cleaned.substring(0, i + 1).trim()
            }
            if (ch == '.') {
                val next = cleaned.getOrNull(i + 1)
                val isBoundary = next == null || next.isWhitespace()
                if (isBoundary && !endsWithAbbreviation(cleaned, i)) {
                    return cleaned.substring(0, i + 1).trim()
                }
            }
            i++
        }
        return cleaned
    }

    private fun endsWithAbbreviation(text: String, dotIndex: Int): Boolean {
        val start = (text.lastIndexOf(' ', dotIndex - 1) + 1).coerceAtLeast(0)
        val token = text.substring(start, dotIndex + 1).lowercase()
        return token in abbreviations
    }

    private fun ensureTerminalPunctuation(text: String): String {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return trimmed
        val last = trimmed.last()
        return if (last == '.' || last == '।' || last == '?' || last == '!') {
            trimmed
        } else {
            "$trimmed."
        }
    }
}
