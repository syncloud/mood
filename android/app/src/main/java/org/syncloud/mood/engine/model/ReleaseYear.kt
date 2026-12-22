package org.syncloud.mood.engine.model

object ReleaseYear {

    private const val EARLIEST = 1900
    private const val LATEST = 2100

    fun of(date: String): Int {
        val bytes = date.encodeToByteArray()
        if (bytes.size < 4) return 0
        val year = parse(bytes) ?: return 0
        return if (year < EARLIEST || year > LATEST) 0 else year
    }

    private fun parse(bytes: ByteArray): Int? {
        var index = 0
        var negative = false
        if (bytes[0] == '+'.code.toByte() || bytes[0] == '-'.code.toByte()) {
            negative = bytes[0] == '-'.code.toByte()
            index = 1
        }
        if (index == 4) return null
        var value = 0
        while (index < 4) {
            val digit = bytes[index] - '0'.code.toByte()
            if (digit < 0 || digit > 9) return null
            value = value * 10 + digit
            index++
        }
        return if (negative) -value else value
    }
}
