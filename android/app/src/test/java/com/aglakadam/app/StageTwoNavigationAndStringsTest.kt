package com.aglakadam.app

import com.aglakadam.app.core.i18n.StringCatalog
import com.aglakadam.app.core.model.AppLanguage
import com.aglakadam.app.core.model.ServiceDestination
import com.aglakadam.app.core.navigation.AglaKadamRoutes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StageTwoNavigationAndStringsTest {

    @Test
    fun allLanguagesHaveRequiredSafetyAndCurrencyStrings() {
        AppLanguage.entries.forEach { lang ->
            val strings = StringCatalog.forLanguage(lang)
            assertTrue(strings.notOfficialBanner.isNotBlank())
            assertTrue(strings.emergency112.contains("112"))
            assertTrue(strings.cyber1930.contains("1930"))
            assertTrue(strings.amountInputLabel.contains("₹"))
            assertFalse(strings.amountInputLabel.contains("$"))
            assertTrue(strings.helpSafetyList.size >= 4)
        }
    }

    @Test
    fun routeHelpersMapAllDestinationsSafely() {
        ServiceDestination.entries.forEach { dest ->
            val route = AglaKadamRoutes.checklist(dest)
            assertEquals("checklist/${dest.name}", route)
            assertEquals(dest, AglaKadamRoutes.parseDestination(dest.name))
        }
        assertEquals(ServiceDestination.BANK_DEPOSIT, AglaKadamRoutes.parseDestination("UNKNOWN"))
    }
}
