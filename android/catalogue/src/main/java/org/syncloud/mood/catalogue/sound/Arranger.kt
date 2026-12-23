package org.syncloud.mood.catalogue.sound

import org.syncloud.mood.catalogue.Song
import org.syncloud.mood.catalogue.Style
import kotlin.math.sin

class Arranger(private val sampleRate: Int) {

    fun render(song: Song, seconds: Int): FloatArray {
        val studio = Studio(sampleRate, song, seconds)
        when (song.style) {
            Style.FOLK -> folk(studio)
            Style.BALLAD -> ballad(studio)
            Style.PIANO -> piano(studio)
            Style.CHOIR -> choir(studio)
            Style.JAZZ -> jazz(studio)
            Style.LOFI -> lofi(studio)
            Style.AMBIENT -> ambient(studio)
            Style.SYNTHPOP -> synthpop(studio)
            Style.TECHNO -> techno(studio)
            Style.ROCK -> rock(studio)
        }
        val room = ROOMS.getValue(song.style)
        val mixed = studio.mix.render(Reverb(sampleRate, room.first, room.second))
        return Mastering(sampleRate).finish(mixed, LOUDNESS.getValue(song.style))
    }

    private fun folk(s: Studio) {
        val guitar = s.mix.part(-16.0, 0.25)
        val shaker = s.mix.part(-30.0, 0.1)
        val stomp = s.mix.part(-24.0, 0.05)
        val strums = doubleArrayOf(0.0, 1.0, 1.5, 2.5, 3.0, 3.5)
        for (bar in 0 until s.bars) {
            val chord = s.harmony.chord(bar, 0)
            val strings = intArrayOf(s.harmony.bass(bar, -1), chord[0], chord[1], chord[2], chord[0] + 12)
            strums.forEachIndexed { i, offset ->
                val down = offset % 1.0 == 0.0
                val order = if (down) strings.toList() else strings.reversed()
                val next = if (i + 1 < strums.size) strums[i + 1] else 4.0
                order.forEachIndexed { k, note ->
                    val start = s.at(bar * 4 + offset) + k * s.sampleRate / STRUM_SPREAD
                    s.pluck.play(guitar, start, note, s.span(next - offset + 0.3), s.velocity(if (down) 0.55 else 0.35), 0.55)
                }
            }
            for (eighth in 0 until 8) s.drums.shaker(shaker, s.at(bar * 4 + eighth * 0.5), s.velocity(if (eighth % 2 == 0) 0.6 else 1.0))
            s.drums.kick(stomp, s.at(bar * 4.0), 0.8, 0.12)
            s.drums.kick(stomp, s.at(bar * 4 + 2.0), 0.6, 0.12)
        }
        lead(s, s.mix.part(-17.0, 0.35), 1, LIVELY, LeadSound.PLUCK, 0.0)
    }

    private fun ballad(s: Studio) {
        val arpeggio = s.mix.part(-17.0, 0.4)
        val pad = s.mix.part(-27.0, 0.5)
        for (bar in 0 until s.bars) {
            val chord = s.harmony.chord(bar, 0)
            val cycle = intArrayOf(s.harmony.bass(bar, -1), chord[0], chord[1], chord[2], chord[0] + 12, chord[2], chord[1], chord[0])
            cycle.forEachIndexed { i, note ->
                s.pluck.play(arpeggio, s.at(bar * 4 + i * 0.5), note, s.span(1.6), s.velocity(0.5), 0.35)
            }
            chord.forEach { note -> s.keys.play(pad, s.at(bar * 4.0), note, s.span(4.2), 0.3, 1.0, 0.3, 3.0) }
        }
        lead(s, s.mix.part(-16.0, 0.45), 1, SLOW, LeadSound.KEYS, 0.0)
    }

    private fun piano(s: Studio) {
        val left = s.mix.part(-19.0, 0.45)
        for (bar in 0 until s.bars) {
            s.keys.play(left, s.at(bar * 4.0), s.harmony.bass(bar, -1), s.span(4.0), 0.6, 1.0, 1.0, 2.2)
            for (half in 0 until 2) {
                s.harmony.chord(bar, 0).forEach { note ->
                    s.keys.play(left, s.at(bar * 4 + half * 2.0), note, s.span(2.2), s.velocity(0.35), 1.0, 1.2, 1.6)
                }
            }
        }
        lead(s, s.mix.part(-17.0, 0.45), 1, LIVELY, LeadSound.KEYS, 0.0)
    }

    private fun choir(s: Studio) {
        val ranges = intArrayOf(-1, 0, 0, 1)
        val parts = ranges.map { s.mix.part(-20.0, 0.6) }
        for (bar in 0 until s.bars) {
            val chord = s.harmony.chord(bar, 0)
            val notes = intArrayOf(s.harmony.bass(bar, -1), chord[1], chord[2], chord[0] + 12)
            val vowel = CHOIR_VOWELS[bar % CHOIR_VOWELS.size]
            for (v in ranges.indices) {
                s.voice.sing(parts[v], s.at(bar * 4.0), notes[v], s.span(4.1), s.velocity(0.9), vowel, 0.0, v == 3 && s.chance(0.3))
            }
        }
    }

    private fun jazz(s: Studio) {
        val bass = s.mix.part(-16.0, 0.15)
        val ride = s.mix.part(-27.0, 0.2)
        val brush = s.mix.part(-29.0, 0.2)
        val comp = s.mix.part(-21.0, 0.25)
        for (bar in 0 until s.bars) {
            val root = s.harmony.bass(bar, -1)
            val next = s.harmony.bass(bar + 1, -1)
            val walk = intArrayOf(root, s.harmony.chord(bar, -1)[1], s.harmony.chord(bar, -1)[2], if (next > root) next - 1 else next + 1)
            walk.forEachIndexed { b, note -> s.pluck.play(bass, s.at(bar * 4.0 + b), note, s.span(1.0), s.velocity(0.8), 0.25, 0.985) }
            RIDE.forEach { p -> s.drums.ride(ride, s.at(bar * 4 + p), s.velocity(0.6)) }
            s.drums.brush(brush, s.at(bar * 4 + 1.0), 0.8)
            s.drums.brush(brush, s.at(bar * 4 + 3.0), 0.8)
            val hits = COMP_HITS[s.random.nextInt(COMP_HITS.size)]
            hits.forEach { p ->
                s.harmony.chord(bar, 0, sevenths = true).forEach { note ->
                    s.keys.play(comp, s.at(bar * 4 + p), note, s.span(0.7), s.velocity(0.4), 1.0, 2.0, 0.8)
                }
            }
        }
        lead(s, s.mix.part(-18.0, 0.3), 1, SWUNG, LeadSound.KEYS, 0.0)
    }

    private fun lofi(s: Studio) {
        val kick = s.mix.part(-18.0, 0.05)
        val snare = s.mix.part(-22.0, 0.15)
        val hats = s.mix.part(-31.0, 0.1)
        val piano = s.mix.part(-18.0, 0.3)
        val sub = s.mix.part(-19.0, 0.0)
        val vinyl = s.mix.part(-37.0, 0.0)
        for (bar in 0 until s.bars) {
            s.drums.kick(kick, s.at(bar * 4.0), 0.9, 0.18)
            s.drums.kick(kick, s.at(bar * 4 + 1.66), 0.6, 0.18)
            s.drums.kick(kick, s.at(bar * 4 + 2.5), 0.8, 0.18)
            s.drums.snare(snare, s.at(bar * 4 + 1.0), 0.7, 0.08)
            s.drums.snare(snare, s.at(bar * 4 + 3.0), 0.7, 0.08)
            for (eighth in 0 until 8) {
                val swing = if (eighth % 2 == 1) SWING else 0.0
                s.drums.hat(hats, s.at(bar * 4 + eighth * 0.5 + swing), s.velocity(0.6), false)
            }
            s.harmony.chord(bar, 0, sevenths = true).forEach { note ->
                s.keys.play(piano, s.at(bar * 4.0), note, s.span(2.4), s.velocity(0.4), 1.0, 1.4, 1.3)
                s.keys.play(piano, s.at(bar * 4 + 2.66), note, s.span(1.2), s.velocity(0.3), 1.0, 1.4, 1.0)
            }
            s.keys.play(sub, s.at(bar * 4.0), s.harmony.bass(bar, -2), s.span(3.5), 0.8, 1.0, 0.0, 2.5)
        }
        s.drums.crackle(vinyl, 1.0)
    }

    private fun ambient(s: Studio) {
        val pad = s.mix.part(-20.0, 0.7)
        val bells = s.mix.part(-27.0, 0.8)
        val drone = s.mix.part(-23.0, 0.5)
        val patch = SawPatch(cutoff = 700.0, voices = 3, detuneCents = 14.0, attackSeconds = 1.5, releaseSeconds = 1.5)
        for (bar in 0 until s.bars step 2) {
            s.harmony.chord(bar, 0).forEach { note -> s.saw.play(pad, s.at(bar * 4.0), note, s.span(8.5), 0.4, patch) }
            s.saw.play(pad, s.at(bar * 4.0), s.harmony.chord(bar, 1)[0], s.span(8.5), 0.2, patch)
        }
        for (bar in 0 until s.bars step 4) {
            s.keys.play(drone, s.at(bar * 4.0), s.harmony.bass(bar, -1), s.span(16.5), 0.7, 1.0, 0.2, 20.0)
        }
        var position = 0.0
        while (s.at(position) < s.length) {
            val bar = (position / 4).toInt()
            val note = s.harmony.chord(bar, 2)[s.random.nextInt(3)]
            s.keys.play(bells, s.at(position), note, s.span(3.0), s.velocity(0.5), 3.5, 1.2, 1.8)
            position += 1 + s.random.nextInt(3)
        }
    }

    private fun synthpop(s: Studio) {
        val kick = s.mix.part(-14.0, 0.02)
        val clap = s.mix.part(-20.0, 0.2)
        val hats = s.mix.part(-26.0, 0.05)
        val bass = s.mix.part(-17.0, 0.05)
        val pad = s.mix.part(-24.0, 0.35)
        val bassPatch = SawPatch(cutoff = 450.0, sweep = 900.0, sweepSeconds = 0.08)
        val padPatch = SawPatch(cutoff = 1_800.0, voices = 3, detuneCents = 10.0, attackSeconds = 0.2, releaseSeconds = 0.3)
        for (bar in 0 until s.bars) {
            for (b in 0 until 4) s.drums.kick(kick, s.at(bar * 4.0 + b), 1.0)
            s.drums.clap(clap, s.at(bar * 4 + 1.0), 0.9)
            s.drums.clap(clap, s.at(bar * 4 + 3.0), 0.9)
            for (eighth in 0 until 8) s.drums.hat(hats, s.at(bar * 4 + eighth * 0.5), s.velocity(0.6), eighth % 2 == 1 && bar % 2 == 1)
            for (eighth in 0 until 8) {
                s.saw.play(bass, s.at(bar * 4 + eighth * 0.5), s.harmony.bass(bar, -1), s.span(0.42), s.velocity(0.8), bassPatch)
            }
            s.harmony.chord(bar, 0).forEach { note -> s.saw.play(pad, s.at(bar * 4.0), note, s.span(4.0), 0.5, padPatch) }
        }
        lead(s, s.mix.part(-16.0, 0.3), 1, LIVELY, LeadSound.SYNTH, 0.0)
    }

    private fun techno(s: Studio) {
        val kick = s.mix.part(-12.0, 0.02)
        val hats = s.mix.part(-26.0, 0.05)
        val clap = s.mix.part(-25.0, 0.3)
        val acid = s.mix.part(-16.0, 0.1)
        val stab = s.mix.part(-24.0, 0.4)
        val pattern = BooleanArray(16) { it % 4 == 0 || s.chance(0.55) }
        val steps = IntArray(16) { ACID_STEPS[s.random.nextInt(ACID_STEPS.size)] }
        val stabPatch = SawPatch(cutoff = 1_200.0, voices = 2, detuneCents = 8.0, releaseSeconds = 0.08)
        for (bar in 0 until s.bars) {
            for (b in 0 until 4) {
                s.drums.kick(kick, s.at(bar * 4.0 + b), 1.0, 0.3)
                s.drums.hat(hats, s.at(bar * 4 + b + 0.5), 0.9, true)
            }
            for (sixteenth in 0 until 16) s.drums.hat(hats, s.at(bar * 4 + sixteenth * 0.25), s.velocity(0.25), false)
            if (bar % 2 == 1) {
                s.drums.clap(clap, s.at(bar * 4 + 1.0), 0.8)
                s.drums.clap(clap, s.at(bar * 4 + 3.0), 0.8)
            }
            val sweep = 600.0 + 2_200.0 * (0.5 + 0.5 * sin(bar * 0.8))
            for (sixteenth in 0 until 16) {
                if (!pattern[sixteenth]) continue
                val note = s.harmony.note(steps[sixteenth], -2) + if (sixteenth % 7 == 3) 12 else 0
                val patch = SawPatch(cutoff = 260.0, sweep = sweep * s.velocity(1.0), sweepSeconds = 0.09, resonance = 4.0)
                s.saw.play(acid, s.at(bar * 4 + sixteenth * 0.25), note, s.span(0.22), s.velocity(0.8), patch)
            }
            if (bar % 2 == 0) {
                s.harmony.chord(bar, 0).forEach { note -> s.saw.play(stab, s.at(bar * 4 + 1.5), note, s.span(0.25), 0.6, stabPatch) }
            }
        }
    }

    private fun rock(s: Studio) {
        val guitar = s.mix.part(-14.0, 0.12)
        val bass = s.mix.part(-16.0, 0.05)
        val kick = s.mix.part(-15.0, 0.05)
        val snare = s.mix.part(-16.0, 0.2)
        val hats = s.mix.part(-26.0, 0.05)
        val crash = s.mix.part(-23.0, 0.2)
        val guitarPatch = SawPatch(cutoff = 3_000.0, voices = 2, detuneCents = 9.0, drive = 6.0, releaseSeconds = 0.03)
        val bassPatch = SawPatch(cutoff = 800.0, drive = 1.0)
        for (bar in 0 until s.bars) {
            val root = s.harmony.bass(bar, -1)
            val power = intArrayOf(root, root + 7, root + 12)
            if (bar % 4 == 3) {
                power.forEach { note -> s.saw.play(guitar, s.at(bar * 4.0), note, s.span(3.9), 0.7, guitarPatch) }
            } else {
                for (eighth in 0 until 8) {
                    power.forEach { note -> s.saw.play(guitar, s.at(bar * 4 + eighth * 0.5), note, s.span(0.45), s.velocity(0.6), guitarPatch) }
                }
            }
            for (eighth in 0 until 8) {
                s.saw.play(bass, s.at(bar * 4 + eighth * 0.5), root - 12, s.span(0.45), s.velocity(0.8), bassPatch)
                s.drums.hat(hats, s.at(bar * 4 + eighth * 0.5), s.velocity(0.7), false)
            }
            s.drums.kick(kick, s.at(bar * 4.0), 1.0)
            s.drums.kick(kick, s.at(bar * 4 + 2.0), 1.0)
            s.drums.kick(kick, s.at(bar * 4 + 2.5), 0.8)
            s.drums.snare(snare, s.at(bar * 4 + 1.0), 1.0)
            s.drums.snare(snare, s.at(bar * 4 + 3.0), 1.0)
            if (bar % 4 == 0) s.drums.crash(crash, s.at(bar * 4.0), 1.0)
        }
        lead(s, s.mix.part(-15.0, 0.2), 1, LIVELY, LeadSound.SYNTH, 0.7)
    }

    private fun lead(s: Studio, out: FloatArray, octave: Int, rhythms: List<List<Pair<Double, Double>>>, sound: LeadSound, shout: Double) {
        val synth = SawPatch(cutoff = 2_200.0, sweep = 1_500.0, sweepSeconds = 0.15, square = true, drive = if (shout > 0) 3.0 else 0.0)
        var previous = 0
        for (bar in INTRO_BARS until s.bars) {
            if (bar % PHRASE_BARS == PHRASE_BARS - 1) continue
            val rhythm = rhythms[s.random.nextInt(rhythms.size)]
            for ((offset, beats) in rhythm) {
                val note = s.harmony.melody(bar, octave, previous, s.random)
                previous = note
                val start = s.at(bar * 4 + offset)
                val length = s.span(beats * 0.95)
                when {
                    s.song.vocal -> s.voice.sing(out, start, note, length, s.velocity(1.0), VOWELS[s.random.nextInt(VOWELS.size)], shout, s.chance(0.35))
                    sound == LeadSound.PLUCK -> s.pluck.play(out, start, note + 12, length, s.velocity(0.7), 0.7)
                    sound == LeadSound.KEYS -> s.keys.play(out, start, note + 12, length, s.velocity(0.6), 1.0, 1.8, 1.0)
                    else -> s.saw.play(out, start, note, length, s.velocity(0.6), synth)
                }
            }
        }
    }

    private companion object {
        const val STRUM_SPREAD = 90
        const val SWING = 0.16
        const val INTRO_BARS = 1
        const val PHRASE_BARS = 4
        val RIDE = doubleArrayOf(0.0, 1.0, 1.66, 2.0, 3.0, 3.66)
        val COMP_HITS = listOf(doubleArrayOf(0.0, 1.66), doubleArrayOf(0.66, 2.66), doubleArrayOf(1.66, 3.0))
        val ACID_STEPS = intArrayOf(0, 0, 0, 4, 6, 7, 2)
        val VOWELS = Vowel.entries.toList()
        val CHOIR_VOWELS = listOf(Vowel.A, Vowel.O, Vowel.U, Vowel.A, Vowel.E, Vowel.O)
        val SLOW = listOf(
            listOf(0.0 to 2.0, 2.0 to 2.0),
            listOf(0.0 to 3.0, 3.0 to 1.0),
            listOf(0.0 to 1.0, 1.0 to 1.0, 2.0 to 2.0),
        )
        val LIVELY = listOf(
            listOf(0.0 to 1.0, 1.0 to 0.5, 1.5 to 0.5, 2.0 to 1.0, 3.0 to 1.0),
            listOf(0.0 to 0.5, 0.5 to 0.5, 1.0 to 1.0, 2.5 to 1.5),
            listOf(0.0 to 1.5, 1.5 to 0.5, 2.0 to 2.0),
        )
        val SWUNG = listOf(
            listOf(0.0 to 0.66, 0.66 to 0.34, 1.0 to 0.66, 1.66 to 0.34, 2.0 to 2.0),
            listOf(0.66 to 1.0, 2.0 to 0.66, 2.66 to 1.34),
        )
        val ROOMS = mapOf(
            Style.FOLK to (0.8 to 0.4),
            Style.BALLAD to (0.86 to 0.35),
            Style.PIANO to (0.86 to 0.3),
            Style.CHOIR to (0.9 to 0.3),
            Style.JAZZ to (0.78 to 0.45),
            Style.LOFI to (0.75 to 0.6),
            Style.AMBIENT to (0.93 to 0.25),
            Style.SYNTHPOP to (0.8 to 0.3),
            Style.TECHNO to (0.82 to 0.3),
            Style.ROCK to (0.72 to 0.4),
        )
        val LOUDNESS = mapOf(
            Style.FOLK to -16.0,
            Style.BALLAD to -19.0,
            Style.PIANO to -21.0,
            Style.CHOIR to -19.0,
            Style.JAZZ to -18.0,
            Style.LOFI to -17.0,
            Style.AMBIENT to -22.0,
            Style.SYNTHPOP to -12.0,
            Style.TECHNO to -10.0,
            Style.ROCK to -9.0,
        )
    }
}
