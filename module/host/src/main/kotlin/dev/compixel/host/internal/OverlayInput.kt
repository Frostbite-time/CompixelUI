package dev.compixel.host.internal

import dev.compixel.host.UiLayer
import dev.compixel.platform.MouseButton

/** The same gate is used by early loader hooks and by screens called directly. A miss never dispatches. */
val UiLayer<*, *>.overlays: OverlayInput
    get() = overlayInput

class OverlayInput internal constructor(private val layer: UiLayer<*, *>) {
    private val keys = mutableMapOf<Int, Any>()
    private val active
        get() = if (layer.shown) layer.session else null

    internal fun reset() = keys.clear()

    val captured
        get() = active?.overlayGesture == true

    val modal
        get() = active?.modalOverlay == true

    val keyboard
        get() = active?.hasKeyboardOverlay == true

    /** Current layout only. Safe during frame preparation and native tooltip drawing. */
    fun covers(x: Double, y: Double): Boolean = captured || hit(x, y, press = false, prepare = false)

    private fun hit(x: Double, y: Double, press: Boolean, prepare: Boolean): Boolean {
        val metrics = layer.metrics ?: return false
        return active?.overlayAt(metrics.pixelX(x), metrics.pixelY(y), press, prepare) == true
    }

    fun press(x: Double, y: Double, button: MouseButton?): Boolean {
        if (button == null || !hit(x, y, press = true, prepare = true)) return false
        layer.handled(layer.press(x, y, button))
        return true
    }

    fun release(x: Double, y: Double, button: MouseButton?): Boolean {
        if (button == null || !captured) return false
        layer.handled(layer.release(x, y, button))
        return true
    }

    fun drag(x: Double, y: Double): Boolean {
        if (!captured) return false
        layer.handled(layer.move(x, y))
        return true
    }

    fun scroll(x: Double, y: Double, dx: Double, dy: Double): Boolean {
        if (!hit(x, y, press = false, prepare = true)) return captured
        layer.handled(layer.scroll(x, y, dx, dy))
        return true
    }

    /** Focused overlays own even unbound keys. A dismissal consumes the rest of the same physical key. */
    fun key(code: Int, pressed: Boolean, dispatch: () -> Boolean): Boolean {
        val owner = active?.keyboardOverlayToken
        val previous = if (pressed) keys[code] else keys.remove(code)
        if (previous != null && previous !== owner) return true
        if (owner == null) return false
        if (pressed) keys[code] = owner
        if (pressed || previous != null) layer.handled(dispatch())
        return true
    }

    fun text(dispatch: () -> Boolean): Boolean {
        if (!keyboard) return false
        layer.handled(dispatch())
        return true
    }
}
