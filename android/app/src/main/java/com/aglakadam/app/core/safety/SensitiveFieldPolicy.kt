package com.aglakadam.app.core.safety

/**
 * Enforces Section 8 privacy & safety rules across storage, voice, and scanning:
 * 1. Never request, accept, or store OTP, PIN, CVV, MPIN, or passwords.
 * 2. Never write Aadhaar, PAN, or Bank Account numbers to persistent storage, logs, or PDFs.
 * 3. Mask sensitive ID patterns before any image or text leaves the phone.
 */
object SensitiveFieldPolicy {

    enum class Classification {
        FORBIDDEN_CREDENTIAL,
        VOLATILE_RAM_ONLY,
        PERSISTABLE_NON_SECRET
    }

    private val forbiddenKeywords = listOf(
        "otp", "one time password", "cvv", "cvc", "mpin", "tpin", "atm pin",
        "upi pin", "card pin", "debit pin", "credit pin", "secret pin",
        "password", "passcode", "secret question", "security code",
        "netbanking password", "internet banking password"
    )

    private val postalPinCodeRegex = Regex("""\b(postal\s+)?pin\s*code\b""", RegexOption.IGNORE_CASE)
    private val standalonePinRegex = Regex("""\bpin\b""", RegexOption.IGNORE_CASE)

    private val volatileIdKeywords = listOf(
        "aadhaar", "aadhar", "uidai", "uid number", "pan card", "pan no", "pan number",
        "permanent account number", "account no", "account number", "a/c no", "ac no",
        "acct no", "bank account", "savings account", "current account", "loan account"
    )

    // Exact standalone PAN token: 5 letters + 4 digits + 1 letter
    private val panRegex = Regex("""\b[A-Z]{5}\d{4}[A-Z]\b""", RegexOption.IGNORE_CASE)

    // 12-digit Aadhaar spaced or grouped (4-4-4 or continuous 12 digits)
    private val aadhaarRegex = Regex("""\b\d{4}[\s-]?\d{4}[\s-]?\d{4}\b""")

    // 9 to 18 digit continuous bank account numbers
    private val bankAccountRegex = Regex("""\b\d{9,18}\b""")

    // Indian IFSC code (public branch identifier, allowed in encrypted local drafts)
    private val ifscRegex = Regex("""^[A-Z]{4}0[A-Z0-9]{6}$""")

    fun classifyFieldLabel(label: String): Classification {
        val normalized = label.lowercase().trim()
        if (forbiddenKeywords.any { keyword -> containsWholePhrase(normalized, keyword) }) {
            return Classification.FORBIDDEN_CREDENTIAL
        }
        val withoutPostalPin = postalPinCodeRegex.replace(normalized, "")
        if (standalonePinRegex.containsMatchIn(withoutPostalPin)) {
            return Classification.FORBIDDEN_CREDENTIAL
        }
        if (volatileIdKeywords.any { keyword -> containsWholePhrase(normalized, keyword) }) {
            return Classification.VOLATILE_RAM_ONLY
        }
        return Classification.PERSISTABLE_NON_SECRET
    }

    fun isForbiddenCredentialRequest(text: String): Boolean =
        classifyFieldLabel(text) == Classification.FORBIDDEN_CREDENTIAL

    fun canPersistToDisk(fieldLabel: String): Boolean =
        classifyFieldLabel(fieldLabel) == Classification.PERSISTABLE_NON_SECRET

    fun isValidIfsc(ifsc: String): Boolean =
        ifscRegex.matches(ifsc.trim().uppercase())

    fun maskValueForDisplay(rawValue: String): String {
        val clean = rawValue.trim()
        if (clean.length <= 4) return "X".repeat(clean.length)
        val tail = clean.takeLast(4)
        return "X".repeat((clean.length - 4).coerceAtLeast(4)) + tail
    }

    fun redactSensitiveTokens(text: String): String {
        var result = aadhaarRegex.replace(text, "[MASKED_AADHAAR]")
        result = panRegex.replace(result, "[MASKED_PAN]")
        result = bankAccountRegex.replace(result, "[MASKED_NUMBER]")
        return result
    }

    fun containsBlockedPersonalIdDocument(ocrText: String): Boolean {
        val lower = ocrText.lowercase()
        val hasIdHeader = lower.contains("unique identification authority") ||
            lower.contains("government of india") && (lower.contains("aadhaar") || lower.contains("mera aadhaar")) ||
            lower.contains("income tax department") && lower.contains("permanent account number")
        return hasIdHeader || isForbiddenCredentialRequest(ocrText)
    }

    private fun containsWholePhrase(haystack: String, phrase: String): Boolean {
        val pattern = Regex("""\b${Regex.escape(phrase)}\b""", RegexOption.IGNORE_CASE)
        return pattern.containsMatchIn(haystack)
    }
}
