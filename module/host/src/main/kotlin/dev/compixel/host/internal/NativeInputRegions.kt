package dev.compixel.host.internal

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import dev.compixel.host.UiLayer

/** Compose regions that leave unused wheel events available to their native controls. */
class NativeInputRegions {
    private var wheel: PointerEvent? = null
    private var region = -1

    @Composable
    fun modifier(id: Int): Modifier {
        val focus = LocalFocusManager.current
        return Modifier.pointerInput(this, id, focus) {
            awaitPointerEventScope {
                while (true) {
                    val event = awaitPointerEvent()
                    when (event.type) {
                        PointerEventType.Press -> focus.clearFocus()
                        PointerEventType.Scroll -> {
                            region = id
                            wheel = event
                        }
                    }
                }
            }
        }
    }

    fun scroll(
        layer: UiLayer<*, *>,
        x: Double,
        y: Double,
        sx: Double,
        sy: Double,
        canPass: (Int) -> Boolean,
    ): Boolean {
        wheel = null
        val consumed =
            try {
                val routed = layer.scroll(x, y, sx, sy)
                // Read the shared changes after all passes. A parent may scroll after its child saw the event.
                // If an overlay took the hit, no native region received this scroll.
                val event = wheel
                routed && (event == null || event.changes.any { it.isConsumed } || !canPass(region))
            } finally {
                wheel = null
            }
        return layer.handled(consumed)
    }
}
