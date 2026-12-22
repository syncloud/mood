package org.syncloud.mood.engine.deezer

class DeezerApiException(
    val type: String,
    val apiMessage: String,
    val code: Int,
) : Exception("deezer: $type $apiMessage (code $code)")
