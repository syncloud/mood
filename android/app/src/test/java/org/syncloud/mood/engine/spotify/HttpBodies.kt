package org.syncloud.mood.engine.spotify

object HttpBodies {

    fun load(path: String): String {
        val stream = HttpBodies::class.java.classLoader!!.getResourceAsStream("http/$path")
            ?: throw IllegalStateException("missing recorded body $path")
        return stream.use { it.readBytes().decodeToString() }
    }
}
