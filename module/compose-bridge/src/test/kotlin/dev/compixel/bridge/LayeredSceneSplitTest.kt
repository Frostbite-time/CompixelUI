@file:OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)

package dev.compixel.bridge

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import dev.compixel.platform.KeyInput
import dev.compixel.platform.MemoryClipboard
import dev.compixel.platform.MouseButton
import dev.compixel.platform.PointerAction
import dev.compixel.platform.PointerInput
import dev.compixel.platform.UiKey
import dev.compixel.platform.UiThread
import dev.compixel.platform.Viewport
import dev.compixel.render.RecordedFrame
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.Surface
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class LayeredSceneSplitTest {

    private fun rasterize(frame: RecordedFrame): IntArray {
        val w = frame.viewport.width
        val h = frame.viewport.height
        val pixels = IntArray(w * h)
        Surface.makeRasterN32Premul(w, h).use { surface ->
            surface.canvas.clear(0)
            frame.draw(surface.canvas)
            surface.makeImageSnapshot().use { img ->
                val bmp = Bitmap()
                bmp.allocN32Pixels(w, h)
                img.readPixels(bmp, 0, 0)
                val bytes = bmp.readPixels()!!
                for (i in 0 until w * h) {
                    val b = bytes[i * 4].toInt() and 0xFF
                    val g = bytes[i * 4 + 1].toInt() and 0xFF
                    val r = bytes[i * 4 + 2].toInt() and 0xFF
                    val a = bytes[i * 4 + 3].toInt() and 0xFF
                    pixels[i] = (a shl 24) or (r shl 16) or (g shl 8) or b
                }
                bmp.close()
            }
        }
        return pixels
    }

    private fun rasterizePlaced(
        frame: RecordedFrame,
        placement: dev.compixel.render.FramePlacement,
        screenW: Int,
        screenH: Int,
    ): IntArray {
        val local = rasterize(frame)
        val screen = IntArray(screenW * screenH)
        val surfW = frame.viewport.width
        for (dy in 0 until placement.contentHeight) {
            val sy = placement.y + dy
            if (sy !in 0 until screenH) continue
            for (dx in 0 until placement.contentWidth) {
                val sx = placement.x + dx
                if (sx !in 0 until screenW) continue
                screen[sy * screenW + sx] = local[dy * surfW + dx]
            }
        }
        return screen
    }

    private val thread = UiThread.current()

    private fun newBridge(w: Int = 200, h: Int = 160): SceneBridge =
        SceneBridge(Viewport(w, h, 1f), MemoryClipboard(), thread)

    @Test
    fun `split recording tracks main and overlay dirtiness independently and preserves graphicsLayer`() {
        val w = 200
        val h = 160
        newBridge(w, h).use { bridge ->
            var showPopup by mutableStateOf(true)
            var popupX by mutableIntStateOf(110)

            bridge.setContent {
                Box(Modifier.fillMaxSize()) {
                    Box(
                        Modifier.offset(10.dp, 10.dp)
                            .size(50.dp, 40.dp)
                            .graphicsLayer {
                                alpha = 0.8f
                                shadowElevation = 4f
                                compositingStrategy = CompositingStrategy.Offscreen
                            }
                            .background(Color.Red)
                    )
                    if (showPopup) {
                        Popup(
                            alignment = Alignment.TopStart,
                            offset = IntOffset(popupX, 50),
                            properties = PopupProperties(focusable = false),
                        ) {
                            Box(Modifier.size(40.dp, 30.dp).background(Color.Green))
                        }
                    }
                }
            }

            bridge.update(1_000_000L)
            bridge.recordLayers().use { layers1 ->
                assertNotNull(layers1.main)
                assertNotNull(layers1.overlay)
                assertTrue(layers1.hasOverlay)
                val placement1 = checkNotNull(layers1.overlayPlacement)
                assertTrue(placement1.surfaceWidth <= w && placement1.surfaceHeight <= h)
                val mp = rasterize(layers1.main!!)
                val op = rasterizePlaced(layers1.overlay!!, placement1, w, h)
                // Main box pixel (25, 25) is red-ish, overlay is transparent there
                assertTrue((mp[25 * w + 25] ushr 24) > 0)
                assertEquals(0, op[25 * w + 25])
                // Overlay popup pixel (125, 65) is green, main is transparent there
                assertEquals(0xFF00FF00.toInt(), op[65 * w + 125])
                assertEquals(0, mp[65 * w + 125])
            }

            // Frame 2: only Popup moves -> main MUST NOT re-record, overlay MUST re-record at new X
            popupX = 140
            Snapshot.sendApplyNotifications()
            bridge.update(20_000_000L)
            bridge.recordLayers().use { layers2 ->
                assertNull(layers2.main, "Main plane must not re-record when only Popup moved")
                assertNotNull(layers2.overlay)
                assertTrue(layers2.hasOverlay)
                val placement2 = checkNotNull(layers2.overlayPlacement)
                val op2 = rasterizePlaced(layers2.overlay!!, placement2, w, h)
                assertEquals(0xFF00FF00.toInt(), op2[65 * w + 155])
                assertEquals(0, op2[65 * w + 115])
            }

            // Frame 3: Popup closes -> hasOverlay becomes false and no overlay RecordedFrame is produced
            showPopup = false
            Snapshot.sendApplyNotifications()
            bridge.update(40_000_000L)
            bridge.recordLayers().use { layers3 ->
                assertFalse(layers3.hasOverlay)
                assertNull(layers3.overlay)
            }
        }
    }

    @Test
    fun `a nonmodal popup receives its own clicks and lets other controls work without dismissal`() {
        newBridge().use { bridge ->
            var panelClicks = 0
            var bodyClicks = 0
            var dismissals = 0
            bridge.setContent {
                Box(Modifier.fillMaxSize().clickable { bodyClicks++ }) {
                    Popup(
                        alignment = Alignment.TopEnd,
                        onDismissRequest = { dismissals++ },
                        properties = PopupProperties(focusable = false, dismissOnClickOutside = false),
                    ) {
                        Box(Modifier.size(60.dp, 40.dp).clickable { panelClicks++ })
                    }
                }
            }
            bridge.update(1_000_000L)
            bridge.recordLayers().close()
            fun click(x: Float, t: Long) {
                bridge.pointer(PointerInput(PointerAction.MOVE, x, 20f, timeMillis = t))
                bridge.pointer(PointerInput(PointerAction.PRESS, x, 20f, MouseButton.LEFT, timeMillis = t + 1))
                bridge.pointer(PointerInput(PointerAction.RELEASE, x, 20f, MouseButton.LEFT, timeMillis = t + 2))
                bridge.update((t + 3) * 1_000_000L)
            }
            click(170f, 10L)
            click(20f, 20L)
            click(170f, 30L)
            assertEquals(2, panelClicks)
            assertEquals(1, bodyClicks)
            assertEquals(0, dismissals)
            bridge.recordLayers().use { assertTrue(it.hasOverlay) }
        }
    }

    @Test
    fun `pointer hover, modal blocking, outside dismiss, and Dialog ESC via NavigationEvent all work`() {
        val w = 200
        val h = 160
        newBridge(w, h).use { bridge ->
            var mainHovered = false
            var popupHovered = false
            var mainClicks = 0
            var popupClicks = 0
            var popupDismisses = 0
            var dialogDismisses = 0
            var showPopup by mutableStateOf(true)
            var showDialog by mutableStateOf(false)

            bridge.setContent {
                val mainInteraction = remember { MutableInteractionSource() }
                mainHovered = mainInteraction.collectIsHoveredAsState().value
                Box(Modifier.fillMaxSize().hoverable(mainInteraction).clickable { mainClicks++ }) {
                    if (showPopup) {
                        Popup(
                            alignment = Alignment.TopStart,
                            offset = IntOffset(60, 40),
                            onDismissRequest = {
                                popupDismisses++
                                showPopup = false
                            },
                            properties = PopupProperties(focusable = true),
                        ) {
                            val popupInteraction = remember { MutableInteractionSource() }
                            popupHovered = popupInteraction.collectIsHoveredAsState().value
                            Box(
                                Modifier.size(60.dp, 40.dp)
                                    .hoverable(popupInteraction)
                                    .clickable { popupClicks++ }
                                    .background(Color.Cyan)
                            )
                        }
                    }
                    if (showDialog) {
                        Dialog(
                            onDismissRequest = {
                                dialogDismisses++
                                showDialog = false
                            },
                            properties = DialogProperties(scrimColor = Color(0x88000000)),
                        ) {
                            NavigationBackHandler(rememberNavigationEventState(NavigationEventInfo.None)) {
                                dialogDismisses++
                                showDialog = false
                            }
                            Box(Modifier.size(80.dp, 60.dp).background(Color.Blue)) {
                                Popup(
                                    alignment = Alignment.TopStart,
                                    offset = IntOffset(10, 10),
                                    properties = PopupProperties(focusable = false),
                                ) {
                                    Box(Modifier.size(20.dp, 20.dp).background(Color.Yellow))
                                }
                            }
                        }
                    }
                }
            }

            bridge.update(1_000_000L)
            bridge.recordLayers().close()

            // Hover inside Popup
            bridge.pointer(PointerInput(PointerAction.MOVE, 80f, 60f, timeMillis = 10L))
            bridge.update(10_000_000L)
            assertFalse(mainHovered)
            assertTrue(popupHovered)

            // Click inside Popup
            bridge.pointer(PointerInput(PointerAction.PRESS, 80f, 60f, MouseButton.LEFT, timeMillis = 20L))
            bridge.pointer(PointerInput(PointerAction.RELEASE, 80f, 60f, MouseButton.LEFT, timeMillis = 25L))
            bridge.update(25_000_000L)
            assertEquals(1, popupClicks)
            assertEquals(0, mainClicks)
            assertEquals(0, popupDismisses)

            // Click outside focusable Popup -> dismisses Popup without clicking main
            bridge.pointer(PointerInput(PointerAction.PRESS, 10f, 10f, MouseButton.LEFT, timeMillis = 30L))
            bridge.pointer(PointerInput(PointerAction.RELEASE, 10f, 10f, MouseButton.LEFT, timeMillis = 35L))
            bridge.update(35_000_000L)
            assertEquals(1, popupDismisses)
            assertEquals(0, mainClicks)
            assertFalse(bridge.recordLayers().use { it.hasOverlay })

            // The pointer stays on the main control while the modal opens.
            bridge.pointer(PointerInput(PointerAction.MOVE, 10f, 10f, timeMillis = 40L))
            bridge.update(40_000_000L)
            assertTrue(mainHovered)
            // Open Dialog + nested Popup, then press ESC through SceneBridge.key
            showDialog = true
            Snapshot.sendApplyNotifications()
            bridge.update(50_000_000L)
            thread.runPending()
            bridge.update(51_000_000L)
            assertFalse(mainHovered, "The covered control still owns hover")
            assertTrue(bridge.recordLayers().use { it.hasOverlay })

            val consumed = bridge.key(KeyInput(UiKey.ESCAPE, pressed = true))
            thread.runPending()
            Snapshot.sendApplyNotifications()
            // Dialog plays its disappearance animation across frames before closing its ComposeSceneLayer.
            for (ms in listOf(60L, 100L, 300L, 600L, 1000L)) {
                bridge.update(ms * 1_000_000L)
                thread.runPending()
            }
            assertTrue(consumed, "ESC should dismiss Dialog via SceneBridge's NavigationEventInput")
            assertEquals(1, dialogDismisses)
            assertFalse(bridge.recordLayers().use { it.hasOverlay })
        }
    }

    @Test
    fun `backward-compatible record() still composites main and overlay into one frame`() {
        val w = 200
        val h = 160
        newBridge(w, h).use { bridge ->
            bridge.setContent {
                Box(Modifier.fillMaxSize()) {
                    Box(Modifier.offset(10.dp, 10.dp).size(30.dp, 30.dp).background(Color.Red))
                    Popup(
                        alignment = Alignment.TopStart,
                        offset = IntOffset(100, 50),
                        properties = PopupProperties(focusable = false),
                    ) {
                        Box(Modifier.size(30.dp, 30.dp).background(Color.Green))
                    }
                }
            }
            bridge.update(1_000_000L)
            val combined = bridge.record()
            assertNotNull(combined)
            combined!!.use { frame ->
                val px = rasterize(frame)
                assertEquals(0xFFFF0000.toInt(), px[20 * w + 20])
                assertEquals(0xFF00FF00.toInt(), px[65 * w + 115])
            }
        }
    }

    @Test
    fun `overlay uses tight-bounds bucketed surface, reuses bucket on slight changes, and tints the main plane behind a Dialog`() {
        val w = 1920
        val h = 1080
        newBridge(w, h).use { bridge ->
            var popupX by mutableIntStateOf(600)
            var popupW by mutableIntStateOf(40)
            var showDialog by mutableStateOf(false)

            bridge.setContent {
                Box(Modifier.fillMaxSize()) {
                    Box(Modifier.size(100.dp).background(Color.White))
                    if (!showDialog) {
                        Popup(
                            alignment = Alignment.TopStart,
                            offset = IntOffset(popupX, 300),
                            properties = PopupProperties(focusable = false),
                        ) {
                            Box(Modifier.size(popupW.dp, 30.dp).background(Color.Green))
                        }
                    } else {
                        Dialog(
                            onDismissRequest = { showDialog = false },
                            properties = DialogProperties(scrimColor = Color(0x80000000), animateTransition = false),
                        ) {
                            Box(Modifier.size(120.dp, 80.dp).background(Color.Blue))
                        }
                    }
                }
            }

            // Frame 1: 40x30 popup in 1920x1080 -> padded 88x78 -> 128x128 bucket (126x smaller than full screen!)
            bridge.update(1_000_000L)
            val bucketW1: Int
            val bucketH1: Int
            bridge.recordLayers().use { layers1 ->
                assertTrue(layers1.hasOverlay)
                val frame = checkNotNull(layers1.overlay)
                val p1 = checkNotNull(layers1.overlayPlacement)
                assertEquals(128, p1.surfaceWidth)
                assertEquals(128, p1.surfaceHeight)
                assertEquals(128, frame.viewport.width)
                assertEquals(128, frame.viewport.height)
                assertTrue(p1.contentWidth in 40..128 && p1.contentHeight in 30..128)
                bucketW1 = p1.surfaceWidth
                bucketH1 = p1.surfaceHeight
                val screen = rasterizePlaced(frame, p1, w, h)
                assertEquals(0xFF00FF00.toInt(), screen[315 * w + 620])
            }

            // Frame 2: move popup and grow slightly (40 -> 60dp) -> stays inside 128x128 bucket (0 surface
            // reallocation)
            popupX = 900
            popupW = 60
            Snapshot.sendApplyNotifications()
            bridge.update(20_000_000L)
            bridge.recordLayers().use { layers2 ->
                val frame = checkNotNull(layers2.overlay)
                val p2 = checkNotNull(layers2.overlayPlacement)
                assertEquals(bucketW1, p2.surfaceWidth, "Bucket width should be reused without reallocation")
                assertEquals(bucketH1, p2.surfaceHeight, "Bucket height should be reused without reallocation")
                val screen = rasterizePlaced(frame, p2, w, h)
                assertEquals(0xFF00FF00.toInt(), screen[315 * w + 930])
            }

            showDialog = true
            Snapshot.sendApplyNotifications()
            bridge.update(40_000_000L)
            bridge.recordLayers().use { layers ->
                val main = rasterize(checkNotNull(layers.main))
                assertTrue((main[5 * w + 5] and 255) in 126..128)
                assertEquals(0, main[5 * w + 150])
                val placement = checkNotNull(layers.overlayPlacement)
                val overlay = rasterizePlaced(checkNotNull(layers.overlay), placement, w, h)
                assertEquals(0xFF0000FF.toInt(), overlay[(h / 2) * w + w / 2])
                assertEquals(0, overlay[5 * w + 5])
            }
            bridge.pointer(PointerInput(PointerAction.PRESS, 10f, 10f, MouseButton.LEFT, timeMillis = 50L))
            assertTrue(showDialog)
            bridge.pointer(PointerInput(PointerAction.RELEASE, 10f, 10f, MouseButton.LEFT, timeMillis = 60L))
            assertFalse(showDialog)
            Snapshot.sendApplyNotifications()
            bridge.update(70_000_000L)
            bridge.recordLayers().use { layers ->
                // Dismissing the dialog restores the original popup, with no remaining tint.
                assertTrue(layers.hasOverlay)
                assertEquals(-1, rasterize(checkNotNull(layers.main))[5 * w + 5])
            }
        }
    }
}
