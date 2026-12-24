package org.syncloud.mood.store

import android.app.Application
import android.os.Handler
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.launch
import okhttp3.mockwebserver.MockWebServer
import org.syncloud.mood.Graph
import org.syncloud.mood.catalogue.Catalogue
import org.syncloud.mood.engine.config.Config
import java.net.InetAddress
import java.time.Instant
import kotlin.concurrent.thread
import kotlin.time.Duration.Companion.milliseconds

class StoreApplication : Application() {

    lateinit var account: FakeAccount
        private set
    lateinit var services: FakeServices
        private set
    lateinit var player: FakePlayerRemote
        private set
    lateinit var media: FakeMedia
        private set

    override fun onCreate() {
        super.onCreate()
        val catalogue = FakeCatalogue(Catalogue.songs, Catalogue.similar)
        val covers = CoverArt(SpotifyShapes.COVER_SIZE)
        val main = Handler(mainLooper)
        val server = MockWebServer()
        thread { server.start(InetAddress.getByAddress(LOOPBACK), 0) }.join()
        val base = "http://127.0.0.1:${server.port}"
        val mediaUrl = "$base/media"
        account = FakeAccount()
        media = FakeMedia(InstrumentationRegistry.getInstrumentation().context.assets, catalogue, covers)
        services = FakeServices(
            listOf(
                FakeAccounts(account),
                FakeSpotifyApi(catalogue, account, SpotifyShapes(catalogue, mediaUrl), Instant::now),
                FakeDeezer(catalogue, mediaUrl),
                FakeMusicBrainz(catalogue),
                FakeListenBrainz(catalogue),
                media,
            ),
        )
        server.dispatcher = services
        player = FakePlayerRemote(account, catalogue, covers, main, System::currentTimeMillis)
        Graph.init(this, config(base), FakeRemoteConnector(player, main))
        Graph.scope.launch { Graph.dailyRefresh.sync() }
    }

    private fun config(base: String): Config = Config(
        spotifyApiUrl = "$base/v1",
        spotifyAuthorizeUrl = base + FakeAccounts.AUTHORIZE,
        spotifyTokenUrl = base + FakeAccounts.TOKEN,
        deezerUrl = "$base/deezer",
        musicBrainzUrl = "$base/musicbrainz/ws/2",
        listenBrainzUrl = "$base/listenbrainz",
        deezerInterval = THROTTLE,
        musicBrainzInterval = THROTTLE,
        listenBrainzInterval = THROTTLE,
    )

    private companion object {
        val LOOPBACK = byteArrayOf(127, 0, 0, 1)
        val THROTTLE = 5.milliseconds
    }
}
