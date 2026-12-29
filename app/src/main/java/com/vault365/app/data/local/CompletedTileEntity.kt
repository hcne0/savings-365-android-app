package com.vault365.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "completed_tiles")
data class CompletedTileEntity(
    @PrimaryKey
    val dayIndex: Int,
    val completedAtMillis: Long
)
