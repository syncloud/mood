package org.syncloud.mood.cube

import org.junit.Assert.assertEquals
import org.junit.Test
import org.syncloud.mood.engine.cube.Dimension

class SideLabelsTest {

    @Test
    fun eachSideNamesOneEndOfOneAxis() {
        val labels = SideLabels.of(Dimension("energy", "Calm", "Energetic"), Dimension("electronic", "Acoustic", "Electronic"))

        assertEquals(SideLabelSet(left = "Calm", right = "Energetic", bottom = "Acoustic", top = "Electronic"), labels)
    }
}
