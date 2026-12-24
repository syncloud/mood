package org.syncloud.mood.store

import android.util.Base64
import java.security.MessageDigest

class FakeAccount {

    private val lock = Any()
    private val challenges = HashMap<String, String>()
    private val tokens = HashSet<String>()
    private val playlists = LinkedHashMap<String, FakePlaylist>()
    private val liked = HashSet<String>()
    private val writes = HashMap<String, Int>()
    private var counter = 0

    fun issueCode(challenge: String): String = synchronized(lock) {
        val code = "code-" + next()
        challenges[code] = challenge
        code
    }

    fun redeem(code: String, verifier: String): Boolean = synchronized(lock) {
        val challenge = challenges.remove(code) ?: return false
        challenge == challengeOf(verifier)
    }

    fun issueToken(): String = synchronized(lock) {
        val token = "token-" + next()
        tokens += token
        token
    }

    fun knows(token: String): Boolean = synchronized(lock) { token in tokens }

    fun createPlaylist(name: String): FakePlaylist = synchronized(lock) {
        val playlist = FakePlaylist("moodlist" + next(), name)
        playlists[playlist.id] = playlist
        playlist
    }

    fun playlists(): List<FakePlaylist> = synchronized(lock) { playlists.values.toList() }

    fun replaceItems(id: String, uris: List<String>): Boolean = synchronized(lock) {
        val playlist = playlists[id] ?: return false
        playlists[id] = playlist.copy(items = uris)
        writes[playlist.name] = (writes[playlist.name] ?: 0) + 1
        true
    }

    fun appendItems(id: String, uris: List<String>): Boolean = synchronized(lock) {
        val playlist = playlists[id] ?: return false
        playlists[id] = playlist.copy(items = playlist.items + uris)
        true
    }

    fun items(uri: String): List<String> = synchronized(lock) {
        playlists.values.firstOrNull { it.uri == uri }?.items.orEmpty()
    }

    fun written(name: String): Int = synchronized(lock) { writes[name] ?: 0 }

    fun contains(uri: String): Boolean = synchronized(lock) {
        uri in liked || playlists.values.any { it.uri == uri }
    }

    fun like(uri: String) {
        synchronized(lock) { liked += uri }
    }

    fun unlike(uri: String) {
        synchronized(lock) { liked -= uri }
    }

    private fun next(): Int = ++counter

    private fun challengeOf(verifier: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(verifier.toByteArray(Charsets.US_ASCII))
        return Base64.encodeToString(digest, Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP)
    }
}
