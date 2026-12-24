package org.syncloud.mood.engine.golden.pure

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.syncloud.mood.engine.deezer.DeezerMatch
import org.syncloud.mood.engine.deezer.Track as DeezerTrack
import org.syncloud.mood.engine.model.Event
import org.syncloud.mood.engine.model.ReleaseYear
import org.syncloud.mood.engine.random.Pcg
import org.syncloud.mood.engine.recommend.ArtistMerge
import org.syncloud.mood.engine.recommend.ArtistRef
import org.syncloud.mood.engine.recommend.Candidate
import org.syncloud.mood.engine.recommend.CandidateSet
import org.syncloud.mood.engine.recommend.Diversity
import org.syncloud.mood.engine.recommend.Exclusions
import org.syncloud.mood.engine.recommend.Popularity
import org.syncloud.mood.engine.recommend.Reason
import org.syncloud.mood.engine.recommend.RelativeScore
import org.syncloud.mood.engine.recommend.Sampling
import org.syncloud.mood.engine.recommend.Score
import org.syncloud.mood.engine.recommend.Seed
import org.syncloud.mood.engine.recommend.Signals
import org.syncloud.mood.engine.recommend.Taste
import org.syncloud.mood.engine.recommend.TwoDecimals
import org.syncloud.mood.engine.spotify.TrackMatch
import org.syncloud.mood.engine.time.Instants
import java.time.Instant

class RecommendGoldenTest {

    private val fixture = GoldenFixtures.load("recommend.json", RecommendFixture.serializer())

    @Test
    fun scoreGivesTheSameValues() {
        assertEquals(72, fixture.score.size)
        fixture.score.forEachIndexed { i, case ->
            assertEquals("score $i", case.value, Score.of(case.audio, case.votes, case.popularity), GoldenAssert.TOLERANCE)
        }
    }

    @Test
    fun signalsSplitTheSameSeeds() {
        assertEquals(4, fixture.signals.size)
        fixture.signals.forEachIndexed { i, case ->
            val split = Signals.apply(case.seeds.map { seed(it) }, case.events.map { event(it) })
            seeds("signals $i positives", case.positives, split.positives)
            seeds("signals $i negatives", case.negatives, split.negatives)
        }
    }

    @Test
    fun weightedSamplesPickTheSameItems() {
        assertEquals(5, fixture.weightedSample.size)
        fixture.weightedSample.forEachIndexed { i, case ->
            val rng = Pcg(case.seed1.toULong(), case.seed2.toULong())
            val items = case.items.map { Seed(uri = it.key, weight = it.weight) }
            assertEquals("weightedSample $i rounds", 5, case.rounds.size)
            case.rounds.forEachIndexed { round, expected ->
                val picked = Sampling.weighted(items, { it.weight }, case.n, rng).map { it.uri }
                assertEquals("weightedSample $i round $round", expected, picked)
            }
        }
    }

    @Test
    fun tasteGivesTheSameClustersAndScores() {
        assertEquals(5, fixture.taste.size)
        fixture.taste.forEachIndexed { i, case ->
            val taste = Taste.build(
                case.positives.map { GoldenAssert.array(it) },
                case.negatives.map { GoldenAssert.array(it) },
                Pcg(case.seed1.toULong(), case.seed2.toULong()),
            )
            GoldenAssert.vectors("taste $i positives", case.tastePositives, taste.positives)
            GoldenAssert.vectors("taste $i negatives", case.tasteNegatives, taste.negatives)
            case.probes.forEachIndexed { p, probe ->
                assertEquals("taste $i probe $p", probe.audio, taste.audio(GoldenAssert.array(probe.vector)), GoldenAssert.TOLERANCE)
            }
        }
    }

    @Test
    fun limitPerArtistKeepsTheSameCandidates() {
        assertEquals(3, fixture.limitPerArtist.size)
        fixture.limitPerArtist.forEachIndexed { i, case ->
            val candidates = case.artists.mapIndexed { index, artist -> Candidate(artist = artist, title = index.toString()) }
            val kept = Diversity.limitPerArtist(candidates, case.perArtist).map { candidates.indexOf(it) }
            assertEquals("limitPerArtist $i", case.kept, kept)
        }
    }

    @Test
    fun candidateSetRanksTheSameCandidates() {
        assertEquals(3, fixture.candidateSet.size)
        fixture.candidateSet.forEachIndexed { i, case ->
            val set = CandidateSet()
            for (add in case.adds) {
                val deezer = add.deezer
                if (deezer != null) {
                    set.addDeezer(deezer, add.via, add.seed, add.weight)
                } else {
                    set.add(add.artist, add.title, add.mbid, add.via, add.seed, add.weight)
                }
            }
            val ranked = set.ranked()
            assertEquals("candidateSet $i size", case.ranked.size, ranked.size)
            case.ranked.forEachIndexed { r, expected ->
                val c = ranked[r]
                val label = "candidateSet $i rank $r"
                assertEquals("$label artist", expected.artist, c.artist)
                assertEquals("$label title", expected.title, c.title)
                assertEquals("$label mbid", expected.mbid, c.recordingMbid)
                assertEquals("$label votes", expected.votes, c.votes, GoldenAssert.TOLERANCE)
                assertEquals("$label via", expected.via, c.via)
                assertEquals("$label seeds", expected.seeds, c.seeds.toList())
                assertEquals("$label hasDeezer", expected.hasDeezer, c.hasDeezer)
                assertEquals("$label deezerId", expected.deezerId, c.deezer.id)
                assertEquals("$label isrc", expected.isrc, c.isrc())
                assertEquals("$label key", expected.key, c.key())
                assertEquals("$label vectorKey", expected.vectorKey, c.vectorKey())
            }
        }
    }

    @Test
    fun exclusionsAllowTheSameSongs() {
        assertEquals(3, fixture.exclusions.size)
        fixture.exclusions.forEachIndexed { i, case ->
            val ex = Exclusions()
            for (t in case.tracks) ex.addTrack(t.uri, t.isrc, t.artist, t.title)
            case.candidates.forEachIndexed { c, check ->
                val candidate = Candidate(
                    artist = check.artist,
                    title = check.title,
                    hasDeezer = check.isrc.isNotEmpty(),
                    deezer = if (check.isrc.isNotEmpty()) DeezerTrack(isrc = check.isrc) else DeezerTrack(),
                )
                assertEquals("exclusions $i candidate $c ${check.artist} / ${check.title}", check.allowed, ex.allows(candidate))
            }
            case.spotifyTracks.forEachIndexed { t, check ->
                assertEquals("exclusions $i track $t ${check.track.uri}", check.allowed, ex.allowsTrack(check.track))
            }
        }
    }

    @Test
    fun reasonsReadTheSame() {
        assertEquals(60, fixture.reason.size)
        fixture.reason.forEachIndexed { i, case ->
            val c = Candidate(
                artist = "",
                title = "",
                via = case.via,
                seeds = case.seeds.toMutableList(),
                vector = if (case.hasVector) floatArrayOf(1f) else null,
                audio = case.audio,
                audioLabel = case.label,
            )
            assertEquals("reason $i audio ${case.audio}", case.reason, Reason.of(c))
        }
    }

    @Test
    fun popularityAndRelativeScoreGiveTheSameValues() {
        assertEquals(14, fixture.popularity.size)
        assertEquals(25, fixture.relative.size)
        fixture.popularity.forEachIndexed { i, case ->
            val c = Candidate(artist = "", title = "", hasDeezer = case.hasDeezer, deezer = DeezerTrack(rank = case.rank))
            assertEquals("popularity $i", case.value, Popularity.of(c), GoldenAssert.TOLERANCE)
        }
        fixture.relative.forEachIndexed { i, case ->
            assertEquals("relative $i", case.value, RelativeScore.of(case.score, case.top), GoldenAssert.TOLERANCE)
        }
    }

    @Test
    fun mergeArtistsAddsSeedWeightsToTheSameArtists() {
        assertEquals(3, fixture.mergeArtists.size)
        fixture.mergeArtists.forEachIndexed { i, case ->
            val merged = ArtistMerge.of(case.top.map { ArtistRef(it.name, it.mbid, it.weight) }, case.seeds.map { seed(it) })
            assertEquals("mergeArtists $i size", case.merged.size, merged.size)
            case.merged.forEachIndexed { m, expected ->
                assertEquals("mergeArtists $i entry $m name", expected.name, merged[m].name)
                assertEquals("mergeArtists $i entry $m mbid", expected.mbid, merged[m].mbid)
                assertEquals("mergeArtists $i entry $m weight", expected.weight, merged[m].weight, GoldenAssert.TOLERANCE)
            }
        }
    }

    @Test
    fun deezerMatchingPicksTheSameTracks() {
        assertEquals(32, fixture.deezerBest.size)
        assertEquals(32, fixture.deezerVersions.size)
        fixture.deezerBest.forEachIndexed { i, case ->
            val best = DeezerMatch.bestTrack(case.tracks, case.artist, case.title)
            assertEquals("deezerBest $i found", case.found, best != null)
            assertEquals("deezerBest $i id", case.id, best?.id ?: 0L)
        }
        fixture.deezerVersions.forEachIndexed { i, case ->
            assertEquals("deezerVersions $i", case.ids, DeezerMatch.versions(case.tracks, case.artist, case.title).map { it.id })
        }
    }

    @Test
    fun spotifyMatchingPicksTheSameTracks() {
        assertEquals(34, fixture.spotifyBest.size)
        assertEquals(34, fixture.spotifyFirst.size)
        fixture.spotifyBest.forEachIndexed { i, case ->
            val best = TrackMatch.bestMatch(case.tracks, case.title, case.artist, case.durationMs)
            assertEquals("spotifyBest $i found", case.found, best != null)
            assertEquals("spotifyBest $i uri", case.uri, best?.uri.orEmpty())
        }
        fixture.spotifyFirst.forEachIndexed { i, case ->
            val first = TrackMatch.firstByArtist(case.tracks, case.artist)
            assertEquals("spotifyFirst $i found", case.found, first != null)
            assertEquals("spotifyFirst $i uri", case.uri, first?.uri.orEmpty())
        }
    }

    @Test
    fun formattingWritesTheSameText() {
        assertEquals(19, fixture.releaseYear.size)
        assertEquals(10, fixture.rfc3339.size)
        assertEquals(66, fixture.fixed2.size)
        assertEquals(6, fixture.trackImage.size)
        fixture.releaseYear.forEach { case -> assertEquals("releaseYear ${case.date}", case.year, ReleaseYear.of(case.date)) }
        fixture.rfc3339.forEach { case ->
            val nanos = case.unixNanos.toLong()
            val instant = Instant.ofEpochSecond(Math.floorDiv(nanos, NANOS), Math.floorMod(nanos, NANOS))
            assertEquals("rfc3339 ${case.unixNanos}", case.text, Instants.rfc3339Nano(instant))
        }
        fixture.fixed2.forEachIndexed { i, case ->
            assertEquals("fixed2 $i ${case.value}", case.text, TwoDecimals.format(case.value))
        }
        fixture.trackImage.forEachIndexed { i, case ->
            assertNotNull(case.track)
            assertEquals("trackImage $i", case.url, case.track.imageUrl())
        }
    }

    private fun seed(row: SeedRow): Seed = Seed(row.uri, row.name, row.artist, row.isrc, row.durationMs, row.weight)

    private fun event(row: EventRow): Event =
        Event(row.uri, row.name, row.artist, row.kind, row.positionMs, row.durationMs, Instants.parse(row.at))

    private fun seeds(label: String, expected: List<SeedRow>, actual: List<Seed>) {
        assertEquals("$label size", expected.size, actual.size)
        expected.forEachIndexed { i, row ->
            val s = actual[i]
            assertEquals("$label $i uri", row.uri, s.uri)
            assertEquals("$label $i name", row.name, s.name)
            assertEquals("$label $i artist", row.artist, s.artist)
            assertEquals("$label $i isrc", row.isrc, s.isrc)
            assertEquals("$label $i durationMs", row.durationMs, s.durationMs)
            assertEquals("$label $i weight", row.weight, s.weight, GoldenAssert.TOLERANCE)
        }
    }

    private companion object {
        const val NANOS = 1_000_000_000L
    }
}
