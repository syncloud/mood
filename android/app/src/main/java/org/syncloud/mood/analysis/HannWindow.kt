package org.syncloud.mood.analysis

import kotlin.math.PI
import kotlin.math.cos

class HannWindow(size: Int) {

    val values: FloatArray = FloatArray(size) { i -> (0.5 - 0.5 * cos((2.0 * PI * i) / (size - 1.0))).toFloat() }
}
