package org.syncloud.mood.analysis

import kotlinx.serialization.Serializable

@Serializable
data class PipelineHead(val name: String, val probability: Float)
