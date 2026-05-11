package com.github.minigdx.tiny.lua

import com.github.minigdx.tiny.engine.GameOptions
import com.github.minigdx.tiny.engine.GameResourceAccess
import com.github.minigdx.tiny.graphic.ColorPalette
import com.github.minigdx.tiny.graphic.FrameBufferParameters
import com.github.minigdx.tiny.graphic.PixelArray
import com.github.minigdx.tiny.render.VirtualFrameBuffer
import com.github.minigdx.tiny.render.batch.BatchManager
import com.github.minigdx.tiny.render.batch.SpriteBatch
import com.github.minigdx.tiny.render.batch.SpriteBatchInstance
import com.github.minigdx.tiny.render.batch.SpriteBatchKey
import com.github.minigdx.tiny.resources.GameLevel
import com.github.minigdx.tiny.resources.GameScript
import com.github.minigdx.tiny.resources.ResourceType
import com.github.minigdx.tiny.resources.Sound
import com.github.minigdx.tiny.resources.SpriteSheet
import org.luaj.vm2.LuaTable
import org.luaj.vm2.LuaValue
import org.luaj.vm2.LuaValue.Companion.valueOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class TestGameResourceAccess(
    private val spritesheets: List<SpriteSheet>,
) : GameResourceAccess {
    override val bootSpritesheet: SpriteSheet? = null
    override val currentScript: GameScript? = null

    override fun setCurrentScript(index: Int): Pair<GameScript?, GameScript> {
        throw UnsupportedOperationException("Not needed for test")
    }

    override fun findSpritesheet(index: Int): SpriteSheet? {
        return spritesheets.firstOrNull { it.index == index }
    }

    override fun findSpritesheet(name: String): SpriteSheet? {
        return spritesheets.firstOrNull { it.name == name }
    }

    override fun newSpritesheetIndex(): Int = spritesheets.size

    override fun saveSpritesheet(sheet: SpriteSheet) {}

    override fun findLevel(index: Int): GameLevel? = null

    override fun findSound(index: Int): Sound? = null

    override fun findSound(name: String): Sound? = null

    override fun findGameScript(name: String): GameScript? = null

    override fun findFontSpritesheet(index: Int): SpriteSheet? = null

    override fun findFontSpritesheet(name: String): SpriteSheet? = null
}

class TestVirtualFrameBuffer(
    private val parameters: FrameBufferParameters,
) : VirtualFrameBuffer {

    val manager = BatchManager(
        keyGenerator = { SpriteBatchKey() },
        instanceGenerator = { SpriteBatchInstance() },
        batchGenerator = { SpriteBatch() },
    )

    var currentDepth: Float = 1f
    var currentSpritesheet: SpriteSheet? = null

    private fun updateDepthIndex(spritesheet: SpriteSheet?) {
        if (spritesheet?.key != currentSpritesheet?.key) {
            currentDepth -= 0.0001f
            currentSpritesheet = spritesheet
        }
    }

    override fun draw(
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

    override fun drawMonocolor(
        source: SpriteSheet,
        color: Int,
        sourceX: Int,
        sourceY: Int,
        sourceWidth: Int,
        sourceHeight: Int,
        destinationX: Int,
        destinationY: Int,
        flipX: Boolean,
        flipY: Boolean,
    ) {}

    override fun draw() {}

    override fun bindTextures(spritesheetToBind: List<SpriteSheet>) {}

    override fun readFrameBuffer(): com.github.minigdx.tiny.render.RenderFrame {
        throw UnsupportedOperationException("Not needed for test")
    }

    override fun drawRect(
        x: Int,
        y: Int,
        width: Int,
        height: Int,
        color: Int,
        filled: Boolean,
    ) {}

    override fun drawLine(
        x1: Int,
        y1: Int,
        x2: Int,
        y2: Int,
        color: Int,
    ) {}

    override fun drawCircle(
        centerX: Int,
        centerY: Int,
        radius: Int,
        color: Int,
        filled: Boolean,
    ) {}

    override fun drawPoint(
        x: Int,
        y: Int,
        color: Int,
    ) {}

    override fun drawTriangle(
        x1: Int,
        y1: Int,
        x2: Int,
        y2: Int,
        x3: Int,
        y3: Int,
        color: Int,
        filled: Boolean,
    ) {}

    override fun dithering(dither: Int): Int {
        val old = parameters.blender.dithering
        parameters.blender.dither(dither)
        return old
    }

    override fun clear(color: Int) {}

    override fun init(windowManager: com.github.minigdx.tiny.platform.WindowManager) {}

    override fun resetPalette() {
        parameters.blender.pal()
    }

    override fun swapPalette(
        source: Int,
        target: Int,
    ) {
        parameters.blender.pal(source, target)
    }

    override fun setCamera(
        x: Int,
        y: Int,
    ) {
        parameters.camera.set(x, y)
    }

    override fun getCamera(): Pair<Int, Int> =
        Pair(parameters.camera.x, parameters.camera.y)

    override fun resetCamera() {
        parameters.camera.set(0, 0)
    }

    override fun setClip(
        x: Int,
        y: Int,
        width: Int,
        height: Int,
    ) {
        parameters.clipper.set(x, y, width, height)
    }

    override fun resetClip() {
        parameters.clipper.reset()
    }

    override fun setDrawMode(mode: com.github.minigdx.tiny.platform.DrawingMode) {}
}

class SprLibTest {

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

    private fun createColorPalette(): ColorPalette {
        val colors = mutableListOf<String>()
        for (i in 1 until 256) {
            val hex = String.format("%02X%02X%02X", i, i, i)
            colors.add("#$hex")
        }
        return ColorPalette(colors)
    }

    @Test
    fun sdraw_passes_correct_spritesheet_to_batch() {
        val sheet1 = createSpriteSheet(0)
        val sheet2 = createSpriteSheet(1)
        val colorPalette = createColorPalette()
        val parameters = FrameBufferParameters(100, 100, colorPalette)
        val virtualFrameBuffer = TestVirtualFrameBuffer(parameters)
        val resourceAccess = TestGameResourceAccess(listOf(sheet1, sheet2))
        val gameOptions = GameOptions(100, 100)

        val lib = SprLib(virtualFrameBuffer, resourceAccess, gameOptions)
        val env = LuaTable()
        val packageTable = LuaTable()
        packageTable.set("loaded", LuaTable())
        env.set("package", packageTable)
        lib.call(valueOf("test"), env)

        val sprTable = env.get("spr")
        val sdrawFunc = sprTable.get("sdraw")

        sdrawFunc.invoke(
            arrayOf(
                valueOf(10),
                valueOf(20),
                valueOf(32),
                valueOf(48),
                valueOf(16),
                valueOf(16),
                valueOf(true),
                valueOf(false),
            ),
        )

        virtualFrameBuffer.manager.consumeAllBatches { key, batch ->
            assertEquals(sheet1, key.spriteSheet)
            assertEquals(6, batch.numberOfVertex)
        }
    }

    @Test
    fun sdraw_passes_correct_clip_to_batch() {
        val sheet1 = createSpriteSheet(0)
        val colorPalette = createColorPalette()
        val parameters = FrameBufferParameters(100, 100, colorPalette)
        val virtualFrameBuffer = TestVirtualFrameBuffer(parameters)
        val resourceAccess = TestGameResourceAccess(listOf(sheet1))
        val gameOptions = GameOptions(100, 100)

        val lib = SprLib(virtualFrameBuffer, resourceAccess, gameOptions)
        val env = LuaTable()
        val packageTable = LuaTable()
        packageTable.set("loaded", LuaTable())
        env.set("package", packageTable)
        lib.call(valueOf("test"), env)

        val sprTable = env.get("spr")
        val sdrawFunc = sprTable.get("sdraw")

        parameters.clipper.set(10, 20, 60, 70)
        sdrawFunc.invoke(
            arrayOf(
                valueOf(10),
                valueOf(20),
            ),
        )

        virtualFrameBuffer.manager.consumeAllBatches { key, batch ->
            assertEquals(10, key.clipper?.left)
            assertEquals(20, key.clipper?.top)
            assertEquals(60, key.clipper?.width)
            assertEquals(70, key.clipper?.height)
        }
    }

    @Test
    fun sdraw_passes_correct_palette_to_batch() {
        val sheet1 = createSpriteSheet(0)
        val colorPalette = createColorPalette()
        val parameters = FrameBufferParameters(100, 100, colorPalette)
        val virtualFrameBuffer = TestVirtualFrameBuffer(parameters)
        val resourceAccess = TestGameResourceAccess(listOf(sheet1))
        val gameOptions = GameOptions(100, 100)

        val lib = SprLib(virtualFrameBuffer, resourceAccess, gameOptions)
        val env = LuaTable()
        val packageTable = LuaTable()
        packageTable.set("loaded", LuaTable())
        env.set("package", packageTable)
        lib.call(valueOf("test"), env)

        val sprTable = env.get("spr")
        val sdrawFunc = sprTable.get("sdraw")

        parameters.blender.pal(0, 3)
        parameters.blender.pal(1, 2)
        sdrawFunc.invoke(
            arrayOf(
                valueOf(10),
                valueOf(20),
            ),
        )

        virtualFrameBuffer.manager.consumeAllBatches { key, batch ->
            assertEquals(3, key.palette[0])
            assertEquals(2, key.palette[1])
        }
    }

    @Test
    fun sdraw_passes_correct_flip_flags_to_batch() {
        val sheet1 = createSpriteSheet(0)
        val colorPalette = createColorPalette()
        val parameters = FrameBufferParameters(100, 100, colorPalette)
        val virtualFrameBuffer = TestVirtualFrameBuffer(parameters)
        val resourceAccess = TestGameResourceAccess(listOf(sheet1))
        val gameOptions = GameOptions(100, 100)

        val lib = SprLib(virtualFrameBuffer, resourceAccess, gameOptions)
        val env = LuaTable()
        val packageTable = LuaTable()
        packageTable.set("loaded", LuaTable())
        env.set("package", packageTable)
        lib.call(valueOf("test"), env)

        val sprTable = env.get("spr")
        val sdrawFunc = sprTable.get("sdraw")

        sdrawFunc.invoke(
            arrayOf(
                valueOf(10),
                valueOf(20),
                valueOf(0),
                valueOf(0),
                valueOf(16),
                valueOf(16),
                valueOf(true),
                valueOf(true),
            ),
        )

        virtualFrameBuffer.manager.consumeAllBatches { key, batch ->
            val uvs = batch.uvs.take(12).toList()
            assertTrue(uvs.any { it == 16f }, "FlipX/Y should produce UVs with max value")
        }
    }

    @Test
    fun different_spritesheets_create_different_batches() {
        val sheet1 = createSpriteSheet(0)
        val sheet2 = createSpriteSheet(1)
        val colorPalette = createColorPalette()
        val parameters = FrameBufferParameters(100, 100, colorPalette)
        val virtualFrameBuffer = TestVirtualFrameBuffer(parameters)
        val resourceAccess = TestGameResourceAccess(listOf(sheet1, sheet2))
        val gameOptions = GameOptions(100, 100)

        val lib = SprLib(virtualFrameBuffer, resourceAccess, gameOptions)
        val env = LuaTable()
        val packageTable = LuaTable()
        packageTable.set("loaded", LuaTable())
        env.set("package", packageTable)
        lib.call(valueOf("test"), env)

        val sprTable = env.get("spr")
        val sheetFunc = sprTable.get("sheet")
        val sdrawFunc = sprTable.get("sdraw")

        sdrawFunc.invoke(
            arrayOf(valueOf(10), valueOf(20)),
        )

        sheetFunc.call(valueOf(1))
        sdrawFunc.invoke(
            arrayOf(valueOf(50), valueOf(50)),
        )

        var batchCount = 0
        virtualFrameBuffer.manager.consumeAllBatches { key, batch ->
            batchCount++
        }

        assertEquals(2, batchCount)
    }

    @Test
    fun different_clips_create_different_batches() {
        val sheet1 = createSpriteSheet(0)
        val colorPalette = createColorPalette()
        val parameters = FrameBufferParameters(100, 100, colorPalette)
        val virtualFrameBuffer = TestVirtualFrameBuffer(parameters)
        val resourceAccess = TestGameResourceAccess(listOf(sheet1))
        val gameOptions = GameOptions(100, 100)

        val lib = SprLib(virtualFrameBuffer, resourceAccess, gameOptions)
        val env = LuaTable()
        val packageTable = LuaTable()
        packageTable.set("loaded", LuaTable())
        env.set("package", packageTable)
        lib.call(valueOf("test"), env)

        val sprTable = env.get("spr")
        val sdrawFunc = sprTable.get("sdraw")

        parameters.clipper.set(0, 0, 50, 50)
        sdrawFunc.invoke(
            arrayOf(valueOf(10), valueOf(20)),
        )

        parameters.clipper.set(10, 10, 30, 30)
        sdrawFunc.invoke(
            arrayOf(valueOf(50), valueOf(50)),
        )

        var batchCount = 0
        virtualFrameBuffer.manager.consumeAllBatches { key, batch ->
            batchCount++
        }

        assertEquals(2, batchCount)
    }

    @Test
    fun different_palettes_create_different_batches() {
        val sheet1 = createSpriteSheet(0)
        val colorPalette = createColorPalette()
        val parameters = FrameBufferParameters(100, 100, colorPalette)
        val virtualFrameBuffer = TestVirtualFrameBuffer(parameters)
        val resourceAccess = TestGameResourceAccess(listOf(sheet1))
        val gameOptions = GameOptions(100, 100)

        val lib = SprLib(virtualFrameBuffer, resourceAccess, gameOptions)
        val env = LuaTable()
        val packageTable = LuaTable()
        packageTable.set("loaded", LuaTable())
        env.set("package", packageTable)
        lib.call(valueOf("test"), env)

        val sprTable = env.get("spr")
        val sdrawFunc = sprTable.get("sdraw")

        sdrawFunc.invoke(
            arrayOf(valueOf(10), valueOf(20)),
        )

        parameters.blender.pal(0, 3)
        sdrawFunc.invoke(
            arrayOf(valueOf(50), valueOf(50)),
        )

        var batchCount = 0
        virtualFrameBuffer.manager.consumeAllBatches { key, batch ->
            batchCount++
        }

        assertEquals(2, batchCount)
    }

    @Test
    fun flip_flags_do_not_affect_batch_grouping() {
        val sheet1 = createSpriteSheet(0)
        val colorPalette = createColorPalette()
        val parameters = FrameBufferParameters(100, 100, colorPalette)
        val virtualFrameBuffer = TestVirtualFrameBuffer(parameters)
        val resourceAccess = TestGameResourceAccess(listOf(sheet1))
        val gameOptions = GameOptions(100, 100)

        val lib = SprLib(virtualFrameBuffer, resourceAccess, gameOptions)
        val env = LuaTable()
        val packageTable = LuaTable()
        packageTable.set("loaded", LuaTable())
        env.set("package", packageTable)
        lib.call(valueOf("test"), env)

        val sprTable = env.get("spr")
        val sdrawFunc = sprTable.get("sdraw")

        sdrawFunc.invoke(
            arrayOf(
                valueOf(10), valueOf(20),
                valueOf(0), valueOf(0), valueOf(16), valueOf(16),
                valueOf(false), valueOf(false),
            ),
        )

        sdrawFunc.invoke(
            arrayOf(
                valueOf(50), valueOf(50),
                valueOf(0), valueOf(0), valueOf(16), valueOf(16),
                valueOf(true), valueOf(true),
            ),
        )

        var batchCount = 0
        virtualFrameBuffer.manager.consumeAllBatches { key, batch ->
            batchCount++
            assertEquals(12, batch.numberOfVertex)
        }

        assertEquals(1, batchCount)
    }

    @Test
    fun palette_modification_after_draw_does_not_affect_submitted_batch() {
        val sheet1 = createSpriteSheet(0)
        val colorPalette = createColorPalette()
        val parameters = FrameBufferParameters(100, 100, colorPalette)
        val virtualFrameBuffer = TestVirtualFrameBuffer(parameters)
        val resourceAccess = TestGameResourceAccess(listOf(sheet1))
        val gameOptions = GameOptions(100, 100)

        val lib = SprLib(virtualFrameBuffer, resourceAccess, gameOptions)
        val env = LuaTable()
        val packageTable = LuaTable()
        packageTable.set("loaded", LuaTable())
        env.set("package", packageTable)
        lib.call(valueOf("test"), env)

        val sprTable = env.get("spr")
        val sdrawFunc = sprTable.get("sdraw")

        sdrawFunc.invoke(
            arrayOf(valueOf(10), valueOf(20)),
        )

        var originalPalette: Array<Int>? = null
        virtualFrameBuffer.manager.consumeAllBatches { key, batch ->
            originalPalette = key.palette.copyOf()
        }

        parameters.blender.pal(0, 3)
        parameters.blender.pal(1, 2)
        sdrawFunc.invoke(
            arrayOf(valueOf(50), valueOf(50)),
        )

        virtualFrameBuffer.manager.consumeAllBatches { key, batch ->
            assertFalse(originalPalette?.contentHashCode() == key.palette.contentHashCode())
            assertEquals(0, originalPalette?.get(0))
            assertEquals(3, key.palette[0])
        }
    }
}
