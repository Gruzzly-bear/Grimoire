package com.grimoire.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CharacterDao {
    @Query("SELECT * FROM codex_characters ORDER BY updatedAt")
    suspend fun allForBackup(): List<CharacterEntity>

    @Query("SELECT * FROM codex_characters WHERE bookId = :bookId ORDER BY name COLLATE NOCASE")
    fun observeForBook(bookId: String): Flow<List<CharacterEntity>>

    @Query("SELECT * FROM codex_characters WHERE seriesKey = :seriesKey ORDER BY name COLLATE NOCASE")
    fun observeForSeries(seriesKey: String): Flow<List<CharacterEntity>>

    @Query("SELECT * FROM codex_characters WHERE id = :id LIMIT 1")
    suspend fun findAny(id: String): CharacterEntity?

    @Query("SELECT * FROM codex_characters WHERE bookId = :bookId AND id = :id LIMIT 1")
    suspend fun find(bookId: String, id: String): CharacterEntity?

    @Query("SELECT * FROM codex_characters WHERE bookId = :bookId AND normalizedName = :normalizedName LIMIT 1")
    suspend fun findByName(bookId: String, normalizedName: String): CharacterEntity?

    @Query("SELECT * FROM codex_characters WHERE seriesKey = :seriesKey AND normalizedName = :normalizedName LIMIT 1")
    suspend fun findByNameInSeries(seriesKey: String, normalizedName: String): CharacterEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun put(character: CharacterEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putAll(characters: List<CharacterEntity>)

    @Query("DELETE FROM codex_characters WHERE bookId = :bookId AND id = :id")
    suspend fun delete(bookId: String, id: String)

    @Query("DELETE FROM codex_characters WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("SELECT * FROM codex_characters WHERE bookId = :bookId AND sourcePackId = :packId AND sourcePackCharacterId = :packCharacterId LIMIT 1")
    suspend fun findPackCharacter(bookId: String, packId: String, packCharacterId: String): CharacterEntity?

    @Query("SELECT * FROM codex_characters WHERE seriesKey = :seriesKey AND sourcePackId = :packId AND sourcePackCharacterId = :packCharacterId LIMIT 1")
    suspend fun findPackCharacterInSeries(seriesKey: String, packId: String, packCharacterId: String): CharacterEntity?

    @Query("UPDATE codex_characters SET seriesKey = :newSeriesKey WHERE seriesKey = :oldSeriesKey")
    suspend fun renameSeriesKey(oldSeriesKey: String, newSeriesKey: String)
}
