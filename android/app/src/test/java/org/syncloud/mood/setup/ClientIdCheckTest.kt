package org.syncloud.mood.setup

import org.junit.Assert.assertEquals
import org.junit.Test

class ClientIdCheckTest {

    private val id = "0123456789abcdef0123456789ABCDEF"

    @Test
    fun validatesAsTheUserTypes() {
        listOf(
            ClientIdCase("a real client ID", id, valid = true, problem = null),
            ClientIdCase("spaces around it", "  $id  ", valid = true, problem = null),
            ClientIdCase("nothing yet", "", valid = false, problem = null),
            ClientIdCase("too short", "0123456789abcdef", valid = false, problem = "Should be 32 characters, this has 16."),
            ClientIdCase("too long", id + "0", valid = false, problem = "Should be 32 characters, this has 33."),
            ClientIdCase("not hex", "0123456789abcdefg123456789abcdef", valid = false, problem = "Only digits and a to f. Copy it again."),
            ClientIdCase("a sentence", "client id", valid = false, problem = "Only digits and a to f. Copy it again."),
        ).forEach { case ->
            assertEquals(case.name, case.valid, ClientIdCheck.valid(case.text))
            assertEquals(case.name, case.problem, ClientIdCheck.problem(case.text))
        }
    }

    @Test
    fun pastedTextIsCleaned() {
        listOf(
            CleanCase("plain", id, id),
            CleanCase("with a newline", "$id\n", id),
            CleanCase("dashboard address", "https://developer.spotify.com/dashboard/$id/settings", id),
            CleanCase("dashboard address without a path", "https://developer.spotify.com/dashboard/$id", id),
            CleanCase("anything else is left to validation", "secret: abc", "secret: abc"),
        ).forEach { case ->
            assertEquals(case.name, case.expected, ClientIdCheck.clean(case.pasted))
        }
    }
}
