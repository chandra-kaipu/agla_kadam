package com.aglakadam.app.core.navigation

import com.aglakadam.app.core.model.ServiceDestination

object AglaKadamRoutes {
    const val SETUP = "setup"
    const val HOME = "home"
    const val BANK = "bank"
    const val CAR = "car"
    const val POLICE = "police"
    const val SETTINGS = "settings"
    const val HELP = "help"
    const val PROFILE = "profile"
    const val CHECKLIST_PATTERN = "checklist/{serviceCode}"
    const val SCAN_PATTERN = "scan/{serviceCode}"
    const val GUIDED_FILL_PATTERN = "guided/{serviceCode}"
    const val REVIEW_COUNTER_PATTERN = "review/{serviceCode}"
    const val LL_MOCK_TEST = "ll_mock_test"
    const val DL_EXPIRY = "dl_expiry"
    const val LOST_ITEM = "lost_item"
    const val COMPLAINT_PDF = "complaint_pdf"

    fun checklist(destination: ServiceDestination): String = "checklist/${destination.name}"

    fun scan(destination: ServiceDestination): String = "scan/${destination.name}"

    fun guidedFill(destination: ServiceDestination): String = "guided/${destination.name}"

    fun reviewCounter(destination: ServiceDestination): String = "review/${destination.name}"

    fun parseDestination(serviceCode: String?): ServiceDestination =
        ServiceDestination.entries.firstOrNull { it.name == serviceCode }
            ?: ServiceDestination.BANK_DEPOSIT
}
