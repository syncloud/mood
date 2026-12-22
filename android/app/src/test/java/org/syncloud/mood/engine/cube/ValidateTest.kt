package org.syncloud.mood.engine.cube

import org.junit.Assert.assertTrue
import org.junit.Test
import org.syncloud.mood.engine.model.InvalidRequestException

class ValidateTest {

    @Test
    fun validatesAxes() {
        AxesValidation.validate(listOf(Axis(AxisKeys.ELECTRONIC, 0.0), Axis(AxisKeys.ENERGY, 1.0), Axis(AxisKeys.ERA, 0.3)))
        val invalid = listOf(
            emptyList(),
            listOf(Axis("tempo", 1.0)),
            listOf(Axis(AxisKeys.ERA, 1.0), Axis(AxisKeys.ERA, 0.0)),
            listOf(Axis(AxisKeys.ERA, 1.1)),
            listOf(Axis(AxisKeys.ERA, Double.NaN)),
            listOf(
                Axis(AxisKeys.ENERGY, 0.0), Axis(AxisKeys.MOOD, 0.0), Axis(AxisKeys.NOVELTY, 0.0), Axis(AxisKeys.ELECTRONIC, 0.0),
                Axis(AxisKeys.INSTRUMENTAL, 0.0), Axis(AxisKeys.OBSCURITY, 0.0), Axis(AxisKeys.ERA, 0.0), Axis(AxisKeys.ENERGY, 0.0),
            ),
        )
        for ((i, axes) in invalid.withIndex()) {
            val error = runCatching { AxesValidation.validate(axes) }.exceptionOrNull()
            assertTrue("case $i: $error", error is InvalidRequestException)
        }
    }
}
