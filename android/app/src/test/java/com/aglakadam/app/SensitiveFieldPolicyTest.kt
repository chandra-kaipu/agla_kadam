package com.aglakadam.app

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
