package org.syncloud.mood.ui

import org.syncloud.mood.engine.EngineStatus
import org.syncloud.mood.engine.storage.StorageStats

data class MainUiState(
    val status: EngineStatus? = null,
    val busy: String = "",
    val message: String = "",
    val link: String = "",
    val storage: StorageStats? = null,
)
