package org.syncloud.mood.player

data class ProblemCase(val name: String, val error: Throwable, val expected: ConnectionProblem)
