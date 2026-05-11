package com.github.minigdx.tiny.input

import com.github.minigdx.tiny.engine.GameOptions
import com.github.minigdx.tiny.platform.WindowManager
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class MouseProjectTest {

    @Test
    fun `project maps center coordinate correctly`() {
        val gameOptions = GameOptions(
            width = 100,
            height = 100,
            zoom = 2,
            gutter = 0 to 0,
        )
        val windowManager = WindowManager(
            windowWidth = 200,
            windowHeight = 200,
            screenWidth = 200,
            screenHeight = 200,
        )
        val projector = DefaultMouseProject(gameOptions, windowManager)

        val result = projector.project(100f, 100f)

        assertNotNull(result)
        assertEquals(50f, result.x)
        assertEquals(50f, result.y)
    }

    @Test
    fun `project handles gutter correctly`() {
        val gameOptions = GameOptions(
            width = 100,
            height = 100,
            zoom = 2,
            gutter = 10 to 10,
        )
        val windowManager = WindowManager(
            windowWidth = 240,
            windowHeight = 240,
            screenWidth = 240,
            screenHeight = 240,
        )
        val projector = DefaultMouseProject(gameOptions, windowManager)

        val gutterX = 10 * 2
        val gutterY = 10 * 2

        val result = projector.project(gutterX.toFloat() + 20f, gutterY.toFloat() + 30f)

        assertNotNull(result)
        assertEquals(10f, result.x)
        assertEquals(15f, result.y)
    }

    @Test
    fun `project handles different zoom levels`() {
        val gameOptions = GameOptions(
            width = 100,
            height = 100,
            zoom = 4,
            gutter = 0 to 0,
        )
        val windowManager = WindowManager(
            windowWidth = 400,
            windowHeight = 400,
            screenWidth = 400,
            screenHeight = 400,
        )
        val projector = DefaultMouseProject(gameOptions, windowManager)

        val result = projector.project(200f, 100f)

        assertNotNull(result)
        assertEquals(50f, result.x)
        assertEquals(25f, result.y)
    }

    @Test
    fun `project handles non 16 by 9 canvas`() {
        val gameOptions = GameOptions(
            width = 80,
            height = 60,
            zoom = 2,
            gutter = 0 to 0,
        )
        val windowManager = WindowManager(
            windowWidth = 160,
            windowHeight = 120,
            screenWidth = 160,
            screenHeight = 120,
        )
        val projector = DefaultMouseProject(gameOptions, windowManager)

        val result = projector.project(80f, 60f)

        assertNotNull(result)
        assertEquals(40f, result.x)
        assertEquals(30f, result.y)
    }

    @Test
    fun `project returns null when outside game area`() {
        val gameOptions = GameOptions(
            width = 100,
            height = 100,
            zoom = 2,
            gutter = 0 to 0,
        )
        val windowManager = WindowManager(
            windowWidth = 200,
            windowHeight = 200,
            screenWidth = 200,
            screenHeight = 200,
        )
        val projector = DefaultMouseProject(gameOptions, windowManager)

        assertNull(projector.project(-1f, 50f))
        assertNull(projector.project(200f, 50f))
        assertNull(projector.project(50f, -1f))
        assertNull(projector.project(50f, 200f))
    }

    @Test
    fun `project handles boundary points`() {
        val gameOptions = GameOptions(
            width = 100,
            height = 100,
            zoom = 2,
            gutter = 0 to 0,
        )
        val windowManager = WindowManager(
            windowWidth = 200,
            windowHeight = 200,
            screenWidth = 200,
            screenHeight = 200,
        )
        val projector = DefaultMouseProject(gameOptions, windowManager)

        val corner = projector.project(0f, 0f)
        assertNotNull(corner)
        assertEquals(0f, corner.x)
        assertEquals(0f, corner.y)

        val inside = projector.project(199.9999f, 199.9999f)
        assertNotNull(inside)

        val outside = projector.project(200f, 200f)
        assertNull(outside)
    }

    @Test
    fun `project handles gutter and zoom together`() {
        val gameOptions = GameOptions(
            width = 100,
            height = 100,
            zoom = 3,
            gutter = 20 to 10,
        )
        val windowManager = WindowManager(
            windowWidth = 420,
            windowHeight = 360,
            screenWidth = 420,
            screenHeight = 360,
        )
        val projector = DefaultMouseProject(gameOptions, windowManager)

        val gutterX = 20 * 3
        val gutterY = 10 * 3

        val result = projector.project(gutterX.toFloat() + 150f, gutterY.toFloat() + 90f)

        assertNotNull(result)
        assertEquals(50f, result.x)
        assertEquals(30f, result.y)
    }

    @Test
    fun `unproject maps correctly`() {
        val gameOptions = GameOptions(
            width = 100,
            height = 100,
            zoom = 2,
            gutter = 10 to 10,
        )
        val windowManager = WindowManager(
            windowWidth = 240,
            windowHeight = 240,
            screenWidth = 240,
            screenHeight = 240,
        )
        val projector = DefaultMouseProject(gameOptions, windowManager)

        val result = projector.unproject(50, 30)

        val expectedX = (50 + 10) * 2
        val expectedY = (30 + 10) * 2

        assertEquals(expectedX.toFloat(), result.x)
        assertEquals(expectedY.toFloat(), result.y)
    }
}
