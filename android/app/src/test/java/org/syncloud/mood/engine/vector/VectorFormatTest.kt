package org.syncloud.mood.engine.vector

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Random
import kotlin.math.abs

class VectorFormatTest {

    @Test
    fun float16BitsAreIeeeHalfRoundedToNearestEven() {
        listOf(
            HalfCase("one", 1f, 0x3c00),
            HalfCase("minus two", -2f, 0xc000),
            HalfCase("half", 0.5f, 0x3800),
            HalfCase("three quarters negative", -0.75f, 0xba00),
            HalfCase("largest finite", 65504f, 0x7bff),
            HalfCase("just below the overflow tie", 65519f, 0x7bff),
            HalfCase("overflow tie goes to infinity", 65520f, 0x7c00),
            HalfCase("infinity", Float.POSITIVE_INFINITY, 0x7c00),
            HalfCase("negative infinity", Float.NEGATIVE_INFINITY, 0xfc00),
            HalfCase("zero", 0f, 0x0000),
            HalfCase("negative zero", -0f, 0x8000),
            HalfCase("smallest subnormal", Math.scalb(1f, -24), 0x0001),
            HalfCase("half the smallest subnormal ties to zero", Math.scalb(1f, -25), 0x0000),
            HalfCase("three quarters of the smallest subnormal rounds up", Math.scalb(3f, -26), 0x0001),
            HalfCase("smallest normal", Math.scalb(1f, -14), 0x0400),
            HalfCase("tie after one stays even", 1.00048828125f, 0x3c00),
            HalfCase("tie after an odd mantissa rounds up", 1.00146484375f, 0x3c02),
            HalfCase("a tenth", 0.1f, 0x2e66),
            HalfCase("a third", 0.333333f, 0x3555),
            HalfCase("underflow", 1e-8f, 0x0000),
        ).forEach { case ->
            assertEquals(case.name, case.bits, Float16.bits(case.value))
        }
    }

    @Test
    fun everyFiniteHalfSurvivesARoundTrip() {
        for (bits in 0 until 0x10000) {
            if ((bits and 0x7c00) == 0x7c00 && (bits and 0x3ff) != 0) continue
            assertEquals("bits ${bits.toString(16)}", bits, Float16.bits(Float16.value(bits)))
        }
    }

    @Test
    fun nanStaysNan() {
        assertTrue(Float16.value(Float16.bits(Float.NaN)).isNaN())
    }

    @Test
    fun roundingStaysWithinHalfAUnitOfTheLastPlace() {
        val random = Random(42)
        repeat(100_000) {
            val x = (random.nextFloat() - 0.5f) * 8f
            if (abs(x) < MIN_NORMAL) return@repeat
            assertTrue("$x", abs(Float16.round(x) - x) <= abs(x) * HALF_UNIT)
        }
    }

    @Test
    fun halfCodecWritesLittleEndianPairs() {
        val bytes = HalfCodec.encode(floatArrayOf(1f, -2f))

        assertArrayEquals(byteArrayOf(0x00, 0x3c, 0x00, 0xc0.toByte()), bytes)
        assertArrayEquals(floatArrayOf(1f, -2f), HalfCodec.decode(bytes), 0f)
    }

    @Test
    fun theStoredFormatWritesFloat16AndReadsBothWidths() {
        val format = VectorFormat(EMBEDDING)
        val random = Random(7)
        val vector = FloatArray(EMBEDDING) { random.nextFloat() * 2f - 1f }

        val half = format.encode(vector)
        val single = VectorCodec.encode(vector)

        assertEquals(2560, half.size)
        assertEquals(5120, single.size)
        assertArrayEquals(FloatArray(EMBEDDING) { Float16.round(vector[it]) }, format.decode(half), 0f)
        assertArrayEquals(vector, format.decode(single), 0f)
    }

    @Test(expected = IllegalArgumentException::class)
    fun aBlobOfAnotherLengthIsRejected() {
        VectorFormat(EMBEDDING).decode(ByteArray(EMBEDDING))
    }

    @Test(expected = IllegalArgumentException::class)
    fun aVectorOfAnotherDimensionIsRejected() {
        VectorFormat(EMBEDDING).encode(FloatArray(EMBEDDING / 2))
    }

    private companion object {
        const val EMBEDDING = 1280
        const val HALF_UNIT = 1f / 2048f
        const val MIN_NORMAL = 6.1035156E-5f
    }
}
