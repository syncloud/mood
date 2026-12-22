package org.syncloud.mood.analysis

import org.junit.Assert.assertEquals
import org.junit.Test

class DecoderAlignmentTest {

    @Test
    fun alignsAndroidOutputWithFfmpeg() {
        listOf(
            AlignmentCase("untagged restores the decoder delay", decoded = 4608, delay = null, padding = null, expectedSize = 4608, leadingZeros = 529, firstSample = 0),
            AlignmentCase("tagged drops encoder delay and padding", decoded = 4608, delay = 576, padding = 1000, expectedSize = 4608 - 576 - 1000, leadingZeros = 0, firstSample = 576),
            AlignmentCase("small padding only cuts the appended silence", decoded = 4608, delay = 576, padding = 100, expectedSize = 4608 - 576 - 529, leadingZeros = 0, firstSample = 576),
            AlignmentCase("untagged shorter than the delay", decoded = 100, delay = null, padding = null, expectedSize = 529, leadingZeros = 529, firstSample = 0),
        ).forEach { case ->
            val decoded = FloatArray(case.decoded) { (it + 1).toFloat() }

            val aligned = DecoderAlignment().align(decoded, case.delay, case.padding)

            assertEquals(case.name, case.expectedSize, aligned.size)
            for (i in 0 until case.leadingZeros) assertEquals("${case.name} zero $i", 0f, aligned[i], 0f)
            if (aligned.size > case.leadingZeros) {
                assertEquals(case.name, (case.firstSample + 1).toFloat(), aligned[case.leadingZeros], 0f)
            }
        }
    }
}
