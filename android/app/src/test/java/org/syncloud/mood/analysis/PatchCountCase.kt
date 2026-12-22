package org.syncloud.mood.analysis

import kotlinx.serialization.Serializable

@Serializable
data class PatchCountCase(val samples: Int, val patches: Int)
