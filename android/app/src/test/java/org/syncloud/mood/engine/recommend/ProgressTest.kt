package org.syncloud.mood.engine.recommend

import org.junit.Assert.assertEquals
import org.junit.Test

class ProgressTest {

    @Test
    fun countsWithinTotal() {
        val p = Progress()
        p.begin(Phase.ANALYSIS, 2)
        p.step()
        assertEquals(Activity(Phase.ANALYSIS, 1, 2), p.state.value)
        p.step()
        p.step()
        assertEquals("done beyond total", 2, p.state.value.done)
        p.begin(Phase.POOL, -1)
        assertEquals(Activity(Phase.POOL), p.state.value)
    }
}
