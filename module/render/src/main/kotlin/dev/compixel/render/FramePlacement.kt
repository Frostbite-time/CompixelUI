package dev.compixel.render

/**
 * Screen-space placement and active content sub-rectangle for a [RecordedFrame] whose backing surface may be smaller
 * than the host framebuffer (tight-bounds overlay) and/or larger than the active content (bucketed surface reuse).
 *
 * All coordinates are in framebuffer pixels with origin at top-left.
 */
data class FramePlacement(
    val x: Int,
    val y: Int,
    val contentWidth: Int,
    val contentHeight: Int,
    val surfaceWidth: Int,
    val surfaceHeight: Int,
) {
    init {
        require(contentWidth > 0 && contentHeight > 0) {
            "Content dimensions must be positive: ${contentWidth}x$contentHeight"
        }
        require(surfaceWidth >= contentWidth && surfaceHeight >= contentHeight) {
            "Surface (${surfaceWidth}x$surfaceHeight) must cover content (${contentWidth}x$contentHeight)"
        }
    }

    /** Normalized right UV edge for the active content inside the bucketed surface. */
    val uMax: Float
        get() = contentWidth.toFloat() / surfaceWidth.toFloat()

    /** Normalized bottom UV edge (in top-down space) for the active content inside the bucketed surface. */
    val vMax: Float
        get() = contentHeight.toFloat() / surfaceHeight.toFloat()

    fun isFullScreen(framebufferWidth: Int, framebufferHeight: Int): Boolean =
        x == 0 &&
            y == 0 &&
            contentWidth == framebufferWidth &&
            contentHeight == framebufferHeight &&
            surfaceWidth == framebufferWidth &&
            surfaceHeight == framebufferHeight
}
