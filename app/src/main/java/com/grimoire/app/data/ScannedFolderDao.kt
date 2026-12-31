package com.grimoire.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ScannedFolderDao {
    @Query("SELECT * FROM scanned_folders ORDER BY lower(name)")
    fun observeAll(): Flow<List<ScannedFolderEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun save(folder: ScannedFolderEntity)
}
