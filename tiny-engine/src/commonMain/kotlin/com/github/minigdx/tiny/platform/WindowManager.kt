package com.github.minigdx.tiny.platform

/**
 * Configuration of the window in which the game is displayed.
 */
class WindowManager(
    /**
     * Width of the window (in window coordinates)
     */
    val windowWidth: Int,
    /**
     * Height of the window (in window coordinates)
     */
    val windowHeight: Int,
    /**
     * Width of the window on the screen (in framebuffer pixels, resolution dependent)
     */
    screenWidth: Int,
    /**
     * Height of the window on the screen (in framebuffer pixels, resolution dependent)
     */
    screenHeight: Int,
) {
    var screenWidth: Int = screenWidth
        private set

    var screenHeight: Int = screenHeight
        private set

    var ratioWidth: Float = screenWidth.toFloat() / windowWidth.toFloat()
        private set

    var ratioHeight: Float = screenHeight.toFloat() / windowHeight.toFloat()
        private set

    /**
     * Update screen dimensions when DPI changes (e.g., moving between Retina and standard displays).
     */
    fun updateScreenDimensions(
        newWidth: Int,
        newHeight: Int,
    ) {
        screenWidth = newWidth
        screenHeight = newHeight
        ratioWidth = newWidth.toFloat() / windowWidth.toFloat()
        ratioHeight = newHeight.toFloat() / windowHeight.toFloat()
    }
}
