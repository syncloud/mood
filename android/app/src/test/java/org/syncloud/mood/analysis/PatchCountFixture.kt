package org.syncloud.mood.analysis

import kotlinx.serialization.Serializable

@Serializable
data class PatchCountFixture(val cases: List<PatchCountCase>)
