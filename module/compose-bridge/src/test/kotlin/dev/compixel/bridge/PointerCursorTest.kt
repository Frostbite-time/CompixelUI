@file:OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)

package dev.compixel.bridge

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import dev.compixel.platform.MemoryClipboard
import dev.compixel.platform.PointerAction
import dev.compixel.platform.PointerInput
import dev.compixel.platform.UiCursor
import dev.compixel.platform.UiCursorCarrier
import dev.compixel.platform.UiThread
import dev.compixel.platform.Viewport
import java.awt.Cursor as AwtCursor
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class PointerCursorTest {
    private val thread = UiThread.current()

    private fun newBridge(w: Int = 240, h: Int = 180): SceneBridge =
        SceneBridge(Viewport(w, h, 1f), MemoryClipboard(), thread)

    private object TestNotAllowed : PointerIcon, UiCursorCarrier {
        override val uiCursor = UiCursor.NOT_ALLOWED
    }

    @Test
    fun `pointerHoverIcon maps standard Compose, AWT resize, and carrier icons and resets on exit or focus loss`() {
        newBridge().use { bridge ->
            bridge.setContent {
                Box(Modifier.fillMaxSize()) {
                    Box(Modifier.offset(10.dp, 10.dp).size(30.dp).pointerHoverIcon(PointerIcon.Hand))
                    Box(Modifier.offset(50.dp, 10.dp).size(30.dp).pointerHoverIcon(PointerIcon.Text))
                    Box(Modifier.offset(90.dp, 10.dp).size(30.dp).pointerHoverIcon(PointerIcon.Crosshair))
                    Box(
                        Modifier.offset(130.dp, 10.dp)
                            .size(30.dp)
                            .pointerHoverIcon(PointerIcon(AwtCursor.getPredefinedCursor(AwtCursor.E_RESIZE_CURSOR)))
                    )
                    Box(Modifier.offset(170.dp, 10.dp).size(30.dp).pointerHoverIcon(TestNotAllowed))
                }
            }
            bridge.update(1_000_000L)
            assertEquals(UiCursor.DEFAULT, bridge.cursor)
            assertFalse(bridge.overlayOwnsPointer)

            bridge.pointer(PointerInput(PointerAction.MOVE, 20f, 20f, timeMillis = 1L))
            assertEquals(UiCursor.HAND, bridge.cursor)

            bridge.pointer(PointerInput(PointerAction.MOVE, 60f, 20f, timeMillis = 2L))
            assertEquals(UiCursor.TEXT, bridge.cursor)

            bridge.pointer(PointerInput(PointerAction.MOVE, 100f, 20f, timeMillis = 3L))
            assertEquals(UiCursor.CROSSHAIR, bridge.cursor)

            bridge.pointer(PointerInput(PointerAction.MOVE, 140f, 20f, timeMillis = 4L))
            assertEquals(UiCursor.RESIZE_EW, bridge.cursor)

            bridge.pointer(PointerInput(PointerAction.MOVE, 180f, 20f, timeMillis = 5L))
            assertEquals(UiCursor.NOT_ALLOWED, bridge.cursor)

            bridge.pointer(PointerInput(PointerAction.MOVE, 5f, 150f, timeMillis = 6L))
            assertEquals(UiCursor.DEFAULT, bridge.cursor)

            bridge.pointer(PointerInput(PointerAction.MOVE, 20f, 20f, timeMillis = 7L))
            assertEquals(UiCursor.HAND, bridge.cursor)
            bridge.setFocused(false)
            assertEquals(UiCursor.DEFAULT, bridge.cursor)
            bridge.setFocused(true)
            assertEquals(UiCursor.DEFAULT, bridge.cursor)

            bridge.pointer(PointerInput(PointerAction.MOVE, 20f, 20f, timeMillis = 8L))
            assertEquals(UiCursor.HAND, bridge.cursor)
            bridge.pointer(PointerInput(PointerAction.EXIT, -1f, -1f, timeMillis = 9L))
            assertEquals(UiCursor.DEFAULT, bridge.cursor)
        }
    }

    @Test
    fun `overlay layers arbitrate cursor and pointer ownership independently from main scene`() {
        newBridge().use { bridge ->
            var showPopup by mutableStateOf(false)
            var showDialog by mutableStateOf(false)

            bridge.setContent {
                Box(Modifier.fillMaxSize()) {
                    Box(
                        Modifier.offset(10.dp, 10.dp)
                            .size(50.dp, 40.dp)
                            .background(Color.Gray)
                            .pointerHoverIcon(PointerIcon.Hand)
                    )
                    if (showPopup) {
                        Popup(
                            alignment = Alignment.TopStart,
                            offset = IntOffset(120, 10),
                            properties = PopupProperties(focusable = false, dismissOnClickOutside = false),
                        ) {
                            Box(Modifier.size(80.dp, 60.dp).background(Color.DarkGray)) {
                                Box(
                                    Modifier.offset(40.dp, 10.dp)
                                        .size(30.dp, 30.dp)
                                        .background(Color.Green)
                                        .pointerHoverIcon(PointerIcon.Hand)
                                )
                            }
                        }
                    }
                    if (showDialog) {
                        Dialog(
                            onDismissRequest = { showDialog = false },
                            properties = DialogProperties(animateTransition = false),
                        ) {
                            Box(Modifier.size(60.dp, 40.dp).background(Color.Blue).pointerHoverIcon(PointerIcon.Text))
                        }
                    }
                }
            }

            bridge.update(1_000_000L)
            // Hover main button -> main owns cursor.
            bridge.pointer(PointerInput(PointerAction.MOVE, 25f, 25f, timeMillis = 1L))
            assertEquals(UiCursor.HAND, bridge.cursor)
            assertFalse(bridge.overlayOwnsPointer)

            // Non-modal popup in another region leaves main scene owning the pointer.
            showPopup = true
            Snapshot.sendApplyNotifications()
            bridge.update(20_000_000L)
            assertEquals(UiCursor.HAND, bridge.cursor)
            assertFalse(bridge.overlayOwnsPointer)

            // Move onto non-interactive popup background -> overlay owns pointer with DEFAULT cursor.
            bridge.pointer(PointerInput(PointerAction.MOVE, 130f, 25f, timeMillis = 30L))
            assertEquals(UiCursor.DEFAULT, bridge.cursor)
            assertTrue(bridge.overlayOwnsPointer)

            // Move onto interactive button inside popup -> overlay owns pointer with HAND cursor.
            bridge.pointer(PointerInput(PointerAction.MOVE, 175f, 35f, timeMillis = 40L))
            assertEquals(UiCursor.HAND, bridge.cursor)
            assertTrue(bridge.overlayOwnsPointer)

            // Close popup while hovered -> drops overlay ownership and resets stale HAND.
            showPopup = false
            Snapshot.sendApplyNotifications()
            bridge.update(50_000_000L)
            assertFalse(bridge.overlayOwnsPointer)
            assertEquals(UiCursor.DEFAULT, bridge.cursor)

            // Hover main button again, then open modal dialog without moving the mouse.
            bridge.pointer(PointerInput(PointerAction.MOVE, 25f, 25f, timeMillis = 60L))
            assertEquals(UiCursor.HAND, bridge.cursor)
            showDialog = true
            Snapshot.sendApplyNotifications()
            bridge.update(70_000_000L)
            // Stationary pointer over scrim: modal overlay owns/blocks pointer with DEFAULT cursor.
            assertTrue(bridge.overlayOwnsPointer)
            assertEquals(UiCursor.DEFAULT, bridge.cursor)

            // Move onto centered dialog content -> overlay owns pointer with TEXT cursor.
            bridge.pointer(PointerInput(PointerAction.MOVE, 120f, 90f, timeMillis = 80L))
            assertTrue(bridge.overlayOwnsPointer)
            assertEquals(UiCursor.TEXT, bridge.cursor)
        }
    }
}
