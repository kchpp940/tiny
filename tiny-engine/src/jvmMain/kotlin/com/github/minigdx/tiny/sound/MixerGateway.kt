package com.github.minigdx.tiny.sound

import com.github.minigdx.tiny.sound.SoundManager.Companion.softClip
import java.util.concurrent.BlockingQueue
import java.util.concurrent.ConcurrentLinkedQueue
import javax.sound.sampled.AudioFormat
import javax.sound.sampled.AudioSystem
import javax.sound.sampled.DataLine
import javax.sound.sampled.SourceDataLine
import kotlin.math.roundToInt

/**
 * Audio mixer gateway that processes multiple sound sources into a single mixed output stream.
 * Runs in a separate thread to handle real-time audio mixing without blocking the main thread.
 *
 * @param alive Controls the mixer thread lifecycle
 * @param queue Output queue for processed audio chunks
 */
class MixerGateway(
    var alive: Boolean = true,
    val queue: BlockingQueue<ByteArray>,
    private val getMasterVolume: () -> Float = { 1f },
) : Thread("mixer-gateway") {
    init {
        isDaemon = true
    }

    val mixBuffer = FloatArray(CHUNK_SIZE)

    val format = AudioFormat(SAMPLE_RATE.toFloat(), BITS_PER_SAMPLE, CHANNELS, IS_SIGNED, IS_BIG_ENDIAN)
    val info = DataLine.Info(SourceDataLine::class.java, format)

    val line = (AudioSystem.getLine(info) as SourceDataLine).apply {
        open(format)
        start()
    }

    fun shutdown() {
        alive = false
        interrupt()
        line.close()
    }

    override fun run() {
        priority = Thread.MAX_PRIORITY

        try {
            while (alive) {
                mixBuffer.fill(0f)

                if (sounds.isEmpty()) {
                    queue.put(playSoundFromFloats(mixBuffer))
                    sleep(((CHUNK_DURATION.toFloat() * 0.5f) * 1000f).toLong())
                    continue
                }

                val masterVolume = getMasterVolume()

                sounds
                    .filter { !it.stop }
                    .forEach { sound ->
                        val chunk = sound.nextChunk(CHUNK_SIZE)
                        (0 until chunk.size).forEach { i ->
                            mixBuffer[i] += chunk[i] * masterVolume
                        }
                    }

                sounds.removeIf { it.stop }

                (mixBuffer.indices).forEach { i ->
                    mixBuffer[i] = softClip(mixBuffer[i])
                }

                queue.put(playSoundFromFloats(mixBuffer))
                sleep(((CHUNK_DURATION.toFloat() * 0.5f) * 1000f).toLong())
            }
        } catch (_: InterruptedException) {
        } finally {
            line.close()
        }
    }

    private val sounds = ConcurrentLinkedQueue<JavaSoundHandler>()

    fun add(sound: JavaSoundHandler) {
        sounds.add(sound)
    }

    /**
     * Convert float audio samples to PCM byte array format for audio output.
     * Handles float-to-short conversion and Little Endian byte ordering.
     * @param floatAudioData Array of float samples in [-1.0, 1.0] range
     * @return PCM audio data as byte array ready for audio system
     */
    private fun playSoundFromFloats(floatAudioData: FloatArray): ByteArray {
        val byteAudioData = ByteArray(floatAudioData.size * BYTES_PER_SAMPLE * CHANNELS)
        var byteIndex = 0

        for (floatSample in floatAudioData) {
            // Soft-clip to ensure the value is within [-1.0, 1.0]
            val clippedSample = softClip(floatSample)

            // Convert float (-1.0 to 1.0) to short (-32768 to 32767)
            val pcmValue = (clippedSample * Short.MAX_VALUE).roundToInt().toShort()

            // Convert short to two bytes (Little Endian since IS_BIG_ENDIAN = false)
            // Kotlin/JVM uses the underlying platform's byte order by default,
            // but it's good to be explicit for audio.
            // The order here is correct for Little Endian.
            byteAudioData[byteIndex++] = (pcmValue.toInt() and 0xFF).toByte() // Low byte
            byteAudioData[byteIndex++] = ((pcmValue.toInt() shr 8) and 0xFF).toByte() // High byte
        }

        // Convert processed byte array to audio output
        // Updated display to indicate the number of samples and bytes
        return byteAudioData
    }
}
