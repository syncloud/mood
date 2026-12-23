package org.syncloud.mood.cube

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class KeyedCacheTest {

    private val created = mutableListOf<LabelKey>()
    private val released = mutableListOf<Int>()
    private var next = 1
    private val cache = KeyedCache<LabelKey, Int>(
        create = { key -> created += key; next++ },
        release = { value -> released += value },
    )
    private val labels = SideLabelSet("Calm", "Energetic", "Melancholic", "Happy")

    private fun key(x: String, y: String): LabelKey = LabelKey(FaceAxes(x, y), labels, 1152, 36)

    @Test
    fun createsWhatIsWantedInOrder() {
        val pending = cache.retain(listOf(key("energy", "mood"), key("energy", "novelty")))

        assertEquals(0, pending)
        assertEquals(listOf(key("energy", "mood"), key("energy", "novelty")), created)
        assertEquals(1, cache.get(key("energy", "mood")))
        assertEquals(2, cache.get(key("energy", "novelty")))
    }

    @Test
    fun budgetSpreadsCreationOverFrames() {
        val wanted = listOf(key("energy", "mood"), key("energy", "novelty"), key("energy", "era"))

        assertEquals(1, cache.retain(wanted, budget = 2))
        assertEquals(0, cache.retain(wanted, budget = 2))
        assertEquals(3, created.size)
    }

    @Test
    fun keepsExistingAndEvictsWhatIsNoLongerNeeded() {
        cache.retain(listOf(key("energy", "mood"), key("energy", "novelty")))

        cache.retain(listOf(key("energy", "novelty"), key("era", "novelty")))

        assertEquals(listOf(1), released)
        assertNull(cache.get(key("energy", "mood")))
        assertEquals(2, cache.get(key("energy", "novelty")))
        assertEquals(3, cache.get(key("era", "novelty")))
        assertEquals(setOf(key("energy", "novelty"), key("era", "novelty")), cache.keys)
    }

    @Test
    fun aDifferentTextSizeIsADifferentTexture() {
        cache.retain(listOf(key("energy", "mood")))
        cache.retain(listOf(LabelKey(FaceAxes("energy", "mood"), labels, 1152, 40)))

        assertEquals(2, created.size)
        assertEquals(listOf(1), released)
    }

    @Test
    fun forgettingDropsEntriesWithoutReleasingThem() {
        cache.retain(listOf(key("energy", "mood")))

        cache.forget()

        assertEquals(emptySet<LabelKey>(), cache.keys)
        assertEquals(emptyList<Int>(), released)
    }
}
