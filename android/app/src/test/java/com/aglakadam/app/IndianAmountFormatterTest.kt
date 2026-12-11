package com.aglakadam.app

import com.aglakadam.app.core.format.IndianAmountFormatter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class IndianAmountFormatterTest {

    @Test
    fun formatsExampleOneLakhFiftyThousand() {
        assertEquals("₹1,50,000", IndianAmountFormatter.formatRupees(150_000L))
        assertEquals(
            "One lakh fifty thousand rupees only",
            IndianAmountFormatter.toEnglishWords(150_000L)
        )
    }

    @Test
    fun formatsCroresLakhsThousandsCorrectly() {
        assertEquals("₹1,23,45,678", IndianAmountFormatter.formatRupees(12_345_678L))
        assertEquals(
            "One crore twenty three lakh forty five thousand six hundred seventy eight rupees only",
            IndianAmountFormatter.toEnglishWords(12_345_678L)
        )
    }

    @Test
    fun handlesBoundaryAmounts() {
        assertEquals("₹0", IndianAmountFormatter.formatRupees(0L))
        assertEquals("Zero rupees only", IndianAmountFormatter.toEnglishWords(0L))
        assertEquals("₹1", IndianAmountFormatter.formatRupees(1L))
        assertEquals("One rupee only", IndianAmountFormatter.toEnglishWords(1L))
        assertEquals("₹999", IndianAmountFormatter.formatRupees(999L))
        assertEquals("₹1,000", IndianAmountFormatter.formatRupees(1_000L))
    }

    @Test
    fun parsesFormattedInputsSafely() {
        assertEquals(150_000L, IndianAmountFormatter.parseDigits("₹ 1,50,000"))
        assertNull(IndianAmountFormatter.parseDigits("abc"))
        assertNull(IndianAmountFormatter.parseDigits(""))
    }
}
