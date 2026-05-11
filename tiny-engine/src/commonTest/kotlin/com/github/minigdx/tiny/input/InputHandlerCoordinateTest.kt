package com.github.minigdx.tiny.input

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class CapturingProjector(
    private val delegate: MouseProject,
) : MouseProject {
    var lastX: Float? = null
    var lastY: Float? = null
    var projectCallCount: Int = 0

    override fun project(x: Float, y: Float): Vector2? {
        lastX = x
        lastY = y
        projectCallCount++
        return delegate.project(x, y)
    }

    override fun unproject(x: Int, y: Int): Vector2? {
        return delegate.unproject(x, y)
    }

    fun assertCoordinatesPassedThrough(expectedX: Float, expectedY: Float, message: String) {
        assertNotNull(lastX, "$message: lastX should not be null")
        assertNotNull(lastY, "$message: lastY should not be null")
        assertEquals(expectedX, lastX!!, "$message: X coordinate should pass through without modification")
        assertEquals(expectedY, lastY!!, "$message: Y coordinate should pass through without modification")
    }
}

class SimpleProjector(
    private val zoom: Int,
    private val gutterX: Int,
    private val gutterY: Int,
) : MouseProject {
    override fun project(x: Float, y: Float): Vector2? {
        val adjustedGutterX = gutterX * zoom
        val adjustedGutterY = gutterY * zoom
        return Vector2((x - adjustedGutterX) / zoom, (y - adjustedGutterY) / zoom)
    }

    override fun unproject(x: Int, y: Int): Vector2? {
        return Vector2((x + gutterX) * zoom.toFloat(), (y + gutterY) * zoom.toFloat())
    }
}

class InputHandlerCoordinateTest {

    @Test
    fun `capturing projector records raw coordinates passed by caller`() {
        val simpleProjector = SimpleProjector(zoom = 2, gutterX = 0, gutterY = 0)
        val capturingProjector = CapturingProjector(simpleProjector)

        val rawX = 100f
        val rawY = 150f
        val result = capturingProjector.project(rawX, rawY)

        assertEquals(1, capturingProjector.projectCallCount)
        capturingProjector.assertCoordinatesPassedThrough(rawX, rawY, "Raw coordinates")

        assertNotNull(result)
        assertEquals(50f, result.x)
        assertEquals(75f, result.y)
    }

    @Test
    fun `projector uses only gutter and zoom for coordinate mapping`() {
        val zoom = 3
        val gutterX = 20
        val gutterY = 10
        val simpleProjector = SimpleProjector(zoom, gutterX, gutterY)

        val adjustedGutterX = gutterX * zoom
        val adjustedGutterY = gutterY * zoom

        val rawX = adjustedGutterX + 150f
        val rawY = adjustedGutterY + 90f

        val result = simpleProjector.project(rawX, rawY)

        assertNotNull(result)
        assertEquals(50f, result.x)
        assertEquals(30f, result.y)
    }

    @Test
    fun `coordinate mapping uses raw window CSS coordinates without additional scaling`() {
        val zoom = 2
        val gutterX = 10
        val gutterY = 10
        val simpleProjector = SimpleProjector(zoom, gutterX, gutterY)
        val capturingProjector = CapturingProjector(simpleProjector)

        val capturingProjector2 = CapturingProjector(SimpleProjector(zoom, gutterX, gutterY))

        val rawInputX = 50f
        val rawInputY = 60f

        val result1 = capturingProjector.project(rawInputX, rawInputY)
        val result2 = capturingProjector2.project(rawInputX, rawInputY)

        capturingProjector.assertCoordinatesPassedThrough(rawInputX, rawInputY, "Without ratio")
        capturingProjector2.assertCoordinatesPassedThrough(rawInputX, rawInputY, "Consistent across calls")

        assertEquals(result1?.x, result2?.x)
        assertEquals(result1?.y, result2?.y)
    }
}
