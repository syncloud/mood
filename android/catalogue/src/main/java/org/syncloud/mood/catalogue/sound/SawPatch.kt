package org.syncloud.mood.catalogue.sound

data class SawPatch(
    val cutoff: Double,
    val sweep: Double = 0.0,
    val sweepSeconds: Double = 0.2,
    val resonance: Double = 0.7,
    val voices: Int = 1,
    val detuneCents: Double = 0.0,
    val attackSeconds: Double = 0.005,
    val releaseSeconds: Double = 0.05,
    val square: Boolean = false,
    val drive: Double = 0.0,
)
