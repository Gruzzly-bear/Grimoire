package com.grimoire.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(entities = [BookEntity::class, CharacterEntity::class, AnnotationEntity::class, CollectionEntity::class, BookCollectionEntity::class, ScannedFolderEntity::class, ReadingSessionEntity::class], version = 10, exportSchema = true)
abstract class GrimoireDatabase : RoomDatabase() {
    abstract fun bookDao(): BookDao
    abstract fun characterDao(): CharacterDao
    abstract fun annotationDao(): AnnotationDao
    abstract fun collectionDao(): CollectionDao
    abstract fun scannedFolderDao(): ScannedFolderDao
    abstract fun readingSessionDao(): ReadingSessionDao

    companion object {
        @Volatile private var instance: GrimoireDatabase? = null

        fun get(context: Context): GrimoireDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(
                context.applicationContext,
                GrimoireDatabase::class.java,
                "grimoire.db"
            ).addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9, MIGRATION_9_10).build().also { instance = it }
        }

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE books ADD COLUMN coverPath TEXT")
                db.execSQL("ALTER TABLE books ADD COLUMN sourceUri TEXT")
                db.execSQL("ALTER TABLE books ADD COLUMN sourceTreeUri TEXT")
                db.execSQL("ALTER TABLE books ADD COLUMN sourceDisplayName TEXT")
                db.execSQL("ALTER TABLE books ADD COLUMN sourceAvailable INTEGER")
            }
        }
        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE books ADD COLUMN publisher TEXT")
                db.execSQL("ALTER TABLE books ADD COLUMN published TEXT")
                db.execSQL("ALTER TABLE books ADD COLUMN language TEXT")
                db.execSQL("ALTER TABLE books ADD COLUMN description TEXT")
                db.execSQL("ALTER TABLE books ADD COLUMN identifier TEXT")
            }
        }
        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS codex_characters (id TEXT NOT NULL, bookId TEXT NOT NULL, normalizedName TEXT NOT NULL, name TEXT NOT NULL, aliases TEXT NOT NULL, role TEXT NOT NULL, description TEXT NOT NULL, details TEXT NOT NULL, spoilerWarning TEXT, sourcePackId TEXT, sourcePackCharacterId TEXT, userEdited INTEGER NOT NULL, updatedAt INTEGER NOT NULL, PRIMARY KEY(id))")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_codex_characters_bookId_normalizedName ON codex_characters(bookId, normalizedName)")
            }
        }
        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE books ADD COLUMN series TEXT")
                db.execSQL("ALTER TABLE books ADD COLUMN seriesIndex TEXT")
                db.execSQL("CREATE TABLE IF NOT EXISTS annotations (id TEXT NOT NULL, bookId TEXT NOT NULL, locatorJson TEXT NOT NULL, kind TEXT NOT NULL, selectedText TEXT, note TEXT, color INTEGER NOT NULL, createdAt INTEGER NOT NULL, PRIMARY KEY(id), FOREIGN KEY(bookId) REFERENCES books(id) ON UPDATE NO ACTION ON DELETE CASCADE)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_annotations_bookId ON annotations(bookId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_annotations_bookId_createdAt ON annotations(bookId, createdAt)")
                db.execSQL("CREATE TABLE IF NOT EXISTS collections (id TEXT NOT NULL, name TEXT NOT NULL, createdAt INTEGER NOT NULL, PRIMARY KEY(id))")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_collections_name ON collections(name)")
                db.execSQL("CREATE TABLE IF NOT EXISTS book_collections (bookId TEXT NOT NULL, collectionId TEXT NOT NULL, PRIMARY KEY(bookId, collectionId), FOREIGN KEY(bookId) REFERENCES books(id) ON UPDATE NO ACTION ON DELETE CASCADE, FOREIGN KEY(collectionId) REFERENCES collections(id) ON UPDATE NO ACTION ON DELETE CASCADE)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_book_collections_collectionId ON book_collections(collectionId)")
            }
        }
        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS scanned_folders (uri TEXT NOT NULL, name TEXT NOT NULL, lastScannedAt INTEGER NOT NULL, PRIMARY KEY(uri))")
            }
        }
        private val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE codex_characters ADD COLUMN seriesKey TEXT")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_codex_characters_seriesKey_normalizedName ON codex_characters(seriesKey, normalizedName)")
            }
        }
        private val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE books ADD COLUMN genre TEXT")
                db.execSQL("ALTER TABLE books ADD COLUMN tags TEXT")
                db.execSQL("ALTER TABLE books ADD COLUMN seriesGroup TEXT")
            }
        }
        private val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE books ADD COLUMN universe TEXT")
            }
        }
        private val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS reading_sessions (id TEXT NOT NULL, bookId TEXT NOT NULL, startedAt INTEGER NOT NULL, durationSeconds INTEGER NOT NULL, PRIMARY KEY(id), FOREIGN KEY(bookId) REFERENCES books(id) ON UPDATE NO ACTION ON DELETE CASCADE)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_reading_sessions_bookId ON reading_sessions(bookId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_reading_sessions_startedAt ON reading_sessions(startedAt)")
            }
        }
    }
}
