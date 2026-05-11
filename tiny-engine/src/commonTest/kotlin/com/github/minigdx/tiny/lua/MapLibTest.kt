package com.github.minigdx.tiny.lua

import com.github.minigdx.tiny.engine.GameOptions
import com.github.minigdx.tiny.engine.GameResourceAccess
import com.github.minigdx.tiny.graphic.ColorPalette
import com.github.minigdx.tiny.graphic.FrameBufferParameters
import com.github.minigdx.tiny.graphic.PixelArray
import com.github.minigdx.tiny.render.VirtualFrameBuffer
import com.github.minigdx.tiny.resources.GameLevel
import com.github.minigdx.tiny.resources.GameScript
import com.github.minigdx.tiny.resources.ResourceType
import com.github.minigdx.tiny.resources.Sound
import com.github.minigdx.tiny.resources.SpriteSheet
import com.github.minigdx.tiny.resources.ldtk.CustomField
import com.github.minigdx.tiny.resources.ldtk.Entity
import com.github.minigdx.tiny.resources.ldtk.Layer
import com.github.minigdx.tiny.resources.ldtk.Ldtk
import com.github.minigdx.tiny.resources.ldtk.Level
import com.github.minigdx.tiny.resources.ldtk.Tile
import com.github.minigdx.tiny.resources.ldtk.WorldLayout
import dev.mokkery.mock
import org.luaj.vm2.Globals
import org.luaj.vm2.LuaTable
import org.luaj.vm2.LuaValue
import org.luaj.vm2.LuaValue.Companion.valueOf
import org.luaj.vm2.LoadState
import org.luaj.vm2.compiler.LuaC
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class TestGameResourceAccessForMap(
    private val level: GameLevel?,
) : GameResourceAccess {
    override val bootSpritesheet: SpriteSheet? = null
    override val currentScript: GameScript? = null

    override fun setCurrentScript(index: Int): Pair<GameScript?, GameScript> {
        throw UnsupportedOperationException("Not needed for test")
    }

    override fun findSpritesheet(index: Int): SpriteSheet? = null

    override fun findSpritesheet(name: String): SpriteSheet? = null

    override fun newSpritesheetIndex(): Int = 0

    override fun saveSpritesheet(sheet: SpriteSheet) {}

    override fun findLevel(index: Int): GameLevel? = level

    override fun findSound(index: Int): Sound? = null

    override fun findSound(name: String): Sound? = null

    override fun findGameScript(name: String): GameScript? = null

    override fun findFontSpritesheet(index: Int): SpriteSheet? = null

    override fun findFontSpritesheet(name: String): SpriteSheet? = null
}

class TestVirtualFrameBufferForMap(
    private val parameters: FrameBufferParameters,
) : VirtualFrameBuffer {

    val drawnTiles = mutableListOf<Triple<Int, Int, Int>>()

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
        drawnTiles.add(Triple(destinationX, destinationY, sourceWidth))
    }
}

class MapLibTest {

    private fun createTestLevel(
        withOffset: Boolean = false,
        differentGridSize: Boolean = false,
        withEntities: Boolean = false,
        withIntGrid: Boolean = false,
    ): GameLevel {
        val offsetX = if (withOffset) -10 else 0
        val offsetY = if (withOffset) -20 else 0
        val gridSize = if (differentGridSize) 16 else 8

        val layers = mutableListOf<Layer>()

        if (withIntGrid) {
            layers.add(
                Layer.IntGrid(
                    __identifier = "Collision",
                    __cWid = 40,
                    __cHei = 23,
                    __gridSize = gridSize,
                    __pxTotalOffsetX = offsetX,
                    __pxTotalOffsetY = offsetY,
                    seed = 0,
                    intGridCsv = List(40 * 23) { index ->
                        if (index in 100..110) 1 else 0
                    },
                )
            )
        }

        layers.add(
            Layer.TilesLayer(
                __identifier = "Background",
                __cWid = 40,
                __cHei = 23,
                __gridSize = gridSize,
                __pxTotalOffsetX = offsetX,
                __pxTotalOffsetY = offsetY,
                seed = 0,
                gridTiles = listOf(
                    Tile(a = 1f, f = 0, px = listOf(0, 0), src = listOf(0, 0), t = 0),
                    Tile(a = 1f, f = 0, px = listOf(gridSize, 0), src = listOf(gridSize, 0), t = 1),
                ),
                __tilesetRelPath = "test.png",
            )
        )

        if (withEntities) {
            layers.add(
                Layer.EntitiesLayer(
                    __identifier = "Entities",
                    __cWid = 40,
                    __cHei = 23,
                    __gridSize = gridSize,
                    __pxTotalOffsetX = offsetX,
                    __pxTotalOffsetY = offsetY,
                    seed = 0,
                    entityInstances = listOf(
                        Entity(
                            __grid = listOf(2, 3),
                            __identifier = "Player",
                            __pivot = listOf(0f, 0f),
                            fieldInstances = emptyList(),
                            height = 16,
                            width = 16,
                            iid = "test-entity-1",
                            px = listOf(2 * gridSize, 3 * gridSize),
                        )
                    ),
                )
            )
        }

        val ldtk = Ldtk(
            iid = "test-world",
            worldLayout = WorldLayout.Free,
            levels = listOf(
                Level(
                    identifier = "TestLevel",
                    iid = "test-level-1",
                    worldX = 0,
                    worldY = 0,
                    layerInstances = layers,
                    fieldInstances = emptyList(),
                )
            ),
        )

        val spritesheet = SpriteSheet(
            version = 0,
            index = 0,
            name = "test",
            type = ResourceType.GAME_SPRITESHEET,
            pixels = PixelArray(256, 256),
            width = 256,
            height = 256,
        )

        return GameLevel(
            version = 0,
            index = 0,
            name = "test.ldtk",
            reload = false,
            ldtk = ldtk,
            tilesset = mapOf("test.png" to spritesheet),
        )
    }

    private fun setupMapLib(level: GameLevel?): Pair<MapLib, TestVirtualFrameBufferForMap> {
        val gameOptions = GameOptions(
            width = 320,
            height = 180,
            spriteSize = 8 to 8,
            colors = listOf("#000000", "#FFFFFF"),
            gameScripts = emptyList(),
            spriteSheets = emptyList(),
        )

        val frameBufferParameters = FrameBufferParameters(
            width = 320,
            height = 180,
            palette = ColorPalette(gameOptions.colors()),
        )

        val virtualFrameBuffer = TestVirtualFrameBufferForMap(frameBufferParameters)
        val resourceAccess = TestGameResourceAccessForMap(level)

        return MapLib(resourceAccess, gameOptions, virtualFrameBuffer) to virtualFrameBuffer
    }

    @Test
    fun `test tile rendering with layer offset`() {
        val level = createTestLevel(withOffset = true)
        val (mapLib, frameBuffer) = setupMapLib(level)

        val globals = Globals()
        LoadState.install(globals)
        LuaC.install(globals)

        val env = LuaTable()
        mapLib.call(valueOf("map"), env)
        val map = env["map"]

        map["draw"].call()

        assertEquals(2, frameBuffer.drawnTiles.size)
        assertEquals(Triple(-10, -20, 8), frameBuffer.drawnTiles[0])
        assertEquals(Triple(-2, -20, 8), frameBuffer.drawnTiles[1])
    }

    @Test
    fun `test tile rendering without layer offset`() {
        val level = createTestLevel(withOffset = false)
        val (mapLib, frameBuffer) = setupMapLib(level)

        val globals = Globals()
        LoadState.install(globals)
        LuaC.install(globals)

        val env = LuaTable()
        mapLib.call(valueOf("map"), env)
        val map = env["map"]

        map["draw"].call()

        assertEquals(2, frameBuffer.drawnTiles.size)
        assertEquals(Triple(0, 0, 8), frameBuffer.drawnTiles[0])
        assertEquals(Triple(8, 0, 8), frameBuffer.drawnTiles[1])
    }

    @Test
    fun `test entity position is level coordinate regardless of layer offset`() {
        val level = createTestLevel(withOffset = true, withEntities = true)
        val (mapLib, _) = setupMapLib(level)

        val globals = Globals()
        LoadState.install(globals)
        LuaC.install(globals)

        val env = LuaTable()
        mapLib.call(valueOf("map"), env)
        val map = env["map"]

        val entities = map["entities"].call()
        val playerEntities = entities["Player"]

        assertNotNull(playerEntities)
        assertEquals(1, playerEntities.length())

        val player = playerEntities[1]
        assertEquals(16, player["x"].toint())
        assertEquals(24, player["y"].toint())
        assertEquals(2, player["cx"].toint())
        assertEquals(3, player["cy"].toint())
    }

    @Test
    fun `test entity position without layer offset`() {
        val level = createTestLevel(withOffset = false, withEntities = true)
        val (mapLib, _) = setupMapLib(level)

        val globals = Globals()
        LoadState.install(globals)
        LuaC.install(globals)

        val env = LuaTable()
        mapLib.call(valueOf("map"), env)
        val map = env["map"]

        val entities = map["entities"].call()
        val playerEntities = entities["Player"]

        assertNotNull(playerEntities)
        assertEquals(1, playerEntities.length())

        val player = playerEntities[1]
        assertEquals(16, player["x"].toint())
        assertEquals(24, player["y"].toint())
        assertEquals(2, player["cx"].toint())
        assertEquals(3, player["cy"].toint())
    }

    @Test
    fun `test from method with default grid size`() {
        val level = createTestLevel()
        val (mapLib, _) = setupMapLib(level)

        val globals = Globals()
        LoadState.install(globals)
        LuaC.install(globals)

        val env = LuaTable()
        mapLib.call(valueOf("map"), env)
        val map = env["map"]

        val result = map["from"].call(valueOf(2), valueOf(3))

        assertEquals(16, result["x"].toint())
        assertEquals(24, result["y"].toint())
    }

    @Test
    fun `test from method with different grid size layer`() {
        val level = createTestLevel(differentGridSize = true)
        val (mapLib, _) = setupMapLib(level)

        val globals = Globals()
        LoadState.install(globals)
        LuaC.install(globals)

        val env = LuaTable()
        mapLib.call(valueOf("map"), env)
        val map = env["map"]

        val result = map["from"].call(valueOf(2), valueOf(3), valueOf("Background"))

        assertEquals(32, result["x"].toint())
        assertEquals(48, result["y"].toint())
    }

    @Test
    fun `test from method with layer offset`() {
        val level = createTestLevel(withOffset = true)
        val (mapLib, _) = setupMapLib(level)

        val globals = Globals()
        LoadState.install(globals)
        LuaC.install(globals)

        val env = LuaTable()
        mapLib.call(valueOf("map"), env)
        val map = env["map"]

        val result = map["from"].call(valueOf(2), valueOf(3), valueOf("Background"))

        assertEquals(6, result["x"].toint())
        assertEquals(4, result["y"].toint())
    }

    @Test
    fun `test to method with default grid size`() {
        val level = createTestLevel()
        val (mapLib, _) = setupMapLib(level)

        val globals = Globals()
        LoadState.install(globals)
        LuaC.install(globals)

        val env = LuaTable()
        mapLib.call(valueOf("map"), env)
        val map = env["map"]

        val result = map["to"].call(valueOf(16), valueOf(24))

        assertEquals(2, result["cx"].toint())
        assertEquals(3, result["cy"].toint())
    }

    @Test
    fun `test to method with different grid size layer`() {
        val level = createTestLevel(differentGridSize = true)
        val (mapLib, _) = setupMapLib(level)

        val globals = Globals()
        LoadState.install(globals)
        LuaC.install(globals)

        val env = LuaTable()
        mapLib.call(valueOf("map"), env)
        val map = env["map"]

        val result = map["to"].call(valueOf(32), valueOf(48), valueOf("Background"))

        assertEquals(2, result["cx"].toint())
        assertEquals(3, result["cy"].toint())
    }

    @Test
    fun `test to method with layer offset`() {
        val level = createTestLevel(withOffset = true)
        val (mapLib, _) = setupMapLib(level)

        val globals = Globals()
        LoadState.install(globals)
        LuaC.install(globals)

        val env = LuaTable()
        mapLib.call(valueOf("map"), env)
        val map = env["map"]

        val result = map["to"].call(valueOf(6), valueOf(4), valueOf("Background"))

        assertEquals(2, result["cx"].toint())
        assertEquals(3, result["cy"].toint())
    }

    @Test
    fun `test flag method with layer offset`() {
        val level = createTestLevel(withOffset = true, withIntGrid = true)
        val (mapLib, _) = setupMapLib(level)

        val globals = Globals()
        LoadState.install(globals)
        LuaC.install(globals)

        val env = LuaTable()
        mapLib.call(valueOf("map"), env)
        val map = env["map"]

        val result = map["flag"].call(valueOf(20), valueOf(0))

        assertEquals(1, result.toint())
    }

    @Test
    fun `test flag method without layer offset`() {
        val level = createTestLevel(withOffset = false, withIntGrid = true)
        val (mapLib, _) = setupMapLib(level)

        val globals = Globals()
        LoadState.install(globals)
        LuaC.install(globals)

        val env = LuaTable()
        mapLib.call(valueOf("map"), env)
        val map = env["map"]

        val result = map["flag"].call(valueOf(20), valueOf(20))

        assertEquals(1, result.toint())
    }

    @Test
    fun `test cflag method`() {
        val level = createTestLevel(withIntGrid = true)
        val (mapLib, _) = setupMapLib(level)

        val globals = Globals()
        LoadState.install(globals)
        LuaC.install(globals)

        val env = LuaTable()
        mapLib.call(valueOf("map"), env)
        val map = env["map"]

        val result = map["cflag"].call(valueOf(20), valueOf(2))

        assertEquals(1, result.toint())
    }
}
