package org.syncloud.mood.engine.mood

import org.syncloud.mood.engine.cube.Axis

data class CubeRequestCase(val name: String, val axes: List<Axis>, val want: Class<out Exception>)
