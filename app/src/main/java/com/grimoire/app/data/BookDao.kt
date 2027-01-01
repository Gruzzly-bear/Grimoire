package com.grimoire.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface BookDao {
    @Query("SELECT * FROM books ORDER BY COALESCE(lastOpenedAt, importedAt) DESC")
    fun observeAll(): Flow<List<BookEntity>>

    @Query("SELECT * FROM books WHERE id = :id LIMIT 1")
    suspend fun findById(id: String): BookEntity?

    @Query("SELECT * FROM books WHERE contentHash = :contentHash LIMIT 1")
    suspend fun findByHash(contentHash: String): BookEntity?

    @Query("SELECT * FROM books WHERE sourceUri = :sourceUri LIMIT 1")
    suspend fun findBySourceUri(sourceUri: String): BookEntity?

    @Query("SELECT * FROM books WHERE lower(trim(identifier)) = lower(trim(:identifier)) AND trim(coalesce(identifier, '')) != '' LIMIT 1")
    suspend fun findByIdentifier(identifier: String): BookEntity?

    @Query("SELECT * FROM books WHERE lower(trim(title)) = lower(trim(:title))")
    suspend fun findByTitle(title: String): List<BookEntity>

    @Query("SELECT universe FROM books WHERE lower(trim(series)) = lower(trim(:series)) AND trim(coalesce(universe, '')) != '' LIMIT 1")
    suspend fun findUniverseForSeries(series: String): String?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(book: BookEntity)

    @Query("SELECT * FROM books ORDER BY importedAt")
    suspend fun allForBackup(): List<BookEntity>

    @Update
    suspend fun update(book: BookEntity)

    @Query("UPDATE books SET locatorJson = :locatorJson WHERE id = :id")
    suspend fun saveLocator(id: String, locatorJson: String)

    @Query("UPDATE books SET preferencesJson = :preferencesJson WHERE id = :id")
    suspend fun savePreferences(id: String, preferencesJson: String)

    @Query("UPDATE books SET title = :title, authors = :authors, publisher = COALESCE(:publisher, publisher), published = COALESCE(:published, published), language = COALESCE(:language, language), description = COALESCE(:description, description), identifier = COALESCE(:identifier, identifier), coverPath = COALESCE(:coverPath, coverPath) WHERE id = :id")
    suspend fun updateMetadata(id: String, title: String, authors: String, publisher: String?, published: String?, language: String?, description: String?, identifier: String?, coverPath: String?)

    @Query("UPDATE books SET series = :series, seriesIndex = :seriesIndex WHERE id = :id AND (series IS NULL OR trim(series) = '')")
    suspend fun updateSeriesIfBlank(id: String, series: String, seriesIndex: String?)

    @Query("UPDATE books SET series = :series, seriesIndex = COALESCE(:seriesIndex, NULLIF(trim(seriesIndex), '')) WHERE id = :id")
    suspend fun updateSeriesCanonical(id: String, series: String, seriesIndex: String?)

    @Query("UPDATE books SET title = :title, authors = :authors, publisher = :publisher, published = :published, language = :language, description = :description, identifier = :identifier, series = :series, seriesIndex = :seriesIndex, genre = :genre, tags = :tags WHERE id = :id")
    suspend fun updateBookDetails(id: String, title: String, authors: String, publisher: String?, published: String?, language: String?, description: String?, identifier: String?, series: String?, seriesIndex: String?, genre: String?, tags: String?)

    @Query("UPDATE books SET series = :series, seriesIndex = :seriesIndex, genre = :genre, tags = :tags, seriesGroup = :seriesGroup, universe = :universe WHERE id = :id")
    suspend fun updateSeriesOrganization(id: String, series: String, seriesIndex: String?, genre: String?, tags: String?, seriesGroup: String?, universe: String?)

    @Query("UPDATE books SET authors = COALESCE(NULLIF(trim(:authors), ''), authors), series = COALESCE(NULLIF(trim(:series), ''), series), genre = COALESCE(NULLIF(trim(:genre), ''), genre), universe = COALESCE(NULLIF(trim(:universe), ''), universe) WHERE id = :id")
    suspend fun updateBatchSeriesMetadata(id: String, authors: String?, series: String?, genre: String?, universe: String?)

    @Query("UPDATE books SET title = CASE WHEN trim(coalesce(title, '')) = '' OR lower(trim(title)) = lower(trim(:fallbackTitle)) THEN :title ELSE title END, authors = CASE WHEN trim(coalesce(authors, '')) = '' OR lower(trim(authors)) = lower(trim(:fallbackAuthors)) THEN :authors ELSE authors END, publisher = CASE WHEN trim(coalesce(publisher, '')) = '' THEN :publisher ELSE publisher END, published = CASE WHEN trim(coalesce(published, '')) = '' THEN :published ELSE published END, language = CASE WHEN trim(coalesce(language, '')) = '' THEN :language ELSE language END, description = CASE WHEN trim(coalesce(description, '')) = '' THEN :description ELSE description END, identifier = CASE WHEN trim(coalesce(identifier, '')) = '' THEN :identifier ELSE identifier END, series = CASE WHEN trim(coalesce(series, '')) = '' THEN :series ELSE series END, seriesIndex = CASE WHEN trim(coalesce(seriesIndex, '')) = '' THEN :seriesIndex ELSE seriesIndex END, universe = CASE WHEN trim(coalesce(universe, '')) = '' THEN :universe ELSE universe END, genre = CASE WHEN :replaceGenre THEN :genre ELSE genre END, tags = CASE WHEN :replaceTags THEN :tags ELSE tags END WHERE id = :id")
    suspend fun applyMetadataRepair(id: String, fallbackTitle: String, fallbackAuthors: String, title: String, authors: String, publisher: String?, published: String?, language: String?, description: String?, identifier: String?, series: String?, seriesIndex: String?, genre: String?, tags: String?, universe: String?, replaceGenre: Boolean, replaceTags: Boolean)

    @Query("UPDATE books SET lastOpenedAt = :openedAt WHERE id = :id")
    suspend fun markOpened(id: String, openedAt: Long)

    @Query("UPDATE books SET sourceAvailable = :available WHERE id = :id")
    suspend fun markSourceAvailability(id: String, available: Boolean)

    @Query("UPDATE books SET sourceUri = :sourceUri, sourceTreeUri = :sourceTreeUri, sourceDisplayName = :displayName, sourceAvailable = 1, coverPath = :coverPath WHERE id = :id")
    suspend fun restoreSourceAndCover(id: String, sourceUri: String, sourceTreeUri: String?, displayName: String, coverPath: String?)

    @Query("UPDATE books SET sourceUri = :sourceUri, sourceTreeUri = :sourceTreeUri, sourceDisplayName = :displayName, sourceAvailable = 1, title = :title, authors = :authors, coverPath = :coverPath, contentHash = :contentHash, publisher = :publisher, published = :published, language = :language, description = :description, identifier = :identifier, series = CASE WHEN series IS NULL OR trim(series) = '' THEN :series ELSE series END, seriesIndex = CASE WHEN series IS NULL OR trim(series) = '' THEN :seriesIndex ELSE seriesIndex END, universe = CASE WHEN universe IS NULL OR trim(universe) = '' THEN :universe ELSE universe END, genre = COALESCE(NULLIF(trim(genre), ''), :genre), tags = COALESCE(NULLIF(trim(tags), ''), :tags), locatorJson = CASE WHEN contentHash = :contentHash THEN locatorJson ELSE NULL END, preferencesJson = CASE WHEN contentHash = :contentHash THEN preferencesJson ELSE NULL END WHERE id = :id")
    suspend fun updateSource(
        id: String,
        sourceUri: String,
        sourceTreeUri: String?,
        displayName: String,
        title: String,
        authors: String,
        coverPath: String?,
        contentHash: String,
        publisher: String?, published: String?, language: String?, description: String?, identifier: String?, series: String?, seriesIndex: String?, universe: String?, genre: String?, tags: String?
    )
}
