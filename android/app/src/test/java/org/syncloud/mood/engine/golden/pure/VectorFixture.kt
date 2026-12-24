package org.syncloud.mood.engine.golden.pure

import kotlinx.serialization.Serializable

@Serializable
data class VectorFixture(
    val cosine: List<CosineCase> = emptyList(),
    val maxCosine: List<MaxCosineCase> = emptyList(),
    val normalize: List<NormalizeCase> = emptyList(),
    val mean: List<MeanCase> = emptyList(),
    val clusterCount: List<ClusterCountCase> = emptyList(),
    val codec: List<CodecCase> = emptyList(),
    val kmeans: List<KMeansCase> = emptyList(),
    val pcg: List<PcgCase> = emptyList(),
)
