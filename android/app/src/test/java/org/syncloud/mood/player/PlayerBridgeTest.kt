package org.syncloud.mood.player

import com.spotify.android.appremote.api.error.NotLoggedInException
import com.spotify.android.appremote.api.error.SpotifyConnectionTerminatedException
import com.spotify.android.appremote.api.error.SpotifyDisconnectedException
import com.spotify.android.appremote.api.error.UserNotAuthorizedException
import com.spotify.sdk.android.auth.AuthorizationResponse
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.syncloud.mood.events.EventKind
import org.syncloud.mood.settings.Settings
import org.syncloud.mood.setup.AppConnectionDiagnosis
import org.syncloud.mood.setup.SetupStep

@OptIn(ExperimentalCoroutinesApi::class)
class PlayerBridgeTest {

    @get:Rule
    val folder = TemporaryFolder()

    private fun TestScope.rig(clientId: String = CLIENT_ID): BridgeFixture {
        val rig = BridgeFixture(this, folder.root)
        rig.settings.load()
        rig.settings.save(Settings(clientId))
        return rig
    }

    private fun TestScope.connected(rig: BridgeFixture): FakeRemote {
        rig.bridge.start()
        runCurrent()
        val remote = FakeRemote()
        rig.connector.accept(remote)
        runCurrent()
        return remote
    }

    private fun TestScope.playing(rig: BridgeFixture, remote: FakeRemote) {
        remote.emit(PlayerStates.playing(SONG, "Sinnerman"))
        runCurrent()
        assertEquals(SONG, rig.bridge.player.value.uri)
    }

    private fun TestScope.askedForApproval(rig: BridgeFixture, approvals: MutableList<String>) {
        rig.bridge.foreground { approvals += it }
        rig.bridge.start()
        runCurrent()
        rig.connector.refuse(notApproved())
        runCurrent()
        rig.bridge.connectByUser()
        runCurrent()
        rig.connector.refuse(notApproved())
        runCurrent()
    }

    private fun notApproved() = UserNotAuthorizedException("Explicit user authorization is required", null)

    @Test
    fun startConnectsSilentlyWithTheSavedClientId() = runTest {
        val rig = rig()
        val approvals = mutableListOf<String>()
        rig.bridge.foreground { approvals += it }

        rig.bridge.start()
        runCurrent()

        assertEquals(listOf(CLIENT_ID), rig.connector.attempts.map { it.clientId })
        assertEquals(ConnectionState.CONNECTING, rig.bridge.connection.value.state)
        rig.connector.refuse(notApproved())
        runCurrent()
        assertEquals(emptyList<String>(), approvals)
        val status = rig.bridge.connection.value
        assertEquals(ConnectionState.DISCONNECTED, status.state)
        assertTrue(status.needsUser)
        assertEquals(ConnectionProblem.NOT_APPROVED, status.problem)
        advanceTimeBy(10 * 60_000L)
        assertEquals(1, rig.connector.attempts.size)
    }

    @Test
    fun nothingIsTriedWithoutAClientId() = runTest {
        val rig = rig(clientId = "")

        rig.bridge.start()
        advanceTimeBy(60_000L)

        assertTrue(rig.connector.attempts.isEmpty())
        assertEquals(ConnectionStatus(), rig.bridge.connection.value)
    }

    @Test
    fun spotifyIsAskedForApprovalOnlyAfterATap() = runTest {
        val rig = rig()
        val approvals = mutableListOf<String>()

        askedForApproval(rig, approvals)

        assertEquals(listOf(CLIENT_ID), approvals)
        rig.bridge.approvalFinished(AuthorizationResponse.Type.TOKEN, null)
        runCurrent()
        assertEquals(3, rig.connector.attempts.size)
        rig.connector.accept(FakeRemote())
        runCurrent()
        assertEquals(ConnectionStatus(ConnectionState.CONNECTED), rig.bridge.connection.value)
    }

    @Test
    fun aTapThatFailsForAnotherReasonDoesNotAskForApproval() = runTest {
        val rig = rig()
        val approvals = mutableListOf<String>()
        rig.bridge.foreground { approvals += it }
        rig.bridge.start()
        runCurrent()

        rig.bridge.connectByUser()
        runCurrent()
        rig.connector.refuse(NotLoggedInException("not logged in", null))
        runCurrent()

        assertEquals(emptyList<String>(), approvals)
        val status = rig.bridge.connection.value
        assertEquals(ConnectionState.FAILED, status.state)
        assertTrue(status.needsUser)
        assertEquals(ConnectionProblem.NOT_LOGGED_IN, status.problem)
    }

    @Test
    fun aRefusalAfterApprovalPointsAtThePackageAndFingerprint() = runTest {
        val rig = rig()
        askedForApproval(rig, mutableListOf())

        rig.bridge.approvalFinished(AuthorizationResponse.Type.TOKEN, null)
        runCurrent()
        rig.connector.refuse(notApproved())
        runCurrent()

        val status = rig.bridge.connection.value
        assertEquals(ConnectionState.FAILED, status.state)
        assertTrue(status.needsUser)
        assertEquals(ConnectionProblem.APPROVAL_REJECTED, status.problem)
        assertEquals(SetupStep.ANDROID_PACKAGE, AppConnectionDiagnosis.of(status.problem!!).step)
    }

    @Test
    fun aClosedApprovalWaitsForTheUser() = runTest {
        val rig = rig()
        askedForApproval(rig, mutableListOf())

        rig.bridge.approvalFinished(AuthorizationResponse.Type.CANCELLED, null)
        runCurrent()
        advanceTimeBy(10 * 60_000L)

        val status = rig.bridge.connection.value
        assertEquals(ConnectionState.FAILED, status.state)
        assertTrue(status.needsUser)
        assertEquals(ConnectionProblem.APPROVAL_CANCELLED, status.problem)
        assertEquals(2, rig.connector.attempts.size)
    }

    @Test
    fun aLostConnectionReconnectsQuietlyWithBackoff() = runTest {
        val rig = rig()
        val remote = connected(rig)
        rig.connector.refusal = SpotifyDisconnectedException()

        remote.end(SpotifyConnectionTerminatedException())
        runCurrent()
        val lostAt = currentTime

        assertTrue(remote.disconnected)
        val quiet = rig.bridge.connection.value
        assertEquals(ConnectionState.FAILED, quiet.state)
        assertFalse(quiet.needsUser)
        assertEquals(ConnectionProblem.LOST, quiet.problem)
        advanceTimeBy(ConnectionTracker.PATIENCE_MS - 1)
        assertFalse(rig.bridge.connection.value.needsUser)
        advanceTimeBy(1)
        runCurrent()
        val asked = rig.bridge.connection.value
        assertTrue(asked.needsUser)
        assertEquals(ConnectionProblem.LOST, asked.problem)
        assertNull(AppConnectionDiagnosis.of(asked.problem!!).step)
        advanceTimeBy(120_000L)
        assertEquals(
            listOf(0L, 1_000L, 3_000L, 8_000L, 18_000L, 48_000L, 108_000L, 168_000L),
            rig.connector.attempts.drop(1).map { it.atMs - lostAt },
        )
    }

    @Test
    fun aSilentSpotifyTimesOutAndIsTriedAgain() = runTest {
        val rig = rig()
        rig.bridge.start()
        runCurrent()

        advanceTimeBy(30_000L)
        runCurrent()

        val status = rig.bridge.connection.value
        assertEquals(ConnectionState.FAILED, status.state)
        assertFalse(status.needsUser)
        assertEquals(ConnectionProblem.NO_ANSWER, status.problem)
        advanceTimeBy(1_000L)
        runCurrent()
        assertEquals(listOf(0L, 31_000L), rig.connector.attempts.map { it.atMs })
    }

    @Test
    fun aSpotifyThatStopsAnsweringIsNoticed() = runTest {
        val rig = rig()
        val remote = connected(rig)

        remote.isConnected = false
        advanceTimeBy(5_001L)

        assertTrue(remote.disconnected)
        assertEquals(2, rig.connector.attempts.size)
        assertTrue(rig.log.has("warn player: lost the Spotify app"))
    }

    @Test
    fun aLikeIsRecordedOnceSpotifySavedIt() = runTest {
        val rig = rig()
        val remote = connected(rig)
        playing(rig, remote)

        assertEquals(true, rig.bridge.toggleLike())

        assertEquals(true, rig.bridge.player.value.liked)
        val save = remote.saves.single()
        assertTrue(save.adding)
        assertEquals(SONG, save.uri)
        runCurrent()
        assertTrue(rig.delivered.none { it.kind == EventKind.LIKE })
        save.saved()
        runCurrent()
        assertEquals(listOf(SONG), rig.delivered.filter { it.kind == EventKind.LIKE }.map { it.uri })
    }

    @Test
    fun aLikeSpotifyDidNotSaveIsRolledBack() = runTest {
        val rig = rig()
        val remote = connected(rig)
        playing(rig, remote)

        assertEquals(true, rig.bridge.toggleLike())
        remote.saves.single().failed(SpotifyDisconnectedException())
        runCurrent()

        assertNull(rig.bridge.player.value.liked)
        assertTrue(rig.delivered.none { it.kind == EventKind.LIKE })
        assertTrue(rig.log.has("warn player: Spotify did not save the change"))
    }

    @Test
    fun aSaveSpotifyRefusedIsReported() = runTest {
        val rig = rig()
        val remote = connected(rig)
        playing(rig, remote)
        val failures = mutableListOf<Boolean>()
        backgroundScope.launch { rig.bridge.likeFailures.collect { failures += it } }
        runCurrent()

        rig.bridge.toggleLike()
        remote.saves.single().failed(SpotifyDisconnectedException())
        runCurrent()

        assertEquals(listOf(true), failures)
    }

    @Test
    fun anUnlikeSpotifyDidNotSaveRestoresTheHeart() = runTest {
        val rig = rig()
        val remote = connected(rig)
        playing(rig, remote)
        remote.libraryQueries.last().result(true)
        runCurrent()
        assertEquals(true, rig.bridge.player.value.liked)

        assertEquals(false, rig.bridge.toggleLike())
        assertEquals(false, rig.bridge.player.value.liked)
        val save = remote.saves.single()
        assertFalse(save.adding)
        save.failed(SpotifyDisconnectedException())
        runCurrent()

        assertEquals(true, rig.bridge.player.value.liked)
        assertTrue(rig.delivered.none { it.kind == EventKind.UNLIKE })
    }

    @Test
    fun aStaleLibraryAnswerDoesNotUndoATap() = runTest {
        val rig = rig()
        val remote = connected(rig)
        playing(rig, remote)
        val stale = remote.libraryQueries.last()

        rig.bridge.toggleLike()
        stale.result(false)
        runCurrent()
        assertEquals(true, rig.bridge.player.value.liked)

        advanceTimeBy(5_001L)
        remote.emit(PlayerStates.playing(SONG, "Sinnerman", positionMs = 6_000L))
        runCurrent()
        remote.libraryQueries.last().result(false)
        runCurrent()
        assertEquals(false, rig.bridge.player.value.liked)
    }

    @Test
    fun aLikeWithoutTheSpotifyAppIsIgnored() = runTest {
        val rig = rig()
        val remote = connected(rig)
        playing(rig, remote)
        remote.end(SpotifyConnectionTerminatedException())
        runCurrent()

        assertNull(rig.bridge.toggleLike())
        assertTrue(remote.saves.isEmpty())
        assertTrue(rig.log.has("info player: like ignored, not connected to the Spotify app"))
    }

    @Test
    fun aDislikeIsRecordedAndSkipped() = runTest {
        val rig = rig()
        val remote = connected(rig)
        playing(rig, remote)

        rig.bridge.dislike()
        runCurrent()

        assertEquals(1, remote.skips)
        assertEquals(listOf(SONG), rig.delivered.filter { it.kind == EventKind.DISLIKE }.map { it.uri })
    }

    private companion object {
        const val CLIENT_ID = "0123456789abcdef0123456789abcdef"
        const val SONG = "spotify:track:sinnerman"
    }
}
