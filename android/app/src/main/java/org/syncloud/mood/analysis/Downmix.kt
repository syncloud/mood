package org.syncloud.mood.analysis

object Downmix {

    fun mono(pcm: ShortArray, channels: Int): FloatArray {
        require(channels >= 1) { "no channels" }
        val frames = pcm.size / channels
        return FloatArray(frames) { i ->
            val left = pcm[i * channels] / PCM_SCALE
            if (channels == 1) left else (left + pcm[i * channels + 1] / PCM_SCALE) * 0.5f
        }
    }

    fun mono(pcm: FloatArray, channels: Int): FloatArray {
        require(channels >= 1) { "no channels" }
        val frames = pcm.size / channels
        return FloatArray(frames) { i ->
            val left = pcm[i * channels]
            if (channels == 1) left else (left + pcm[i * channels + 1]) * 0.5f
        }
    }

    private const val PCM_SCALE = 32768f
}
