package com.github.minigdx.tiny.render.batch

import com.github.minigdx.tiny.graphic.Clipper
import com.github.minigdx.tiny.graphic.ColorPalette
import com.github.minigdx.tiny.graphic.FrameBufferParameters
import com.github.minigdx.tiny.graphic.PixelArray
import com.github.minigdx.tiny.resources.ResourceType
import com.github.minigdx.tiny.resources.SpriteSheet
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class SpriteBatchEndToEndTest {

    private fun createSpriteSheet(index: Int): SpriteSheet {
        return SpriteSheet(
            version = 1,
            index = index,
            name = "test$index",
            type = ResourceType.GAME_SPRITESHEET,
            pixels = PixelArray(128, 128),
            width = 128,
            height = 128,
        )
    }

    private val sheet1 = createSpriteSheet(1)
    private val sheet2 = createSpriteSheet(2)

    private fun createColorPalette(): ColorPalette {
        val colors = mutableListOf<String>()
        for (i in 1 until 256) {
            val hex = String.format("%02X%02X%02X", i, i, i)
            colors.add("#$hex")
        }
        return ColorPalette(colors)
    }

    private class TestRenderContext(
        val parameters: FrameBufferParameters,
        val manager: BatchManager<SpriteBatchKey, SpriteBatchInstance, SpriteBatch>,
    ) {
        var currentDepth: Float = 1f
        var currentSpritesheet: SpriteSheet? = null

        fun updateDepthIndex(spritesheet: SpriteSheet?) {
            if (spritesheet?.key != currentSpritesheet?.key) {
                currentDepth -= 0.0001f
                currentSpritesheet = spritesheet
            }
        }

        fun draw(
            source: SpriteSheet,
            sourceX: Int,
            sourceY: Int,
            sourceWidth: Int,
            sourceHeight: Int,
            destinationX: Int,
            destinationY: Int,
            flipX: Boolean,
            flipY: Boolean,
        ) {
            updateDepthIndex(source)
            val key = manager.createKey()
            key.set(
                source,
                parameters.blender.dithering,
                parameters.blender.palette(),
                parameters.clipper(),
            )
            val instance = manager.createInstance()
            instance.set(
                sourceX,
                sourceY,
                sourceWidth,
                sourceHeight,
                destinationX - parameters.camera.x,
                destinationY - parameters.camera.y,
                flipX,
                flipY,
                currentDepth,
            )
            manager.submit(key, instance)
        }
    }

    private fun createTestContext(): TestRenderContext {
        val palette = createColorPalette()
        val parameters = FrameBufferParameters(100, 100, palette)
        val manager = BatchManager(
            keyGenerator = { SpriteBatchKey() },
            instanceGenerator = { SpriteBatchInstance() },
            batchGenerator = { SpriteBatch() },
        )
        return TestRenderContext(parameters, manager)
    }

    @Test
    fun spritesheet_parameter_propagates_to_batch_key() {
        val ctx = createTestContext()

        ctx.draw(
            source = sheet1,
            sourceX = 0,
            sourceY = 0,
            sourceWidth = 16,
            sourceHeight = 16,
            destinationX = 10,
            destinationY = 20,
            flipX = false,
            flipY = false,
        )

        ctx.draw(
            source = sheet2,
            sourceX = 0,
            sourceY = 0,
            sourceWidth = 16,
            sourceHeight = 16,
            destinationX = 50,
            destinationY = 50,
            flipX = false,
            flipY = false,
        )

        var batchCount = 0
        ctx.manager.consumeAllBatches { key, batch ->
            batchCount++
            if (batchCount == 1) {
                assertEquals(sheet1, key.spriteSheet)
            } else {
                assertEquals(sheet2, key.spriteSheet)
            }
        }

        assertEquals(2, batchCount)
    }

    @Test
    fun clip_parameter_propagates_to_batch_key() {
        val ctx = createTestContext()

        ctx.draw(sheet1, 0, 0, 16, 16, 10, 20, false, false)

        ctx.parameters.clipper.set(10, 10, 50, 50)
        ctx.draw(sheet1, 0, 0, 16, 16, 50, 50, false, false)

        var batchCount = 0
        ctx.manager.consumeAllBatches { key, batch ->
            batchCount++
        }

        assertEquals(2, batchCount)
    }

    @Test
    fun palette_parameter_propagates_to_batch_key() {
        val ctx = createTestContext()

        ctx.draw(sheet1, 0, 0, 16, 16, 10, 20, false, false)

        ctx.parameters.blender.pal(0, 3)
        ctx.draw(sheet1, 0, 0, 16, 16, 50, 50, false, false)

        var batchCount = 0
        ctx.manager.consumeAllBatches { key, batch ->
            batchCount++
        }

        assertEquals(2, batchCount)
    }

    @Test
    fun flipX_parameter_propagates_to_instance() {
        val ctx = createTestContext()

        ctx.draw(sheet1, 0, 0, 16, 16, 10, 20, false, false)
        ctx.draw(sheet1, 0, 0, 16, 16, 50, 50, true, false)

        var batchCount = 0
        ctx.manager.consumeAllBatches { key, batch ->
            batchCount++
            assertEquals(12, batch.numberOfVertex)
        }

        assertEquals(1, batchCount)
    }

    @Test
    fun flipY_parameter_propagates_to_instance() {
        val ctx = createTestContext()

        ctx.draw(sheet1, 0, 0, 16, 16, 10, 20, false, false)
        ctx.draw(sheet1, 0, 0, 16, 16, 50, 50, false, true)

        var batchCount = 0
        ctx.manager.consumeAllBatches { key, batch ->
            batchCount++
            assertEquals(12, batch.numberOfVertex)
        }

        assertEquals(1, batchCount)
    }

    @Test
    fun flipX_and_flipY_affect_uvs_differently() {
        val batch1 = SpriteBatch()
        val batch2 = SpriteBatch()
        val batch3 = SpriteBatch()

        val normal = SpriteBatchInstance().set(0, 0, 16, 16, 10, 20, false, false, 0f)
        val flipX = SpriteBatchInstance().set(0, 0, 16, 16, 10, 20, true, false, 0f)
        val flipY = SpriteBatchInstance().set(0, 0, 16, 16, 10, 20, false, true, 0f)

        batch1.add(normal)
        batch2.add(flipX)
        batch3.add(flipY)

        val uvsNormal = batch1.uvs.take(12).toList()
        val uvsFlipX = batch2.uvs.take(12).toList()
        val uvsFlipY = batch3.uvs.take(12).toList()

        assertFalse(uvsNormal == uvsFlipX)
        assertFalse(uvsNormal == uvsFlipY)
        assertFalse(uvsFlipX == uvsFlipY)
    }

    @Test
    fun destination_coordinates_propagate_to_instance() {
        val ctx = createTestContext()

        ctx.draw(sheet1, 0, 0, 16, 16, 100, 200, false, false)

        ctx.manager.consumeAllBatches { key, batch ->
            assertEquals(100f, batch.vertex[0])
            assertEquals(200f, batch.vertex[1])
        }
    }

    @Test
    fun source_coordinates_propagate_to_instance() {
        val ctx = createTestContext()

        ctx.draw(sheet1, 32, 48, 16, 16, 100, 200, false, false)

        ctx.manager.consumeAllBatches { key, batch ->
            assertEquals(32f, batch.uvs[0])
            assertEquals(48f, batch.uvs[1])
        }
    }

    @Test
    fun camera_offset_applied_to_destination() {
        val ctx = createTestContext()
        ctx.parameters.camera.set(50, 60)

        ctx.draw(sheet1, 0, 0, 16, 16, 100, 200, false, false)

        ctx.manager.consumeAllBatches { key, batch ->
            assertEquals(50f, batch.vertex[0])
            assertEquals(140f, batch.vertex[1])
        }
    }

    @Test
    fun dither_parameter_propagates_to_batch_key() {
        val ctx = createTestContext()

        ctx.parameters.blender.dither(0xFFFF)
        ctx.draw(sheet1, 0, 0, 16, 16, 10, 20, false, false)

        ctx.parameters.blender.dither(0x0000)
        ctx.draw(sheet1, 0, 0, 16, 16, 50, 50, false, false)

        var batchCount = 0
        ctx.manager.consumeAllBatches { key, batch ->
            batchCount++
        }

        assertEquals(2, batchCount)
    }

    @Test
    fun multiple_parameter_changes_in_same_frame() {
        val ctx = createTestContext()

        ctx.draw(sheet1, 0, 0, 16, 16, 10, 10, false, false)

        ctx.parameters.clipper.set(10, 10, 50, 50)
        ctx.draw(sheet1, 0, 0, 16, 16, 20, 20, true, false)

        ctx.parameters.blender.pal(0, 3)
        ctx.draw(sheet2, 0, 0, 16, 16, 30, 30, false, true)

        ctx.parameters.blender.dither(0x0000)
        ctx.draw(sheet2, 0, 0, 16, 16, 40, 40, true, true)

        var batchCount = 0
        ctx.manager.consumeAllBatches { key, batch ->
            batchCount++
        }

        assertEquals(4, batchCount)
    }

    @Test
    fun palette_modification_after_submit_does_not_affect_submitted_key() {
        val ctx = createTestContext()

        ctx.draw(sheet1, 0, 0, 16, 16, 10, 20, false, false)

        var originalPalette: Array<Int>? = null
        ctx.manager.consumeAllBatches { key, batch ->
            originalPalette = key.palette.copyOf()
        }

        ctx.parameters.blender.pal(0, 3)
        ctx.parameters.blender.pal(1, 2)

        ctx.draw(sheet1, 0, 0, 16, 16, 50, 50, false, false)

        var secondBatchPalette: Array<Int>? = null
        ctx.manager.consumeAllBatches { key, batch ->
            secondBatchPalette = key.palette.copyOf()
        }

        assertNotEquals(originalPalette?.contentHashCode(), secondBatchPalette?.contentHashCode())
    }

    @Test
    fun clipper_values_propagate_to_batch_key() {
        val ctx = createTestContext()

        ctx.parameters.clipper.set(5, 10, 80, 90)
        ctx.draw(sheet1, 0, 0, 16, 16, 10, 20, false, false)

        ctx.manager.consumeAllBatches { key, batch ->
            assertEquals(5, key.clipper?.left)
            assertEquals(10, key.clipper?.top)
            assertEquals(80, key.clipper?.width)
            assertEquals(90, key.clipper?.height)
        }
    }

    @Test
    fun reset_clip_creates_different_batch() {
        val ctx = createTestContext()

        ctx.parameters.clipper.set(5, 10, 80, 90)
        ctx.draw(sheet1, 0, 0, 16, 16, 10, 20, false, false)

        ctx.parameters.clipper.reset()
        ctx.draw(sheet1, 0, 0, 16, 16, 50, 50, false, false)

        var batchCount = 0
        ctx.manager.consumeAllBatches { key, batch ->
            batchCount++
        }

        assertEquals(2, batchCount)
    }
}
