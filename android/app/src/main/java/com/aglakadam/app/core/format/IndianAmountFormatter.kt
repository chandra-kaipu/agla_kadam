package com.aglakadam.app.core.format

import java.util.Locale

/**
 * Formats rupee amounts in the Indian numbering system (Lakhs / Crores)
 * and converts them to exact Indian English words for bank/loan forms.
 * Example: 150000 -> "₹1,50,000" and "One lakh fifty thousand rupees only".
 */
object IndianAmountFormatter {

    private val units = arrayOf(
        "", "one", "two", "three", "four", "five", "six", "seven", "eight", "nine",
        "ten", "eleven", "twelve", "thirteen", "fourteen", "fifteen", "sixteen",
        "seventeen", "eighteen", "nineteen"
    )

    private val tens = arrayOf(
        "", "", "twenty", "thirty", "forty", "fifty", "sixty", "seventy", "eighty", "ninety"
    )

    fun parseDigits(input: String): Long? {
        val digitsOnly = input.replace("₹", "")
            .replace(",", "")
            .replace(" ", "")
            .trim()
        if (digitsOnly.isEmpty() || !digitsOnly.all { it.isDigit() }) return null
        return digitsOnly.toLongOrNull()?.takeIf { it in 0L..999_99_99_999L }
    }

    fun formatRupees(amount: Long): String {
        require(amount >= 0L) { "Amount cannot be negative" }
        val raw = amount.toString()
        if (raw.length <= 3) return "₹$raw"

        val lastThree = raw.takeLast(3)
        val rest = raw.dropLast(3)
        val grouped = buildString {
            var idx = rest.length
            while (idx > 0) {
                val start = (idx - 2).coerceAtLeast(0)
                if (isNotEmpty()) insert(0, ',')
                insert(0, rest.substring(start, idx))
                idx = start
            }
        }
        return "₹$grouped,$lastThree"
    }

    fun toEnglishWords(amount: Long): String {
        require(amount >= 0L) { "Amount cannot be negative" }
        if (amount == 0L) return "Zero rupees only"
        if (amount == 1L) return "One rupee only"

        val words = convertPositive(amount).trim()
        val capitalized = words.replaceFirstChar {
            if (it.isLowerCase()) it.titlecase(Locale.ENGLISH) else it.toString()
        }
        return "$capitalized rupees only"
    }

    private fun convertPositive(n: Long): String {
        if (n == 0L) return ""
        val sb = StringBuilder()

        val crores = n / 10_000_000L
        var rem = n % 10_000_000L
        if (crores > 0L) {
            sb.append(convertPositive(crores)).append(" crore ")
        }

        val lakhs = rem / 100_000L
        rem %= 100_000L
        if (lakhs > 0L) {
            sb.append(convertUnderThousand(lakhs.toInt())).append(" lakh ")
        }

        val thousands = rem / 1_000L
        rem %= 1_000L
        if (thousands > 0L) {
            sb.append(convertUnderThousand(thousands.toInt())).append(" thousand ")
        }

        if (rem > 0L) {
            sb.append(convertUnderThousand(rem.toInt()))
        }

        return sb.toString().trim().replace(Regex("""\s+"""), " ")
    }

    private fun convertUnderThousand(n: Int): String {
        if (n == 0) return ""
        val sb = StringBuilder()
        val hundreds = n / 100
        val tail = n % 100
        if (hundreds > 0) {
            sb.append(units[hundreds]).append(" hundred")
            if (tail > 0) sb.append(" ")
        }
        if (tail > 0) {
            if (tail < 20) {
                sb.append(units[tail])
            } else {
                sb.append(tens[tail / 10])
                if (tail % 10 > 0) {
                    sb.append(" ").append(units[tail % 10])
                }
            }
        }
        return sb.toString()
    }
}
