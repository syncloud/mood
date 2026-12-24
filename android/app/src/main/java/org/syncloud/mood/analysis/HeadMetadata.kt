package org.syncloud.mood.analysis

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class HeadMetadata(val classes: List<String> = emptyList()) {

    companion object {
        private val json = Json { ignoreUnknownKeys = true }

        fun parse(text: String): HeadMetadata = json.decodeFromString(serializer(), text)
    }
}
