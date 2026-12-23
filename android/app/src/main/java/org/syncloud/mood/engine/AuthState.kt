package org.syncloud.mood.engine

import java.time.Instant

data class AuthState(val issued: Instant, val verifier: String)
