package org.syncloud.mood.analysis

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.io.FileNotFoundException

class ModelLoaderTest {

    private val assets = File("src/main/assets")

    @Test
    fun aModelThatFailsToLoadClosesTheSessionsAlreadyOpened() {
        val sessions = RecordingSessions(OrtModelSessions())
        val missing = HeadSpecs.ALL[3].file
        val loader = ModelLoader(1, { path ->
            if (path.contains(missing)) throw FileNotFoundException(path)
            File(assets, path).readBytes()
        }, sessions)

        val error = runCatching { loader.pipeline() }.exceptionOrNull()

        assertTrue("$error", error is FileNotFoundException)
        assertEquals("effnet and the first three heads", 4, sessions.opened.size)
        sessions.opened.forEach { session ->
            val again = runCatching { session.close() }.exceptionOrNull()
            assertTrue("session left open: $again", again is IllegalStateException)
        }
    }
}
