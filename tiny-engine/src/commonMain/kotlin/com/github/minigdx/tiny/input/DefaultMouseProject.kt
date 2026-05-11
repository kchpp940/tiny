package com.github.minigdx.tiny.input

import com.github.minigdx.tiny.Pixel
import com.github.minigdx.tiny.engine.GameOptions
import com.github.minigdx.tiny.platform.WindowManager

class DefaultMouseProject(
    private val gameOptions: GameOptions,
    private val windowManager: WindowManager,
) : MouseProject {

    override fun project(
        x: Float,
        y: Float,
    ): Vector2? {
        val gutterX = gameOptions.gutter.first * gameOptions.zoom
        val gutterY = gameOptions.gutter.second * gameOptions.zoom

        val screenWidth = gameOptions.width * gameOptions.zoom
        val screenHeight = gameOptions.height * gameOptions.zoom

        if (x < gutterX || x >= gutterX + screenWidth || y < gutterY || y >= gutterY + screenHeight) {
            return null
        }

        val gameX = (x - gutterX) / gameOptions.zoom
        val gameY = (y - gutterY) / gameOptions.zoom

        return Vector2(gameX, gameY)
    }

    override fun unproject(
        x: Pixel,
        y: Pixel,
    ): Vector2 {
        val gutterX = gameOptions.gutter.first * gameOptions.zoom
        val gutterY = gameOptions.gutter.second * gameOptions.zoom

        val screenX = (x + gameOptions.gutter.first) * gameOptions.zoom
        val screenY = (y + gameOptions.gutter.second) * gameOptions.zoom

        return Vector2(screenX.toFloat(), screenY.toFloat())
    }
}