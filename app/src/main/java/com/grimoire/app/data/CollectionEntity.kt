package com.grimoire.app.data

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "collections", indices = [Index(value = ["name"], unique = true)])
data class CollectionEntity(
    @PrimaryKey val id: String,
    val name: String,
    val createdAt: Long
)

@Entity(
    tableName = "book_collections",
    primaryKeys = ["bookId", "collectionId"],
    indices = [Index("collectionId")],
    foreignKeys = [
        ForeignKey(entity = BookEntity::class, parentColumns = ["id"], childColumns = ["bookId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = CollectionEntity::class, parentColumns = ["id"], childColumns = ["collectionId"], onDelete = ForeignKey.CASCADE)
    ]
)
data class BookCollectionEntity(val bookId: String, val collectionId: String)

@Dao
interface CollectionDao {
    @Query("SELECT * FROM collections WHERE name = :name COLLATE NOCASE LIMIT 1")
    suspend fun findByName(name: String): CollectionEntity?

    @Query("SELECT * FROM collections ORDER BY createdAt")
    suspend fun allForBackup(): List<CollectionEntity>

    @Query("SELECT * FROM book_collections")
    suspend fun allMembershipsForBackup(): List<BookCollectionEntity>

    @Query("SELECT * FROM collections ORDER BY name COLLATE NOCASE")
    fun observeAll(): Flow<List<CollectionEntity>>

    @Query("SELECT collectionId FROM book_collections WHERE bookId = :bookId")
    suspend fun collectionIdsForBook(bookId: String): List<String>

    @Query("SELECT bookId FROM book_collections WHERE collectionId = :collectionId")
    suspend fun bookIds(collectionId: String): List<String>

    @Query("SELECT * FROM book_collections")
    fun observeMemberships(): Flow<List<BookCollectionEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun create(collection: CollectionEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addBook(membership: BookCollectionEntity)

    @Query("DELETE FROM book_collections WHERE bookId = :bookId AND collectionId = :collectionId")
    suspend fun removeBook(bookId: String, collectionId: String)

    @Query("DELETE FROM collections WHERE id = :id")
    suspend fun delete(id: String)
}
