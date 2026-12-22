package org.syncloud.mood.engine.golden.pure

import org.junit.Assert.assertEquals
import org.junit.Test
import org.syncloud.mood.engine.random.Pcg

class PcgGoldenTest {

    private val fixture = GoldenFixtures.load("vector.json", VectorFixture.serializer())

    @Test
    fun uint64SequencesRepeatForTheSameSeed() {
        assertEquals(4, fixture.pcg.size)
        fixture.pcg.forEach { case ->
            val rng = Pcg(case.seed1.toULong(), case.seed2.toULong())
            assertEquals("seeds ${case.seed1}/${case.seed2}", 20, case.uint64.size)
            case.uint64.forEachIndexed { i, expected ->
                assertEquals("seeds ${case.seed1}/${case.seed2} uint64 $i", expected, rng.uint64().toString())
            }
        }
    }

    @Test
    fun float64SequencesRepeatForTheSameSeed() {
        fixture.pcg.forEach { case ->
            val rng = Pcg(case.seed1.toULong(), case.seed2.toULong())
            assertEquals("seeds ${case.seed1}/${case.seed2}", 20, case.float64.size)
            case.float64.forEachIndexed { i, expected ->
                val actual = rng.float64()
                assertEquals("seeds ${case.seed1}/${case.seed2} float64 $i", expected.toRawBits(), actual.toRawBits())
            }
        }
    }

    @Test
    fun intNSequencesRepeatForTheSameSeed() {
        fixture.pcg.forEach { case ->
            val rng = Pcg(case.seed1.toULong(), case.seed2.toULong())
            assertEquals("seeds ${case.seed1}/${case.seed2}", 36, case.intN.size)
            case.intN.forEachIndexed { i, expected ->
                assertEquals("seeds ${case.seed1}/${case.seed2} intN $i n ${expected.n}", expected.value, rng.intN(expected.n))
            }
        }
    }
}
