package com.github.minigdx.tiny.platform.webgl

import com.github.minigdx.tiny.sound.ChunkGenerator
import com.github.minigdx.tiny.sound.SoundHandler
import com.github.minigdx.tiny.util.FloatData
import web.audio.AudioBufferSourceNode
import web.events.EventHandler

class WebSoundHandler(
    private val chunkGenerator: ChunkGenerator,
    private val soundManager: WebSoundManager,
) : SoundHandler {
    private var audioNode: AudioBufferSourceNode? = null
    private var playing = false
    private var looping = false

    override fun play() {
        stopInternal()
        looping = false
        audioNode = soundManager.playChunkGenerator(chunkGenerator)
        playing = true
        audioNode?.onended = EventHandler { playing = false }
    }

    override fun loop() {
        stopInternal()
        looping = true
        audioNode = soundManager.playChunkGenerator(chunkGenerator, loop = true)
        playing = true
    }

    private fun stopInternal() {
        if (playing) {
            audioNode?.stop()
            audioNode?.onended = null
        }
        audioNode = null
        playing = false
        looping = false
    }

    override fun stop() {
        stopInternal()
        soundManager.removeSoundHandler(this)
    }

    override fun isPlaying(): Boolean = playing

    override fun nextChunk(samples: Int): FloatData {
        return chunkGenerator.generateChunk(samples)
    }
}
