package dev.compixel.host

import androidx.compose.animation.EnterExitState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.onPointerEvent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import dev.compixel.host.internal.NativeInputRegions
import dev.compixel.host.internal.overlays
import dev.compixel.platform.KeyInput
import dev.compixel.platform.Modifiers
import dev.compixel.platform.MouseButton
import dev.compixel.platform.SoundSpec
import dev.compixel.platform.UiKey
import dev.compixel.platform.UiThread
import dev.compixel.render.FrameRenderer
import dev.compixel.render.RecordedFrame
import dev.compixel.render.RenderBackend
import dev.compixel.render.RendererStatistics
import dev.compixel.render.UiFrameProfiler
import dev.compixel.ui.CtrlOrCmd
import dev.compixel.ui.LocalOverlayVisibility
import dev.compixel.ui.UiDesign
import dev.compixel.ui.theme.ColorSchema
import dev.compixel.ui.theme.ColorSchemeCatalog
import dev.compixel.ui.theme.ColorSchemeOwner
import dev.compixel.ui.theme.ColorSchemeSettings
import dev.compixel.ui.theme.ColorSchemes
import dev.compixel.ui.theme.LocalColorEditor
import dev.compixel.ui.theme.LocalColorSchemes
import dev.compixel.ui.theme.LocalSoundPlayer
import dev.compixel.ui.theme.LocalSoundSchemes
import dev.compixel.ui.theme.SchemeFile
import dev.compixel.ui.theme.SchemeId
import dev.compixel.ui.theme.SoundSchemes
import dev.compixel.ui.theme.UiSoundPlayer
import java.util.concurrent.CountDownLatch
import kotlin.test.*
import org.junit.jupiter.api.Test

class UiLayerTest {
    private val log = mutableListOf<String>()

    private inner class FakeRenderer : FrameRenderer<String> {
        var rendered = 0L

        override val statistics
            get() = RendererStatistics(RenderBackend.CPU_RASTER, rendered, 0, 0)

        override val needsFrame = false

        override fun render(frame: RecordedFrame) {
            rendered++
            log += "render"
        }

        override fun present(destination: String) {
            log += "present $destination"
        }

        override fun reset() {
            log += "reset renderer"
        }

        override fun close() {
            log += "close renderer"
        }
    }

    private inner class FakeImages(private val name: String, private val failClose: Boolean = false) :
        NativeImageSource {
        val changes = ArrayDeque<Boolean>()
        val generations = mutableListOf<Long>()

        override fun laidOut(frame: Long) {
            generations += frame
        }

        override fun prepare(now: Long, current: ScreenMetrics): Boolean = changes.removeFirstOrNull() ?: false

        override fun reset() {
            log += "reset $name"
        }

        override fun close() {
            log += "close $name"
            if (failClose) error("$name failed to close")
        }
    }

    private var colorSchemes: ColorSchemes? = null
    private var soundSchemes: SoundSchemes? = null
    private var editor: (() -> Unit)? = null
    private var soundPlayer: UiSoundPlayer? = null
    private var uriHandler: UriHandler? = null

    private object TestColors : ColorSchema("test") {
        val panel = color("panel", "surfaces", androidx.compose.ui.graphics.Color.Black)
    }

    private val design =
        object : UiDesign {
            override val colorOwner = ColorSchemeOwner("test", TestColors)

            @Composable
            override fun Decorate(content: @Composable () -> Unit) {
                val colors = LocalColorSchemes.current
                val sounds = LocalSoundSchemes.current
                val editor = LocalColorEditor.current
                val soundPlayer = LocalSoundPlayer.current
                val uriHandler = LocalUriHandler.current
                SideEffect {
                    this@UiLayerTest.colorSchemes = colors
                    this@UiLayerTest.soundSchemes = sounds
                    this@UiLayerTest.editor = editor
                    this@UiLayerTest.soundPlayer = soundPlayer
                    this@UiLayerTest.uriHandler = uriHandler
                }
                content()
            }

            override fun preview(): @Composable () -> Unit = {}
        }

    private inner class TestLayer(
        contentState: UiStateBinding,
        private val failItemsClose: Boolean = false,
        closeHost: () -> Unit = {},
        openColorEditor: (() -> Unit)? = null,
        private val dynamicGuiUnitsPerDp: ((Int, Int, Float) -> Float)? = null,
        content: @Composable () -> Unit = {},
    ) :
        UiLayer<Unit, String>(
            RenderBackend.CPU_RASTER,
            minimumUiDensity = 0f,
            design = design,
            windowFocused = { true },
            prepareFrameContent = { false },
            contentState = contentState,
            closeHost = closeHost,
            openColorEditor = openColorEditor,
            content = content,
        ) {
        lateinit var renderer: FakeRenderer
        lateinit var items: FakeImages
        lateinit var tooltips: FakeImages
        val soundsPlayed = mutableListOf<SoundSpec>()
        val openedUris = mutableListOf<String>()
        var epoch = 0L
        var currentColorSchemes = ColorSchemes.Empty
        var currentSoundSchemes = SoundSchemes.Empty
        val warnings = mutableListOf<String>()
        var keyboardFocus = false

        override fun syncKeyboardFocus(focused: Boolean) {
            keyboardFocus = focused
        }

        fun transferFocus() = releaseKeyboardFocus()

        override val thread = UiThread.current()

        var currentFramebufferWidth = 200
        var currentFramebufferHeight = 100
        var currentGuiScale = 1f

        override val framebufferWidth
            get() = currentFramebufferWidth

        override val framebufferHeight
            get() = currentFramebufferHeight

        override val guiScale
            get() = currentGuiScale

        override fun guiUnitsPerDp(framebufferWidth: Int, framebufferHeight: Int, guiScale: Float): Float =
            dynamicGuiUnitsPerDp?.invoke(framebufferWidth, framebufferHeight, guiScale)
                ?: super.guiUnitsPerDp(framebufferWidth, framebufferHeight, guiScale)

        var clipboardText = ""
        var clipboardReads = 0

        override var systemClipboard: String
            get() {
                clipboardReads++
                return clipboardText
            }
            set(value) {
                clipboardText = value
            }

        override fun playSound(sound: SoundSpec) {
            soundsPlayed += sound
        }

        override fun openUri(uri: String) {
            openedUris += uri
        }

        override fun pointerModifiers() = Modifiers()

        override val resourceEpoch
            get() = epoch

        override val colorSchemes
            get() = currentColorSchemes

        override val soundSchemes
            get() = currentSoundSchemes

        override fun warn(message: String) {
            warnings += message
        }

        override fun createSurface(profiler: UiFrameProfiler?): UiLayerSurface<String> {
            renderer = FakeRenderer()
            items = FakeImages("items", failItemsClose)
            tooltips = FakeImages("tooltips")
            return UiLayerSurface(renderer, items, tooltips, FakeImages("drawings"))
        }

        override fun destination(graphics: Unit, metrics: ScreenMetrics) = "${metrics.guiWidth}x${metrics.guiHeight}"
    }

    private fun state() = UiStateBinding()

    @OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
    @Test
    fun `a panel captures across its boundary and the native host keeps uncovered input`() {
        var open by mutableStateOf(false)
        var presses = 0
        val layer =
            TestLayer(state()) {
                Box(Modifier.fillMaxSize()) {
                    if (open)
                        Popup(
                            alignment = Alignment.TopStart,
                            properties = PopupProperties(focusable = false, dismissOnClickOutside = false),
                        ) {
                            Box(Modifier.size(40.dp).onPointerEvent(PointerEventType.Press) { presses++ })
                        }
                }
            }
        layer.open(200, 100)
        try {
            layer.render(Unit, 200, 100)
            val input = layer.overlays
            assertFalse(input.press(10.0, 10.0, MouseButton.LEFT))
            open = true
            // A second GLFW event can arrive before another render or mouse move.
            assertTrue(input.press(10.0, 10.0, MouseButton.LEFT))
            assertEquals(1, presses)
            assertTrue(input.drag(120.0, 10.0))
            open = false
            layer.render(Unit, 200, 100)
            assertTrue(input.release(120.0, 10.0, MouseButton.LEFT))
            assertFalse(input.captured)
            open = true
            layer.render(Unit, 200, 100)
            assertFalse(input.modal)
            assertTrue(input.covers(10.0, 10.0))
            assertFalse(input.covers(120.0, 10.0))
            assertFalse(input.press(120.0, 10.0, MouseButton.LEFT))
            assertFalse(input.release(120.0, 10.0, MouseButton.LEFT))
            assertTrue(input.scroll(10.0, 10.0, 0.0, -1.0))
            assertFalse(input.scroll(120.0, 10.0, 0.0, -1.0))
        } finally {
            layer.close()
        }
    }

    @OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
    @Test
    fun `closing a popup on press never dismisses a dialog on release or leaks a held key`() {
        var upper by mutableStateOf(true)
        var dismissals = 0
        val layer =
            TestLayer(state()) {
                Dialog(
                    onDismissRequest = { dismissals++ },
                    properties = DialogProperties(animateTransition = false, usePlatformDefaultWidth = false),
                ) {
                    Box(Modifier.size(60.dp)) {
                        if (upper)
                            Popup(
                                onDismissRequest = { upper = false },
                                properties = PopupProperties(focusable = true),
                            ) {
                                Box(Modifier.size(20.dp))
                            }
                    }
                }
            }
        layer.open(200, 100)
        try {
            layer.render(Unit, 200, 100)
            val input = layer.overlays
            assertTrue(input.modal)
            assertTrue(input.key(81, true) { false })
            assertTrue(input.press(2.0, 2.0, MouseButton.LEFT))
            assertFalse(upper)
            assertTrue(input.release(2.0, 2.0, MouseButton.LEFT))
            assertEquals(0, dismissals)
            assertTrue(input.key(81, true) { error("repeat reached dialog") })
            assertTrue(input.key(81, false) { error("release reached dialog") })
            assertTrue(input.scroll(2.0, 2.0, 0.0, 1.0))
            assertTrue(input.press(2.0, 2.0, MouseButton.LEFT))
            assertTrue(input.release(2.0, 2.0, MouseButton.LEFT))
            assertEquals(1, dismissals)
            assertTrue(input.press(2.0, 2.0, MouseButton.LEFT))
            layer.suspend()
            assertFalse(input.captured)
            assertFalse(input.modal)
        } finally {
            layer.close()
        }
    }

    @OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
    @Test
    fun `only unused wheel events over an enabled native region reach the host`() {
        val regions = NativeInputRegions()
        var enabled = true
        var consume = false
        var covered by mutableStateOf(false)
        val layer =
            TestLayer(state()) {
                Box(Modifier.fillMaxSize()) {
                    Row {
                        Box(Modifier.size(40.dp).then(regions.modifier(7))) {
                            Box(
                                Modifier.fillMaxSize().onPointerEvent(PointerEventType.Scroll, PointerEventPass.Final) {
                                    if (consume) it.changes.forEach { change -> change.consume() }
                                }
                            )
                        }
                        Box(Modifier.size(40.dp).verticalScroll(rememberScrollState())) {
                            Box(Modifier.size(200.dp).then(regions.modifier(8)))
                        }
                    }
                    if (covered) Box(Modifier.fillMaxSize().onPointerEvent(PointerEventType.Scroll) {})
                }
            }
        fun scroll(x: Double) =
            regions.scroll(layer, x, 10.0, 0.0, -1.0) { id ->
                assertEquals(if (x < 40) 7 else 8, id)
                enabled
            }
        layer.open(200, 100)
        try {
            layer.render(Unit, 200, 100)
            assertFalse(scroll(10.0), "plain region")
            assertTrue(scroll(150.0), "outside any region")
            assertTrue(scroll(50.0), "scrollable parent")
            enabled = false
            assertTrue(scroll(10.0), "blocked region")
            enabled = true
            consume = true
            assertTrue(scroll(10.0), "child consumes in the final pass")
            consume = false
            assertFalse(scroll(10.0), "previous event no longer counts")
            covered = true
            layer.render(Unit, 200, 100)
            assertTrue(scroll(10.0), "overlay took the hit")
        } finally {
            layer.close()
        }
    }

    @Test
    fun `a session closes its native images and then its renderer even when one of them fails`() {
        val layer = TestLayer(state(), failItemsClose = true)
        layer.open(200, 100)
        layer.prepare(Unit, 200, 100)
        layer.render(Unit, 200, 100)
        log.clear()
        assertFailsWith<IllegalStateException> { layer.close() }
        assertEquals(listOf("close items", "close tooltips", "close drawings", "close renderer"), log)
        assertNull(layer.session)
        // The final statistics stay readable after the renderer closed.
        assertEquals(1, layer.rendererStatistics.renderedFrames)
    }

    @Test
    fun `prepared frames are presented once and a resource reset clears images before the renderer`() {
        val layer = TestLayer(state())
        layer.open(200, 100)
        layer.prepare(Unit, 200, 100)
        assertTrue(layer.framePrepared)
        layer.render(Unit, 200, 100)
        assertFalse(layer.framePrepared)
        assertEquals(listOf("render", "present 200x100"), log)
        log.clear()
        layer.epoch++
        layer.render(Unit, 200, 100)
        assertEquals(
            listOf("reset drawings", "reset items", "reset tooltips", "reset renderer", "present 200x100"),
            log,
        )
        layer.close()
    }

    @Test
    fun `images that change while preparing are drawn by the same frame`() {
        val layer = TestLayer(state())
        layer.open(200, 100)
        layer.items.changes += true
        log.clear()
        layer.prepare(Unit, 200, 100)
        // One layout tells the image sources what the frame shows, and one drawing shows what they prepared.
        assertEquals(listOf(1L, 1L), layer.items.generations)
        assertEquals(layer.items.generations, layer.tooltips.generations)
        assertEquals(listOf("render"), log)
        layer.render(Unit, 200, 100)
        layer.items.changes += true
        layer.render(Unit, 200, 100)
        layer.render(Unit, 200, 100)
        assertEquals(listOf(1L, 1L, 2L), layer.items.generations, "A frame without changes asked for its images again")
        layer.close()
    }

    @Test
    fun `tasks posted during an input event run before it returns and a close request closes the host`() {
        val handled = mutableListOf<Int>()
        val contentState = state()
        var closes = 0
        val layer = TestLayer(contentState, closeHost = { closes++ })
        layer.open(200, 100)
        assertTrue(contentState.gameThread.post { handled += 3 })
        assertFalse(layer.handled(false))
        assertEquals(listOf(3), handled)
        layer.requestClose()
        layer.tickContent()
        assertEquals(1, closes)
        // A request ends with the session that made it.
        layer.requestClose()
        layer.close()
        layer.open(200, 100)
        layer.tickContent()
        assertEquals(1, closes)
        layer.close()
        // A closed session takes nothing more from the event.
        assertTrue(layer.handled(false))
    }

    @Test
    fun `content posts through LocalGameThread and its game state refreshes before the input event returns`() {
        var energy = 1
        val contentState = state()
        var thread: GameThread? = null
        var observed = 0
        val layer =
            TestLayer(
                contentState,
                content = {
                    val current = LocalGameThread.current
                    val value by gameState { energy }
                    val shown = value
                    SideEffect {
                        thread = current
                        observed = shown
                    }
                },
            )
        layer.open(200, 100)
        layer.render(Unit, 200, 100)
        assertEquals(1, observed)
        layer.tickContent()
        layer.render(Unit, 200, 100)
        assertEquals(1, observed)
        assertTrue(checkNotNull(thread).post { energy = 4 })
        assertTrue(layer.handled(true))
        assertEquals(4, energy)
        layer.render(Unit, 200, 100)
        assertEquals(4, observed, "The task's change waited for a tick")
        layer.close()
    }

    @Test
    fun `refused tasks are reported once per session`() {
        val contentState = state()
        val layer = TestLayer(contentState)
        layer.open(200, 100)
        repeat(70) { contentState.gameThread.post {} }
        layer.tick()
        layer.tick()
        assertEquals(1, layer.warnings.size)
        assertContains(layer.warnings.single(), "6 were rejected")
        layer.close()
        layer.open(200, 100)
        repeat(70) { contentState.gameThread.post {} }
        layer.tick()
        assertEquals(2, layer.warnings.size)
        layer.close()
    }

    @Test
    fun `content gets the current color schemes, sound schemes, color editor, sounds, and URI handler on the game thread`() {
        var opened = 0
        val layer = TestLayer(state(), openColorEditor = { opened++ })
        layer.open(200, 100)
        layer.render(Unit, 200, 100)
        assertSame(ColorSchemes.Empty, colorSchemes)
        assertSame(SoundSchemes.Empty, soundSchemes)
        val catalog =
            ColorSchemeCatalog.create(
                mapOf(SchemeId("test", "x") to listOf(SchemeFile("test", mapOf("format" to 1)))),
                emptyMap(),
            )
        val reloaded = ColorSchemes(catalog, ColorSchemeSettings())
        val reloadedSounds =
            SoundSchemes.create(
                mapOf(SchemeId("test", "default") to listOf(SchemeFile("test", mapOf("format" to 1)))),
                emptyMap(),
            )
        layer.currentColorSchemes = reloaded
        layer.currentSoundSchemes = reloadedSounds
        layer.render(Unit, 200, 100)
        assertSame(reloaded, colorSchemes)
        assertSame(reloadedSounds, soundSchemes)
        checkNotNull(editor).invoke()
        assertEquals(0, opened)
        layer.tickContent()
        assertEquals(1, opened)
        checkNotNull(uriHandler).openUri("https://example.com/docs")
        assertEquals(emptyList(), layer.openedUris)
        layer.tickContent()
        assertEquals(listOf("https://example.com/docs"), layer.openedUris)
        checkNotNull(soundPlayer).play(SoundSpec.DefaultClick)
        checkNotNull(soundPlayer).play(SoundSpec.None)
        assertEquals(emptyList(), layer.soundsPlayed)
        layer.tick()
        layer.tick()
        assertEquals(listOf(SoundSpec.DefaultClick), layer.soundsPlayed)
        layer.close()
        // A host that cannot open the editor, such as a HUD layer, offers none.
        val hud = TestLayer(state())
        hud.open(200, 100)
        hud.render(Unit, 200, 100)
        assertNull(editor)
        hud.close()
    }

    // What a ScreenTransition's content saw, written while it composed.
    private class Shown {
        @Volatile var phase: EnterExitState? = null
        val targets = java.util.concurrent.CopyOnWriteArrayList<EnterExitState>()
        val phases = java.util.concurrent.CopyOnWriteArrayList<EnterExitState>()
        val compositions = java.util.concurrent.CopyOnWriteArrayList<Any>()
    }

    private fun transition(shown: Shown): @Composable () -> Unit = {
        ScreenTransition(enter = fadeIn(tween(40)), exit = fadeOut(tween(40))) {
            Box(Modifier.size(20.dp))
            val composition = remember { Any() }
            val phase = transition.currentState
            val target = transition.targetState
            SideEffect {
                shown.phase = phase
                shown.phases += phase
                shown.targets += target
                shown.compositions += composition
            }
        }
    }

    // Presents frames on real time, as a host does every frame, until [done] holds.
    private fun frames(layer: TestLayer, done: () -> Boolean) {
        val end = System.nanoTime() + 5_000_000_000L
        while (!done()) {
            check(System.nanoTime() < end) { "The layer did not settle" }
            layer.render(Unit, 200, 100)
            Thread.sleep(5)
        }
    }

    @Test
    fun `an exit plays without the content's state after the host closes, until the layer can close`() {
        val contentState = state()
        val shown = Shown()
        val layer = TestLayer(contentState, content = transition(shown))
        val opened = System.nanoTime()
        layer.open(200, 100)
        frames(layer) { shown.phase == EnterExitState.Visible }
        // The content composed before the first frame, which still plays its 40 ms entrance.
        assertTrue(System.nanoTime() - opened >= 35_000_000L, "The entrance ended at once")
        val started = System.nanoTime()
        assertTrue(layer.exit())
        assertTrue(layer.exiting)
        assertFalse(layer.exitFinished)
        assertFalse(contentState.isOpen)
        assertFalse(contentState.gameThread.post {})
        assertFalse(layer.hasTextInputFocus)
        frames(layer) { layer.exitFinished }
        // The exit takes its 40 ms on the frame clock.
        assertTrue(System.nanoTime() - started >= 35_000_000L, "The exit finished early")
        assertEquals(EnterExitState.PostExit, shown.targets.last())
        assertNotNull(layer.session)
        log.clear()
        layer.close()
        assertNull(layer.session)
        assertFalse(layer.exiting)
        assertContains(log, "close renderer")
    }

    @Test
    fun `an entrance starts when the first frame shows, however long that took`() {
        val shown = Shown()
        val layer = TestLayer(state(), content = transition(shown))
        layer.open(200, 100)
        // A container screen lays its content out while it initializes; its first frame may come much later.
        layer.layout()
        Thread.sleep(60)
        layer.render(Unit, 200, 100)
        val presented = System.nanoTime()
        frames(layer) { shown.phase == EnterExitState.Visible }
        assertTrue(System.nanoTime() - presented >= 35_000_000L, "The 40 ms entrance ran before the first frame showed")
        layer.close()
    }

    @Test
    fun `without a ScreenTransition the layer closes at once when its host closes`() {
        val layer = TestLayer(state())
        layer.open(200, 100)
        layer.render(Unit, 200, 100)
        assertFalse(layer.exit())
        assertNull(layer.session)
        assertFalse(layer.exiting)
    }

    @Test
    fun `a covered session shows again as it was, with its game state read anew and without entering again`() {
        var reads = 0
        val contentState = state()
        var read = 0
        val shown = Shown()
        val layer =
            TestLayer(
                contentState,
                content = {
                    val value by gameState(intervalTicks = 1000) { ++reads }
                    val current = value
                    SideEffect { read = current }
                    transition(shown)()
                },
            )
        layer.open(200, 100)
        frames(layer) { shown.phase == EnterExitState.Visible }
        val session = layer.session
        val entered = shown.phases.size
        layer.suspend()
        assertTrue(layer.suspended)
        assertTrue(contentState.isOpen)
        assertFalse(layer.press(10.0, 10.0, null))
        layer.open(200, 100)
        assertFalse(layer.suspended)
        assertSame(session, layer.session)
        assertEquals(2, reads)
        repeat(5) {
            layer.render(Unit, 200, 100)
            Thread.sleep(5)
        }
        assertEquals(2, read)
        assertTrue(shown.phases.drop(entered).all { it == EnterExitState.Visible })
        assertTrue(shown.compositions.all { it === shown.compositions.first() })
        // A covered session has nothing to show, so closing for good releases it at once.
        layer.suspend()
        assertFalse(layer.exit())
        assertNull(layer.session)
    }

    @Test
    fun `a host that shows again before its exit finished starts a new session`() {
        val shown = Shown()
        val layer = TestLayer(state(), content = transition(shown))
        layer.open(200, 100)
        frames(layer) { shown.phase == EnterExitState.Visible }
        val exited = layer.session
        assertTrue(layer.exit())
        layer.open(200, 100)
        assertFalse(layer.exiting)
        assertNotNull(layer.session)
        assertNotSame(exited, layer.session)
        layer.close()
    }

    @Test
    fun `a popup opened while the screen shows appears at once and fades with its exit, which waits for it`() {
        val shown = Shown()
        val open = mutableStateOf(false)
        val drawn = java.util.concurrent.CopyOnWriteArrayList<Float>()
        val layer =
            TestLayer(
                state(),
                content = {
                    ScreenTransition(enter = fadeIn(tween(20)), exit = fadeOut(tween(20))) {
                        val phase = transition.currentState
                        SideEffect { shown.phase = phase }
                        if (open.value)
                            Popup {
                                val visibility = checkNotNull(LocalOverlayVisibility.current).animate()
                                Box(Modifier.size(10.dp).drawBehind { drawn += visibility.value })
                            }
                    }
                },
            )
        layer.open(200, 100)
        frames(layer) { shown.phase == EnterExitState.Visible }
        open.value = true
        frames(layer) { drawn.isNotEmpty() }
        assertEquals(1f, drawn.first(), "A popup opened while the screen shows entered")
        val started = System.nanoTime()
        assertTrue(layer.exit())
        frames(layer) { layer.exitFinished }
        // The content's exit takes 20 ms, the popup's fade 150 ms.
        assertTrue(System.nanoTime() - started >= 140_000_000L, "The screen closed before its popup faded")
        assertTrue(drawn.any { it > 0f && it < 1f }, "The popup did not fade: $drawn")
        layer.close()
    }

    @Test
    fun `Escape is offered only to a keyboard overlay and a dismissal owns the entire press`() {
        var focusable by mutableStateOf(true)
        var popup by mutableStateOf(false)
        var attempts = 0
        var dismissals = 0
        val layer =
            TestLayer(state()) {
                Box(Modifier.size(40.dp)) {
                    if (popup)
                        Popup(
                            onDismissRequest = {
                                dismissals++
                                popup = false
                            },
                            properties = PopupProperties(focusable = focusable),
                        ) {
                            NavigationBackHandler(rememberNavigationEventState(NavigationEventInfo.None)) {
                                dismissals++
                                popup = false
                            }
                            Box(Modifier.size(20.dp))
                        }
                }
            }
        fun press() = layer.offerEscapeToKeyboardOverlay {
            attempts++
            layer.key(KeyInput(UiKey.ESCAPE, true, Modifiers()))
        }

        layer.open(200, 100)
        try {
            layer.render(Unit, 200, 100)
            assertNull(press(), "the main scene is not an overlay")
            popup = true
            focusable = false
            assertNull(press(), "a non-focusable popup must never take priority")
            assertEquals(0, attempts)

            focusable = true
            assertEquals(
                false,
                layer.offerEscapeToKeyboardOverlay {
                    // Model a layer that declines the close key, independently of Compose Popup's BackHandler.
                    attempts++
                    false
                },
            )
            assertFalse(layer.ownsOverlayEscape)
            assertFalse(layer.releaseOverlayEscape())
            assertTrue(popup)
            assertEquals(1, attempts)

            assertEquals(true, press(), "keyboard overlay changes must be seen before the next frame")
            assertFalse(popup)
            assertEquals(1, dismissals)
            assertTrue(layer.ownsOverlayEscape)
            assertEquals(true, press(), "repeat must be swallowed after the popup disappears")
            assertEquals(2, attempts)
            assertTrue(layer.releaseOverlayEscape())
            assertFalse(layer.releaseOverlayEscape())
            assertNull(press(), "a fresh press is available to the host again")

            popup = true
            assertEquals(true, press())
            layer.suspend()
            assertFalse(layer.ownsOverlayEscape, "covering the host must clear ownership")
        } finally {
            layer.close()
        }
    }

    @Test
    fun `Escape never invokes an ambiguous native back callback in a stack`() {
        var lowerFocusable by mutableStateOf(false)
        var explicitLower by mutableStateOf(false)
        var upperDismissesOnBack by mutableStateOf(false)
        var explicitUpper by mutableStateOf(false)
        var lower by mutableStateOf(true)
        var upper by mutableStateOf(true)
        val dismissals = mutableListOf<String>()
        val layer =
            TestLayer(state()) {
                if (lower)
                    Popup(
                        onDismissRequest = {
                            dismissals += "lower"
                            lower = false
                        },
                        properties = PopupProperties(focusable = lowerFocusable),
                    ) {
                        if (explicitLower) {
                            NavigationBackHandler(rememberNavigationEventState(NavigationEventInfo.None)) {
                                dismissals += "lower explicit"
                                lower = false
                            }
                        }
                        Box(Modifier.size(20.dp))
                    }
                if (upper)
                    Popup(
                        onDismissRequest = {
                            dismissals += "upper default"
                            upper = false
                        },
                        properties = PopupProperties(focusable = true, dismissOnBackPress = upperDismissesOnBack),
                        onKeyEvent = {
                            if (explicitUpper && it.key == Key.Escape && it.type == KeyEventType.KeyDown) {
                                dismissals += "upper explicit"
                                upper = false
                                true
                            } else false
                        },
                    ) {
                        Box(Modifier.size(12.dp))
                    }
                // A tooltip drawn last is above both popups visually, never in their keyboard stack.
                Popup(properties = PopupProperties(focusable = false)) { Box(Modifier.size(10.dp)) }
            }
        fun press() = layer.offerEscapeToKeyboardOverlay { layer.key(KeyInput(UiKey.ESCAPE, true)) }

        layer.open(200, 100)
        try {
            layer.render(Unit, 200, 100)
            // The lower popup registers more recently than the upper popup; it is still behind it.
            lowerFocusable = true
            assertEquals(false, press(), "only the actual keyboard overlay can handle an early Escape")
            assertFalse(layer.releaseOverlayEscape())
            assertTrue(dismissals.isEmpty())
            // With only unscoped defaults even the dismissible top popup needs an explicit binding.
            upperDismissesOnBack = true
            assertEquals(false, press())
            assertFalse(layer.releaseOverlayEscape())
            assertTrue(dismissals.isEmpty())

            explicitUpper = true
            assertEquals(true, press())
            assertEquals(listOf("upper explicit"), dismissals)
            repeat(10) { assertEquals(true, press()) }
            assertEquals(listOf("upper explicit"), dismissals)
            assertTrue(layer.releaseOverlayEscape())
            assertEquals(false, press(), "even a single native popup cannot invoke a parent's default callback")
            assertFalse(layer.releaseOverlayEscape())
            explicitLower = true
            assertEquals(true, press(), "a new press may now go to the remaining popup's own handler")
            assertEquals(listOf("upper explicit", "lower explicit"), dismissals)
            assertTrue(layer.releaseOverlayEscape())
            assertNull(press(), "the passive tooltip is still not a keyboard overlay")
        } finally {
            layer.close()
        }
    }

    @Test
    fun `a raw single popup cannot call a root back handler through either host path`() {
        var popup by mutableStateOf(true)
        var rawCalls = 0
        var rootCalls = 0
        var keyCalls = 0
        val layer =
            TestLayer(state()) {
                if (popup)
                    Popup(
                        onDismissRequest = { rawCalls++ },
                        properties = PopupProperties(focusable = true),
                        onKeyEvent = {
                            if (it.key == Key.Escape && it.type == KeyEventType.KeyDown) keyCalls++
                            false
                        },
                    ) {
                        Box(Modifier.size(16.dp))
                    }
                NavigationBackHandler(rememberNavigationEventState(NavigationEventInfo.None)) { rootCalls++ }
            }
        val escape = KeyInput(UiKey.ESCAPE, true)
        layer.open(200, 100)
        try {
            assertEquals(false, layer.offerEscapeToKeyboardOverlay { layer.key(escape) }, "native fallback gets a turn")
            assertFalse(layer.releaseOverlayEscape())
            assertEquals(1, keyCalls, "the focused raw popup was offered the key only once")
            assertFalse(layer.key(escape), "direct Compose input uses the same scope")
            assertEquals(2, keyCalls)
            assertEquals(0, rawCalls)
            assertEquals(0, rootCalls)
            popup = false
            assertTrue(layer.key(escape))
            assertEquals(1, rootCalls, "the root owns Back again when no keyboard overlay is open")
        } finally {
            layer.close()
        }
    }

    @Test
    fun `layer-scoped navigation follows overlay lifetime and never calls the covered content`() {
        var lower by mutableStateOf(true)
        var upper by mutableStateOf(true)
        val handled = mutableListOf<String>()
        val layer =
            TestLayer(state()) {
                NavigationBackHandler(rememberNavigationEventState(NavigationEventInfo.None)) { handled += "main" }
                if (lower)
                    Popup(properties = PopupProperties(focusable = true)) {
                        NavigationBackHandler(rememberNavigationEventState(NavigationEventInfo.None)) {
                            handled += "lower"
                            lower = false
                        }
                        Box(Modifier.size(20.dp))
                    }
                if (upper)
                    Popup(properties = PopupProperties(focusable = true)) {
                        NavigationBackHandler(rememberNavigationEventState(NavigationEventInfo.None)) {
                            handled += "upper"
                            upper = false
                        }
                        Box(Modifier.size(12.dp))
                    }
            }
        val escape = KeyInput(UiKey.ESCAPE, true)
        fun press() = layer.offerEscapeToKeyboardOverlay { layer.key(escape) }

        layer.open(200, 100)
        try {
            assertEquals(true, press())
            assertTrue(layer.releaseOverlayEscape())
            // Recreate the upper scene, rather than immediately reverting one state before applying it.
            layer.render(Unit, 200, 100)
            upper = true
            assertEquals(true, press())
            assertTrue(layer.releaseOverlayEscape())
            assertEquals(true, press())
            assertTrue(layer.releaseOverlayEscape())
            assertNull(press())
            assertTrue(layer.key(escape))
            assertEquals(listOf("upper", "upper", "lower", "main"), handled)
        } finally {
            layer.close()
        }
    }

    @Test
    fun `keyboard focus follows non-text controls across navigation and native transfers`() {
        val request = FocusRequester()
        val focused = BooleanArray(2)
        val layer =
            TestLayer(state()) {
                Row {
                    repeat(2) { index ->
                        val modifier = if (index == 0) Modifier.focusRequester(request) else Modifier
                        Box(modifier.size(30.dp).onFocusChanged { focused[index] = it.isFocused }.focusable())
                    }
                }
            }
        fun tab(backward: Boolean = false) {
            val press = KeyInput(UiKey.TAB, true, Modifiers(shift = backward))
            assertTrue(layer.handled(layer.key(press)))
            layer.handled(layer.key(press.copy(pressed = false)))
        }
        layer.open(200, 100)
        try {
            layer.render(Unit, 200, 100)
            assertFalse(layer.keyboardFocus)
            tab()
            assertTrue(layer.keyboardFocus)
            assertTrue(focused[0])
            assertFalse(layer.hasTextInputFocus)
            tab()
            assertTrue(focused[1])
            tab(backward = true)
            assertTrue(focused[0])
            layer.transferFocus()
            assertFalse(focused.any { it })
            layer.render(Unit, 200, 100)
            assertFalse(layer.keyboardFocus)
            request.requestFocus()
            layer.render(Unit, 200, 100)
            assertTrue(layer.keyboardFocus)
            assertFalse(layer.hasTextInputFocus)
            layer.suspend()
            assertFalse(layer.keyboardFocus)
            assertFalse(focused.any { it })
        } finally {
            layer.close()
        }
    }

    @Test
    fun `a paste reads the system clipboard as it is then, and other keys read nothing`() {
        // Compose's text shortcuts use CtrlOrCmd: Command on macOS, Control elsewhere.
        val shortcut = if (CtrlOrCmd.isCmd) Modifiers(meta = true) else Modifiers(control = true)
        val value = mutableStateOf(TextFieldValue(""))
        val pasted = CountDownLatch(1)
        val layer =
            TestLayer(
                state(),
                content = {
                    BasicTextField(
                        value.value,
                        {
                            value.value = it
                            if (it.text == "copied later") pasted.countDown()
                        },
                        modifier = Modifier.fillMaxSize(),
                    )
                },
            )
        layer.open(200, 100)
        layer.render(Unit, 200, 100)
        layer.press(10.0, 10.0, MouseButton.LEFT)
        layer.release(10.0, 10.0, MouseButton.LEFT)
        layer.render(Unit, 200, 100)
        val reads = layer.clipboardReads
        // A held key repeats its press many times a second.
        val held =
            listOf(
                KeyInput(UiKey.SHIFT_LEFT, true, Modifiers(shift = true)),
                KeyInput(UiKey.CTRL_LEFT, true, Modifiers(control = true)),
                KeyInput(UiKey.SPACE, true),
                KeyInput(UiKey.V, true),
            )
        held.forEach { input ->
            repeat(20) { layer.key(input) }
            layer.key(input.copy(pressed = false))
        }
        assertEquals(reads, layer.clipboardReads)
        layer.clipboardText = "copied later"
        val paste = KeyInput(UiKey.V, true, shortcut)
        layer.key(paste)
        // Compose pastes from a coroutine, in a later frame.
        val deadline = System.nanoTime() + 2_000_000_000
        while (pasted.count > 0 && System.nanoTime() < deadline) {
            layer.render(Unit, 200, 100)
            Thread.sleep(5)
        }
        assertEquals(0, pasted.count, "The paste did not read text copied after the screen opened")
        assertTrue(layer.clipboardReads > reads)
        layer.close()
    }

    @Test
    fun `a screen with several transitions closes after the longest exit`() {
        val backdrop = Shown()
        val window = Shown()
        val layer =
            TestLayer(
                state(),
                content = {
                    ScreenTransition(exit = fadeOut(tween(20))) {
                        val phase = transition.currentState
                        SideEffect { backdrop.phase = phase }
                    }
                    ScreenTransition(exit = fadeOut(tween(80))) {
                        val phase = transition.currentState
                        SideEffect { window.phase = phase }
                    }
                },
            )
        layer.open(200, 100)
        frames(layer) { backdrop.phase == EnterExitState.Visible && window.phase == EnterExitState.Visible }
        val started = System.nanoTime()
        assertTrue(layer.exit())
        frames(layer) { layer.exitFinished }
        assertTrue(System.nanoTime() - started >= 75_000_000L, "The screen closed before its longest exit finished")
        layer.close()
    }

    @Test
    fun `dynamic guiUnitsPerDp updates Compose density when the viewport or scale changes`() {
        var observedDensity = 0f
        val layer =
            TestLayer(
                state(),
                dynamicGuiUnitsPerDp = { _, height, scale ->
                    if (scale >= 2f && height / scale < 280f) (scale - 1f) / scale else 1f
                },
                content = {
                    val density = LocalDensity.current.density
                    SideEffect { observedDensity = density }
                },
            )
        layer.currentFramebufferWidth = 2560
        layer.currentFramebufferHeight = 1440
        layer.currentGuiScale = 5f
        layer.open(512, 288)
        layer.render(Unit, 512, 288)
        assertEquals(5f, observedDensity)

        // Shorter viewport steps down one integer density while keeping GUI coordinates unchanged.
        layer.currentFramebufferHeight = 1350
        layer.render(Unit, 512, 270)
        assertEquals(4f, observedDensity)
        assertEquals(4f, layer.currentMetrics(512, 270).viewport.density)
        assertEquals(5f, layer.currentMetrics(512, 270).guiScale)

        // Larger viewport returns to vanilla density.
        layer.currentFramebufferHeight = 1440
        layer.currentGuiScale = 4f
        layer.render(Unit, 640, 360)
        assertEquals(4f, observedDensity)
        assertEquals(1f, layer.currentMetrics(640, 360).guiUnitsPerDp)
        layer.close()

        val invalid = TestLayer(state(), dynamicGuiUnitsPerDp = { _, _, _ -> 0f })
        assertFailsWith<IllegalArgumentException> { invalid.currentMetrics(200, 100) }
    }

    @Test
    fun `currentMetrics clamps non-positive and non-finite guiScale to 1`() {
        val layer = TestLayer(state())
        for (bad in listOf(0f, -2f, Float.NaN, Float.POSITIVE_INFINITY, Float.NEGATIVE_INFINITY)) {
            layer.currentGuiScale = bad
            val metrics = layer.currentMetrics(200, 100)
            assertEquals(1f, metrics.guiScale, "Expected guiScale=1f for input $bad")
            assertEquals(1f, metrics.viewport.density, "Expected density=1f for input $bad")
        }
    }

    @OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
    @Test
    fun `unmapped mouse buttons are silently ignored by layer and overlay input`() {
        var popupOpen by mutableStateOf(true)
        var presses = 0
        val layer =
            TestLayer(state()) {
                Box(Modifier.fillMaxSize().onPointerEvent(PointerEventType.Press) { presses++ }) {
                    if (popupOpen)
                        Popup(
                            alignment = Alignment.TopStart,
                            onDismissRequest = { popupOpen = false },
                            properties = PopupProperties(focusable = false, dismissOnClickOutside = true),
                        ) {
                            Box(Modifier.size(40.dp).onPointerEvent(PointerEventType.Press) { presses++ })
                        }
                }
            }
        layer.open(200, 100)
        try {
            layer.render(Unit, 200, 100)
            val overlays = layer.overlays
            // Unmapped side button must neither hit/consume overlays nor dismiss popup or press main scene.
            assertFalse(overlays.press(10.0, 10.0, null))
            assertFalse(overlays.press(120.0, 10.0, null))
            assertFalse(layer.press(120.0, 10.0, null))
            assertFalse(layer.release(120.0, 10.0, null))
            assertTrue(popupOpen)
            assertEquals(0, presses)

            // During an active overlay press, releasing an unmapped button must not be consumed or end capture.
            assertTrue(overlays.press(10.0, 10.0, MouseButton.LEFT))
            assertEquals(1, presses)
            assertTrue(overlays.captured)
            assertFalse(overlays.release(10.0, 10.0, null))
            assertTrue(overlays.captured)
            assertTrue(overlays.release(10.0, 10.0, MouseButton.LEFT))
            assertFalse(overlays.captured)
        } finally {
            layer.close()
        }
    }
}
