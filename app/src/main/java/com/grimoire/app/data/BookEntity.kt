package com.grimoire.app.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "books", indices = [Index(value = ["contentHash"], unique = true)])
data class BookEntity(
    @PrimaryKey val id: String,
    val title: String,
    val authors: String,
    val coverPath: String? = null,
    val sourceUri: String? = null,
    val sourceTreeUri: String? = null,
    val sourceDisplayName: String? = null,
    val sourceAvailable: Boolean? = null,
    val filePath: String,
    val contentHash: String,
    val importedAt: Long,
    val lastOpenedAt: Long? = null,
    val locatorJson: String? = null,
    val preferencesJson: String? = null,
    val publisher: String? = null,
    val published: String? = null,
    val language: String? = null,
    val description: String? = null,
    val identifier: String? = null,
    val series: String? = null,
    val seriesIndex: String? = null,
    val genre: String? = null,
    val tags: String? = null,
    val seriesGroup: String? = null,
    val universe: String? = null
)
