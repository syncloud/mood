package org.syncloud.mood.engine.golden.pure

import kotlinx.serialization.Serializable

@Serializable
data class CubeFixture(
    val percentiles: List<PercentilesCase> = emptyList(),
    val normalize: List<CubeNormalizeCase> = emptyList(),
    val era: List<EraCase> = emptyList(),
    val raw: List<RawCase> = emptyList(),
    val novelty: NoveltyFixture = NoveltyFixture(),
    val satisfies: List<SatisfiesCase> = emptyList(),
    val select: List<SelectCase> = emptyList(),
    val validate: List<ValidateCase> = emptyList(),
    val chooseDevice: List<ChooseDeviceCase> = emptyList(),
    val originalYear: List<OriginalYearCase> = emptyList(),
    val due: List<DueCase> = emptyList(),
    val keys: List<KeysCase> = emptyList(),
    val enrich: List<EnrichCase> = emptyList(),
)
