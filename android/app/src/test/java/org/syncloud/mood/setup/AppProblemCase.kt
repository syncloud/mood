package org.syncloud.mood.setup

import org.syncloud.mood.player.ConnectionProblem

data class AppProblemCase(val problem: ConnectionProblem, val step: SetupStep?, val mentions: String)
