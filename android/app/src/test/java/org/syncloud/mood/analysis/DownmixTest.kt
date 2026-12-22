package org.syncloud.mood.analysis

import org.junit.Assert.assertArrayEquals
import org.junit.Test

class DownmixTest {

    @Test
    fun stereoShortsAverageBothChannels() {
        val pcm = shortArrayOf(16384, -16384, 32767, 32767, -32768, 0)
        assertArrayEquals(floatArrayOf(0f, 32767f / 32768f, -0.5f), Downmix.mono(pcm, 2), 0f)
    }

    @Test
    fun monoShortsAreScaled() {
        assertArrayEquals(floatArrayOf(0.5f, -1f), Downmix.mono(shortArrayOf(16384, -32768), 1), 0f)
    }

    @Test
    fun stereoFloatsAverageBothChannels() {
        assertArrayEquals(floatArrayOf(0.25f, -0.5f), Downmix.mono(floatArrayOf(0.5f, 0f, -0.25f, -0.75f), 2), 0f)
    }
}
