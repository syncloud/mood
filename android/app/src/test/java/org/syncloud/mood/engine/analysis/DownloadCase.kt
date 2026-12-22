package org.syncloud.mood.engine.analysis

data class DownloadCase(
    val name: String,
    val status: Int,
    val body: String,
    val fail: Boolean = false,
    val wantVector: Boolean = false,
    val wantPermanent: Boolean = false,
    val wantMessage: String = "",
)
