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

    private val postalPinCodeRegex = Regex("""\b(?:postal[\s-]+)?pin[\s-]*code\b""", RegexOption.IGNORE_CASE)
    private val standalonePinRegex = Regex("""\bpin\b""", RegexOption.IGNORE_CASE)
    private val safetyDisclaimerRegex = Regex(
        """\b(?:never|do\s+not|don't|dont|please\s+do\s+not|avoid)\s+(?:share|disclose|tell|reveal|give|write|enter|type|mention|provide)\b[^.!?;]*""",
        RegexOption.IGNORE_CASE
    )

    private val volatileIdKeywords = listOf(
        "aadhaar number", "aadhaar card", "aadhar number", "aadhar card",
        "aadhaar", "aadhar", "uidai", "uid number", "pan card", "pan no", "pan number",
        "permanent account number", "account no", "account number", "a/c no", "ac no",
        "acct no", "bank account", "savings account", "current account", "loan account"
    )

    private val localizedVolatilePhrases = listOf(
        // Hindi Aadhaar / PAN / Account number phrases (avoids false-matching खाताधारक का नाम)
        "आधार नंबर", "आधार संख्या", "आधार कार्ड",
        "पैन नंबर", "पैन संख्या", "पैन कार्ड",
        "खाता नंबर", "खाता संख्या", "बैंक खाता",
        // Telugu Aadhaar / PAN / Account number phrases (avoids false-matching ఖాతాదారు పేరు)
        "ఆధార్ నంబర్", "ఆధార్ సంఖ్య", "ఆధార్ కార్డు",
        "పాన్ నంబర్", "పాన్ సంఖ్య", "పాన్ కార్డు",
        "ఖాతా నంబర్", "ఖాతా సంఖ్య", "బ్యాంక్ ఖాతా"
    )

    private val referenceNameAsOnIdRegex = Regex(
        """\b(?:name\b.*?\b(?:as\s+on|per|according\s+to)|(?:as\s+on|per|according\s+to)\s+(?:passbook\s*/\s*)?(?:aadhaar|aadhar|pan)\b)""",
        RegexOption.IGNORE_CASE
    )
    private val standalonePanWordRegex = Regex("""\bpan\b""", RegexOption.IGNORE_CASE)

    // Exact standalone PAN token: 5 letters + 4 digits + 1 letter
    private val panRegex = Regex("""\b[A-Z]{5}\d{4}[A-Z]\b""", RegexOption.IGNORE_CASE)

    // 12-digit Aadhaar spaced or grouped (4-4-4 or continuous 12 digits)
    private val aadhaarRegex = Regex("""\b\d{4}[\s-]?\d{4}[\s-]?\d{4}\b""")

    // 9 to 18 digit continuous bank account numbers
    private val bankAccountRegex = Regex("""\b\d{9,18}\b""")

    // Indian IFSC code (public branch identifier, allowed in encrypted local drafts)
    private val ifscRegex = Regex("""^[A-Z]{4}0[A-Z0-9]{6}$""")

    fun classifyFieldLabel(label: String, inputKind: String = "text"): Classification {
        val normalized = label.lowercase().trim()
        val withoutDisclaimers = safetyDisclaimerRegex.replace(normalized, " ")
        val withoutPostalPin = postalPinCodeRegex.replace(withoutDisclaimers, " ")

        if (forbiddenKeywords.any { keyword -> containsWholePhrase(withoutPostalPin, keyword) }) {
            return Classification.FORBIDDEN_CREDENTIAL
        }
        if (standalonePinRegex.containsMatchIn(withoutPostalPin)) {
            return Classification.FORBIDDEN_CREDENTIAL
        }
        if (inputKind == "account_number") {
            return Classification.VOLATILE_RAM_ONLY
        }
        if (localizedVolatilePhrases.any { phrase -> normalized.contains(phrase) }) {
            return Classification.VOLATILE_RAM_ONLY
        }
        val cleanedNameRef = if (referenceNameAsOnIdRegex.containsMatchIn(normalized) &&
            !normalized.contains("number") && !normalized.contains("card") && !normalized.contains("no")
        ) {
            normalized.replace("aadhaar", " ").replace("aadhar", " ")
        } else {
            normalized
        }
        if (volatileIdKeywords.any { keyword -> containsWholePhrase(cleanedNameRef, keyword) } ||
            standalonePanWordRegex.containsMatchIn(cleanedNameRef)
        ) {
            return Classification.VOLATILE_RAM_ONLY
        }
        return Classification.PERSISTABLE_NON_SECRET
    }

    fun isForbiddenCredentialRequest(text: String): Boolean =
        classifyFieldLabel(text) == Classification.FORBIDDEN_CREDENTIAL

    /**
     * Checks whether a form box / instruction actively asks the user for a secret credential.
     * Safety warnings ("Never share your OTP, PIN or password") and postal "PIN Code" are allowed.
     */
    fun isFieldRequestingForbiddenCredential(fieldName: String, instruction: String = ""): Boolean {
        if (isForbiddenCredentialRequest(fieldName)) return true
        val cleanedInstruction = safetyDisclaimerRegex.replace(instruction.lowercase(), " ")
            .let { postalPinCodeRegex.replace(it, " ") }
        return forbiddenKeywords.any { keyword -> containsWholePhrase(cleanedInstruction, keyword) } ||
            standalonePinRegex.containsMatchIn(cleanedInstruction)
    }

    fun canPersistToDisk(fieldLabel: String, inputKind: String = "text"): Boolean =
        classifyFieldLabel(fieldLabel, inputKind) == Classification.PERSISTABLE_NON_SECRET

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
        return lower.contains("unique identification authority") ||
            (lower.contains("government of india") && (lower.contains("aadhaar") || lower.contains("mera aadhaar"))) ||
            (lower.contains("income tax department") && lower.contains("permanent account number"))
    }

    private fun containsWholePhrase(haystack: String, phrase: String): Boolean {
        val pattern = Regex("""\b${Regex.escape(phrase)}\b""", RegexOption.IGNORE_CASE)
        return pattern.containsMatchIn(haystack)
    }
}
