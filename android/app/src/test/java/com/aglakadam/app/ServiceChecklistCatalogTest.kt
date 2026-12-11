package com.aglakadam.app

import com.aglakadam.app.core.data.catalog.ServiceChecklistCatalog
import com.aglakadam.app.core.model.AppLanguage
import com.aglakadam.app.core.model.ServiceDestination
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ServiceChecklistCatalogTest {

    @Test
    fun allServicesHaveCompleteChecklistsAndOfficialHttpsSourcesInAllLanguages() {
        for (lang in AppLanguage.entries) {
            for (dest in ServiceDestination.entries) {
                val guidance = ServiceChecklistCatalog.getGuidance(dest, lang, "Telangana")
                assertTrue("Title blank for $dest/$lang", guidance.title.isNotBlank())
                assertTrue("Documents empty for $dest/$lang", guidance.documentsToCarry.isNotEmpty())
                assertTrue("Rules empty for $dest/$lang", guidance.keyRulesAndWarnings.isNotEmpty())
                assertTrue(
                    "Non-HTTPS source for $dest/$lang: ${guidance.officialSourceUrl}",
                    guidance.officialSourceUrl.startsWith("https://")
                )
                assertEquals(ServiceChecklistCatalog.LAST_VERIFIED_DATE, guidance.lastCheckedDate)
                assertFalse(
                    "Currency must use rupee symbol, not dollar: $dest/$lang",
                    guidance.documentsToCarry.any { it.contains("$") }
                )
            }
        }
    }

    @Test
    fun enforcesDomainSpecificIndianRules() {
        val renewalEn = ServiceChecklistCatalog.getGuidance(ServiceDestination.CAR_DL_RENEWAL, AppLanguage.ENGLISH)
        assertTrue(renewalEn.documentsToCarry.any { it.contains("Form 1A") && it.contains("40") })

        val ownershipEn = ServiceChecklistCatalog.getGuidance(ServiceDestination.CAR_OWNERSHIP_TRANSFER, AppLanguage.ENGLISH)
        assertTrue(ownershipEn.documentsToCarry.any { it.contains("Form 29") && it.contains("Form 30") })

        val borrowEn = ServiceChecklistCatalog.getGuidance(ServiceDestination.BANK_BORROW, AppLanguage.ENGLISH)
        assertTrue(borrowEn.keyRulesAndWarnings.any { it.contains("cannot promise approval", ignoreCase = true) })
    }
}
