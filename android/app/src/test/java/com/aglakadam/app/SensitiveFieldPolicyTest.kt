package com.aglakadam.app

import com.aglakadam.app.core.model.DetectedFormField
import com.aglakadam.app.core.model.FormAnalysisResponse
import com.aglakadam.app.core.model.NormalizedBox
import com.aglakadam.app.core.safety.SensitiveFieldPolicy
import com.aglakadam.app.core.safety.SensitiveSessionVault
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SensitiveFieldPolicyTest {

    @Test
    fun blocksForbiddenCredentials() {
        val blockedLabels = listOf(
            "Enter OTP",
            "ATM PIN",
            "Enter PIN",
            "Card CVV",
            "UPI MPIN",
            "Netbanking Password"
        )
        blockedLabels.forEach { label ->
            assertEquals(
                SensitiveFieldPolicy.Classification.FORBIDDEN_CREDENTIAL,
                SensitiveFieldPolicy.classifyFieldLabel(label)
            )
            assertTrue(SensitiveFieldPolicy.isForbiddenCredentialRequest(label))
            assertFalse(SensitiveFieldPolicy.canPersistToDisk(label))
        }
        assertTrue(SensitiveFieldPolicy.canPersistToDisk("6-Digit PIN Code"))
        assertTrue(SensitiveFieldPolicy.canPersistToDisk("Address with PIN code"))
        assertTrue(SensitiveFieldPolicy.canPersistToDisk("Pin-Code"))
        assertTrue(SensitiveFieldPolicy.canPersistToDisk("Postal PIN-Code"))
        assertFalse(
            SensitiveFieldPolicy.isFieldRequestingForbiddenCredential(
                "Mobile Number",
                "Write your mobile number. Never share your OTP, PIN or password with anyone."
            )
        )
        assertTrue(
            SensitiveFieldPolicy.isFieldRequestingForbiddenCredential(
                "Verification",
                "Enter your 4-digit ATM PIN"
            )
        )
    }

    @Test
    fun formAnalysisFiltersAtmPinWhileKeepingPostalPinCode() {
        val box = NormalizedBox(ymin = 100, xmin = 100, ymax = 160, xmax = 500)
        val pinCodeField = DetectedFormField(
            fieldId = "f1",
            fieldName = "Pin-Code",
            page = 1,
            box = box,
            instruction = "Write 6-digit postal PIN code.",
            confidence = 0.94f
        )
        val atmPinField = DetectedFormField(
            fieldId = "f2",
            fieldName = "ATM PIN",
            page = 1,
            box = box,
            instruction = "Enter your 4-digit ATM PIN",
            confidence = 0.95f
        )
        val resp = FormAnalysisResponse(
            formName = "KYC Form",
            category = "BANK",
            totalPages = 1,
            overallConfidence = 0.91f,
            fields = listOf(pinCodeField, atmPinField)
        )
        val valid = resp.validatedFields()
        assertEquals(listOf("f1"), valid.map { it.fieldId })
    }

    @Test
    fun treatsAadhaarPanAndAccountNumbersAsVolatileOnly() {
        val volatileLabels = listOf(
            "Aadhaar Number",
            "PAN Number",
            "Savings Account No",
            "Bank Account Number"
        )
        volatileLabels.forEach { label ->
            assertEquals(
                SensitiveFieldPolicy.Classification.VOLATILE_RAM_ONLY,
                SensitiveFieldPolicy.classifyFieldLabel(label)
            )
            assertFalse(SensitiveFieldPolicy.canPersistToDisk(label))
        }
    }

    @Test
    fun allowsNonSecretFieldsAndIfscValidation() {
        assertEquals(
            SensitiveFieldPolicy.Classification.PERSISTABLE_NON_SECRET,
            SensitiveFieldPolicy.classifyFieldLabel("IFSC Code")
        )
        assertTrue(SensitiveFieldPolicy.canPersistToDisk("Applicant Full Name"))
        assertTrue(SensitiveFieldPolicy.isValidIfsc("SBIN0001234"))
        assertFalse(SensitiveFieldPolicy.isValidIfsc("SBIN1001234"))
        assertFalse(SensitiveFieldPolicy.isValidIfsc("SBIN00012"))
    }

    @Test
    fun masksAndRedactsSensitiveTokens() {
        assertEquals("XXXXXXXX9012", SensitiveFieldPolicy.maskValueForDisplay("123456789012"))
        val redacted = SensitiveFieldPolicy.redactSensitiveTokens(
            "Aadhaar 2345 6789 0123 PAN ABCDE1234F Acc 987654321012"
        )
        assertFalse(redacted.contains("2345 6789 0123"))
        assertFalse(redacted.contains("ABCDE1234F"))
        assertFalse(redacted.contains("987654321012"))
    }

    @Test
    fun detectsPersonalIdCardsBeforeUpload() {
        assertTrue(
            SensitiveFieldPolicy.containsBlockedPersonalIdDocument(
                "Government of India Unique Identification Authority of India"
            )
        )
        assertTrue(
            SensitiveFieldPolicy.containsBlockedPersonalIdDocument(
                "Income Tax Department Permanent Account Number"
            )
        )
        assertFalse(
            SensitiveFieldPolicy.containsBlockedPersonalIdDocument(
                "State Bank of India Deposit Pay-in Slip Amount in Words"
            )
        )
    }

    @Test
    fun vaultClearsVolatileValuesAndRejectsForbiddenCredentials() {
        val vault = SensitiveSessionVault()
        vault.putVolatileValue("Account Number", "123456789012")
        assertEquals("XXXXXXXX9012", vault.getMaskedPreview("Account Number"))
        vault.clearAll()
        assertNull(vault.getVolatileValue("Account Number"))

        var threw = false
        try {
            vault.putVolatileValue("ATM PIN", "1234")
        } catch (_: SecurityException) {
            threw = true
        }
        assertTrue(threw)
    }
}
