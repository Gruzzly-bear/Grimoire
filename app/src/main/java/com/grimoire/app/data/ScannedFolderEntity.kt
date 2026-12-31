package com.grimoire.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "scanned_folders")
data class ScannedFolderEntity(
    @PrimaryKey val uri: String,
    val name: String,
    val lastScannedAt: Long
)
