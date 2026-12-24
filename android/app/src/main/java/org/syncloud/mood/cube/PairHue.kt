package org.syncloud.mood.cube

object PairHue {

    fun of(face: FaceAxes): Float {
        var hash = OFFSET
        (face.xKey + "|" + face.yKey).toByteArray(Charsets.UTF_8).forEach { byte ->
            hash = hash xor (byte.toInt() and 0xFF)
            hash *= PRIME
        }
        return (hash ushr 8).toFloat() / (1 shl 24).toFloat()
    }

    private const val OFFSET = -0x7ee3623b
    private const val PRIME = 0x01000193
}
