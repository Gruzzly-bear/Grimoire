package com.grimoire.app.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "codex_characters",
    indices = [Index(value = ["bookId", "normalizedName"], unique = true), Index(value = ["seriesKey", "normalizedName"])]
)
data class CharacterEntity(
    @PrimaryKey val id: String,
    val bookId: String,
    val seriesKey: String? = null,
    val normalizedName: String,
    val name: String,
    val aliases: String,
    val role: String,
    val description: String,
    val details: String,
    val spoilerWarning: String?,
    val sourcePackId: String?,
    val sourcePackCharacterId: String?,
    val userEdited: Boolean,
    val updatedAt: Long
)
