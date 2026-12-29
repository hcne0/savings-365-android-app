package com.vault365.app.data.preferences

import com.vault365.app.domain.SavingsMode
import com.vault365.app.domain.ThemeMode
import kotlinx.coroutines.flow.Flow

data class UserPreferences(
    val savingsMode: SavingsMode = SavingsMode.ROUNDED_TENS,
    val themeMode: ThemeMode = ThemeMode.DARK_SAGE
)

/** Abstraction over DataStore so the repository can be exercised in plain JVM unit tests. */
interface PreferencesStore {
    val preferencesFlow: Flow<UserPreferences>
    suspend fun getCurrentPreferences(): UserPreferences
    suspend fun setSavingsMode(mode: SavingsMode)
    suspend fun setThemeMode(mode: ThemeMode)
}
