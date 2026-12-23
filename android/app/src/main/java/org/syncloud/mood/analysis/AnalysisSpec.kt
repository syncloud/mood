package org.syncloud.mood.analysis

object AnalysisSpec {
    const val SAMPLE_RATE = 16000
    const val MIN_SAMPLES = SAMPLE_RATE * 3
    const val FRAME_SIZE = 512
    const val HOP_SIZE = 256
    const val BANDS = 96
    const val MEL_SCALE = 10000f
    const val MEL_SHIFT = 1f
    const val PATCH_FRAMES = 128
    const val PATCH_HOP = 62
    const val EMBEDDING_SIZE = 1280
    const val HEAD_SCALE = 3.04f
    const val CONCURRENT_SONGS = 4
    const val MP3_DECODER_DELAY = 529
    const val EFFNET_INPUT = "melspectrogram"
    const val EFFNET_OUTPUT = "embeddings"
    const val HEAD_INPUT = "embeddings"
    const val HEAD_OUTPUT = "activations"
}
