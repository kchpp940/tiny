package com.github.minigdx.tiny.render.batch

import com.github.minigdx.tiny.engine.GameOptions
import com.github.minigdx.tiny.graphic.Clipper
import com.github.minigdx.tiny.graphic.PixelArray
import com.github.minigdx.tiny.platform.performance.PerformanceMonitor
import com.github.minigdx.tiny.render.gl.SpriteBatchRenderDescriptor
import com.github.minigdx.tiny.render.gl.SpriteBatchStage
import com.github.minigdx.tiny.resources.ResourceType
import com.github.minigdx.tiny.resources.SpriteSheet
import dev.mokkery.mock
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class TestPerformanceMonitor : PerformanceMonitor {
    override fun frameStart() {}
    override fun frameEnd() = mock()
    override fun drawCall(nbVertex: Int) {}
    override fun readPixels() {}
    override fun drawOnScreen() {}
    override fun operationStart(name: String) {}
    override fun operationEnd(name: String) = 0.0
    override fun getCurrentMemoryUsage(): Long = 0
    override fun getAllocatedMemorySinceLastCheck(): Long = 0
    override fun reset() {}
    override fun getAverageMetrics(frameCount: Int) = null
    override fun now(): Long = 0
    override var isEnabled: Boolean = false
}

class SpriteBatchRenderDescriptorTest {

    private val gameWidth = 100
    private val gameHeight = 80

    private val gameOptions = GameOptions(
        width = gameWidth,
        height = gameHeight,
    )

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

    private fun createDefaultPalette(): Array<Int> {
        val palette = Array(256) { it }
        return palette
    }

    @Test
    fun descriptor_extracts_correct_scissor_from_clipper() {
        val kgl = mock<com.danielgergely.kgl.Kgl>()
        val perf = TestPerformanceMonitor()
        val stage = SpriteBatchStage(kgl, gameOptions, perf)

        val clipper = Clipper(gameWidth, gameHeight).set(10, 20, 30, 40)
        val palette = createDefaultPalette()
        val sheet = createSpriteSheet(0)

        val key = SpriteBatchKey()
        key.set(sheet, 0xFFFF, palette, clipper)

        val descriptor = stage.extractRenderDescriptor(key)

        assertEquals(10, descriptor.scissorX)
        assertEquals(gameHeight - (20 + 40), descriptor.scissorY)
        assertEquals(30, descriptor.scissorWidth)
        assertEquals(40, descriptor.scissorHeight)
    }

    @Test
    fun descriptor_extracts_correct_spritesheet_dimensions() {
        val kgl = mock<com.danielgergely.kgl.Kgl>()
        val perf = TestPerformanceMonitor()
        val stage = SpriteBatchStage(kgl, gameOptions, perf)

        val clipper = Clipper(gameWidth, gameHeight)
        val palette = createDefaultPalette()
        val sheet = createSpriteSheet(0, width = 64, height = 96)

        val key = SpriteBatchKey()
        key.set(sheet, 0xFFFF, palette, clipper)

        val descriptor = stage.extractRenderDescriptor(key)

        assertEquals(64f, descriptor.spritesheetWidth)
        assertEquals(96f, descriptor.spritesheetHeight)
    }

    @Test
    fun descriptor_extracts_correct_texture_unit() {
        val kgl = mock<com.danielgergely.kgl.Kgl>()
        val perf = TestPerformanceMonitor()
        val stage = SpriteBatchStage(kgl, gameOptions, perf)

        val clipper = Clipper(gameWidth, gameHeight)
        val palette = createDefaultPalette()
        val sheet = createSpriteSheet(0)
        sheet.textureUnit = 5

        val key = SpriteBatchKey()
        key.set(sheet, 0xFFFF, palette, clipper)

        val descriptor = stage.extractRenderDescriptor(key)

        assertEquals(5, descriptor.textureUnit)
    }

    @Test
    fun descriptor_extracts_null_texture_unit_when_not_set() {
        val kgl = mock<com.danielgergely.kgl.Kgl>()
        val perf = TestPerformanceMonitor()
        val stage = SpriteBatchStage(kgl, gameOptions, perf)

        val clipper = Clipper(gameWidth, gameHeight)
        val palette = createDefaultPalette()
        val sheet = createSpriteSheet(0)

        val key = SpriteBatchKey()
        key.set(sheet, 0xFFFF, palette, clipper)

        val descriptor = stage.extractRenderDescriptor(key)

        assertEquals(null, descriptor.textureUnit)
    }

    @Test
    fun descriptor_extracts_correct_dither() {
        val kgl = mock<com.danielgergely.kgl.Kgl>()
        val perf = TestPerformanceMonitor()
        val stage = SpriteBatchStage(kgl, gameOptions, perf)

        val clipper = Clipper(gameWidth, gameHeight)
        val palette = createDefaultPalette()
        val sheet = createSpriteSheet(0)

        val key = SpriteBatchKey()
        key.set(sheet, 0x0F0F, palette, clipper)

        val descriptor = stage.extractRenderDescriptor(key)

        assertEquals(0x0F0F, descriptor.dither)
    }

    @Test
    fun descriptor_extracts_correct_palette() {
        val kgl = mock<com.danielgergely.kgl.Kgl>()
        val perf = TestPerformanceMonitor()
        val stage = SpriteBatchStage(kgl, gameOptions, perf)

        val clipper = Clipper(gameWidth, gameHeight)
        val palette = createDefaultPalette()
        palette[0] = 10
        palette[1] = 20
        palette[2] = 30
        val sheet = createSpriteSheet(0)

        val key = SpriteBatchKey()
        key.set(sheet, 0xFFFF, palette, clipper)

        val descriptor = stage.extractRenderDescriptor(key)

        assertEquals(10, descriptor.paletteIndices[0])
        assertEquals(20, descriptor.paletteIndices[1])
        assertEquals(30, descriptor.paletteIndices[2])
    }

    @Test
    fun descriptor_palette_is_copy_not_reference() {
        val kgl = mock<com.danielgergely.kgl.Kgl>()
        val perf = TestPerformanceMonitor()
        val stage = SpriteBatchStage(kgl, gameOptions, perf)

        val clipper = Clipper(gameWidth, gameHeight)
        val palette = createDefaultPalette()
        palette[0] = 10
        val sheet = createSpriteSheet(0)

        val key = SpriteBatchKey()
        key.set(sheet, 0xFFFF, palette, clipper)

        val descriptor = stage.extractRenderDescriptor(key)

        palette[0] = 999

        assertEquals(10, descriptor.paletteIndices[0])
        assertFalse(descriptor.paletteIndices === palette)
    }

    @Test
    fun different_spritesheets_produce_different_descriptors() {
        val kgl = mock<com.danielgergely.kgl.Kgl>()
        val perf = TestPerformanceMonitor()
        val stage = SpriteBatchStage(kgl, gameOptions, perf)

        val clipper = Clipper(gameWidth, gameHeight)
        val palette = createDefaultPalette()
        val sheet1 = createSpriteSheet(0, width = 100, height = 100)
        val sheet2 = createSpriteSheet(1, width = 200, height = 200)

        val key1 = SpriteBatchKey()
        key1.set(sheet1, 0xFFFF, palette, clipper)

        val key2 = SpriteBatchKey()
        key2.set(sheet2, 0xFFFF, palette, clipper)

        val desc1 = stage.extractRenderDescriptor(key1)
        val desc2 = stage.extractRenderDescriptor(key2)

        assertEquals(100f, desc1.spritesheetWidth)
        assertEquals(200f, desc2.spritesheetWidth)
        assertFalse(desc1 == desc2)
    }

    @Test
    fun different_clippers_produce_different_descriptors() {
        val kgl = mock<com.danielgergely.kgl.Kgl>()
        val perf = TestPerformanceMonitor()
        val stage = SpriteBatchStage(kgl, gameOptions, perf)

        val clipper1 = Clipper(gameWidth, gameHeight).set(0, 0, 50, 50)
        val clipper2 = Clipper(gameWidth, gameHeight).set(10, 10, 30, 30)
        val palette = createDefaultPalette()
        val sheet = createSpriteSheet(0)

        val key1 = SpriteBatchKey()
        key1.set(sheet, 0xFFFF, palette, clipper1)

        val key2 = SpriteBatchKey()
        key2.set(sheet, 0xFFFF, palette, clipper2)

        val desc1 = stage.extractRenderDescriptor(key1)
        val desc2 = stage.extractRenderDescriptor(key2)

        assertEquals(50, desc1.scissorWidth)
        assertEquals(30, desc2.scissorWidth)
        assertFalse(desc1 == desc2)
    }

    @Test
    fun different_palettes_produce_different_descriptors() {
        val kgl = mock<com.danielgergely.kgl.Kgl>()
        val perf = TestPerformanceMonitor()
        val stage = SpriteBatchStage(kgl, gameOptions, perf)

        val clipper = Clipper(gameWidth, gameHeight)
        val palette1 = createDefaultPalette()
        val palette2 = createDefaultPalette()
        palette2[0] = 999
        val sheet = createSpriteSheet(0)

        val key1 = SpriteBatchKey()
        key1.set(sheet, 0xFFFF, palette1, clipper)

        val key2 = SpriteBatchKey()
        key2.set(sheet, 0xFFFF, palette2, clipper)

        val desc1 = stage.extractRenderDescriptor(key1)
        val desc2 = stage.extractRenderDescriptor(key2)

        assertEquals(0, desc1.paletteIndices[0])
        assertEquals(999, desc2.paletteIndices[0])
        assertFalse(desc1 == desc2)
    }

    @Test
    fun different_dithers_produce_different_descriptors() {
        val kgl = mock<com.danielgergely.kgl.Kgl>()
        val perf = TestPerformanceMonitor()
        val stage = SpriteBatchStage(kgl, gameOptions, perf)

        val clipper = Clipper(gameWidth, gameHeight)
        val palette = createDefaultPalette()
        val sheet = createSpriteSheet(0)

        val key1 = SpriteBatchKey()
        key1.set(sheet, 0xFFFF, palette, clipper)

        val key2 = SpriteBatchKey()
        key2.set(sheet, 0x0000, palette, clipper)

        val desc1 = stage.extractRenderDescriptor(key1)
        val desc2 = stage.extractRenderDescriptor(key2)

        assertEquals(0xFFFF, desc1.dither)
        assertEquals(0x0000, desc2.dither)
        assertFalse(desc1 == desc2)
    }

    @Test
    fun same_key_produces_same_descriptor() {
        val kgl = mock<com.danielgergely.kgl.Kgl>()
        val perf = TestPerformanceMonitor()
        val stage = SpriteBatchStage(kgl, gameOptions, perf)

        val clipper = Clipper(gameWidth, gameHeight).set(10, 20, 30, 40)
        val palette = createDefaultPalette()
        palette[0] = 100
        val sheet = createSpriteSheet(0, width = 64, height = 64)
        sheet.textureUnit = 42

        val key1 = SpriteBatchKey()
        key1.set(sheet, 0x0F0F, palette.copyOf(), clipper)

        val key2 = SpriteBatchKey()
        key2.set(sheet, 0x0F0F, palette.copyOf(), clipper)

        val desc1 = stage.extractRenderDescriptor(key1)
        val desc2 = stage.extractRenderDescriptor(key2)

        assertEquals(desc1.scissorX, desc2.scissorX)
        assertEquals(desc1.scissorY, desc2.scissorY)
        assertEquals(desc1.scissorWidth, desc2.scissorWidth)
        assertEquals(desc1.scissorHeight, desc2.scissorHeight)
        assertEquals(desc1.spritesheetWidth, desc2.spritesheetWidth)
        assertEquals(desc1.spritesheetHeight, desc2.spritesheetHeight)
        assertEquals(desc1.textureUnit, desc2.textureUnit)
        assertEquals(desc1.dither, desc2.dither)
        assertTrue(desc1.paletteIndices.contentEquals(desc2.paletteIndices))
        assertEquals(desc1, desc2)
    }

    @Test
    fun descriptor_provides_all_data_for_render_stage() {
        val kgl = mock<com.danielgergely.kgl.Kgl>()
        val perf = TestPerformanceMonitor()
        val stage = SpriteBatchStage(kgl, gameOptions, perf)

        val clipper = Clipper(gameWidth, gameHeight).set(5, 10, 20, 30)
        val palette = createDefaultPalette()
        palette[0] = 5
        palette[1] = 10
        palette[2] = 15
        val sheet = createSpriteSheet(0, width = 128, height = 256)
        sheet.textureUnit = 7

        val key = SpriteBatchKey()
        key.set(sheet, 0xAABB, palette, clipper)

        val descriptor = stage.extractRenderDescriptor(key)

        assertEquals(5, descriptor.scissorX)
        assertEquals(gameHeight - (10 + 30), descriptor.scissorY)
        assertEquals(20, descriptor.scissorWidth)
        assertEquals(30, descriptor.scissorHeight)

        assertEquals(128f, descriptor.spritesheetWidth)
        assertEquals(256f, descriptor.spritesheetHeight)
        assertEquals(7, descriptor.textureUnit)
        assertEquals(0xAABB, descriptor.dither)

        assertEquals(5, descriptor.paletteIndices[0])
        assertEquals(10, descriptor.paletteIndices[1])
        assertEquals(15, descriptor.paletteIndices[2])
    }
}
