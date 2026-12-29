package com.vault365.app.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.vault365.app.domain.SavingsMode
import com.vault365.app.domain.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.vaultDataStore: DataStore<Preferences> by preferencesDataStore(name = "vault365_preferences")

data class UserPreferences(
    val savingsMode: SavingsMode = SavingsMode.ROUNDED_TENS,
    val themeMode: ThemeMode = ThemeMode.DARK_SAGE
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val SAVINGS_MODE = stringPreferencesKey("savings_mode")
        val THEME_MODE = stringPreferencesKey("theme_mode")
    }

    val preferencesFlow: Flow<UserPreferences> = context.vaultDataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            UserPreferences(
                savingsMode = parseSavingsMode(prefs[Keys.SAVINGS_MODE]),
                themeMode = parseThemeMode(prefs[Keys.THEME_MODE])
            )
        }

    suspend fun getCurrentPreferences(): UserPreferences = preferencesFlow.first()

    suspend fun setSavingsMode(mode: SavingsMode) {
        context.vaultDataStore.edit { prefs ->
            prefs[Keys.SAVINGS_MODE] = mode.name
        }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.vaultDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.name
        }
    }

    companion object {
        fun parseSavingsMode(raw: String?): SavingsMode {
            return SavingsMode.entries.firstOrNull { it.name == raw } ?: SavingsMode.ROUNDED_TENS
        }

        fun parseThemeMode(raw: String?): ThemeMode {
            return ThemeMode.entries.firstOrNull { it.name == raw } ?: ThemeMode.DARK_SAGE
        }
    }
}
