package org.syncloud.mood.engine.golden.world

import kotlinx.serialization.DeserializationStrategy
import org.syncloud.mood.engine.http.EngineJson
import java.io.File

object WorldFiles {

    const val DIMENSION = 8

    fun <T> load(name: String, strategy: DeserializationStrategy<T>): T = EngineJson.json.decodeFromString(strategy, text(name))

    fun copyDatabase(target: File) {
        val stream = WorldFiles::class.java.classLoader!!.getResourceAsStream("golden/mood.db")
            ?: throw IllegalStateException("missing fixture mood.db")
        stream.use { input -> target.outputStream().use { input.copyTo(it) } }
    }

    private fun text(name: String): String {
        val stream = WorldFiles::class.java.classLoader!!.getResourceAsStream("golden/$name")
            ?: throw IllegalStateException("missing fixture $name")
        return stream.use { it.readBytes().decodeToString() }
    }
}
