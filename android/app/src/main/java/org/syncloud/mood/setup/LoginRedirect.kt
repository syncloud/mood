package org.syncloud.mood.setup

data class LoginRedirect(val error: String, val code: String, val state: String)
