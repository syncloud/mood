package org.syncloud.mood.cube

import org.junit.Assert.assertEquals
import org.junit.Test

class DefaultDimensionsTest {

    @Test
    fun shortNamesForEveryBuiltInDimension() {
        assertEquals(
            listOf("ENERGY", "MOOD", "DISCOVERY", "SOUND", "VOCALS", "POPULARITY", "ERA"),
            DefaultDimensions.ALL.map { DefaultDimensions.shortName(it.key) },
        )
    }

    @Test
    fun unknownKeysFallBackToCapitals() {
        assertEquals("TEMPO", DefaultDimensions.shortName("tempo"))
    }
}
