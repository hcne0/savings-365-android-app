package com.vault365.app.data

import com.vault365.app.data.backup.BackupSerializer
import com.vault365.app.data.local.CompletedTileDao
import com.vault365.app.data.local.CompletedTileEntity
import com.vault365.app.data.preferences.PreferencesStore
import com.vault365.app.data.preferences.UserPreferences
import com.vault365.app.domain.CommitBatch
import com.vault365.app.domain.SavingsMode
import com.vault365.app.domain.ThemeMode
import kotlinx.coroutines.flow.Flow

class VaultRepository(
    private val completedTileDao: CompletedTileDao,
    private val preferencesStore: PreferencesStore
) {
    val completedTilesFlow: Flow<List<CompletedTileEntity>> = completedTileDao.observeAll()
    val preferencesFlow: Flow<UserPreferences> = preferencesStore.preferencesFlow

    /** Saves every not-yet-saved day in [dayIndices] with one shared timestamp. */
    suspend fun commitBatch(
        dayIndices: List<Int>,
        timestampMillis: Long = System.currentTimeMillis()
    ): CommitBatch? {
        val alreadyCompleted = completedTileDao.getAll().mapTo(HashSet()) { it.dayIndex }
        val batch = CommitBatch.plan(dayIndices, alreadyCompleted, timestampMillis) ?: return null
        completedTileDao.upsertAll(
            batch.dayIndices.map { CompletedTileEntity(dayIndex = it, completedAtMillis = batch.committedAtMillis) }
        )
        return batch
    }

    /** Reverts only the tiles that still carry this batch's timestamp. Returns how many were reverted. */
    suspend fun undoBatch(batch: CommitBatch): Int {
        val current = completedTileDao.getAll().associate { it.dayIndex to it.completedAtMillis }
        val targets = batch.undoTargets(current)
        if (targets.isNotEmpty()) {
            completedTileDao.deleteByDayIndices(targets)
        }
        return targets.size
    }

    /** Unchecks a tile and returns its previous timestamp (for Undo), or `null` if it was not saved. */
    suspend fun uncheck(dayIndex: Int): Long? {
        val existing = completedTileDao.getByDayIndex(dayIndex) ?: return null
        completedTileDao.deleteByDayIndex(dayIndex)
        return existing.completedAtMillis
    }

    suspend fun restoreTile(dayIndex: Int, completedAtMillis: Long) {
        completedTileDao.upsert(CompletedTileEntity(dayIndex = dayIndex, completedAtMillis = completedAtMillis))
    }

    suspend fun resetChallenge() {
        completedTileDao.deleteAll()
    }

    suspend fun setSavingsMode(mode: SavingsMode) {
        preferencesStore.setSavingsMode(mode)
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        preferencesStore.setThemeMode(mode)
    }

    suspend fun exportBackupJson(): String {
        val prefs = preferencesStore.getCurrentPreferences()
        val tiles = completedTileDao.getAll()
        return BackupSerializer.encode(
            savingsMode = prefs.savingsMode,
            themeMode = prefs.themeMode,
            tiles = tiles
        )
    }

    suspend fun importBackupJson(rawJson: String): Result<Int> {
        return BackupSerializer.decode(rawJson).map { decoded ->
            completedTileDao.replaceAll(decoded.tiles)
            preferencesStore.setSavingsMode(decoded.savingsMode)
            preferencesStore.setThemeMode(decoded.themeMode)
            decoded.tiles.size
        }
    }
}
