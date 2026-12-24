package org.syncloud.mood.analysis

import kotlinx.serialization.DeserializationStrategy
import kotlinx.serialization.json.Json

object Fixtures {

    private val json = Json { ignoreUnknownKeys = true }

    fun <T> load(name: String, strategy: DeserializationStrategy<T>): T = json.decodeFromString(strategy, text(name))

    fun text(name: String): String {
        val stream = Fixtures::class.java.classLoader!!.getResourceAsStream("analysis/$name")
            ?: throw IllegalStateException("missing fixture $name")
        return stream.use { it.readBytes().decodeToString() }
    }
}
