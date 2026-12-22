package org.syncloud.mood.setup

data class SetupFacts(
    val clientIdSaved: Boolean = false,
    val loggedIn: Boolean = false,
    val appConnected: Boolean = false,
)
