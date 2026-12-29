package com.vault365.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface CompletedTileDao {

    @Query("SELECT * FROM completed_tiles ORDER BY dayIndex ASC")
    fun observeAll(): Flow<List<CompletedTileEntity>>

    @Query("SELECT * FROM completed_tiles ORDER BY dayIndex ASC")
    suspend fun getAll(): List<CompletedTileEntity>

    @Query("SELECT * FROM completed_tiles WHERE dayIndex = :dayIndex LIMIT 1")
    suspend fun getByDayIndex(dayIndex: Int): CompletedTileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(tile: CompletedTileEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(tiles: List<CompletedTileEntity>)

    @Query("DELETE FROM completed_tiles WHERE dayIndex = :dayIndex")
    suspend fun deleteByDayIndex(dayIndex: Int)

    @Query("DELETE FROM completed_tiles WHERE dayIndex IN (:dayIndices)")
    suspend fun deleteByDayIndices(dayIndices: List<Int>)

    @Query("DELETE FROM completed_tiles")
    suspend fun deleteAll()

    @Transaction
    suspend fun replaceAll(tiles: List<CompletedTileEntity>) {
        deleteAll()
        if (tiles.isNotEmpty()) {
            upsertAll(tiles)
        }
    }
}
