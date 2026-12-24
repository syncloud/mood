package org.syncloud.mood.engine.cube

import org.syncloud.mood.engine.model.Features

object Derive {

    fun energy(f: Features): Double = (f.aggressive + f.danceability + (1 - f.relaxed)) / 3

    fun mood(f: Features): Double = (f.happy + (1 - f.sad)) / 2

    fun electronic(f: Features): Double = (f.electronic + (1 - f.acoustic)) / 2

    fun instrumental(f: Features): Double = f.instrumental

    fun rawValues(f: Features): Map<String, Double> = mapOf(
        AxisKeys.ENERGY to energy(f),
        AxisKeys.MOOD to mood(f),
        AxisKeys.ELECTRONIC to electronic(f),
        AxisKeys.INSTRUMENTAL to instrumental(f),
    )
}
