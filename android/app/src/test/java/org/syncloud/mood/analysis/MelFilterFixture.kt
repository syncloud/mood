package org.syncloud.mood.analysis

import kotlinx.serialization.Serializable

@Serializable
data class MelFilterFixture(val bands: Int, val bins: Int, val entries: List<MelFilterEntry>)
