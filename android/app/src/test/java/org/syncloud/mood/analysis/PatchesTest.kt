package org.syncloud.mood.analysis

import org.junit.Assert.assertEquals
import org.junit.Test

class PatchesTest {

    @Test
    fun countMatchesEssentiaEffnetDiscogs() {
        Fixtures.load("patch_counts.json", PatchCountFixture.serializer()).cases.forEach { case ->
            assertEquals("${case.samples} samples", case.patches, Patches.count(case.samples))
        }
    }

    @Test
    fun patchesStartEverySixtyTwoFrames() {
        val frames = Patches.framesNeeded(3)
        val mel = FloatArray(frames * AnalysisSpec.BANDS) { it.toFloat() }

        val patches = Patches.extract(mel, 3)

        assertEquals(252, frames)
        assertEquals(3 * 128 * 96, patches.size)
        for (p in 0 until 3) {
            for (row in listOf(0, 127)) {
                for (band in listOf(0, 95)) {
                    val expected = ((p * 62 + row) * 96 + band).toFloat()
                    assertEquals("patch $p row $row band $band", expected, patches[(p * 128 + row) * 96 + band], 0f)
                }
            }
        }
    }
}
