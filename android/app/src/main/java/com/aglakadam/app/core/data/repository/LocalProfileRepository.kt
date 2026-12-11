package com.aglakadam.app.core.data.repository

import com.aglakadam.app.core.data.local.LocalProfileDao
import com.aglakadam.app.core.data.local.LocalProfileEntity
import com.aglakadam.app.core.safety.SensitiveFieldPolicy
import kotlinx.coroutines.flow.Flow

/**
 * Stores ONLY non-secret basic details (Name, Guardian, DOB, Address, PIN, State)
 * inside encrypted Room. Automatically redacts any Aadhaar/PAN/account patterns.
 */
class LocalProfileRepository(private val dao: LocalProfileDao) {

    fun observeProfile(): Flow<LocalProfileEntity?> = dao.observeProfile()

    suspend fun saveSafeProfile(
        fullName: String,
        guardianName: String,
        dateOfBirth: String,
        address: String,
        pinCode: String,
        homeState: String,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        val allText = "$fullName $guardianName $dateOfBirth $address $pinCode"
        if (SensitiveFieldPolicy.isForbiddenCredentialRequest(allText)) {
            throw SecurityException("Credentials (OTP/PIN/CVV/password) are never allowed in profile")
        }

        dao.upsertProfile(
            LocalProfileEntity(
                id = 1,
                fullName = SensitiveFieldPolicy.redactSensitiveTokens(fullName.trim()),
                guardianName = SensitiveFieldPolicy.redactSensitiveTokens(guardianName.trim()),
                dateOfBirth = SensitiveFieldPolicy.redactSensitiveTokens(dateOfBirth.trim()),
                address = SensitiveFieldPolicy.redactSensitiveTokens(address.trim()),
                pinCode = pinCode.filter { it.isDigit() }.take(6),
                homeState = homeState.trim(),
                updatedAtMillis = nowMillis
            )
        )
    }

    suspend fun clearProfile() {
        dao.deleteAll()
    }
}
