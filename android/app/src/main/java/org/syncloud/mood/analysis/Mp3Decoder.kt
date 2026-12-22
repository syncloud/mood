package org.syncloud.mood.analysis

import android.media.AudioFormat
import android.media.MediaCodec
import android.media.MediaCodecList
import android.media.MediaExtractor
import android.media.MediaFormat
import java.io.ByteArrayOutputStream
import java.io.IOException

class Mp3Decoder(private val alignment: DecoderAlignment = DecoderAlignment()) : AudioDecoder {

    override fun decode(bytes: ByteArray): DecodedAudio {
        val extractor = MediaExtractor()
        try {
            extractor.setDataSource(ByteArrayMediaSource(bytes))
            val track = (0 until extractor.trackCount).firstOrNull {
                extractor.getTrackFormat(it).getString(MediaFormat.KEY_MIME)?.startsWith("audio/") == true
            } ?: throw IOException("preview has no audio track")
            extractor.selectTrack(track)
            val source = extractor.getTrackFormat(track)
            val mime = source.getString(MediaFormat.KEY_MIME).orEmpty()
            if (mime != MediaFormat.MIMETYPE_AUDIO_MPEG) throw IOException("unsupported preview format $mime")
            val delay = optionalInt(source, KEY_ENCODER_DELAY)
            val padding = optionalInt(source, KEY_ENCODER_PADDING)
            val format = MediaFormat.createAudioFormat(
                mime,
                source.getInteger(MediaFormat.KEY_SAMPLE_RATE),
                source.getInteger(MediaFormat.KEY_CHANNEL_COUNT),
            )
            val codec = createCodec(mime)
            try {
                codec.configure(format, null, null, 0)
                codec.start()
                val pcm = drain(extractor, codec, format)
                val mono = alignment.align(pcm.mono(), delay, padding)
                return DecodedAudio(mono, pcm.sampleRate)
            } finally {
                codec.release()
            }
        } finally {
            extractor.release()
        }
    }

    private fun drain(extractor: MediaExtractor, codec: MediaCodec, format: MediaFormat): RawPcm {
        val out = ByteArrayOutputStream()
        val info = MediaCodec.BufferInfo()
        var sampleRate = format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
        var channels = format.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
        var float = false
        var inputDone = false
        val deadline = System.nanoTime() + DECODE_TIMEOUT_NANOS
        var chunk = ByteArray(0)
        while (true) {
            if (System.nanoTime() > deadline) throw IOException("MP3 decoder stalled")
            if (!inputDone) {
                val index = codec.dequeueInputBuffer(DEQUEUE_TIMEOUT_US)
                if (index >= 0) {
                    val buffer = codec.getInputBuffer(index) ?: throw IOException("decoder gave no input buffer")
                    val size = extractor.readSampleData(buffer, 0)
                    if (size < 0) {
                        codec.queueInputBuffer(index, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                        inputDone = true
                    } else {
                        codec.queueInputBuffer(index, 0, size, extractor.sampleTime, 0)
                        extractor.advance()
                    }
                }
            }
            val index = codec.dequeueOutputBuffer(info, DEQUEUE_TIMEOUT_US)
            if (index == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                val changed = codec.outputFormat
                sampleRate = changed.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                channels = changed.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                float = changed.containsKey(MediaFormat.KEY_PCM_ENCODING) &&
                    changed.getInteger(MediaFormat.KEY_PCM_ENCODING) == AudioFormat.ENCODING_PCM_FLOAT
            } else if (index >= 0) {
                val buffer = codec.getOutputBuffer(index) ?: throw IOException("decoder gave no output buffer")
                if (info.size > 0) {
                    if (chunk.size < info.size) chunk = ByteArray(info.size)
                    buffer.position(info.offset)
                    buffer.limit(info.offset + info.size)
                    buffer.get(chunk, 0, info.size)
                    out.write(chunk, 0, info.size)
                }
                codec.releaseOutputBuffer(index, false)
                if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) break
            }
        }
        return RawPcm(out.toByteArray(), sampleRate, channels, float)
    }

    private fun createCodec(mime: String): MediaCodec {
        val available = MediaCodecList(MediaCodecList.ALL_CODECS).codecInfos
            .filter { !it.isEncoder }
            .map { it.name }
            .toSet()
        val preferred = PREFERRED_DECODERS.firstOrNull { it in available }
        return if (preferred != null) MediaCodec.createByCodecName(preferred) else MediaCodec.createDecoderByType(mime)
    }

    private fun optionalInt(format: MediaFormat, key: String): Int? =
        if (format.containsKey(key)) format.getInteger(key) else null

    private companion object {
        const val KEY_ENCODER_DELAY = "encoder-delay"
        const val KEY_ENCODER_PADDING = "encoder-padding"
        const val DEQUEUE_TIMEOUT_US = 10_000L
        const val DECODE_TIMEOUT_NANOS = 60_000_000_000L
        val PREFERRED_DECODERS = listOf("c2.android.mp3.decoder", "OMX.google.mp3.decoder")
    }
}
