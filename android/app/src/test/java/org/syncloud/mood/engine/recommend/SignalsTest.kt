package org.syncloud.mood.engine.recommend

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.syncloud.mood.engine.model.Event
import org.syncloud.mood.engine.model.EventKinds

class SignalsTest {

    @Test
    fun likesSkipsAndDislikesMoveSeeds() {
        val seeds = listOf(Seed(uri = "a", weight = 1.0), Seed(uri = "b", weight = 1.0))
        val events = listOf(
            Event(uri = "a", kind = EventKinds.SKIP, positionMs = 5000),
            Event(uri = "a", kind = EventKinds.DISLIKE),
            Event(uri = "c", name = "C", artist = "X", kind = EventKinds.LIKE),
            Event(uri = "d", kind = EventKinds.COMPLETE),
            Event(uri = "e", kind = EventKinds.SKIP, positionMs = 120000),
        )

        val split = Signals.apply(seeds, events)

        assertEquals(1, split.negatives.size)
        assertEquals("a", split.negatives[0].uri)
        assertEquals(1.5, split.negatives[0].weight, 0.0)
        val got = split.positives.associate { it.uri to it.weight }
        assertFalse("disliked seed kept", "a" in got)
        assertEquals(1.0, got.getValue("b"), 0.0)
        assertEquals(1.0, got.getValue("c"), 0.0)
        assertEquals(0.3, got.getValue("d"), 1e-12)
        assertFalse("a late skip alone should be neutral", "e" in got)
        assertTrue("not sorted: ${split.positives}", split.positives[0].uri == "b" || split.positives[0].uri == "c")
    }
}
