package com.github.minigdx.tiny.platform.webgl

import com.github.minigdx.tiny.input.InputHandler
import com.github.minigdx.tiny.lua.Note
import com.github.minigdx.tiny.sound.BufferedChunkGenerator
import com.github.minigdx.tiny.sound.ChunkGenerator
import com.github.minigdx.tiny.sound.Instrument
import com.github.minigdx.tiny.sound.InstrumentPlayer
import com.github.minigdx.tiny.sound.SoundHandler
import com.github.minigdx.tiny.sound.SoundManager
import com.github.minigdx.tiny.util.MutableFixedSizeList
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import web.audio.AudioContext
import web.audio.AudioContextState
import web.audio.AudioWorkletNode
import web.audio.AudioWorkletProcessorName
import web.audio.running
import web.events.EventHandler
import web.worklets.addModule
import kotlin.js.json
import kotlin.math.pow

class WebSoundManager : SoundManager() {
    lateinit var audioContext: AudioContext

    var ready: Boolean = false

    private var nextStartTime: Double = 0.0

    private val activeInstrumentPlayers = mutableMapOf<Note, InstrumentPlayer>()
    private val gainNode by lazy { audioContext.createGain() }

    private lateinit var audioWorkletNode: AudioWorkletNode

    override fun initSoundManager(inputHandler: InputHandler) {
        audioContext = AudioContext()
        gainNode.gain.value = masterVolume
        gainNode.connect(audioContext.destination)

        audioContext.onstatechange = EventHandler {
            if (audioContext.state != AudioContextState.running) {
                audioContext.resumeAsync()
            }
        }
        if (audioContext.state != AudioContextState.running) {
            inputHandler.onFirstUserInteraction {
                audioContext.resumeAsync()
                initializeAudioWorklet()
            }
        } else {
            initializeAudioWorklet()
        }
    }

    private val soundContext = CoroutineScope(Dispatchers.Main)

    private fun initializeAudioWorklet() {
        nextStartTime = audioContext.currentTime

        soundContext.launch {
            val result = audioContext.audioWorklet.addModule(SynthesizerAudioWorklet)
            audioWorkletNode = AudioWorkletNode(audioContext, AudioWorkletProcessorName("SynthesizerProcessor"))
            audioWorkletNode.connect(gainNode)
            ready = true
        }
    }

    override fun noteOn(
        note: Note,
        instrument: Instrument,
    ) {
        if (!ready) return

        val existingPlayer = activeInstrumentPlayers[note]
        if (existingPlayer != null) {
            existingPlayer.reset()
            existingPlayer.noteOn(note)
            val frequency = noteToFrequency(note)
            val instrumentJson = Json.encodeToString(instrument)
            audioWorkletNode.port.postMessage(
                json(
                    "type" to "noteOn",
                    "note" to note.ordinal,
                    "frequency" to frequency,
                    "instrument" to instrumentJson,
                    "reset" to true,
                ),
            )
            return
        }

        val instrumentPlayer = InstrumentPlayer(instrument)
        activeInstrumentPlayers[note] = instrumentPlayer
        instrumentPlayer.noteOn(note)

        val frequency = noteToFrequency(note)
        val instrumentJson = Json.encodeToString(instrument)

        audioWorkletNode.port.postMessage(
            json(
                "type" to "noteOn",
                "note" to note.ordinal,
                "frequency" to frequency,
                "instrument" to instrumentJson,
            ),
        )

        gainNode.gain.value = masterVolume
    }

    private fun noteToFrequency(note: Note): Double {
        val midiNote = note.ordinal + 12
        return 440.0 * 2.0.pow((midiNote - 69) / 12.0)
    }

    override fun noteOff(note: Note) {
        if (!ready) return

        activeInstrumentPlayers[note]?.noteOff(note)
        activeInstrumentPlayers.remove(note)

        audioWorkletNode.port.postMessage(
            json(
                "type" to "noteOff",
                "note" to note.ordinal,
            ),
        )
    }

    fun playChunkGenerator(
        chunkGenerator: ChunkGenerator,
        loop: Boolean = false,
    ): web.audio.AudioBufferSourceNode {
        if (!ready) {
            throw IllegalStateException("AudioContext is not ready")
        }

        if (chunkGenerator is BufferedChunkGenerator) {
            chunkGenerator.reset()
        }

        val audioData = mutableListOf<Float>()
        val chunkSizeToRequest = 2205

        var continueReading = true
        while (continueReading) {
            val chunk = chunkGenerator.generateChunk(chunkSizeToRequest)

            if (chunk.size == 0) {
                continueReading = false
            } else {
                for (i in 0 until chunk.size) {
                    audioData.add(chunk[i])
                }

                if (chunk.size < chunkSizeToRequest) {
                    continueReading = false
                }
            }
        }

        if (audioData.isEmpty()) {
            throw IllegalArgumentException("ChunkGenerator produced no audio data")
        }

        val sampleCount = audioData.size
        val audioBuffer = audioContext.createBuffer(
            numberOfChannels = 1,
            length = sampleCount,
            sampleRate = SAMPLE_RATE.toFloat(),
        )

        val channelData = audioBuffer.getChannelData(0)
        for (i in 0 until sampleCount) {
            channelData[i] = audioData[i] * masterVolume
        }

        val sourceNode = audioContext.createBufferSource()
        sourceNode.buffer = audioBuffer
        sourceNode.loop = loop

        sourceNode.connect(gainNode)

        sourceNode.start()

        return sourceNode
    }

    override fun createSoundHandler(buffer: FloatArray): SoundHandler {
        val handler = WebSoundHandler(BufferedChunkGenerator(buffer), this)
        addSoundHandler(handler)
        return handler
    }

    fun updateMasterVolume() {
        if (::audioContext.isInitialized) {
            gainNode.gain.value = masterVolume
        }
    }

    companion object {
        private const val MAX_INSTRUMENTS = 8
    }
}
