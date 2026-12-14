package dev.compixel.testing.ui

import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import dev.compixel.platform.MouseButton
import dev.compixel.platform.PointerAction
import dev.compixel.platform.PointerInput
import dev.compixel.platform.UiCursor
import dev.compixel.ui.ore.button.OreButton
import dev.compixel.ui.ore.input.OreSlider
import dev.compixel.ui.ore.input.OreTextField
import dev.compixel.ui.ore.inventory.OreSlot
import dev.compixel.ui.ore.inventory.OreSlotGroup
import dev.compixel.ui.ore.overlay.OreWindow
import dev.compixel.ui.ore.overlay.OreWindowState
import dev.compixel.ui.ore.scroll.OreScrollTrack
import kotlin.test.assertEquals
import org.junit.jupiter.api.Test

class OreCursorTest {
    @Test
    fun `ore controls expose semantic cursors and slots keep the default arrow`() {
        val text = mutableStateOf("hello")
        val slider = mutableFloatStateOf(0.5f)
        ColumnFixture { bound ->
            OreButton("Enabled", onClick = {}, modifier = bound("btn-on"))
            OreButton("Disabled", onClick = {}, modifier = bound("btn-off"), enabled = false)
            OreTextField(text.value, { text.value = it }, modifier = bound("field-on").width(140.dp))
            OreTextField(text.value, { text.value = it }, modifier = bound("field-off").width(140.dp), enabled = false)
            OreSlider(slider.floatValue, { slider.floatValue = it }, modifier = bound("slider-on").width(140.dp))
            OreSlider(
                slider.floatValue,
                { slider.floatValue = it },
                modifier = bound("slider-off").width(140.dp),
                enabled = false,
            )
            OreSlotGroup { OreSlot(modifier = bound("slot")) {} }
            OreScrollTrack(
                position = 0,
                maximum = 10,
                visibleFraction = 0.25f,
                onPositionChange = {},
                modifier = bound("scrollbar").height(60.dp),
            )
        }
            .use { fixture ->
                fun hover(name: String): UiCursor {
                    val p = fixture.point(name)
                    fixture.session.pointer(PointerInput(PointerAction.MOVE, p.x, p.y))
                    fixture.frame()
                    return fixture.session.cursor
                }

                assertEquals(UiCursor.HAND, hover("btn-on"))
                assertEquals(UiCursor.NOT_ALLOWED, hover("btn-off"))
                assertEquals(UiCursor.TEXT, hover("field-on"))
                assertEquals(UiCursor.NOT_ALLOWED, hover("field-off"))
                assertEquals(UiCursor.HAND, hover("slider-on"))
                assertEquals(UiCursor.NOT_ALLOWED, hover("slider-off"))
                assertEquals(UiCursor.DEFAULT, hover("slot"))
                assertEquals(UiCursor.DEFAULT, hover("scrollbar"))
                val sb = fixture.point("scrollbar")
                fixture.session.pointer(PointerInput(PointerAction.PRESS, sb.x, sb.y, MouseButton.LEFT))
                fixture.frame()
                assertEquals(UiCursor.DEFAULT, fixture.session.cursor)
                fixture.session.pointer(PointerInput(PointerAction.RELEASE, sb.x, sb.y, MouseButton.LEFT))
                fixture.frame()

                // Dragging an enabled slider switches to horizontal resize cursor.
                val sp = fixture.point("slider-on")
                fixture.session.pointer(PointerInput(PointerAction.MOVE, sp.x, sp.y))
                fixture.session.pointer(PointerInput(PointerAction.PRESS, sp.x, sp.y, MouseButton.LEFT))
                fixture.frame()
                assertEquals(UiCursor.RESIZE_EW, fixture.session.cursor)
                fixture.session.pointer(PointerInput(PointerAction.RELEASE, sp.x, sp.y, MouseButton.LEFT))
                fixture.frame()
                assertEquals(UiCursor.HAND, fixture.session.cursor)
            }
    }

    @Test
    fun `ore floating window keeps default cursor on titlebar and uses directional resize cursors on edges and corners`() {
        val windowState = OreWindowState(initialPosition = DpOffset(40.dp, 40.dp), initialSize = DpSize(180.dp, 120.dp))
        BoxFixture { _ -> OreWindow("Inspector", onClose = {}, state = windowState) {} }
            .use { fixture ->
                fun hoverAt(x: Float, y: Float): UiCursor {
                    fixture.session.pointer(PointerInput(PointerAction.MOVE, x, y))
                    fixture.frame()
                    return fixture.session.cursor
                }

                // Titlebar drag area (y = 50, x = 100) stays DEFAULT (arrow)
                assertEquals(UiCursor.DEFAULT, hoverAt(100f, 50f))
                // Left edge (x = 41, y = 100) -> RESIZE_EW
                assertEquals(UiCursor.RESIZE_EW, hoverAt(41f, 100f))
                // Bottom edge (x = 120, y = 159) -> RESIZE_NS
                assertEquals(UiCursor.RESIZE_NS, hoverAt(120f, 159f))
                // Top-left & bottom-right corners -> RESIZE_NWSE
                assertEquals(UiCursor.RESIZE_NWSE, hoverAt(41f, 41f))
                assertEquals(UiCursor.RESIZE_NWSE, hoverAt(219f, 159f))
                // Top-right & bottom-left corners -> RESIZE_NESW
                assertEquals(UiCursor.RESIZE_NESW, hoverAt(219f, 41f))
                assertEquals(UiCursor.RESIZE_NESW, hoverAt(41f, 159f))
                // Outside window -> DEFAULT
                assertEquals(UiCursor.DEFAULT, hoverAt(10f, 10f))
            }
    }
}
