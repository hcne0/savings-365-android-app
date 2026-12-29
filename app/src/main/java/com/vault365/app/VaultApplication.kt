package com.vault365.app

import android.app.Application
import com.vault365.app.data.VaultRepository
import com.vault365.app.data.local.VaultDatabase
import com.vault365.app.data.preferences.UserPreferencesRepository

class VaultApplication : Application() {
    private val database: VaultDatabase by lazy { VaultDatabase.getInstance(this) }
    private val preferencesRepository: UserPreferencesRepository by lazy { UserPreferencesRepository(this) }
    val repository: VaultRepository by lazy {
        VaultRepository(
            completedTileDao = database.completedTileDao(),
            preferencesStore = preferencesRepository
        )
    }
}
