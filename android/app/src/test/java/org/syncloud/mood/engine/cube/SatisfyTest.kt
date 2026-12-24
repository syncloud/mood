package org.syncloud.mood.engine.cube

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.syncloud.mood.engine.cube.CubeFixtures.heads
import org.syncloud.mood.engine.cube.CubeFixtures.near
import org.syncloud.mood.engine.cube.CubeFixtures.values

class SatisfyTest {

    @Test
    fun eraValueAnchorsAndClamps() {
        val cases = listOf(EraCase(1960, 0.0), EraCase(1993, 0.5), EraCase(2026, 1.0), EraCase(1950, 0.0), EraCase(2030, 1.0), EraCase(1998, 38.0 / 66))
        for (c in cases) {
            val got = Normalization.eraValue(c.year, 2026)
            assertTrue("eraValue(${c.year}) = $got want ${c.want}", near(got, c.want))
        }
        assertEquals("a clock before the scale start must not divide by zero", 1.0, Normalization.eraValue(2000, 1960), 0.0)
        val out = Normalization.normalize(listOf(mapOf(AxisKeys.NOVELTY to 1.0), mapOf(AxisKeys.NOVELTY to 1.0, AxisKeys.ERA to 1993.0)), 2026)
        assertFalse("unknown year must stay off the axis: $out", AxisKeys.ERA in out[0])
        assertTrue(near(out[1].getValue(AxisKeys.ERA), 0.5))
    }

    @Test
    fun modernMeansReleasedInTheLastFifteenYears() {
        assertTrue(Normalization.modern(2026, 2026))
        assertTrue(Normalization.modern(2011, 2026))
        assertFalse(Normalization.modern(2010, 2026))
        assertFalse(Normalization.modern(2000, 2026))
        assertFalse("an unknown year is not modern", Normalization.modern(0, 2026))
    }

    @Test
    fun satisfiesPerAxisType() {
        val cases = listOf(
            SatisfyCase(heads(0.9, 0.1, 0.6), Axis(AxisKeys.ELECTRONIC, 1.0), true),
            SatisfyCase(heads(0.9, 0.1, 0.59), Axis(AxisKeys.ELECTRONIC, 1.0), false),
            SatisfyCase(heads(0.1, 0.6, 0.1), Axis(AxisKeys.ELECTRONIC, 0.0), true),
            SatisfyCase(heads(0.1, 0.3, 0.05), Axis(AxisKeys.ELECTRONIC, 0.0), false),
            SatisfyCase(values(mapOf(AxisKeys.ELECTRONIC to 0.05)), Axis(AxisKeys.ELECTRONIC, 0.0), false),
            SatisfyCase(Point(values = mapOf(AxisKeys.ERA to 60.0 / 66), year = 2020, modern = true), Axis(AxisKeys.ERA, 1.0), true),
            SatisfyCase(Point(values = mapOf(AxisKeys.ERA to 40.0 / 66), year = 2000, modern = false), Axis(AxisKeys.ERA, 1.0), false),
            SatisfyCase(values(mapOf(AxisKeys.ERA to 0.3)), Axis(AxisKeys.ERA, 0.0), true),
            SatisfyCase(values(mapOf(AxisKeys.ERA to 0.45)), Axis(AxisKeys.ERA, 0.0), false),
            SatisfyCase(values(mapOf(AxisKeys.INSTRUMENTAL to 0.4)), Axis(AxisKeys.INSTRUMENTAL, 0.0), true),
            SatisfyCase(values(mapOf(AxisKeys.INSTRUMENTAL to 0.41)), Axis(AxisKeys.INSTRUMENTAL, 0.0), false),
            SatisfyCase(values(mapOf(AxisKeys.NOVELTY to 1.0)), Axis(AxisKeys.NOVELTY, 1.0), true),
            SatisfyCase(values(mapOf(AxisKeys.NOVELTY to 0.75)), Axis(AxisKeys.NOVELTY, 1.0), true),
            SatisfyCase(values(mapOf(AxisKeys.NOVELTY to 0.5)), Axis(AxisKeys.NOVELTY, 1.0), false),
            SatisfyCase(values(mapOf(AxisKeys.NOVELTY to 0.0)), Axis(AxisKeys.NOVELTY, 0.0), true),
            SatisfyCase(values(mapOf(AxisKeys.NOVELTY to 0.25)), Axis(AxisKeys.NOVELTY, 0.0), true),
            SatisfyCase(values(mapOf(AxisKeys.NOVELTY to 0.5)), Axis(AxisKeys.NOVELTY, 0.0), false),
            SatisfyCase(values(mapOf(AxisKeys.MOOD to 0.9)), Axis(AxisKeys.ENERGY, 1.0), false),
        )
        for ((i, c) in cases.withIndex()) {
            assertEquals("case $i ${c.point} ${c.axis}", c.want, Satisfy.satisfies(c.point, c.axis))
        }
        assertTrue("only exact 0 and 1 are binary ends", Satisfy.binary(Axis("", 0.0)) && Satisfy.binary(Axis("", 1.0)))
        assertFalse(Satisfy.binary(Axis("", 0.999)) || Satisfy.binary(Axis("", 0.5)))
        val p = Point(values = mapOf(AxisKeys.ENERGY to 0.9, AxisKeys.ELECTRONIC to 0.1, AxisKeys.NOVELTY to 0.5), heads = true, acoustic = 0.2)
        val axes = listOf(Axis(AxisKeys.ENERGY, 1.0), Axis(AxisKeys.ELECTRONIC, 0.0), Axis(AxisKeys.NOVELTY, 1.0), Axis(AxisKeys.MOOD, 0.3))
        assertEquals(2, Satisfy.failures(p, axes))
    }

    @Test
    fun electronicEndsUseTheClassifiersButTapsUseTheMixedAxis() {
        val rock = Point(values = mapOf(AxisKeys.ELECTRONIC to 0.1), heads = true, acoustic = 0.05, electronic = 0.02)
        val ballad = Point(values = mapOf(AxisKeys.ELECTRONIC to 0.3), heads = true, acoustic = 0.82, electronic = 0.1)
        val acousticEnd = listOf(Axis(AxisKeys.ELECTRONIC, 0.0))
        val rockDistance = Selection.distance(rock, acousticEnd)!!
        val balladDistance = Selection.distance(ballad, acousticEnd)!!
        assertTrue(
            "the acoustic end must measure P(acoustic): ballad $balladDistance rock $rockDistance",
            balladDistance < rockDistance && near(balladDistance, (1 - 0.82 + 0.1) / 2) && near(rockDistance, (1 - 0.05 + 0.02) / 2),
        )
        val tap = listOf(Axis(AxisKeys.ELECTRONIC, 0.05))
        val rockTap = Selection.distance(rock, tap)!!
        val balladTap = Selection.distance(ballad, tap)!!
        assertTrue("a cube tap keeps the mixed axis: rock $rockTap ballad $balladTap", rockTap < balladTap && near(rockTap, 0.05))
        assertNull(
            "a song without classifier scores cannot be placed on an acoustic end",
            Selection.distance(Point(values = mapOf(AxisKeys.ELECTRONIC to 0.1)), acousticEnd),
        )
    }

    @Test
    fun selectRanksByUnmetEndsFirst() {
        val axes = listOf(Axis(AxisKeys.OBSCURITY, 0.0), Axis(AxisKeys.NOVELTY, 1.0), Axis(AxisKeys.ERA, 1.0), Axis(AxisKeys.ELECTRONIC, 0.0))
        fun v(obscurity: Double, novelty: Double, era: Double, electronic: Double) = mapOf(
            AxisKeys.OBSCURITY to obscurity,
            AxisKeys.NOVELTY to novelty,
            AxisKeys.ERA to era,
            AxisKeys.ELECTRONIC to electronic,
        )
        val points = listOf(
            Point(uri = "kids", artistKey = "offspring", trackKey = "o|1", values = v(0.0, 1.0, 0.95, 0.35), modern = true, heads = true, acoustic = 0.05, audio = 0.9),
            Point(uri = "exact-far", artistKey = "a", trackKey = "a|1", values = v(0.38, 0.75, 0.8, 0.39), modern = true, heads = true, acoustic = 0.61),
            Point(uri = "exact-near", artistKey = "b", trackKey = "b|1", values = v(0.05, 1.0, 0.95, 0.1), modern = true, heads = true, acoustic = 0.9),
            Point(uri = "two-off", artistKey = "c", trackKey = "c|1", values = v(0.0, 0.5, 0.3, 0.0), heads = true, acoustic = 0.95, audio = 1.0),
            Point(uri = "no-heads", artistKey = "d", trackKey = "d|1", values = v(0.0, 1.0, 0.95, 0.0), modern = true),
        )

        val picks = Selection.select(points, axes, emptySet(), 30, 2)

        assertEquals(listOf("exact-near", "exact-far", "kids", "two-off"), picks.map { it.point.uri })
        assertEquals(1, picks[2].failed)
        assertEquals(2, picks[3].failed)
        assertEquals(Tally(2, 2), Satisfy.tally(picks))
    }

    @Test
    fun continuousPicksKeepPureDistance() {
        val axes = listOf(Axis(AxisKeys.ENERGY, 0.8), Axis(AxisKeys.MOOD, 0.2))
        val points = listOf(
            Point(uri = "far", artistKey = "a", trackKey = "a|1", values = mapOf(AxisKeys.ENERGY to 0.2, AxisKeys.MOOD to 0.9)),
            Point(uri = "near", artistKey = "b", trackKey = "b|1", values = mapOf(AxisKeys.ENERGY to 0.75, AxisKeys.MOOD to 0.25)),
            Point(uri = "mid", artistKey = "c", trackKey = "c|1", values = mapOf(AxisKeys.ENERGY to 0.6, AxisKeys.MOOD to 0.4)),
        )

        val picks = Selection.select(points, axes, emptySet(), 30, 2)

        assertEquals(listOf("near", "mid", "far"), picks.map { it.point.uri })
        assertEquals("continuous picks have no unmet ends", Tally(3, 0), Satisfy.tally(picks))
    }

    @Test
    fun missedEndsPreferTheLeastOppositeClass() {
        val energetic = mapOf(AxisKeys.ELECTRONIC to 0.3, AxisKeys.ENERGY to 0.95)
        val electronicRock = Point(uri = "mgmt-kids", artistKey = "mgmt", trackKey = "m|1", values = energetic, heads = true, acoustic = 0.0, electronic = 0.82)
        val plainRock = Point(uri = "sum41-fat-lip", artistKey = "sum41", trackKey = "s|1", values = energetic, heads = true, acoustic = 0.02, electronic = 0.0)
        val acousticEnd = listOf(Axis(AxisKeys.ELECTRONIC, 0.0), Axis(AxisKeys.ENERGY, 1.0))
        var picks = Selection.select(listOf(electronicRock, plainRock), acousticEnd, emptySet(), 30, 2)
        assertEquals("when nobody is acoustic the least electronic song must win: $picks", listOf("sum41-fat-lip", "mgmt-kids"), picks.map { it.point.uri })
        assertEquals(listOf(1, 1), picks.map { it.failed })
        val synthPop = Point(uri = "synth", artistKey = "a", trackKey = "a|1", values = energetic, heads = true, acoustic = 0.4, electronic = 0.5)
        val pureSynth = Point(uri = "pure", artistKey = "b", trackKey = "b|1", values = energetic, heads = true, acoustic = 0.0, electronic = 0.5)
        val electronicEnd = listOf(Axis(AxisKeys.ELECTRONIC, 1.0))
        picks = Selection.select(listOf(synthPop, pureSynth), electronicEnd, emptySet(), 30, 2)
        assertEquals("the electronic end must penalise acoustic sound: $picks", 2, picks.size)
        assertEquals("pure", picks[0].point.uri)
        assertTrue(near(Selection.distance(pureSynth, electronicEnd)!!, (1 - 0.5 + 0.0) / 2))
        assertTrue(
            "thresholds stay on the probability itself, even when the opposite class is high too",
            Satisfy.satisfies(Point(heads = true, acoustic = 0.6, electronic = 0.7), Axis(AxisKeys.ELECTRONIC, 0.0)),
        )
    }
}
