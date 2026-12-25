@file:OptIn(androidx.compose.ui.InternalComposeUiApi::class, androidx.compose.ui.ExperimentalComposeUiApi::class)
@file:Suppress("DEPRECATION")

package dev.compixel.bridge

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect as LayoutRect
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.pointer.*
import androidx.compose.ui.platform.*
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.createFontFamilyResolver
import androidx.compose.ui.text.input.*
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.lifecycle.enableSavedStateHandles
import dev.compixel.platform.*
import dev.compixel.render.RecordedFrame
import java.awt.Cursor as AwtCursor
import java.awt.datatransfer.Clipboard as AwtClipboard
import java.awt.datatransfer.ClipboardOwner
import java.awt.datatransfer.DataFlavor
import java.awt.datatransfer.StringSelection
import java.awt.datatransfer.Transferable
import java.awt.datatransfer.UnsupportedFlavorException
import java.io.IOException
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference
import kotlin.coroutines.CoroutineContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.Runnable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * A Compose scene on its host's [UiThread]: every member belongs to that thread, and so do the scene's composition,
 * layout, drawing, effects and delayed callbacks. The only module permitted to import Compose's internal embedding API.
 */
class SceneBridge(
    viewport: Viewport,
    clipboard: ClipboardPort,
    private val thread: UiThread,
    uri: UriPort = UriPort.None,
) : AutoCloseable {
    // Also set by other threads, when they apply a snapshot the scene reads.
    private val dirty = AtomicBoolean(true)
    private var closed = false
    private var viewport = viewport
    private var generation = 0L
    private var lastFrameTime = Long.MIN_VALUE
    private var settleLayout = true
    private var densityChanged = false
    private var seenHotReloadGeneration: String? = System.getProperty(HOTSWAP_GENERATION_PROPERTY)
    private var hotReloadRevision by mutableLongStateOf(0L)
    private val buttons = mutableSetOf<MouseButton>()
    private val textInput
        get() = scene.textInput

    private val info = SessionWindowInfo(viewport)
    private val owners = DefaultArchitectureComponentsOwner(enforceMainThread = false)
    private val uncaught = AtomicReference<Throwable?>()
    private val exceptionHandler = CoroutineExceptionHandler { _, error ->
        uncaught.compareAndSet(null, error)
        dirty.set(true)
    }
    // Coroutines resume as tasks of the host's thread; the recomposer also runs those waiting when a frame starts.
    private val dispatcher = UiDispatcher(thread)
    private val delayScope = CoroutineScope(SupervisorJob() + dispatcher + exceptionHandler)
    private val rootDelays =
        RootDelays(
            { millis, block ->
                delayScope.launch {
                    delay(millis)
                    block.run()
                }
            },
            { (it as Job).cancel() },
        )

    private val clipboardPort = clipboard
    private val uriPort = uri
    private val nativeAwtClipboard: AwtClipboard = PortAwtClipboard(clipboardPort)
    private val fontFamilyResolver: FontFamily.Resolver by
        lazy(LazyThreadSafetyMode.NONE) {
            createFontFamilyResolver()
        }

    private fun currentClipEntry(): ClipEntry? =
        clipboardPort.readText().takeIf { it.isNotEmpty() }?.let { ClipEntry(StringSelection(it)) }

    private val clipboardManager =
        object : ClipboardManager {
            override val nativeClipboard: NativeClipboard
                get() = nativeAwtClipboard

            override fun getText(): AnnotatedString? =
                clipboardPort.readText().takeIf { it.isNotEmpty() }?.let(::AnnotatedString)

            override fun setText(annotatedString: AnnotatedString) = clipboardPort.writeText(annotatedString.text)

            override fun getClip(): ClipEntry? = currentClipEntry()

            override fun setClip(clipEntry: ClipEntry?) {
                clipboardPort.writeText(extractClipboardText(clipEntry?.asAwtTransferable).orEmpty())
            }
        }
    private val platformClipboard =
        object : Clipboard {
            @Suppress("OVERRIDE_DEPRECATION")
            override val nativeClipboard: NativeClipboard
                get() = nativeAwtClipboard

            override suspend fun getClipEntry(): ClipEntry? = currentClipEntry()

            override suspend fun setClipEntry(clipEntry: ClipEntry?) {
                clipboardPort.writeText(extractClipboardText(clipEntry?.asAwtTransferable).orEmpty())
            }
        }
    private val uriHandler =
        object : UriHandler {
            override fun openUri(uri: String) = uriPort.openUri(uri)
        }

    private fun platform(textInput: SessionTextInput, onCursor: (UiCursor) -> Unit): PlatformContext =
        object : PlatformContext.Empty() {
            override val windowInfo: WindowInfo = info
            override val isWindowTransparent = true
            override val architectureComponentsOwner = owners
            override val textInputService: PlatformTextInputService = textInput
            override val clipboard: Clipboard = platformClipboard
            override val uriHandler: UriHandler = this@SceneBridge.uriHandler
            override val fontFamilyResolver: FontFamily.Resolver
                get() = this@SceneBridge.fontFamilyResolver

            // Called for the scene's root and for each popup or dialog layer, before anything is laid out in it.
            override val rootForTestListener =
                object : PlatformContext.RootForTestListener {
                    override fun onRootForTestCreated(root: PlatformRootForTest) = rootDelays.install(root)

                    override fun onRootForTestDisposed(root: PlatformRootForTest) = Unit
                }

            override fun setPointerIcon(pointerIcon: PointerIcon) {
                onCursor(resolveUiCursor(pointerIcon))
            }

            override suspend fun startInputMethod(request: PlatformTextInputMethodRequest): Nothing {
                textInput.startRequest(request)
                try {
                    awaitCancellation()
                } finally {
                    textInput.endRequest(request)
                }
            }
        }

    private val recomposer = FrameRecomposer(dispatcher + exceptionHandler) { dirty.set(true) }
    private val scene = run {
        registerSkikoComposeImplementation()
        LayeredSceneHost(
            recomposer = recomposer,
            platform = ::platform,
            initialDensity = Density(viewport.density),
            initialSize = IntSize(viewport.width, viewport.height),
            onDirty = { dirty.set(true) },
        )
    }

    init {
        thread.check()
        owners.enableSavedStateHandles()
        owners.setLifecycleState(androidx.lifecycle.Lifecycle.State.RESUMED)
    }

    private fun rethrowUncaught() {
        uncaught.get()?.let { throw it }
    }

    private fun checkOpen() {
        thread.check()
        check(!closed) { "Scene is closed" }
        rethrowUncaught()
    }

    private fun performFrame(timeNanos: Long) {
        recomposer.performFrame(timeNanos)
        rethrowUncaught()
    }

    // Whether the scene is running its content. The content shares the thread now, so one of its callbacks could reach
    // back into the scene that is calling it, or close it, in the middle of an event or a frame.
    private var running = false

    private inline fun <T> running(block: () -> T): T {
        check(!running) {
            "UI content reached back into its own scene; queue that work for after the event or frame instead"
        }
        running = true
        try {
            return block()
        } finally {
            running = false
        }
    }

    fun setContent(content: @Composable () -> Unit) {
        checkOpen()
        settleLayout = true
        dirty.set(true)
        scene.setContent {
            CompositionLocalProvider(
                LocalClipboardManager provides clipboardManager,
                LocalClipboard provides platformClipboard,
                LocalUriHandler provides uriHandler,
            ) {
                key(hotReloadRevision) { content() }
            }
        }
        rethrowUncaught()
    }

    fun resize(viewport: Viewport) {
        checkOpen()
        if (viewport == this.viewport) return
        if (viewport.density != this.viewport.density) densityChanged = true
        this.viewport = viewport
        info.containerSize = IntSize(viewport.width, viewport.height)
        scene.resize(Density(viewport.density), IntSize(viewport.width, viewport.height))
        settleLayout = true
        dirty.set(true)
    }

    fun configure(rtl: Boolean, layoutBounds: Boolean) {
        checkOpen()
        scene.configure(rtl, layoutBounds)
        dirty.set(true)
    }

    /** Makes the next [update] and [record] run even when nothing in the scene changed. */
    fun invalidate() {
        checkOpen()
        scene.invalidateAll()
        dirty.set(true)
    }

    /**
     * Rebuilds the root composition from the current bytecode (defeating StrongSkipping) and forces a fresh frame
     * layout and recording. Used in development when IDE HotSwap redefines composable classes.
     */
    fun hotReload() {
        checkOpen()
        triggerHotReload()
    }

    private fun triggerHotReload() {
        hotReloadRevision++
        Snapshot.sendApplyNotifications()
        settleLayout = true
        dirty.set(true)
    }

    /** The active scene layer has a focused control. Its root is a non-focusable group. */
    val hasKeyboardFocus: Boolean
        get() {
            checkOpen()
            return info.isWindowFocused && scene.hasFocus
        }

    /** The overlay that would be offered a key ahead of the main scene, if any. */
    val hasKeyboardOverlay: Boolean
        get() = running {
            checkOpen()
            if (!info.isWindowFocused) return@running false
            prepareForInput()
            scene.hasKeyboardOverlay
        }

    /** Cursor shape requested by the currently hovered or captured Compose scene root. */
    val cursor: UiCursor
        get() = if (closed || !info.isWindowFocused) UiCursor.DEFAULT else scene.cursor

    /** True when an overlay layer owns pointer hover/capture or blocks input outside its bounds. */
    val overlayOwnsPointer: Boolean
        get() = !closed && info.isWindowFocused && scene.overlayOwnsPointer

    /** Preflight for native controls. Refresh pending composition on discrete input only, never during drawing. */
    fun overlayAt(x: Float, y: Float, press: Boolean, prepare: Boolean): Boolean {
        if (closed || !info.isWindowFocused) return false
        if (prepare) running { prepareForInput() }
        return scene.overlayAt(Offset(x, y), press)
    }

    val overlayGesture: Boolean
        get() = !closed && info.isWindowFocused && scene.overlayGesture

    val modalOverlay: Boolean
        get() = !closed && info.isWindowFocused && scene.modal

    /** Identity only, so a held key cannot retain a disposed scene or move to the layer underneath. */
    val keyboardOverlayToken: Any?
        get() = if (hasKeyboardOverlay) scene.keyboardOwner else null

    /** A native control took keyboard focus. Keep the window, scene lifecycle and pointer gestures active. */
    fun releaseKeyboardFocus() = running {
        if (!hasKeyboardFocus) return@running
        textInput.setComposing(null)
        scene.releaseFocus()
    }

    fun setFocused(focused: Boolean) = running {
        checkOpen()
        if (info.isWindowFocused == focused) return@running
        info.isWindowFocused = focused
        if (!focused) {
            // An unconfirmed composition is discarded, not left behind in the field as typed text.
            textInput.setComposing(null)
            buttons.clear()
            scene.cancelPointerInput()
            scene.releaseFocus()
        }
        owners.setLifecycleState(
            if (focused) androidx.lifecycle.Lifecycle.State.RESUMED else androidx.lifecycle.Lifecycle.State.STARTED
        )
    }

    private val pending: Boolean
        get() = dirty.get() || recomposer.hasPendingWork() || scene.hasPendingMeasureOrLayout || scene.hasPendingDraw

    /**
     * Brings the scene to [timeNanos]: runs effects and animation frames, composes what changed and lays it out, so the
     * host can read this frame's layout before [record] draws it. Another call with the same time composes and lays out
     * what the host wrote from that layout. False when nothing was pending, so the scene stayed as it was.
     */
    fun update(timeNanos: Long): Boolean = running {
        checkOpen()
        require(timeNanos >= lastFrameTime) { "Frame clock must be monotonic" }
        lastFrameTime = timeNanos
        val hotReloadGeneration = System.getProperty(HOTSWAP_GENERATION_PROPERTY)
        if (hotReloadGeneration != null && hotReloadGeneration != seenHotReloadGeneration) {
            seenHotReloadGeneration = hotReloadGeneration
            triggerHotReload()
        }
        if (!pending) return@running false
        if (settleLayout) {
            settleLayout = false
            if (densityChanged) {
                densityChanged = false
                // Apply updated LocalDensity before layout so BoxWithConstraints never observes (newSize, oldDensity).
                Snapshot.sendApplyNotifications()
                performFrame(timeNanos)
            }
            // The content was composed outside a frame. Lay it out before its first frame callbacks: transitions
            // register their animations during layout, and one that sees none in its first frame ends at once, as an
            // entering AnimatedVisibility would.
            scene.measureAndLayout()
            // Size/placement callbacks may feed state back into composition. Resolve that
            // startup work before exposing a picture, using the same animation timestamp.
            // Observe layout writes, not hasPendingWork(): animations can await frames forever.
            for (pass in 0 until 4) {
                performFrame(timeNanos)
                var layoutWroteState = false
                Snapshot.observe(writeObserver = { layoutWroteState = true }) { scene.measureAndLayout() }
                if (!layoutWroteState) break
                Snapshot.sendApplyNotifications()
            }
        } else {
            performFrame(timeNanos)
            scene.measureAndLayout()
        }
        rethrowUncaught()
        true
    }

    /**
     * Draws the scene into a single combined picture when [update] or an invalidation changed what it shows; null
     * otherwise.
     */
    fun record(): RecordedFrame? = running {
        checkOpen()
        val forced = dirty.getAndSet(false)
        scene.recordCombined(viewport, force = forced) { ++generation }
    }

    /**
     * Draws main and overlay planes independently into [RecordedLayers].
     *
     * Each plane is only recorded when dirty; when no overlay layers exist, [RecordedLayers.hasOverlay] is false and no
     * overlay `PictureRecorder` is allocated.
     */
    fun recordLayers(forceMain: Boolean = false, forceOverlay: Boolean = false): RecordedLayers = running {
        checkOpen()
        dirty.set(false)
        scene.recordSplit(viewport, forceMain = forceMain, forceOverlay = forceOverlay) { ++generation }
    }

    fun pointer(event: PointerInput): Boolean = running {
        checkOpen()
        if (!info.isWindowFocused) return@running false
        if ((event.action == PointerAction.PRESS || event.action == PointerAction.RELEASE) && event.button == null) {
            return@running false
        }
        prepareForInput()
        if (event.action == PointerAction.PRESS) event.button?.let(buttons::add)
        if (event.action == PointerAction.RELEASE) event.button?.let(buttons::remove)
        val type =
            when (event.action) {
                PointerAction.MOVE -> PointerEventType.Move
                PointerAction.PRESS -> PointerEventType.Press
                PointerAction.RELEASE -> PointerEventType.Release
                PointerAction.SCROLL -> PointerEventType.Scroll
                PointerAction.EXIT -> PointerEventType.Exit
            }
        val scrollScale = if (event.action == PointerAction.SCROLL) WHEEL_SCROLL_LINES else 1f
        val shiftHorizontal =
            event.action == PointerAction.SCROLL && event.modifiers.shift && event.scrollX == 0f && event.scrollY != 0f
        val scrollDelta =
            if (shiftHorizontal) {
                Offset(event.scrollY * scrollScale, 0f)
            } else {
                Offset(event.scrollX * scrollScale, event.scrollY * scrollScale)
            }
        scene.sendPointerEvent(
            eventType = type,
            position = Offset(event.x, event.y),
            scrollDelta = scrollDelta,
            timeMillis = event.timeMillis,
            buttons =
                PointerButtons(
                    isPrimaryPressed = MouseButton.LEFT in buttons,
                    isSecondaryPressed = MouseButton.RIGHT in buttons,
                    isTertiaryPressed = MouseButton.MIDDLE in buttons,
                ),
            keyboardModifiers =
                PointerKeyboardModifiers(
                    isShiftPressed = event.modifiers.shift,
                    isCtrlPressed = event.modifiers.control,
                    isAltPressed = event.modifiers.alt,
                    isMetaPressed = event.modifiers.meta,
                ),
            button =
                when (event.button) {
                    MouseButton.LEFT -> PointerButton.Primary
                    MouseButton.RIGHT -> PointerButton.Secondary
                    MouseButton.MIDDLE -> PointerButton.Tertiary
                    null -> null
                },
        )
        // Screen mode owns the pointer region; this is NOT a HUD hit-test result.
        // Compose keeps the detailed result internal in 1.13.0; the host accepts the event
        // once it has routed it to the active scene and prevents it reaching the game layer.
        rethrowUncaught()
        true
    }

    fun key(event: KeyInput): Boolean = running {
        checkOpen()
        if (!info.isWindowFocused) return@running false
        prepareForInput()
        val consumed =
            scene.sendKeyEvent(
                KeyEvent(
                    key = event.key.composeKey(),
                    type = if (event.pressed) KeyEventType.KeyDown else KeyEventType.KeyUp,
                    isShiftPressed = event.modifiers.shift,
                    isCtrlPressed = event.modifiers.control,
                    isAltPressed = event.modifiers.alt,
                    isMetaPressed = event.modifiers.meta,
                )
            )
        rethrowUncaught()
        if (consumed) return@running true
        if (event.pressed && event.key == UiKey.TAB) {
            val moved = scene.takeFocus(if (event.modifiers.shift) FocusDirection.Previous else FocusDirection.Next)
            rethrowUncaught()
            return@running moved
        }
        false
    }

    fun commitText(text: String): Boolean = running {
        checkOpen()
        prepareForInput()
        val handled = info.isWindowFocused && text.isNotEmpty() && textInput.commit(text)
        rethrowUncaught()
        handled
    }

    /** Shows [text] as the focused field's composition, replacing the previous one; null removes it. */
    fun setComposingText(text: ComposingText?): Boolean = running {
        checkOpen()
        prepareForInput()
        val handled = info.isWindowFocused && textInput.setComposing(text)
        rethrowUncaught()
        handled
    }

    private fun prepareForInput() {
        // Several GLFW events can arrive between rendered frames. Apply selection/state writes
        // before the next event, without advancing animation time beyond the last host frame.
        if (recomposer.hasPendingWork()) {
            // Before the first host frame, now is the frame time: a zero time would start animations long ago.
            performFrame(if (lastFrameTime == Long.MIN_VALUE) System.nanoTime() else lastFrameTime)
            // A transition this composition started sets its animations' targets during layout. Without it, the next
            // frame's callbacks would find them settled and end the transition at once.
            scene.measureAndLayout()
            rethrowUncaught()
        }
    }

    val hasTextInputFocus: Boolean
        get() = running {
            checkOpen()
            prepareForInput()
            textInputFocused
        }

    /** [hasTextInputFocus] as the scene stands, without applying pending state (and animation frames) first. */
    val textInputFocused: Boolean
        get() {
            checkOpen()
            return info.isWindowFocused && textInput.active
        }

    /** The focused field's caret while [textInputFocused], as the scene stands. */
    val textInputArea: TextInputArea?
        get() {
            if (!textInputFocused) return null
            val caret = textInput.focusedArea ?: return null
            return TextInputArea(caret.left, caret.top, caret.right, caret.bottom)
        }

    override fun close() = running {
        thread.check()
        if (closed) return@running
        closed = true
        delayScope.cancel()
        try {
            scene.cancelPointerInput()
            textInput.stopInput()
            scene.close()
        } finally {
            try {
                recomposer.close()
            } finally {
                owners.setLifecycleState(androidx.lifecycle.Lifecycle.State.DESTROYED)
                owners.viewModelStore.clear()
                owners.navigationEventDispatcherOwner.navigationEventDispatcher.dispose()
            }
        }
    }

    private companion object {
        const val HOTSWAP_GENERATION_PROPERTY = "compixel.hotswap.generation"
        // Native Compose Desktop reads AWT MouseWheelEvent.scrollAmount (default 3 lines on Windows/Linux, 1 on macOS).
        // Without a native AWT event, DesktopScrollable falls back to 1f, making wheel scroll 3x slower on Win/Linux.
        val WHEEL_SCROLL_LINES: Float = if (System.getProperty("os.name", "").lowercase().contains("mac")) 1f else 3f
    }
}

/** Resumes coroutines as tasks of the host's thread. */
private class UiDispatcher(private val thread: UiThread) : CoroutineDispatcher() {
    override fun dispatch(context: CoroutineContext, block: Runnable) = thread.post(block)
}

/**
 * Pure-data [java.awt.datatransfer.Clipboard] adapter over [ClipboardPort] so Compose Desktop's synchronous
 * `Clipboard.awtClipboard` checks (such as text field right-click context menus) work without initializing AWT's native
 * [java.awt.Toolkit].
 */
private class PortAwtClipboard(private val port: ClipboardPort) : AwtClipboard("CompixelUI") {
    private fun currentTransferable(): Transferable {
        val text = port.readText()
        return if (text.isEmpty()) EmptyTransferable else StringSelection(text)
    }

    override fun getContents(requestor: Any?): Transferable = currentTransferable()

    override fun getAvailableDataFlavors(): Array<DataFlavor> = currentTransferable().transferDataFlavors

    override fun isDataFlavorAvailable(flavor: DataFlavor?): Boolean {
        if (flavor == null) throw NullPointerException("flavor")
        return currentTransferable().isDataFlavorSupported(flavor)
    }

    override fun getData(flavor: DataFlavor?): Any {
        if (flavor == null) throw NullPointerException("flavor")
        return currentTransferable().getTransferData(flavor)
    }

    override fun setContents(contents: Transferable?, owner: ClipboardOwner?) {
        port.writeText(extractClipboardText(contents).orEmpty())
    }
}

private object EmptyTransferable : Transferable {
    override fun getTransferDataFlavors(): Array<DataFlavor> = emptyArray()

    override fun isDataFlavorSupported(flavor: DataFlavor?): Boolean = false

    override fun getTransferData(flavor: DataFlavor?): Any = throw UnsupportedFlavorException(flavor)
}

private fun extractClipboardText(transferable: Transferable?): String? {
    if (transferable == null || !transferable.isDataFlavorSupported(DataFlavor.stringFlavor)) return null
    return try {
        transferable.getTransferData(DataFlavor.stringFlavor) as? String
    } catch (_: UnsupportedFlavorException) {
        null
    } catch (_: IOException) {
        null
    }
}

private class SessionWindowInfo(viewport: Viewport) : WindowInfo {
    override var isWindowFocused by mutableStateOf(true)
    override var containerSize by mutableStateOf(IntSize(viewport.width, viewport.height))
}

/** Text input for the focused field, through a method request or the legacy service. */
internal class SessionTextInput : PlatformTextInputService {
    private var request: PlatformTextInputMethodRequest? = null
    private var edit: ((List<EditCommand>) -> Unit)? = null
    // The legacy service is told the value and caret; a request is asked for them.
    private var value = TextFieldValue()
    private var caret: LayoutRect? = null
    /** Where the current composition starts in the field, or -1 without one. */
    private var compositionStart = -1
    val active: Boolean
        get() = request != null || edit != null

    /** The caret in root pixels, as the focused field reports it. */
    val focusedArea: LayoutRect?
        get() = request?.focusedRectInRoot?.invoke() ?: caret

    fun startRequest(request: PlatformTextInputMethodRequest) {
        this.request = request
        compositionStart = -1
    }

    fun endRequest(request: PlatformTextInputMethodRequest) {
        if (this.request === request) {
            this.request = null
            compositionStart = -1
        }
    }

    override fun startInput(
        value: TextFieldValue,
        imeOptions: ImeOptions,
        onEditCommand: (List<EditCommand>) -> Unit,
        onImeActionPerformed: (ImeAction) -> Unit,
    ) {
        edit = onEditCommand
        this.value = value
        caret = null
        compositionStart = -1
    }

    override fun stopInput() {
        edit = null
        request = null
        caret = null
        compositionStart = -1
    }

    override fun showSoftwareKeyboard() = Unit

    override fun hideSoftwareKeyboard() = Unit

    override fun updateState(oldValue: TextFieldValue?, newValue: TextFieldValue) {
        value = newValue
    }

    override fun notifyFocusedRect(rect: LayoutRect) {
        caret = rect
    }

    fun commit(text: String): Boolean {
        val callback = request?.onEditCommand ?: edit ?: return false
        compositionStart = -1 // Committed text replaces the composition.
        callback(listOf(CommitTextCommand(text, 1)))
        return true
    }

    /** Null removes the composition, and only an existing one: it never deletes a selection. */
    fun setComposing(text: ComposingText?): Boolean {
        val callback = request?.onEditCommand ?: edit ?: return false
        if (text == null) {
            if (compositionStart < 0) return false
            compositionStart = -1
            callback(listOf(SetComposingTextCommand("", 1)))
            return true
        }
        if (compositionStart < 0) {
            // A new composition replaces the selection; later ones replace the composition in place.
            val current = request?.value?.invoke() ?: value
            compositionStart = current.composition?.start ?: current.selection.min
        }
        val cursor = compositionStart + text.cursor
        callback(listOf(SetComposingTextCommand(text.text, 1), SetSelectionCommand(cursor, cursor)))
        return true
    }
}

internal fun UiKey.composeKey(): Key =
    when (this) {
        UiKey.A -> Key.A
        UiKey.B -> Key.B
        UiKey.C -> Key.C
        UiKey.D -> Key.D
        UiKey.E -> Key.E
        UiKey.F -> Key.F
        UiKey.G -> Key.G
        UiKey.H -> Key.H
        UiKey.I -> Key.I
        UiKey.J -> Key.J
        UiKey.K -> Key.K
        UiKey.L -> Key.L
        UiKey.M -> Key.M
        UiKey.N -> Key.N
        UiKey.O -> Key.O
        UiKey.P -> Key.P
        UiKey.Q -> Key.Q
        UiKey.R -> Key.R
        UiKey.S -> Key.S
        UiKey.T -> Key.T
        UiKey.U -> Key.U
        UiKey.V -> Key.V
        UiKey.W -> Key.W
        UiKey.X -> Key.X
        UiKey.Y -> Key.Y
        UiKey.Z -> Key.Z
        UiKey.DIGIT_0 -> Key.Zero
        UiKey.DIGIT_1 -> Key.One
        UiKey.DIGIT_2 -> Key.Two
        UiKey.DIGIT_3 -> Key.Three
        UiKey.DIGIT_4 -> Key.Four
        UiKey.DIGIT_5 -> Key.Five
        UiKey.DIGIT_6 -> Key.Six
        UiKey.DIGIT_7 -> Key.Seven
        UiKey.DIGIT_8 -> Key.Eight
        UiKey.DIGIT_9 -> Key.Nine
        UiKey.MINUS -> Key.Minus
        UiKey.EQUALS -> Key.Equals
        UiKey.LEFT_BRACKET -> Key.LeftBracket
        UiKey.RIGHT_BRACKET -> Key.RightBracket
        UiKey.BACKSLASH -> Key.Backslash
        UiKey.SEMICOLON -> Key.Semicolon
        UiKey.APOSTROPHE -> Key.Apostrophe
        UiKey.GRAVE -> Key.Grave
        UiKey.COMMA -> Key.Comma
        UiKey.PERIOD -> Key.Period
        UiKey.SLASH -> Key.Slash
        UiKey.F1 -> Key.F1
        UiKey.F2 -> Key.F2
        UiKey.F3 -> Key.F3
        UiKey.F4 -> Key.F4
        UiKey.F5 -> Key.F5
        UiKey.F6 -> Key.F6
        UiKey.F7 -> Key.F7
        UiKey.F8 -> Key.F8
        UiKey.F9 -> Key.F9
        UiKey.F10 -> Key.F10
        UiKey.F11 -> Key.F11
        UiKey.F12 -> Key.F12
        UiKey.ENTER -> Key.Enter
        UiKey.ESCAPE -> Key.Escape
        UiKey.TAB -> Key.Tab
        UiKey.SPACE -> Key.Spacebar
        UiKey.BACKSPACE -> Key.Backspace
        UiKey.DELETE -> Key.Delete
        UiKey.INSERT -> Key.Insert
        UiKey.LEFT -> Key.DirectionLeft
        UiKey.RIGHT -> Key.DirectionRight
        UiKey.UP -> Key.DirectionUp
        UiKey.DOWN -> Key.DirectionDown
        UiKey.HOME -> Key.MoveHome
        UiKey.END -> Key.MoveEnd
        UiKey.PAGE_UP -> Key.PageUp
        UiKey.PAGE_DOWN -> Key.PageDown
        UiKey.NUMPAD_0 -> Key.NumPad0
        UiKey.NUMPAD_1 -> Key.NumPad1
        UiKey.NUMPAD_2 -> Key.NumPad2
        UiKey.NUMPAD_3 -> Key.NumPad3
        UiKey.NUMPAD_4 -> Key.NumPad4
        UiKey.NUMPAD_5 -> Key.NumPad5
        UiKey.NUMPAD_6 -> Key.NumPad6
        UiKey.NUMPAD_7 -> Key.NumPad7
        UiKey.NUMPAD_8 -> Key.NumPad8
        UiKey.NUMPAD_9 -> Key.NumPad9
        UiKey.NUMPAD_DECIMAL -> Key.NumPadDot
        UiKey.NUMPAD_DIVIDE -> Key.NumPadDivide
        UiKey.NUMPAD_MULTIPLY -> Key.NumPadMultiply
        UiKey.NUMPAD_SUBTRACT -> Key.NumPadSubtract
        UiKey.NUMPAD_ADD -> Key.NumPadAdd
        UiKey.NUMPAD_ENTER -> Key.NumPadEnter
        UiKey.NUMPAD_EQUALS -> Key.NumPadEquals
        UiKey.SHIFT_LEFT -> Key.ShiftLeft
        UiKey.SHIFT_RIGHT -> Key.ShiftRight
        UiKey.CTRL_LEFT -> Key.CtrlLeft
        UiKey.CTRL_RIGHT -> Key.CtrlRight
        UiKey.ALT_LEFT -> Key.AltLeft
        UiKey.ALT_RIGHT -> Key.AltRight
        UiKey.META_LEFT -> Key.MetaLeft
        UiKey.META_RIGHT -> Key.MetaRight
        UiKey.CAPS_LOCK -> Key.CapsLock
        UiKey.NUM_LOCK -> Key.NumLock
        UiKey.SCROLL_LOCK -> Key.ScrollLock
        UiKey.PRINT_SCREEN -> Key.PrintScreen
        UiKey.PAUSE -> Key.Break
        UiKey.MENU -> Key.Menu
        UiKey.UNKNOWN -> Key.Unknown
    }

private val awtPointerIconMap: Map<PointerIcon, UiCursor> by lazy {
    mapOf(
        PointerIcon(AwtCursor.getPredefinedCursor(AwtCursor.N_RESIZE_CURSOR)) to UiCursor.RESIZE_NS,
        PointerIcon(AwtCursor.getPredefinedCursor(AwtCursor.S_RESIZE_CURSOR)) to UiCursor.RESIZE_NS,
        PointerIcon(AwtCursor.getPredefinedCursor(AwtCursor.E_RESIZE_CURSOR)) to UiCursor.RESIZE_EW,
        PointerIcon(AwtCursor.getPredefinedCursor(AwtCursor.W_RESIZE_CURSOR)) to UiCursor.RESIZE_EW,
        PointerIcon(AwtCursor.getPredefinedCursor(AwtCursor.MOVE_CURSOR)) to UiCursor.RESIZE_ALL,
        PointerIcon(AwtCursor.getPredefinedCursor(AwtCursor.NW_RESIZE_CURSOR)) to UiCursor.RESIZE_NWSE,
        PointerIcon(AwtCursor.getPredefinedCursor(AwtCursor.SE_RESIZE_CURSOR)) to UiCursor.RESIZE_NWSE,
        PointerIcon(AwtCursor.getPredefinedCursor(AwtCursor.NE_RESIZE_CURSOR)) to UiCursor.RESIZE_NESW,
        PointerIcon(AwtCursor.getPredefinedCursor(AwtCursor.SW_RESIZE_CURSOR)) to UiCursor.RESIZE_NESW,
    )
}

private fun resolveUiCursor(icon: PointerIcon): UiCursor {
    if (icon is UiCursorCarrier) return icon.uiCursor
    return when (icon) {
        PointerIcon.Default -> UiCursor.DEFAULT
        PointerIcon.Hand -> UiCursor.HAND
        PointerIcon.Text -> UiCursor.TEXT
        PointerIcon.Crosshair -> UiCursor.CROSSHAIR
        else -> awtPointerIconMap[icon] ?: UiCursor.DEFAULT
    }
}
