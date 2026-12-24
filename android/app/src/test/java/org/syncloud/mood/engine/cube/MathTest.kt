package org.syncloud.mood.engine.cube

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.syncloud.mood.engine.cube.CubeFixtures.near
import org.syncloud.mood.engine.model.Features

class MathTest {

    @Test
    fun derivedFeatures() {
        val calm = Features(relaxed = 0.9, aggressive = 0.05, danceability = 0.1, happy = 0.2, sad = 0.7, acoustic = 0.9, electronic = 0.1, instrumental = 0.2)
        val loud = Features(relaxed = 0.1, aggressive = 0.9, danceability = 0.8, happy = 0.6, sad = 0.1, acoustic = 0.05, electronic = 0.95, instrumental = 0.7)
        assertTrue("calm energy ${Derive.energy(calm)}", near(Derive.energy(calm), (0.05 + 0.1 + 0.1) / 3))
        assertTrue("calm mood ${Derive.mood(calm)}", near(Derive.mood(calm), (0.2 + 0.3) / 2))
        assertTrue("electronic ${Derive.electronic(calm)}", near(Derive.electronic(calm), (0.1 + 0.1) / 2))
        assertTrue("instrumental ${Derive.instrumental(loud)}", near(Derive.instrumental(loud), 0.7))
        assertTrue(
            "aggressive danceable happy electronic music must score higher",
            Derive.energy(loud) > Derive.energy(calm) && Derive.mood(loud) > Derive.mood(calm) && Derive.electronic(loud) > Derive.electronic(calm),
        )
        val raw = Derive.rawValues(loud)
        assertEquals(4, raw.size)
        assertTrue(near(raw.getValue(AxisKeys.ELECTRONIC), Derive.electronic(loud)))
        assertTrue(near(raw.getValue(AxisKeys.INSTRUMENTAL), 0.7))
    }

    @Test
    fun percentilesSpreadAndTies() {
        val got = Percentiles.of(listOf(0.9, 0.1, 0.5, 0.5, 0.2))
        val want = doubleArrayOf(1.0, 0.0, 0.625, 0.625, 0.25)
        for (i in want.indices) assertTrue("got ${got.toList()}", near(got[i], want[i]))
        assertEquals(0.5, Percentiles.of(listOf(0.3))[0], 0.0)
        assertEquals(0, Percentiles.of(emptyList()).size)
    }

    @Test
    fun normalizeRanksEachAxisOverItsOwnSongs() {
        val raw = listOf(
            mapOf(AxisKeys.NOVELTY to 1.0, AxisKeys.ENERGY to 0.9, AxisKeys.OBSCURITY to 900000.0, AxisKeys.ERA to 1997.0),
            mapOf(AxisKeys.NOVELTY to 0.0, AxisKeys.ENERGY to 0.1, AxisKeys.OBSCURITY to 1000.0),
            mapOf(AxisKeys.NOVELTY to 0.5, AxisKeys.ERA to 2024.0),
            mapOf(AxisKeys.NOVELTY to 0.25, AxisKeys.ENERGY to 0.5, AxisKeys.OBSCURITY to 50000.0, AxisKeys.ERA to 1970.0),
        )

        val out = Normalization.normalize(raw, 2026)

        assertEquals("novelty must pass through", 1.0, out[0].getValue(AxisKeys.NOVELTY), 0.0)
        assertEquals(0.25, out[3].getValue(AxisKeys.NOVELTY), 0.0)
        assertEquals("energy percentiles $out", 1.0, out[0].getValue(AxisKeys.ENERGY), 0.0)
        assertEquals(0.0, out[1].getValue(AxisKeys.ENERGY), 0.0)
        assertEquals(0.5, out[3].getValue(AxisKeys.ENERGY), 0.0)
        assertNull("a song without features must stay unknown on energy", out[2][AxisKeys.ENERGY])
        assertEquals("obscurity must invert the rank percentile", 0.0, out[0].getValue(AxisKeys.OBSCURITY), 0.0)
        assertEquals(1.0, out[1].getValue(AxisKeys.OBSCURITY), 0.0)
        assertEquals(0.5, out[3].getValue(AxisKeys.OBSCURITY), 0.0)
        assertNull("unknown rank must stay unknown", out[2][AxisKeys.OBSCURITY])
        assertTrue(
            "era must be on the absolute scale, not ranked: $out",
            near(out[3].getValue(AxisKeys.ERA), Normalization.eraValue(1970, 2026)) &&
                near(out[0].getValue(AxisKeys.ERA), Normalization.eraValue(1997, 2026)) &&
                near(out[2].getValue(AxisKeys.ERA), Normalization.eraValue(2024, 2026)),
        )
        assertFalse("unknown year must stay unknown", AxisKeys.ERA in out[1])
    }

    @Test
    fun dimensions() {
        assertEquals(7, Dimensions.ALL.size)
        assertEquals(AxisKeys.ENERGY, Dimensions.ALL[0].key)
        assertEquals(AxisKeys.ERA, Dimensions.ALL[6].key)
        val obscurity = Dimensions.byKey(AxisKeys.OBSCURITY)
        assertEquals(Dimension(AxisKeys.OBSCURITY, "Mainstream", "Niche"), obscurity)
        assertNull(Dimensions.byKey("tempo"))
    }
}
