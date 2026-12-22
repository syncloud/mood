package org.syncloud.mood.engine.random

class Pcg(seed1: ULong, seed2: ULong) {

    private var hi: ULong = seed1
    private var lo: ULong = seed2

    fun uint64(): ULong {
        next()
        var h = hi
        h = h xor (h shr 32)
        h *= CHEAP_MUL
        h = h xor (h shr 48)
        h *= (lo or 1uL)
        return h
    }

    fun float64(): Double = ((uint64() shl 11) shr 11).toDouble() / TWO_TO_53

    fun intN(n: Int): Int = intN(n.toLong()).toInt()

    fun intN(n: Long): Long {
        require(n > 0) { "invalid argument to intN" }
        return uint64n(n.toULong()).toLong()
    }

    private fun uint64n(n: ULong): ULong {
        if (n and (n - 1uL) == 0uL) return uint64() and (n - 1uL)
        var x = uint64()
        var high = mulHigh(x, n)
        var low = x * n
        if (low < n) {
            val threshold = (0uL - n) % n
            while (low < threshold) {
                x = uint64()
                high = mulHigh(x, n)
                low = x * n
            }
        }
        return high
    }

    private fun next() {
        var high = mulHigh(lo, MUL_LO)
        val low = lo * MUL_LO
        high += hi * MUL_LO + lo * MUL_HI
        val sum = low + INC_LO
        val carry = if (sum < low) 1uL else 0uL
        high += INC_HI + carry
        lo = sum
        hi = high
    }

    private fun mulHigh(a: ULong, b: ULong): ULong {
        val aLo = a and MASK
        val aHi = a shr 32
        val bLo = b and MASK
        val bHi = b shr 32
        val ll = aLo * bLo
        val lh = aLo * bHi
        val hl = aHi * bLo
        val hh = aHi * bHi
        val mid = (ll shr 32) + (lh and MASK) + (hl and MASK)
        return hh + (lh shr 32) + (hl shr 32) + (mid shr 32)
    }

    private companion object {
        const val MUL_HI: ULong = 2549297995355413924uL
        const val MUL_LO: ULong = 4865540595714422341uL
        const val INC_HI: ULong = 6364136223846793005uL
        const val INC_LO: ULong = 1442695040888963407uL
        const val CHEAP_MUL: ULong = 0xda942042e4dd58b5uL
        const val MASK: ULong = 0xffffffffuL
        const val TWO_TO_53 = 9007199254740992.0
    }
}
