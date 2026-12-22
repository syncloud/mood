package org.syncloud.mood.ui

import org.syncloud.mood.engine.EngineStatus

data class MainUiState(
    val status: EngineStatus? = null,
    val busy: String = "",
    val message: String = "",
    val link: String = "",
)
