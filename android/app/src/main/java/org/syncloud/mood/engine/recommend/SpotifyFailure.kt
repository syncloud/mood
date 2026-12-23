package org.syncloud.mood.engine.recommend

import org.syncloud.mood.engine.failure.Failures
import org.syncloud.mood.engine.model.NotConnectedException
import org.syncloud.mood.engine.spotify.SpotifyApiException

object SpotifyFailure {

    fun fatal(error: Throwable): Boolean {
        if (Failures.chain(error).any { it is NotConnectedException }) return true
        return SpotifyApiException.isStatus(error, 401) || SpotifyApiException.isStatus(error, 403) || SpotifyApiException.isStatus(error, 429)
    }
}
