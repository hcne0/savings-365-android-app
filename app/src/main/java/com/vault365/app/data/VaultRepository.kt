package com.vault365.app.data

import com.vault365.app.data.backup.BackupSerializer
import com.vault365.app.data.local.CompletedTileDao
import com.vault365.app.data.local.CompletedTileEntity
import com.vault365.app.data.preferences.UserPreferences
import com.vault365.app.data.preferences.UserPreferencesRepository
import com.vault365.app.domain.SavingsMode
import com.vault365.app.domain.ThemeMode
import kotlinx.coroutines.flow.Flow

class VaultRepository(
    private val completedTileDao: CompletedTileDao,
    private val preferencesRepository: UserPreferencesRepository
) {
    val completedTilesFlow: Flow<List<CompletedTileEntity>> = completedTileDao.observeAll()
    val preferencesFlow: Flow<UserPreferences> = preferencesRepository.preferencesFlow

    suspend fun markCompleted(dayIndex: Int, timestampMillis: Long = System.currentTimeMillis()) {
        completedTileDao.upsert(CompletedTileEntity(dayIndex = dayIndex, completedAtMillis = timestampMillis))
    }

    suspend fun markAllCompleted(dayIndices: List<Int>, timestampMillis: Long = System.currentTimeMillis()) {
        if (dayIndices.isEmpty()) return
        val entities = dayIndices.map { CompletedTileEntity(dayIndex = it, completedAtMillis = timestampMillis) }
        completedTileDao.upsertAll(entities)
    }

    suspend fun unmarkCompleted(dayIndex: Int) {
        completedTileDao.deleteByDayIndex(dayIndex)
    }

    suspend fun unmarkAll(dayIndices: List<Int>) {
        if (dayIndices.isEmpty()) return
        completedTileDao.deleteByDayIndices(dayIndices)
    }

    suspend fun resetChallenge() {
        completedTileDao.deleteAll()
    }

    suspend fun setSavingsMode(mode: SavingsMode) {
        preferencesRepository.setSavingsMode(mode)
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        preferencesRepository.setThemeMode(mode)
    }

    suspend fun exportBackupJson(): String {
        val prefs = preferencesRepository.getCurrentPreferences()
        val tiles = completedTileDao.getAll()
        return BackupSerializer.encode(
            savingsMode = prefs.savingsMode,
            themeMode = prefs.themeMode,
            tiles = tiles
        )
    }

    suspend fun importBackupJson(rawJson: String): Result<Int> {
        val decodedResult = BackupSerializer.decode(rawJson)
        return decodedResult.map { decoded ->
            completedTileDao.replaceAll(decoded.tiles)
            preferencesRepository.setSavingsMode(decoded.savingsMode)
            preferencesRepository.setThemeMode(decoded.themeMode)
            decoded.tiles.size
        }
    }
}
