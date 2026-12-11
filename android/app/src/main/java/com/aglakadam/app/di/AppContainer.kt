package com.aglakadam.app.di

import android.content.Context
import com.aglakadam.app.core.data.local.AglaKadamDatabase
import com.aglakadam.app.core.data.repository.FormDraftRepository
import com.aglakadam.app.core.data.repository.LocalProfileRepository
import com.aglakadam.app.core.network.BackendClient
import com.aglakadam.app.core.preferences.UserPreferencesRepository
import com.aglakadam.app.core.safety.SensitiveSessionVault
import com.aglakadam.app.core.scanning.ScanStorage
import com.aglakadam.app.core.security.DatabaseKeyProvider
import com.aglakadam.app.core.voice.StageOneVoiceSpeaker

class AppContainer(context: Context) {
    val keyProvider = DatabaseKeyProvider(context)
    val sensitiveVault = SensitiveSessionVault()
    val preferencesRepository = UserPreferencesRepository(context)
    val scanStorage = ScanStorage(context)
    val database: AglaKadamDatabase by lazy {
        AglaKadamDatabase.createEncrypted(context, keyProvider)
    }
    val draftRepository: FormDraftRepository by lazy {
        FormDraftRepository(database.formDraftDao(), sensitiveVault)
    }
    val localProfileRepository: LocalProfileRepository by lazy {
        LocalProfileRepository(database.localProfileDao())
    }
    val backendClient = BackendClient()
    val voiceSpeaker = StageOneVoiceSpeaker(context)
}
