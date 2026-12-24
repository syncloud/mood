package org.syncloud.mood.setup

object ClientIdCheck {

    private val HEX = Regex("^[0-9a-fA-F]+$")
    private val IN_DASHBOARD_URL = Regex("dashboard/([0-9a-fA-F]{32})(?:[/?#]|$)")

    const val LENGTH = 32

    fun clean(pasted: String): String {
        val text = pasted.trim()
        return IN_DASHBOARD_URL.find(text)?.groupValues?.get(1) ?: text
    }

    fun problem(text: String): String? {
        val value = text.trim()
        return when {
            value.isEmpty() -> null
            !HEX.matches(value) -> "Only digits and a to f. Copy it again."
            value.length != LENGTH -> "Should be $LENGTH characters, this has ${value.length}."
            else -> null
        }
    }

    fun valid(text: String): Boolean {
        val value = text.trim()
        return value.length == LENGTH && HEX.matches(value)
    }
}
