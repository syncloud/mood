package org.syncloud.mood.engine.recommend

data class Activity(val phase: String = Phase.IDLE, val done: Int = 0, val total: Int = 0)
