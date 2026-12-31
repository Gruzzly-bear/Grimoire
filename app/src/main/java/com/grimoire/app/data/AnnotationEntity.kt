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

@Entity(
    tableName = "annotations",
    indices = [Index("bookId"), Index(value = ["bookId", "createdAt"])],
    foreignKeys = [ForeignKey(entity = BookEntity::class, parentColumns = ["id"], childColumns = ["bookId"], onDelete = ForeignKey.CASCADE)]
)
data class AnnotationEntity(
    @PrimaryKey val id: String,
    val bookId: String,
    val locatorJson: String,
    val kind: String,
    val selectedText: String? = null,
    val note: String? = null,
    val color: Int = 0xFFFFD54F.toInt(),
    val createdAt: Long
)

@Dao
interface AnnotationDao {
    @Query("SELECT * FROM annotations ORDER BY createdAt")
    suspend fun allForBackup(): List<AnnotationEntity>

    @Query("SELECT * FROM annotations ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<AnnotationEntity>>

    @Query("SELECT * FROM annotations WHERE bookId = :bookId ORDER BY createdAt DESC")
    fun observeBook(bookId: String): Flow<List<AnnotationEntity>>

    @Query("SELECT * FROM annotations WHERE bookId = :bookId ORDER BY createdAt DESC")
    suspend fun forBook(bookId: String): List<AnnotationEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(annotation: AnnotationEntity)

    @Query("UPDATE annotations SET note = :note WHERE id = :id")
    suspend fun saveNote(id: String, note: String?)

    @Query("DELETE FROM annotations WHERE id = :id")
    suspend fun delete(id: String)
}
