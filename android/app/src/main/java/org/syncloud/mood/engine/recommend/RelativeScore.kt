package org.syncloud.mood.engine.recommend

object RelativeScore {

    fun of(score: Double, top: Double): Double = if (top <= 0) 0.2 else 0.2 + 0.8 * score / top
}
