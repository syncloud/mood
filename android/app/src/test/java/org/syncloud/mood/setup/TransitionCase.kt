package org.syncloud.mood.setup

data class TransitionCase(val name: String, val from: SetupProgress, val facts: SetupFacts, val expected: SetupProgress)
