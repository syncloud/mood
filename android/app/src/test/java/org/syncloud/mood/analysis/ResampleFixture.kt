package org.syncloud.mood.analysis

import kotlinx.serialization.Serializable

@Serializable
data class ResampleFixture(val cases: List<ResampleCase>)
