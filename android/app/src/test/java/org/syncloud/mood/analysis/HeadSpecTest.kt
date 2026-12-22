package org.syncloud.mood.analysis

import org.junit.Assert.assertEquals
import org.junit.Test

class HeadSpecTest {

    @Test
    fun positiveIndexComesFromTheClassList() {
        val metadata = HeadMetadata.parse(Fixtures.text("danceability_metadata.json"))
        assertEquals(0, HeadSpec("danceability", "danceability-discogs-effnet-1", "danceable").positiveIndex(metadata))
        assertEquals(1, HeadSpec("other", "other", "not_danceable").positiveIndex(metadata))
    }

    @Test(expected = IllegalArgumentException::class)
    fun missingClassIsAnError() {
        HeadSpec("sad", "mood_sad-discogs-effnet-1", "sad").positiveIndex(HeadMetadata(listOf("happy", "non_happy")))
    }

    @Test
    fun specsCoverTheEightPcHeads() {
        assertEquals(
            listOf("relaxed", "aggressive", "happy", "sad", "danceability", "acoustic", "electronic", "instrumental"),
            HeadSpecs.ALL.map { it.name },
        )
    }
}
