package org.syncloud.mood.engine.golden.pure

import kotlinx.serialization.DeserializationStrategy
import kotlinx.serialization.json.Json

object GoldenFixtures {

    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
    }

    fun <T> load(name: String, strategy: DeserializationStrategy<T>): T {
        val stream = GoldenFixtures::class.java.classLoader!!.getResourceAsStream("golden/$name")
            ?: throw IllegalStateException("missing golden fixture $name")
        return json.decodeFromString(strategy, stream.use { it.readBytes().decodeToString() })
    }
}
