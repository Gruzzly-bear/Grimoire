package com.grimoire.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SeriesGroupingTest {
    @Test fun manualSeriesNameWinsOverTitleInference() {
        val match = SeriesMatchInput("1", "Aurora Book 2", null, "A. Reader", "My Collection", "3").displaySeries()
        assertEquals("My Collection", match?.name)
        assertEquals("3", match?.index)
    }

    @Test fun missingSeriesCanBeInferredFromNumberedTitle() {
        val match = SeriesMatchInput("1", "Aurora Book 2", null, "A. Reader", null, null).displaySeries()
        assertEquals("Aurora", match?.name)
        assertEquals("2", match?.index)
    }

    @Test fun sameNamedSeriesFromDifferentAuthorsStaySeparate() {
        assertNotEquals(
            SeriesMetadataResolver.shelfGroupKey("Chronicles", "A. Reader"),
            SeriesMetadataResolver.shelfGroupKey("Chronicles", "B. Writer")
        )
        assertEquals(
            SeriesMetadataResolver.shelfGroupKey("THE CHRONICLES", "A. Reader"),
            SeriesMetadataResolver.shelfGroupKey("The Chronicles", "A. Reader")
        )
    }

    @Test fun commaReversedAndNaturalAuthorNamesGroupTogether() {
        assertEquals(
            SeriesMetadataResolver.shelfGroupKey("The Grand Game", "Tom Elliot"),
            SeriesMetadataResolver.shelfGroupKey("The Grand Game", "Elliot, Tom")
        )
        assertEquals(
            SeriesMetadataResolver.shelfGroupKey("Sylver Seeker", "Kennit Kenway"),
            SeriesMetadataResolver.shelfGroupKey("Sylver Seeker", "Kenway, Kennit")
        )
        assertEquals(
            SeriesMetadataResolver.shelfGroupKey("He Who Fights with Monsters", "Daverell, Travis; Shirtaloon"),
            SeriesMetadataResolver.shelfGroupKey("He Who Fights with Monsters", "Shirtaloon; Travis Daverell")
        )
    }

    @Test fun seriesMatchCacheRoundTripsAndRejectsChangedLibrary() {
        val inputs = listOf(
            SeriesMatchInput("book-2", "Aurora Book 2", null, "A. Reader", null, null),
            SeriesMatchInput("book-1", "Aurora Book 1", null, "A. Reader", null, null)
        )
        val matches = mapOf("book-1" to SeriesMetadata("Aurora", "1"), "book-2" to SeriesMetadata("Aurora", "2"))
        val fingerprint = SeriesMatchCache.fingerprint(inputs)
        val cached = SeriesMatchCache.encode(fingerprint, matches)

        assertEquals(fingerprint, SeriesMatchCache.fingerprint(inputs.reversed()))
        assertEquals(matches, SeriesMatchCache.decode(cached, fingerprint))
        assertEquals(null, SeriesMatchCache.decode(cached, "different-library"))
    }

    @Test fun updateVersionComparisonHandlesReleaseTagsAndUnequalParts() {
        assertTrue(com.grimoire.app.update.isNewerGrimoireVersion("v0.2.0", "0.1.9"))
        assertTrue(com.grimoire.app.update.isNewerGrimoireVersion("1.0", "0.99.99"))
        assertFalse(com.grimoire.app.update.isNewerGrimoireVersion("0.1.0", "0.1.0"))
        assertFalse(com.grimoire.app.update.isNewerGrimoireVersion("0.1.0", "0.1.1"))
        assertFalse(com.grimoire.app.update.isNewerGrimoireVersion("latest", "0.1.0"))
    }
}
