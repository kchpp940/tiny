package com.github.minigdx.tiny.sound

import com.github.minigdx.tiny.Sample
import com.github.minigdx.tiny.input.internal.ObjectPool
import com.github.minigdx.tiny.lua.Note
import com.github.minigdx.tiny.sound.SoundManager.Companion.SAMPLE_RATE

class InstrumentPlayer(private val instrument: Instrument) {
    class NoteProgress(
        var note: Note = Note.C0,
        var noteOnProgress: Sample = 0,
        var noteOffProgress: Sample = 0,
    ) {
        override fun equals(other: Any?): Boolean {
            return (other as? NoteProgress)?.note == note
        }

        override fun hashCode(): Int {
            return note.hashCode()
        }

        fun isCompleted(release: Sample): Boolean {
            return noteOffProgress > release
        }

        fun reset() {
            noteOnProgress = 0
            noteOffProgress = 0
        }

        override fun toString(): String {
            return "$note - $noteOnProgress - $noteOffProgress"
        }
    }

    private val envelop = Envelop(
        attack0 = { (instrument.attack * SAMPLE_RATE).toInt() },
        decay0 = { (instrument.decay * SAMPLE_RATE).toInt() },
        sustain0 = { instrument.sustain },
        release0 = { (instrument.release * SAMPLE_RATE).toInt() },
    )

    private val harmonizer = Harmonizer({ instrument.harmonics })

    private val oscillator = Oscillator(
        waveType0 = { instrument.wave },
        dutyCycle0 = { instrument.dutyCycle },
    )

    private val notesOn = mutableMapOf<Note, NoteProgress>()
    private val notesOff = mutableMapOf<Note, NoteProgress>()

    private val noteProgressPool = object : ObjectPool<NoteProgress>(100) {
        override fun newInstance(): NoteProgress {
            return NoteProgress()
        }

        override fun destroyInstance(obj: NoteProgress) {
            obj.reset()
        }
    }

    fun noteOn(note: Note) {
        val existingOn = notesOn[note]
        if (existingOn != null) {
            existingOn.reset()
            return
        }

        val existingOff = notesOff.remove(note)
        val progress = existingOff ?: noteProgressPool.obtain()
        progress.reset()
        progress.note = note
        notesOn[note] = progress
    }

    fun noteOff(note: Note) {
        val progress = notesOn.remove(note) ?: return
        notesOff[note] = progress
    }

    fun isNoteOn(note: Note): Boolean {
        return notesOn.containsKey(note)
    }

    fun isNoteOff(note: Note): Boolean {
        return notesOff.containsKey(note)
    }

    fun generate(masterVolume: Float = 1f): Float {
        var result = 0f

        notesOn.values.forEach { noteProgress ->
            var sample = harmonizer.generate(
                noteProgress.note,
                noteProgress.noteOnProgress + noteProgress.noteOffProgress,
                { frequency, progress ->
                    val modulated = instrument.modulations
                        .filter { it.active }
                        .fold(frequency) { f, modulation ->
                            modulation.apply(progress / SAMPLE_RATE.toFloat(), f)
                        }
                    oscillator.emit(modulated, progress)
                },
            )
            sample *= envelop.noteOn(noteProgress.noteOnProgress)
            result += sample
            noteProgress.noteOnProgress++
        }

        val release = envelop.release0()
        val toBeRemoved = mutableListOf<NoteProgress>()

        notesOff.values.forEach { noteProgress ->
            var sample = harmonizer.generate(
                noteProgress.note,
                noteProgress.noteOnProgress + noteProgress.noteOffProgress,
                { frequency, progress ->
                    val modulated = instrument.modulations
                        .filter { it.active }
                        .fold(frequency) { f, modulation ->
                            modulation.apply(progress / SAMPLE_RATE.toFloat(), f)
                        }
                    oscillator.emit(modulated, progress)
                },
            )
            val env = if (noteProgress.noteOnProgress <= envelop.attack0() + envelop.decay0()) {
                envelop.noteOn(noteProgress.noteOnProgress++)
            } else {
                envelop.noteOff(noteProgress.noteOffProgress++)
            }
            sample *= env
            result += sample

            if (noteProgress.isCompleted(release)) {
                toBeRemoved.add(noteProgress)
            }
        }

        toBeRemoved.forEach { progress ->
            notesOff.remove(progress.note)
            noteProgressPool.free(progress)
        }

        return result * masterVolume
    }

    fun close() {
        notesOff.putAll(notesOn)
        notesOn.clear()
    }

    fun reset() {
        notesOn.values.forEach { noteProgressPool.free(it) }
        notesOff.values.forEach { noteProgressPool.free(it) }
        notesOn.clear()
        notesOff.clear()
    }

    fun isFinished(): Boolean {
        return notesOn.isEmpty() && notesOff.isEmpty()
    }
}
