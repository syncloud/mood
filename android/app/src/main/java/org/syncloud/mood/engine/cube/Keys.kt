package org.syncloud.mood.engine.cube

import org.syncloud.mood.engine.textkey.TextKey

object Keys {

    fun artist(artist: String): String = TextKey.artist(artist.substringBefore(", "))

    fun track(artist: String, title: String): String = TextKey.track(artist.substringBefore(", "), title)
}
