package org.syncloud.mood.setup

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SetupInstructionsTest {

    private val text = SetupInstructions.text("org.syncloud.mood", "96:C2:AD")

    @Test
    fun carriesEveryValue() {
        listOf(
            "https://developer.spotify.com/dashboard",
            "syncloud-mood://login",
            "syncloud-mood://remote",
            "Package name: org.syncloud.mood",
            "SHA1 fingerprint: 96:C2:AD",
            "Web API",
            "Android",
            "Premium",
            "The Client secret is not needed",
            "for example \"Syncloud Mood\"",
        ).forEach { value -> assertTrue(value, value in text) }
    }

    @Test
    fun stepsAreNumberedInOrder() {
        val numbers = text.lines().mapNotNull { Regex("^(\\d)\\. ").find(it)?.groupValues?.get(1)?.toInt() }

        assertEquals((1..8).toList(), numbers)
    }

    @Test
    fun isPlainText() {
        assertTrue(text.startsWith("Set up Syncloud Mood with your own Spotify developer app"))
        assertTrue(text.lines().none { it.startsWith("        ") })
    }
}
