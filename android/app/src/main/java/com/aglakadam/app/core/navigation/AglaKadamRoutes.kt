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

    fun checklist(destination: ServiceDestination): String = "checklist/${destination.name}"

    fun scan(destination: ServiceDestination): String = "scan/${destination.name}"

    fun parseDestination(serviceCode: String?): ServiceDestination =
        ServiceDestination.entries.firstOrNull { it.name == serviceCode }
            ?: ServiceDestination.BANK_DEPOSIT
}
