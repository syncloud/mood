package org.syncloud.mood.host

import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.job
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.syncloud.mood.engine.EngineFactory
import org.syncloud.mood.engine.MoodEngine
import org.syncloud.mood.engine.config.Config
import org.syncloud.mood.engine.log.SilentLog
import org.syncloud.mood.engine.mood.StubAnalyzer
import org.syncloud.mood.engine.store.Database
import java.time.Instant

class EngineHostTest {

    @get:Rule
    val folder = TemporaryFolder()

    private lateinit var scope: CoroutineScope
    private val engines = mutableListOf<MoodEngine>()
    private val databases = mutableListOf<Database>()

    @Before
    fun open() {
        scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    }

    @After
    fun stop() = runBlocking {
        scope.coroutineContext.job.cancelAndJoin()
        databases.forEach { it.close() }
    }

    @Test
    fun callsWaitForTheEngineToStart() = runBlocking {
        val factory = EngineFactory(Config(), BundledSQLiteDriver(), StubAnalyzer(), SilentLog, Instant::now)
        val launcher = RecordingLauncher { dir, clientId ->
            val db = factory.open(dir).also { databases += it }
            factory.create(db, scope, clientId).also { engines += it }
        }
        val host = EngineHost(folder.root, launcher, { "client" }, scope, Dispatchers.IO)

        host.start()

        val engine = host.await()
        assertSame(engines.single(), engine)
        assertSame(engine, host.current())
        assertEquals(HostStatus(HostStage.READY), host.status.value)
        assertEquals(listOf("client"), launcher.launches)
    }

    @Test
    fun aFailedStartIsReportedAndCallsFail() = runBlocking {
        val host = EngineHost(folder.root, RecordingLauncher { _, _ -> throw IllegalStateException("The analysis models did not load: oom") }, { "client" }, scope, Dispatchers.IO)

        host.start()

        val error = runCatching { host.await() }.exceptionOrNull()
        assertTrue("$error", error is EngineUnavailableException)
        assertEquals("The analysis models did not load: oom", error!!.message)
        assertEquals(HostStatus(HostStage.FAILED, "The analysis models did not load: oom"), host.status.value)
    }

    @Test
    fun aMissingNativeLibraryIsAFailedStartNotACrash() = runBlocking {
        val host = EngineHost(folder.root, RecordingLauncher { _, _ -> throw UnsatisfiedLinkError("libonnxruntime.so not found") }, { "client" }, scope, Dispatchers.IO)

        host.start()

        assertTrue(runCatching { host.await() }.exceptionOrNull() is EngineUnavailableException)
        assertEquals(HostStage.FAILED, host.status.value.stage)
    }

    @Test
    fun callsBeforeTheStartFailFast() {
        val host = EngineHost(folder.root, RecordingLauncher { _, _ -> throw IllegalStateException("never") }, { "client" }, scope, Dispatchers.IO)

        assertTrue(runCatching { host.current() }.exceptionOrNull() is EngineUnavailableException)
        assertEquals(HostStage.STARTING, host.status.value.stage)
    }
}
