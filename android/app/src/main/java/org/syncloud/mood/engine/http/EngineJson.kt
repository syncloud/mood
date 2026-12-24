package org.syncloud.mood.engine.http

import kotlinx.serialization.json.Json

object EngineJson {

    val json: Json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        explicitNulls = false
        encodeDefaults = true
    }
}
