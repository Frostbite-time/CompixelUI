package dev.compixel.bridge

import dev.compixel.render.FramePlacement
import dev.compixel.render.RecordedFrame

/** Owned recordings. A missing recording reuses its last output. No placement hides the overlay. */
class RecordedLayers(
    val main: RecordedFrame?,
    val overlay: RecordedFrame?,
    val overlayPlacement: FramePlacement?,
) : AutoCloseable {
    val hasOverlay: Boolean
        get() = overlayPlacement != null

    override fun close() {
        try {
            main?.close()
        } finally {
            overlay?.close()
        }
    }
}
