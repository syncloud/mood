package org.syncloud.mood.engine.recommend

data class SignalSplit(val positives: List<Seed>, val negatives: List<Seed>)
