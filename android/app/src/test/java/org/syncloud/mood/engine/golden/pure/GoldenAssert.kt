package org.syncloud.mood.engine.golden.pure

import org.junit.Assert.assertEquals

object GoldenAssert {

    const val TOLERANCE = 1e-6

    fun floats(message: String, expected: List<Float>, actual: FloatArray) {
        assertEquals("$message: size", expected.size, actual.size)
        for (i in expected.indices) {
            assertEquals("$message: [$i] ${expected[i]} vs ${actual[i]}", expected[i].toRawBits(), actual[i].toRawBits())
        }
    }

    fun vectors(message: String, expected: List<List<Float>>, actual: List<FloatArray>) {
        assertEquals("$message: count", expected.size, actual.size)
        for (i in expected.indices) floats("$message: vector $i", expected[i], actual[i])
    }

    fun doubles(message: String, expected: List<Double>, actual: List<Double>) {
        assertEquals("$message: size", expected.size, actual.size)
        for (i in expected.indices) assertEquals("$message: [$i]", expected[i], actual[i], TOLERANCE)
    }

    fun values(message: String, expected: Map<String, Double>, actual: Map<String, Double>) {
        assertEquals("$message: keys", expected.keys, actual.keys)
        for ((key, value) in expected) assertEquals("$message: $key", value, actual.getValue(key), TOLERANCE)
    }

    fun array(values: List<Float>): FloatArray = values.toFloatArray()
}
