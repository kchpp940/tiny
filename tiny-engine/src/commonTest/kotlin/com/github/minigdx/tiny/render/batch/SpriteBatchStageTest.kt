package com.github.minigdx.tiny.render.batch

import com.github.minigdx.tiny.engine.GameOptions
import com.github.minigdx.tiny.graphic.Clipper
import com.github.minigdx.tiny.graphic.ColorPalette
import com.github.minigdx.tiny.graphic.PixelArray
import com.github.minigdx.tiny.platform.performance.PerformanceMonitor
import com.github.minigdx.tiny.render.RenderFrame
import com.github.minigdx.tiny.render.gl.SpriteBatchRenderDescriptor
import com.github.minigdx.tiny.render.gl.SpriteBatchStage
import com.github.minigdx.tiny.resources.ResourceType
import com.github.minigdx.tiny.resources.SpriteSheet
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class SpriteBatchStageTest {

    private fun createSpriteSheet(index: Int, width: Int = 128, height: Int = 128): SpriteSheet {
        return SpriteSheet(
            version = 1,
            index = index,
            name = "test$index",
            type = ResourceType.GAME_SPRITESHEET,
            pixels = PixelArray(width, height),
            width = width,
            height = height,
        )
    }

    private val sheet1 = createSpriteSheet(0)
    private val sheet2 = createSpriteSheet(1, 64, 96)

    private fun createDefaultPalette(): Array<Int> {
        val palette = Array(256) { it }
        return palette
    }

    private class TestPerformanceMonitor : PerformanceMonitor {
        override fun frameStart() {}
        override fun frameEnd() = com.github.minigdx.tiny.platform.performance.PerformanceMetrics(0, 0, 0, 0, 0)
        override fun drawCall(nbVertex: Int) {}
        override fun readPixels() {}
        override fun drawOnScreen() {}
        override fun operationStart(name: String) {}
        override fun operationEnd(name: String) = 0.0
        override fun getCurrentMemoryUsage() = 0L
        override fun getAllocatedMemorySinceLastCheck() = 0L
        override fun reset() {}
        override fun getAverageMetrics(frameCount: Int) = null
        override fun now() = 0L
        override var isEnabled: Boolean = false
    }

    private class TestRenderFrame : RenderFrame {
        override fun hasChanged() = false
        override fun forEachPixelColor(action: (r: Float, g: Float, b: Float, a: Float, x: Int, y: Int) -> Unit) {}
        override fun forEachPixelIndex(action: (colorIndex: Int, x: Int, y: Int) -> Unit) {}
        override fun forEachColorChanged(action: (colorIndex: Int) -> Unit) {}
        override fun forEachColor(action: (colorIndex: Int) -> Unit) {}
        override fun hasColorChanged(colorIndex: Int) = false
    }

    @Test
    fun extractRenderDescriptor_correctly_extracts_spritesheet_from_key() {
        val gameOptions = GameOptions(100, 100)
        val stage = SpriteBatchStageTestDouble(gameOptions)

        val clipper = Clipper(100, 100)
        val palette = createDefaultPalette()

        val key = SpriteBatchKey()
        key.set(sheet2, 0xFFFF, palette, clipper)

        val descriptor = stage.extractRenderDescriptor(key)

        assertEquals(sheet2.width.toFloat(), descriptor.spritesheetWidth)
        assertEquals(sheet2.height.toFloat(), descriptor.spritesheetHeight)
    }

    @Test
    fun extractRenderDescriptor_correctly_extracts_clipper_from_key() {
        val gameOptions = GameOptions(100, 100)
        val stage = SpriteBatchStageTestDouble(gameOptions)

        val clipper = Clipper(100, 100).set(10, 20, 30, 40)
        val palette = createDefaultPalette()

        val key = SpriteBatchKey()
        key.set(sheet1, 0xFFFF, palette, clipper)

        val descriptor = stage.extractRenderDescriptor(key)

        assertEquals(10, descriptor.scissorX)
        assertEquals(gameOptions.height - clipper.bottom, descriptor.scissorY)
        assertEquals(30, descriptor.scissorWidth)
        assertEquals(40, descriptor.scissorHeight)
    }

    @Test
    fun extractRenderDescriptor_correctly_extracts_scissor_with_viewport_height() {
        val gameOptions = GameOptions(200, 150)
        val stage = SpriteBatchStageTestDouble(gameOptions)

        val clipper = Clipper(200, 150).set(5, 10, 100, 80)
        val palette = createDefaultPalette()

        val key = SpriteBatchKey()
        key.set(sheet1, 0xFFFF, palette, clipper)

        val descriptor = stage.extractRenderDescriptor(key)

        assertEquals(5, descriptor.scissorX)
        assertEquals(150 - clipper.bottom, descriptor.scissorY)
        assertEquals(100, descriptor.scissorWidth)
        assertEquals(80, descriptor.scissorHeight)
    }

    @Test
    fun extractRenderDescriptor_correctly_extracts_dither_from_key() {
        val gameOptions = GameOptions(100, 100)
        val stage = SpriteBatchStageTestDouble(gameOptions)

        val clipper = Clipper(100, 100)
        val palette = createDefaultPalette()

        val key1 = SpriteBatchKey()
        key1.set(sheet1, 0x1234, palette, clipper)

        val key2 = SpriteBatchKey()
        key2.set(sheet1, 0xABCD, palette, clipper)

        val descriptor1 = stage.extractRenderDescriptor(key1)
        val descriptor2 = stage.extractRenderDescriptor(key2)

        assertEquals(0x1234, descriptor1.dither)
        assertEquals(0xABCD, descriptor2.dither)
        assertFalse(descriptor1.dither == descriptor2.dither)
    }

    @Test
    fun extractRenderDescriptor_correctly_extracts_palette_from_key() {
        val gameOptions = GameOptions(100, 100)
        val stage = SpriteBatchStageTestDouble(gameOptions)

        val clipper = Clipper(100, 100)
        val palette = createDefaultPalette()
        palette[0] = 10
        palette[1] = 20
        palette[2] = 30

        val key = SpriteBatchKey()
        key.set(sheet1, 0xFFFF, palette, clipper)

        val descriptor = stage.extractRenderDescriptor(key)

        assertEquals(256, descriptor.paletteIndices.size)
        assertEquals(10, descriptor.paletteIndices[0])
        assertEquals(20, descriptor.paletteIndices[1])
        assertEquals(30, descriptor.paletteIndices[2])
    }

    @Test
    fun extractRenderDescriptor_creates_palette_copy() {
        val gameOptions = GameOptions(100, 100)
        val stage = SpriteBatchStageTestDouble(gameOptions)

        val clipper = Clipper(100, 100)
        val palette = createDefaultPalette()

        val key = SpriteBatchKey()
        key.set(sheet1, 0xFFFF, palette, clipper)

        val descriptor = stage.extractRenderDescriptor(key)

        palette[0] = 999

        assertFalse(999 == descriptor.paletteIndices[0])
    }

    @Test
    fun extractRenderDescriptor_correctly_extracts_textureUnit() {
        val gameOptions = GameOptions(100, 100)
        val stage = SpriteBatchStageTestDouble(gameOptions)

        val clipper = Clipper(100, 100)
        val palette = createDefaultPalette()

        val sheetWithTextureUnit = createSpriteSheet(5)
        sheetWithTextureUnit.textureUnit = 42

        val key = SpriteBatchKey()
        key.set(sheetWithTextureUnit, 0xFFFF, palette, clipper)

        val descriptor = stage.extractRenderDescriptor(key)

        assertNotNull(descriptor.textureUnit)
        assertEquals(42, descriptor.textureUnit)
    }

    @Test
    fun extractRenderDescriptor_returns_null_textureUnit_when_not_set() {
        val gameOptions = GameOptions(100, 100)
        val stage = SpriteBatchStageTestDouble(gameOptions)

        val clipper = Clipper(100, 100)
        val palette = createDefaultPalette()

        val sheetWithoutTextureUnit = createSpriteSheet(5)
        assertNull(sheetWithoutTextureUnit.textureUnit)

        val key = SpriteBatchKey()
        key.set(sheetWithoutTextureUnit, 0xFFFF, palette, clipper)

        val descriptor = stage.extractRenderDescriptor(key)

        assertNull(descriptor.textureUnit)
    }

    @Test
    fun different_keys_produce_different_descriptors() {
        val gameOptions = GameOptions(100, 100)
        val stage = SpriteBatchStageTestDouble(gameOptions)

        val clipper1 = Clipper(100, 100).set(0, 0, 50, 50)
        val clipper2 = Clipper(100, 100).set(10, 10, 50, 50)
        val palette = createDefaultPalette()

        val key1 = SpriteBatchKey()
        key1.set(sheet1, 0xFFFF, palette, clipper1)

        val key2 = SpriteBatchKey()
        key2.set(sheet1, 0xFFFF, palette, clipper2)

        val descriptor1 = stage.extractRenderDescriptor(key1)
        val descriptor2 = stage.extractRenderDescriptor(key2)

        assertFalse(descriptor1 == descriptor2)
    }

    @Test
    fun same_key_produces_same_descriptor() {
        val gameOptions = GameOptions(100, 100)
        val stage = SpriteBatchStageTestDouble(gameOptions)

        val clipper = Clipper(100, 100).set(10, 20, 30, 40)
        val palette = createDefaultPalette()

        val key1 = SpriteBatchKey()
        key1.set(sheet1, 0x1234, palette, clipper)

        val key2 = SpriteBatchKey()
        key2.set(sheet1, 0x1234, palette.copyOf(), clipper)

        val descriptor1 = stage.extractRenderDescriptor(key1)
        val descriptor2 = stage.extractRenderDescriptor(key2)

        assertEquals(descriptor1, descriptor2)
        assertEquals(descriptor1.hashCode(), descriptor2.hashCode())
    }

    @Test
    fun batch_manager_groups_by_spritesheet_in_key() {
        val manager = BatchManager(
            keyGenerator = { SpriteBatchKey() },
            instanceGenerator = { SpriteBatchInstance() },
            batchGenerator = { SpriteBatch() },
        )

        val clipper = Clipper(100, 100)
        val palette = createDefaultPalette()

        val key1 = manager.createKey()
        key1.set(sheet1, 0xFFFF, palette, clipper)
        val instance1 = manager.createInstance().set(0, 0, 16, 16, 10, 10, false, false, 0f)
        manager.submit(key1, instance1)

        val key2 = manager.createKey()
        key2.set(sheet2, 0xFFFF, palette, clipper)
        val instance2 = manager.createInstance().set(0, 0, 16, 16, 50, 50, false, false, 0f)
        manager.submit(key2, instance2)

        var batchCount = 0
        manager.consumeAllBatches { key, batch ->
            batchCount++
        }

        assertEquals(2, batchCount)
    }

    @Test
    fun batch_manager_groups_by_clipper_in_key() {
        val manager = BatchManager(
            keyGenerator = { SpriteBatchKey() },
            instanceGenerator = { SpriteBatchInstance() },
            batchGenerator = { SpriteBatch() },
        )

        val clipper1 = Clipper(100, 100).set(0, 0, 50, 50)
        val clipper2 = Clipper(100, 100).set(20, 20, 40, 40)
        val palette = createDefaultPalette()

        val key1 = manager.createKey()
        key1.set(sheet1, 0xFFFF, palette, clipper1)
        val instance1 = manager.createInstance().set(0, 0, 16, 16, 10, 10, false, false, 0f)
        manager.submit(key1, instance1)

        val key2 = manager.createKey()
        key2.set(sheet1, 0xFFFF, palette, clipper2)
        val instance2 = manager.createInstance().set(0, 0, 16, 16, 50, 50, false, false, 0f)
        manager.submit(key2, instance2)

        var batchCount = 0
        manager.consumeAllBatches { key, batch ->
            batchCount++
        }

        assertEquals(2, batchCount)
    }

    @Test
    fun batch_manager_groups_by_palette_in_key() {
        val manager = BatchManager(
            keyGenerator = { SpriteBatchKey() },
            instanceGenerator = { SpriteBatchInstance() },
            batchGenerator = { SpriteBatch() },
        )

        val clipper = Clipper(100, 100)
        val palette1 = createDefaultPalette()
        val palette2 = createDefaultPalette()
        palette2[0] = 100
        palette2[1] = 200

        val key1 = manager.createKey()
        key1.set(sheet1, 0xFFFF, palette1, clipper)
        val instance1 = manager.createInstance().set(0, 0, 16, 16, 10, 10, false, false, 0f)
        manager.submit(key1, instance1)

        val key2 = manager.createKey()
        key2.set(sheet1, 0xFFFF, palette2, clipper)
        val instance2 = manager.createInstance().set(0, 0, 16, 16, 50, 50, false, false, 0f)
        manager.submit(key2, instance2)

        var batchCount = 0
        manager.consumeAllBatches { key, batch ->
            batchCount++
        }

        assertEquals(2, batchCount)
    }

    @Test
    fun batch_manager_groups_by_dither_in_key() {
        val manager = BatchManager(
            keyGenerator = { SpriteBatchKey() },
            instanceGenerator = { SpriteBatchInstance() },
            batchGenerator = { SpriteBatch() },
        )

        val clipper = Clipper(100, 100)
        val palette = createDefaultPalette()

        val key1 = manager.createKey()
        key1.set(sheet1, 0xFFFF, palette, clipper)
        val instance1 = manager.createInstance().set(0, 0, 16, 16, 10, 10, false, false, 0f)
        manager.submit(key1, instance1)

        val key2 = manager.createKey()
        key2.set(sheet1, 0x0000, palette, clipper)
        val instance2 = manager.createInstance().set(0, 0, 16, 16, 50, 50, false, false, 0f)
        manager.submit(key2, instance2)

        var batchCount = 0
        manager.consumeAllBatches { key, batch ->
            batchCount++
        }

        assertEquals(2, batchCount)
    }

    @Test
    fun same_key_instances_are_merged_into_single_batch() {
        val manager = BatchManager(
            keyGenerator = { SpriteBatchKey() },
            instanceGenerator = { SpriteBatchInstance() },
            batchGenerator = { SpriteBatch() },
        )

        val clipper = Clipper(100, 100)
        val palette = createDefaultPalette()

        for (i in 0 until 10) {
            val key = manager.createKey()
            key.set(sheet1, 0xFFFF, palette.copyOf(), clipper)
            val instance = manager.createInstance().set(0, 0, 16, 16, i * 20, 10, false, false, 0f)
            manager.submit(key, instance)
        }

        var batchCount = 0
        manager.consumeAllBatches { key, batch ->
            batchCount++
            assertEquals(60, batch.numberOfVertex)
        }

        assertEquals(1, batchCount)
    }

    @Test
    fun different_keys_are_not_merged() {
        val manager = BatchManager(
            keyGenerator = { SpriteBatchKey() },
            instanceGenerator = { SpriteBatchInstance() },
            batchGenerator = { SpriteBatch() },
        )

        val clipper = Clipper(100, 100)
        val palette = createDefaultPalette()

        for (i in 0 until 5) {
            val key = manager.createKey()
            key.set(
                if (i % 2 == 0) sheet1 else sheet2,
                0xFFFF,
                palette.copyOf(),
                clipper,
            )
            val instance = manager.createInstance().set(0, 0, 16, 16, i * 20, 10, false, false, 0f)
            manager.submit(key, instance)
        }

        var batchCount = 0
        val sheet1VertexCount = mutableListOf<Int>()
        val sheet2VertexCount = mutableListOf<Int>()

        manager.consumeAllBatches { key, batch ->
            batchCount++
            if (key.spriteSheet === sheet1) {
                sheet1VertexCount.add(batch.numberOfVertex)
            } else {
                sheet2VertexCount.add(batch.numberOfVertex)
            }
        }

        assertEquals(2, batchCount)
        assertEquals(1, sheet1VertexCount.size)
        assertEquals(1, sheet2VertexCount.size)
    }

    @Test
    fun palette_modification_after_submit_does_not_affect_batch_key() {
        val manager = BatchManager(
            keyGenerator = { SpriteBatchKey() },
            instanceGenerator = { SpriteBatchInstance() },
            batchGenerator = { SpriteBatch() },
        )

        val clipper = Clipper(100, 100)
        val palette = createDefaultPalette()
        val originalPalette0 = palette[0]
        val originalPalette1 = palette[1]

        val key1 = manager.createKey()
        key1.set(sheet1, 0xFFFF, palette, clipper)
        val instance1 = manager.createInstance().set(0, 0, 16, 16, 10, 10, false, false, 0f)
        manager.submit(key1, instance1)

        palette[0] = 99
        palette[1] = 99

        val key2 = manager.createKey()
        key2.set(sheet1, 0xFFFF, palette.copyOf(), clipper)
        val instance2 = manager.createInstance().set(0, 0, 16, 16, 50, 50, false, false, 0f)
        manager.submit(key2, instance2)

        var firstKeyPalette0 = -1
        var firstKeyPalette1 = -1
        var secondKeyPalette0 = -1
        var secondKeyPalette1 = -1

        manager.consumeAllBatches { key, batch ->
            if (firstKeyPalette0 == -1) {
                firstKeyPalette0 = key.palette[0]
                firstKeyPalette1 = key.palette[1]
            } else {
                secondKeyPalette0 = key.palette[0]
                secondKeyPalette1 = key.palette[1]
            }
        }

        assertEquals(originalPalette0, firstKeyPalette0)
        assertEquals(originalPalette1, firstKeyPalette1)
        assertEquals(99, secondKeyPalette0)
        assertEquals(99, secondKeyPalette1)
    }

    @Test
    fun flipX_flipY_produce_different_uvs_in_batch() {
        val batch1 = SpriteBatch()
        val batch2 = SpriteBatch()
        val batch3 = SpriteBatch()

        val normal = SpriteBatchInstance().set(0, 0, 16, 16, 100, 100, false, false, 0f)
        val flipX = SpriteBatchInstance().set(0, 0, 16