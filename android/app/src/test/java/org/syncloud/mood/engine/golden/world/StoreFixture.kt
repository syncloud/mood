package org.syncloud.mood.engine.golden.world

import kotlinx.serialization.Serializable

@Serializable
data class StoreFixture(
    val settings: List<KeyValue> = emptyList(),
    val token: TokenRow = TokenRow(),
    val tokenFound: Boolean = false,
    val vectors: List<VectorEntry> = emptyList(),
    val failedSince: List<FailedSinceRow> = emptyList(),
    val library: List<LibraryRow> = emptyList(),
    val events: List<EventRow> = emptyList(),
    val recommendations: List<RecommendationRow> = emptyList(),
    val features: List<FeaturesRow> = emptyList(),
    val pool: List<PoolRow> = emptyList(),
    val poolCount: Int = 0,
    val songMeta: List<SongMetaRow> = emptyList(),
    val mbids: List<MbidRow> = emptyList(),
    val schema: List<SchemaRow> = emptyList(),
)
