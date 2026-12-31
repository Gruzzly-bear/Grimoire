package com.grimoire.app.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BackupRestoreInstrumentedTest {
    @Test fun restoreKeepsLocalSourceAndTransfersReadingSessions() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val source = Room.inMemoryDatabaseBuilder(context, GrimoireDatabase::class.java).build()
        val target = Room.inMemoryDatabaseBuilder(context, GrimoireDatabase::class.java).build()
        try {
            val saved = BookEntity(
                id = "backup-book", title = "Saved title", authors = "A. Reader",
                sourceUri = "content://other-device/book", filePath = "", contentHash = "shared-hash",
                importedAt = 1L, locatorJson = "saved-location"
            )
            source.bookDao().insert(saved)
            source.readingSessionDao().insert(ReadingSessionEntity("session-1", saved.id, 100L, 30L))
            val local = saved.copy(id = "local-book", title = "Old title", sourceUri = "content://local/book", locatorJson = "old-location")
            target.bookDao().insert(local)

            val backup = LibraryBackupRepository.export(source)
            assertEquals(1, LibraryBackupRepository.restore(target, backup))
            val restored = target.bookDao().findById(local.id)
            assertNotNull(restored)
            assertEquals("content://local/book", restored?.sourceUri)
            assertEquals("Saved title", restored?.title)
            assertEquals("saved-location", restored?.locatorJson)
            assertEquals(30L, target.readingSessionDao().allForBackup().single().durationSeconds)
            LibraryBackupRepository.restore(target, backup)
            assertEquals(1, target.readingSessionDao().allForBackup().size)
        } finally {
            source.close()
            target.close()
        }
    }
}
