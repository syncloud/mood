package org.syncloud.mood.engine.vector

object Float16 {

    fun bits(value: Float): Int {
        val raw = value.toRawBits()
        val sign = (raw ushr 16) and 0x8000
        val exponent = (raw ushr 23) and 0xff
        val mantissa = raw and 0x7fffff
        if (exponent == 0xff) return sign or 0x7c00 or (if (mantissa != 0) 0x200 or (mantissa ushr 13) else 0)
        val biased = exponent - 127 + 15
        if (biased >= 0x1f) return sign or 0x7c00
        if (biased <= 0) {
            if (biased < -10) return sign
            val significand = mantissa or 0x800000
            val shift = 14 - biased
            return sign or rounded(significand ushr shift, significand and ((1 shl shift) - 1), 1 shl (shift - 1))
        }
        return sign or rounded((biased shl 10) or (mantissa ushr 13), mantissa and 0x1fff, 0x1000)
    }

    fun value(bits: Int): Float {
        val sign = (bits and 0x8000) shl 16
        val exponent = (bits ushr 10) and 0x1f
        val mantissa = bits and 0x3ff
        return when (exponent) {
            0 -> {
                val magnitude = mantissa * SUBNORMAL_STEP
                if (sign != 0) -magnitude else magnitude
            }
            0x1f -> Float.fromBits(sign or 0x7f800000 or (mantissa shl 13))
            else -> Float.fromBits(sign or ((exponent - 15 + 127) shl 23) or (mantissa shl 13))
        }
    }

    fun round(value: Float): Float = value(bits(value))

    private fun rounded(truncated: Int, remainder: Int, half: Int): Int =
        if (remainder > half || (remainder == half && (truncated and 1) != 0)) truncated + 1 else truncated

    private const val SUBNORMAL_STEP = 5.9604645E-8f
}
