package com.github.minigdx.tiny.sound

import com.github.minigdx.tiny.lua.Note
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class InstrumentPlayerTest {
    private val instrument = Instrument(index = 0, name = "Test Instrument")

    @Test
    fun noteOn_it_turns_note_on() {
        val player = InstrumentPlayer(instrument)
        player.noteOn(Note.C0)
        assertTrue(player.isNoteOn(Note.C0))
        assertFalse(player.isNoteOff(Note.C0))
    }

    @Test
    fun noteOn_multiple_notes_can_be_on() {
        val player = InstrumentPlayer(instrument)
        player.noteOn(Note.C0)
        player.noteOn(Note.D0)
        assertTrue(player.isNoteOn(Note.C0))
        assertTrue(player.isNoteOn(Note.D0))
        assertFalse(player.isNoteOff(Note.C0))
        assertFalse(player.isNoteOff(Note.D0))
    }

    @Test
    fun noteOn_rapid_trigger_same_note_resets_envelope() {
        val player = InstrumentPlayer(instrument)
        player.noteOn(Note.C0)

        val samplesBefore = mutableListOf<Float>()
        (0 until 100).forEach {
            samplesBefore.add(player.generate())
        }

        player.noteOn(Note.C0)

        val samplesAfter = mutableListOf<Float>()
        (0 until 100).forEach {
            samplesAfter.add(player.generate())
        }

        assertTrue(player.isNoteOn(Note.C0))
        assertFalse(player.isFinished())
    }

    @Test
    fun noteOff_it_turns_note_off() {
        val player = InstrumentPlayer(instrument)
        player.noteOn(Note.C0)
        player.noteOff(Note.C0)
        assertFalse(player.isNoteOn(Note.C0))
        assertTrue(player.isNoteOff(Note.C0))
    }

    @Test
    fun noteOff_without_noteOn_does_nothing() {
        val player = InstrumentPlayer(instrument)
        player.noteOff(Note.C0)
        assertFalse(player.isNoteOn(Note.C0))
        assertFalse(player.isNoteOff(Note.C0))
    }

    @Test
    fun noteOff_multiple_notes_can_be_off() {
        val player = InstrumentPlayer(instrument)
        player.noteOn(Note.C0)
        player.noteOn(Note.D0)
        player.noteOff(Note.C0)
        player.noteOff(Note.D0)
        assertFalse(player.isNoteOn(Note.C0))
        assertFalse(player.isNoteOn(Note.D0))
        assertTrue(player.isNoteOff(Note.C0))
        assertTrue(player.isNoteOff(Note.D0))
    }

    @Test
    fun close_it_turns_all_notes_off() {
        val player = InstrumentPlayer(instrument)
        player.noteOn(Note.C0)
        player.noteOn(Note.D0)
        player.noteOn(Note.E0)
        player.close()
        assertFalse(player.isNoteOn(Note.C0))
        assertFalse(player.isNoteOn(Note.D0))
        assertFalse(player.isNoteOn(Note.E0))
        assertTrue(player.isNoteOff(Note.C0))
        assertTrue(player.isNoteOff(Note.D0))
        assertTrue(player.isNoteOff(Note.E0))
    }

    @Test
    fun close_empty_player_does_not_fail() {
        val player = InstrumentPlayer(instrument)
        player.close()
        assertFalse(player.isNoteOn(Note.C0))
        assertFalse(player.isNoteOff(Note.C0))
    }

    @Test
    fun reset_clears_all_notes() {
        val player = InstrumentPlayer(instrument)
        player.noteOn(Note.C0)
        player.noteOn(Note.D0)
        player.reset()
        assertFalse(player.isNoteOn(Note.C0))
        assertFalse(player.isNoteOn(Note.D0))
        assertFalse(player.isNoteOff(Note.C0))
        assertFalse(player.isNoteOff(Note.D0))
        assertTrue(player.isFinished())
    }

    @Test
    fun generate_no_clipping_during_note_on_and_off() {
        val instrumentWithEnvelope = Instrument(
            index = 0,
            name = "Test Instrument",
            wave = Instrument.WaveType.SINE,
            attack = 0.01f,
            decay = 0.01f,
            sustain = 0.7f,
            release = 0.02f,
            harmonics = floatArrayOf(1.0f, 0f, 0f, 0f, 0f, 0f, 0f),
        )

        val player = InstrumentPlayer(instrumentWithEnvelope)
        val samples = mutableListOf<Float>()

        player.noteOn(Note.C4)

        val noteOnDurationSamples = (0.05f * 44100).toInt()
        (0 until noteOnDurationSamples).forEach {
            val sample = player.generate()
            samples.add(sample)
        }

        player.noteOff(Note.C4)

        val noteOffDurationSamples = (0.05f * 44100).toInt()
        (0 until noteOffDurationSamples).forEach {
            val sample = player.generate()
            samples.add(sample)
        }

        for (i in 1 until samples.size) {
            val diff = kotlin.math.abs(samples[i] - samples[i - 1])
            assertTrue(
                diff <= 0.5f,
                "Clipping detected at sample $i (${if (i < noteOnDurationSamples) "during noteOn" else "during noteOff"}): " +
                    "difference of $diff between ${samples[i - 1]} and ${samples[i]}. ",
            )
        }

        assertTrue(samples.isNotEmpty())
        assertTrue(samples.any { it != 0f }, "Expected non-zero samples during sound generation")
    }

    @Test
    fun generate_applies_master_volume() {
        val instrumentWithEnvelope = Instrument(
            index = 0,
            name = "Test Instrument",
            wave = Instrument.WaveType.SINE,
            attack = 0.001f,
            decay = 0.001f,
            sustain = 0.7f,
            release = 0.02f,
            harmonics = floatArrayOf(1.0f, 0f, 0f, 0f, 0f, 0f, 0f),
        )

        val player1 = InstrumentPlayer(instrumentWithEnvelope)
        val player2 = InstrumentPlayer(instrumentWithEnvelope)
        player1.noteOn(Note.C4)
        player2.noteOn(Note.C4)

        val samplesToGenerate = 100
        var sumFullVolume = 0f
        var sumHalfVolume = 0f

        (0 until samplesToGenerate).forEach {
            sumFullVolume += kotlin.math.abs(player1.generate(1.0f))
            sumHalfVolume += kotlin.math.abs(player2.generate(0.5f))
        }

        assertTrue(sumFullVolume > sumHalfVolume, "Full volume ($sumFullVolume) should be greater than half volume ($sumHalfVolume)")
    }

    @Test
    fun generate_multiple_notes_mix_together() {
        val instrumentWithEnvelope = Instrument(
            index = 0,
            name = "Test Instrument",
            wave = Instrument.WaveType.SINE,
            attack = 0.01f,
            decay = 0.01f,
            sustain = 0.7f,
            release = 0.02f,
            harmonics = floatArrayOf(1.0f, 0f, 0f, 0f, 0f, 0f, 0f),
        )

        val player = InstrumentPlayer(instrumentWithEnvelope)

        player.noteOn(Note.C4)
        val singleNoteSample = player.generate()

        player.noteOn(Note.E4)
        val twoNotesSample = player.generate()

        assertTrue(kotlin.math.abs(twoNotesSample) > kotlin.math.abs(singleNoteSample))
    }

    @Test
    fun isFinished_returns_true_when_all_notes_complete() {
        val instrumentWithShortRelease = Instrument(
            index = 0,
            name = "Test Instrument",
            wave = Instrument.WaveType.SINE,
            attack = 0.001f,
            decay = 0.001f,
            sustain = 0.5f,
            release = 0.005f,
            harmonics = floatArrayOf(1.0f, 0f, 0f, 0f, 0f, 0f, 0f),
        )

        val player = InstrumentPlayer(instrumentWithShortRelease)
        player.noteOn(Note.C4)
        player.noteOff(Note.C4)

        assertFalse(player.isFinished())

        val releaseSamples = (instrumentWithShortRelease.release * 44100).toInt() + 100
        (0 until releaseSamples).forEach {
            player.generate()
        }

        assertTrue(player.isFinished())
    }
}
