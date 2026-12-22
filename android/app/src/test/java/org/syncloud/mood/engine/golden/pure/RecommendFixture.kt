package org.syncloud.mood.engine.golden.pure

import kotlinx.serialization.Serializable

@Serializable
data class RecommendFixture(
    val score: List<ScoreCase> = emptyList(),
    val signals: List<SignalsCase> = emptyList(),
    val weightedSample: List<WeightedSampleCase> = emptyList(),
    val taste: List<TasteCase> = emptyList(),
    val limitPerArtist: List<LimitPerArtistCase> = emptyList(),
    val candidateSet: List<CandidateSetCase> = emptyList(),
    val exclusions: List<ExclusionsCase> = emptyList(),
    val reason: List<ReasonCase> = emptyList(),
    val popularity: List<PopularityCase> = emptyList(),
    val relative: List<RelativeCase> = emptyList(),
    val mergeArtists: List<MergeArtistsCase> = emptyList(),
    val deezerBest: List<DeezerBestCase> = emptyList(),
    val deezerVersions: List<DeezerVersionsCase> = emptyList(),
    val spotifyBest: List<SpotifyBestCase> = emptyList(),
    val spotifyFirst: List<SpotifyFirstCase> = emptyList(),
    val releaseYear: List<ReleaseYearCase> = emptyList(),
    val rfc3339: List<Rfc3339Case> = emptyList(),
    val fixed2: List<Fixed2Case> = emptyList(),
    val trackImage: List<TrackImageCase> = emptyList(),
)
