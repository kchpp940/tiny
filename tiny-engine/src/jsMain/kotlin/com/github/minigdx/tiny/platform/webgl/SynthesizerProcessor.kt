package com.github.minigdx.tiny.platform.webgl

import com.github.minigdx.tiny.log.StdOutLogger
import com.github.minigdx.tiny.lua.Note
import com.github.minigdx.tiny.sound.Instrument
import com.github.minigdx.tiny.sound.InstrumentPlayer
import js.array.ReadonlyArray
import js.objects.ReadonlyRecord
import js.typedarrays.Float32Array
import kotlinx.serialization.json.Json
import web.audio.AudioParamName
import web.audio.AudioWorkletProcessor
import web.audio.AudioWorkletProcessorReference
import web.events.EventHandler

class SynthesizerProcessor : AudioWorkletProcessor() {
    private val activePlayers = mutableMapOf<Int, InstrumentPlayer>()
    private val logger = StdOutLogger("SynthesizerProcessor")

    init {
        port.onmessage = EventHandler { event ->
            val data = event.data.unsafeCast<dynamic>()
            val type = data.type as? String

            when (type) {
                "noteOn" -> {
                    val note = data.note as? Int
                    val instrumentJson = data.instrument as? String
                    val reset = data.reset as? Boolean ?: false

                    if (instrumentJson != null && note != null) {
                        try {
                            if (reset) {
                                activePlayers[note]?.reset()
                            }

                            val existingPlayer = activePlayers[note]
                            if (existingPlayer != null && !reset) {
                                existingPlayer.noteOn(Note.entries[note])
                            } else {
                                val instrument = Json.decodeFromString<Instrument>(instrumentJson)
                                val player = InstrumentPlayer(instrument)
                                activePlayers[note] = player
                                player.noteOn(Note.entries[note])
                            }
                        } catch (e: Exception) {
                            logger.error("AUDIO", e) { "Error while processing audio" }
                        }
                    }
                }
                "noteOff" -> {
                    val note = data.note as? Int
                    if (note != null) {
                        activePlayers[note]?.noteOff(Note.entries[note])
                    }
                }
                else -> {
                    logger.error("AUDIO") { "Unknown type: $type" }
                }
            }
        }
    }

    override fun process(
        inputs: ReadonlyArray<ReadonlyArray<Float32Array<*>>>,
        outputs: ReadonlyArray<ReadonlyArray<Float32Array<*>>>,
        parameters: ReadonlyRecord<AudioParamName, Float32Array<*>>,
    ): Boolean {
        val output = outputs[0][0]

        val toRemove = mutableListOf<Int>()

        for (i in 0 until output.length) {
            var sample = 0f
            activePlayers.entries.forEach { (note, player) ->
                sample += player.generate()
                if (player.isFinished()) {
                    toRemove.add(note)
                }
            }
            output[i] = sample
        }

        toRemove.distinct().forEach { note ->
            activePlayers.remove(note)
        }

        return true
    }

    companion object : AudioWorkletProcessorReference(
        value = SynthesizerProcessor::class.js,
        parameterDescriptors = arrayOf(),
    ) {
        init {
            requireNotNull(::SynthesizerProcessor)
        }
    }
}
