package com.github.minigdx.tiny.sound

import com.github.minigdx.tiny.util.FloatData

class JavaSoundHandler(
    val chunkGenerator: ChunkGenerator,
    private val mixerGateway: MixerGateway,
    private val soundManager: SoundManager,
) : SoundHandler {
    constructor(data: FloatArray, mixerGateway: MixerGateway, soundManager: SoundManager) : this(
        BufferedChunkGenerator(data),
        mixerGateway,
        soundManager,
    )

    var loop: Boolean = false
    var stop: Boolean = false

    override fun play() {
        stop = false
        loop = false
        reset()
        mixerGateway.add(this)
    }

    override fun loop() {
        stop = false
        loop = true
        reset()
        mixerGateway.add(this)
    }

    override fun stop() {
        stop = true
        soundManager.removeSoundHandler(this)
    }

    override fun isPlaying(): Boolean = !stop

    private fun reset() {
        if (chunkGenerator is BufferedChunkGenerator) {
            chunkGenerator.reset()
        }
    }

    override fun nextChunk(samples: Int): FloatData {
        val chunk = chunkGenerator.generateChunk(samples)
        if (chunk.size == 0) {
            if (!loop) {
                stop()
            }
        }
        return chunk
    }
}
