package org.syncloud.mood.store

import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import java.io.File
import java.nio.ByteBuffer

class Splicer(private val shell: DeviceShell, private val directory: String, private val scratch: File) {

    fun join(parts: List<String>, name: String): Long {
        val clips = parts.map { part -> File(scratch, "$part.mp4").also { shell.pull(clip(part), it) } }
        val joined = File(scratch, "$name.mp4")
        val muxer = MediaMuxer(joined.path, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        val buffer = ByteBuffer.allocate(SAMPLE_BYTES)
        val info = MediaCodec.BufferInfo()
        var track = -1
        var offsetUs = 0L
        clips.forEach { file ->
            val extractor = MediaExtractor()
            extractor.setDataSource(file.path)
            val video = (0 until extractor.trackCount).firstOrNull {
                extractor.getTrackFormat(it).getString(MediaFormat.KEY_MIME).orEmpty().startsWith("video/")
            } ?: throw AssertionError("${file.name} has no video track")
            val format = extractor.getTrackFormat(video)
            extractor.selectTrack(video)
            if (track < 0) {
                track = muxer.addTrack(format)
                muxer.start()
            }
            val firstUs = extractor.sampleTime
            var lastUs = firstUs
            while (true) {
                val size = extractor.readSampleData(buffer, 0)
                if (size < 0) break
                lastUs = extractor.sampleTime
                val key = if (extractor.sampleFlags and MediaExtractor.SAMPLE_FLAG_SYNC != 0) MediaCodec.BUFFER_FLAG_KEY_FRAME else 0
                info.set(0, size, offsetUs + lastUs - firstUs, key)
                muxer.writeSampleData(track, buffer, info)
                extractor.advance()
            }
            extractor.release()
            offsetUs += lastUs - firstUs + GAP_US
        }
        muxer.stop()
        muxer.release()
        shell.push(joined, clip(name))
        parts.forEach { shell.run("rm ${clip(it)}") }
        (clips + joined).forEach(File::delete)
        return offsetUs - GAP_US
    }

    private fun clip(name: String): String = "$directory/$name.mp4"

    private companion object {
        const val SAMPLE_BYTES = 8 * 1024 * 1024
        const val GAP_US = 33_333L
    }
}
