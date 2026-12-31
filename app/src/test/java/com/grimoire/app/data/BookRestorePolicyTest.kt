package com.grimoire.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BookRestorePolicyTest {
    private fun book(id: String, sourceUri: String, title: String) = BookEntity(
        id = id,
        title = title,
        authors = "A. Reader",
        sourceUri = sourceUri,
        sourceTreeUri = "content://tree/$id",
        sourceDisplayName = "$title.epub",
        sourceAvailable = true,
        filePath = "",
        contentHash = "same-hash",
        importedAt = 1L,
        locatorJson = "location-$id"
    )

    @Test fun existingBookKeepsItsWorkingLocalSource() {
        val local = book("local", "content://local/book", "Old title").copy(coverPath = "local-cover.jpg")
        val backup = book("backup", "content://other-device/book", "Corrected title")
        val merged = mergeBookForRestore(backup, local)

        assertEquals("local", merged.id)
        assertEquals(local.sourceUri, merged.sourceUri)
        assertEquals(local.sourceTreeUri, merged.sourceTreeUri)
        assertEquals(local.sourceDisplayName, merged.sourceDisplayName)
        assertEquals(local.coverPath, merged.coverPath)
        assertEquals("Corrected title", merged.title)
        assertEquals("location-backup", merged.locatorJson)
    }

    @Test fun newBookDoesNotImportAnotherDevicesCoverCachePath() {
        val restored = mergeBookForRestore(book("new", "content://new/book", "New").copy(coverPath = "/other/device/cover.jpg"), null)
        assertNull(restored.coverPath)
    }
}
