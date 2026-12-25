package dev.compixel.host

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import dev.compixel.bridge.RecordedLayers
import dev.compixel.host.internal.OverlayInput
import dev.compixel.platform.ClipboardPort
import dev.compixel.platform.KeyInput
import dev.compixel.platform.Modifiers
import dev.compixel.platform.MouseButton
import dev.compixel.platform.PointerAction
import dev.compixel.platform.PointerInput
import dev.compixel.platform.SoundSpec
import dev.compixel.platform.UiCursor
import dev.compixel.platform.UiKey
import dev.compixel.platform.UiThread
import dev.compixel.platform.UriPort
import dev.compixel.render.CpuDetail
import dev.compixel.render.CpuPhase
import dev.compixel.render.FramePlacement
import dev.compixel.render.FrameRenderer
import dev.compixel.render.RenderBackend
import dev.compixel.render.RendererStatistics
import dev.compixel.render.UiFrameProfiler
import dev.compixel.render.measureCpu
import dev.compixel.render.measureDetail
import dev.compixel.ui.UiDesign
import dev.compixel.ui.theme.ColorSchemes
import dev.compixel.ui.theme.LocalColorEditor
import dev.compixel.ui.theme.LocalColorSchemes
import dev.compixel.ui.theme.LocalSoundPlayer
import dev.compixel.ui.theme.LocalSoundSchemes
import dev.compixel.ui.theme.SoundSchemes
import dev.compixel.ui.theme.UiSoundPlayer
import java.util.EnumSet

/** Native images that a [UiLayer] prepares before each frame, such as item icons the game draws. */
interface NativeImageSource : AutoCloseable {
    /** The session laid out its content for frame [frame], the session's count of them, which may demand images. */
    fun laidOut(frame: Long)

    /** Prepares the demanded images; true when that changed what the frame shows, before the layer draws it. */
    fun prepare(now: Long, current: ScreenMetrics): Boolean

    /** Discards prepared images after the platform reset its GPU resources. */
    fun reset()
}

/** One session's renderer and native images. A [UiLayer] creates them when it opens and closes them in order. */
class UiLayerSurface<D>(
    val renderer: FrameRenderer<D>,
    val items: NativeImageSource,
    val tooltips: NativeImageSource,
    val drawings: NativeImageSource,
    /** Optional lazy factory for the separate overlay-plane renderer; null keeps single-plane rendering. */
    val createOverlayRenderer: (() -> FrameRenderer<D>)? = null,
)

/**
 * A Compose session drawn inside a game's screen or HUD, with its renderer and native images: everything about such a
 * host that does not depend on the game. A platform subclass supplies the window, clipboard, feedback, renderer and
 * native images and translates the game's input. The layer is not a screen: the host keeps the native lifecycle and
 * input policy, and the input methods report whether Compose consumed an event. Every member runs on the platform's
 * [thread], and so does the content: its composition, layout, drawing and callbacks.
 *
 * Each session starts on [open] with fresh [contentState] subscriptions and ends on [close]. While another screen
 * covers its host, [suspend] keeps the session for [open] to show again; when its host closes for good, [exit] lets a
 * [ScreenTransition] in the content finish before the layer closes. Its content is wrapped in the host's [design],
 * inside [LocalSoundPlayer], [LocalSoundSchemes], [LocalColorSchemes] and [LocalColorEditor]. [prepare] composes, lays
 * out and renders a frame, so the host can read its layout before drawing beneath Compose, and [render] presents it.
 * Animation time starts with the first frame that [render] presents: the frames prepared before it share one frame
 * time. The input methods forward events to Compose; [handled] then runs what the content asked for during the event.
 *
 * [G] is the platform's graphics context for drawing and [D] its renderer's presentation destination.
 */
abstract class UiLayer<G, D>(
    val renderBackend: RenderBackend,
    private val minimumUiDensity: Float,
    private val design: UiDesign,
    private val windowFocused: () -> Boolean,
    /**
     * Runs after each frame's layout and before its drawing, for the platform to show what the layout asks for, such as
     * the contents of the slots it placed. True when that changed state the content reads.
     */
    private val prepareFrameContent: () -> Boolean,
    /** The content's game state, opened before each session composes and closed with it. */
    private val contentState: UiStateBinding,
    /** Closes the host, as its own close action does, when the content asked for it through [requestClose]. */
    private val closeHost: () -> Unit,
    /** Opens the color editor over the host when the content asks through [LocalColorEditor]; null where none can. */
    private val openColorEditor: (() -> Unit)?,
    private val content: @Composable () -> Unit,
) {
    var session: UiSession? = null
        private set

    private var surface: UiLayerSurface<D>? = null
    private var overlayRenderer: FrameRenderer<D>? = null
    private var overlayPlacement: FramePlacement? = null
    private var overlayMetrics: ScreenMetrics? = null
    private var lastOverlayTime = 0L

    // Compose reads and writes the system clipboard itself, on the thread the platform's own text fields use.
    private val clipboard =
        object : ClipboardPort {
            override fun readText() = systemClipboard

            override fun writeText(text: String) {
                systemClipboard = text
            }
        }
    private val characters = CommittedCharacters()
    // Keys pressed and not released yet: another press of one of them is the key repeating while held.
    private val heldKeys = EnumSet.noneOf(UiKey::class.java)

    /** A physical Escape press was consumed by an overlay. Its repeats and release belong to that same press. */
    var ownsOverlayEscape: Boolean = false
        private set

    private var closeRequested = false
    private var editorRequested = false
    private var pendingUri: String? = null
    private val uri = UriPort { pendingUri = it }
    private val requestColorEditor: (() -> Unit)? = openColorEditor?.let { { editorRequested = true } }
    private val pendingSounds = ArrayList<SoundSpec>()
    private val soundPlayer = UiSoundPlayer { sound ->
        if (!sound.isSilent && pendingSounds.lastOrNull() != sound) pendingSounds += sound
    }
    // Whether this session already warned that its content queued more tasks than the host can hold.
    private var rejectionsReported = false
    private var seenResourceEpoch = 0L
    private var shownColorSchemes: ColorSchemes? = null
    private val colorSchemesState = mutableStateOf(ColorSchemes.Empty)
    private var shownSoundSchemes: SoundSchemes? = null
    private val soundSchemesState = mutableStateOf(SoundSchemes.Empty)
    internal val overlayInput = OverlayInput(this)
    internal var metrics: ScreenMetrics? = null
        private set

    /** Set by [prepare] for the [render] call that presents the frame. */
    private var prepared: ScreenMetrics? = null
    private var windowFocus: Boolean? = null
    private var closedStatistics = RendererStatistics(renderBackend, 0, 0, 0)
    // The session's visibility, which a ScreenTransition in the content animates.
    private var presence: ScreenPresence? = null
    private var clock = FrameClock()
    private var layouts = 0L

    /** True while another screen covers the host, which stays open and may show this session again; see [suspend]. */
    var suspended = false
        private set

    /** True while the content plays its exit transition after its host closed; see [exit]. */
    var exiting = false
        private set

    val rendererStatistics: RendererStatistics
        get() = surface?.renderer?.statistics ?: closedStatistics

    /** Whether [prepare] made a frame that [render] has not presented yet. */
    val framePrepared: Boolean
        get() = prepared != null

    val hasTextInputFocus: Boolean
        get() = session?.hasTextInputFocus == true

    /** Opt-in per-frame history. */
    val frameProfiler: UiFrameProfiler? =
        if (java.lang.Boolean.getBoolean("compixel.profile"))
            UiFrameProfiler(measureAllocations = java.lang.Boolean.getBoolean("compixel.allocations"))
        else null

    init {
        require(minimumUiDensity.isFinite() && minimumUiDensity >= 0f)
    }

    /** The thread the platform runs its UI on: the one that owns the window, the game's objects and the renderer. */
    protected abstract val thread: UiThread

    /** The window's framebuffer width in pixels. */
    protected abstract val framebufferWidth: Int

    /** The window's framebuffer height in pixels. */
    protected abstract val framebufferHeight: Int

    /** Framebuffer pixels per GUI unit. */
    protected abstract val guiScale: Float

    /** GUI units per Compose dp for the current framebuffer size and [guiScale]; defaults to `1f`. */
    protected open fun guiUnitsPerDp(framebufferWidth: Int, framebufferHeight: Int, guiScale: Float): Float = 1f

    /** The system clipboard's text. */
    protected abstract var systemClipboard: String

    /** Plays a UI [sound] on the host, such as through Minecraft's SoundManager. */
    protected abstract fun playSound(sound: SoundSpec)

    /** Opens an external [uri] requested via Compose's `LocalUriHandler`, after input handling finishes. */
    protected open fun openUri(uri: String) {}

    /** The modifier keys held now, which pointer events carry. */
    protected abstract fun pointerModifiers(): Modifiers

    /** Changes whenever the platform reset its GPU resources, for example after a resource reload. */
    protected abstract val resourceEpoch: Long

    /** The color scheme files of the current resources and the player's choices: a new value when either changes. */
    protected abstract val colorSchemes: ColorSchemes

    /** The sound scheme files of the current resources: a new value after resource reloads. */
    protected open val soundSchemes: SoundSchemes
        get() = SoundSchemes.Empty

    /** Reports a problem of the content, for example tasks the host refused. */
    protected abstract fun warn(message: String)

    /** Creates a new session's renderer and native images. */
    protected abstract fun createSurface(profiler: UiFrameProfiler?): UiLayerSurface<D>

    /** Where [render] presents the frame. */
    protected abstract fun destination(graphics: G, metrics: ScreenMetrics): D

    /**
     * Destination for presenting the overlay plane with optional tight-bounds [placement]. Defaults to [destination]
     * for adapters that present full-screen overlays only.
     */
    protected open fun overlayDestination(graphics: G, metrics: ScreenMetrics, placement: FramePlacement): D =
        destination(graphics, metrics)

    /** Provides the platform's composition locals around the content, such as its native image mailboxes. */
    @Composable
    protected open fun ProvideContent(content: @Composable () -> Unit) {
        content()
    }

    /** Hides transient native overlays, such as an item tooltip, as pointer presses, keys and resizes do. */
    protected open fun dismissTransient() {}

    /** Runs before a frame is prepared, for example to draw what the platform batched so far. */
    protected open fun beforePrepare(graphics: G?) {}

    /** Runs right before the renderer presents the frame. */
    protected open fun beforePresent(graphics: G) {}

    /**
     * Applies the main-plane pointer [cursor] while [present] runs (before native widgets and third-party screen
     * overlays extract). Ignored by hosts without dynamic cursors.
     */
    protected open fun applyMainCursor(graphics: G, cursor: UiCursor) {}

    /**
     * Applies the overlay-plane pointer [cursor] while [renderOverlay] runs (after third-party overlays), only when an
     * overlay layer owns pointer hover/capture or blocks outside input.
     */
    protected open fun applyOverlayCursor(graphics: G, cursor: UiCursor) {}

    /** Runs after each prepared frame, for example to follow the focused text field with the platform's text input. */
    protected open fun afterFrame(session: UiSession, metrics: ScreenMetrics) {}

    /** Mirrors the focused Compose control to a host that shares keyboard focus with native controls. */
    protected open fun syncKeyboardFocus(focused: Boolean) {}

    /** Discards an unconfirmed composition before a press or a transfer to another control. */
    protected open fun discardComposition(session: UiSession?) {}

    /** Called by the host when a native control takes keyboard focus from Compose. */
    protected fun releaseKeyboardFocus() {
        heldKeys.clear()
        characters.reset()
        discardComposition(session)
        session?.releaseKeyboardFocus()
    }

    /**
     * Runs when the session stops taking input: first when the layer closes, and when the host is covered or closes
     * while the content plays its exit.
     */
    protected open fun beforeClose() {}

    /** Adds the platform's native resources to an enabled [frameProfiler] after each presented frame. */
    protected open fun profileResources(profiler: UiFrameProfiler) {}

    /**
     * Creates the session and renderer for a [width]x[height] GUI area, or resizes the open session. A [suspended]
     * session shows again as it was, with its game state sampled anew; one still [exiting] is released and a new one
     * starts.
     */
    fun open(width: Int, height: Int) {
        thread.check()
        if (exiting) close()
        val current = currentMetrics(width, height)
        refreshSchemes()
        val existing = session
        if (existing == null || existing.state == SessionState.CLOSED) {
            // Open the binding before the first composition reads its game state.
            contentState.open()
            rejectionsReported = false
            clock = FrameClock()
            val created = createSurface(frameProfiler)
            val shown = ScreenPresence()
            try {
                session =
                    UiSession(current.viewport, clipboard, uri = uri, thread = thread) {
                        CompositionLocalProvider(
                            LocalSoundPlayer provides soundPlayer,
                            LocalSoundSchemes provides soundSchemesState.value,
                            LocalColorSchemes provides colorSchemesState.value,
                            LocalColorEditor provides requestColorEditor,
                            LocalScreenPresence provides shown,
                            LocalGameThread provides contentState.gameThread,
                            LocalGameStates provides contentState,
                        ) {
                            ProvideContent { design.Decorate(content) }
                        }
                    }
                surface = created
                presence = shown
                windowFocus = null
            } catch (error: Throwable) {
                closeSurface(created)
                throw error
            }
            seenResourceEpoch = resourceEpoch
        } else {
            existing.resize(current.viewport)
            if (suspended) {
                suspended = false
                contentState.resume() // The game went on while another screen covered the host.
            }
        }
        metrics = current
        updateWindowFocus()
    }

    /**
     * Another screen covers the host, which stays open and may show this session again, as a recipe viewer does over a
     * container. The session keeps its content and state but takes no input and no focus until [open] shows it again,
     * or [close] releases it.
     */
    fun suspend() {
        if (session == null || suspended || exiting) return
        leave()
        suspended = true
        updateWindowFocus()
    }

    /**
     * The host closed for good. When its content uses [ScreenTransition]s, the content's state ends, the session plays
     * their exits without input while its host goes on calling [render], and this returns true; close the layer once
     * [exitFinished]. Otherwise the layer closes at once and this returns false.
     */
    fun exit(): Boolean {
        if (exiting) return true
        val shown = presence
        if (session == null || suspended || shown == null || !shown.animated) {
            close()
            return false
        }
        leave()
        exiting = true
        updateWindowFocus()
        contentState.close() // No more tasks or samples; the content keeps showing the last values.
        shown.hide()
        return true
    }

    /** Whether the exit that [exit] started has finished, so the layer can close. */
    val exitFinished: Boolean
        get() = exiting && presence.let { it == null || it.exited }

    // The host stops showing the session: its hover, transient overlays, typing and the platform's text input end.
    private fun leave() {
        overlayInput.reset()
        if (metrics != null) pointer(PointerAction.EXIT, -1.0, -1.0)
        dismissTransient()
        characters.reset()
        heldKeys.clear()
        ownsOverlayEscape = false
        beforeClose()
    }

    /** Lays the content out ahead of the first frame, so the host can read layout geometry while it initializes. */
    fun layout() {
        session?.update(clock.next())
    }

    /**
     * Composes, lays out and renders the next frame, ahead of the [render] call that presents it, so the host can read
     * this frame's layout before drawing anything beneath Compose. [graphics] is null where the platform prepares
     * frames without a graphics context.
     */
    fun prepare(graphics: G?, width: Int, height: Int) {
        overlayMetrics = null
        thread.check()
        if (prepared != null) {
            prepared = null
            frameProfiler?.endFrame()
        } // The host never presented it.
        if (session == null) return
        val profiler = frameProfiler
        if (profiler == null) {
            prepared = prepareFrame(graphics, width, height)
            return
        }
        profiler.beginFrame()
        try {
            prepared = prepareFrame(graphics, width, height)
        } catch (error: Throwable) {
            profiler.endFrame()
            throw error
        }
    }

    /** Presents the frame from [prepare], preparing one first when the host did not. */
    fun render(graphics: G, width: Int, height: Int) {
        if (prepared == null) prepare(graphics, width, height)
        val current = prepared ?: return
        prepared = null
        val profiler = frameProfiler
        if (profiler == null) present(graphics, current)
        else
            try {
                present(graphics, current)
            } finally {
                profiler.endFrame()
            }
    }

    private fun prepareFrame(graphics: G?, width: Int, height: Int): ScreenMetrics? {
        val active = session ?: return null
        val surface = checkNotNull(surface)
        val backend = surface.renderer
        val current =
            frameProfiler.measureCpu(CpuPhase.HOST) {
                val current = currentMetrics(width, height)
                if (current != metrics) {
                    dismissTransient()
                    active.resize(current.viewport)
                    metrics = current
                }
                updateWindowFocus()
                refreshSchemes()
                beforePrepare(graphics)
                val epoch = resourceEpoch
                if (seenResourceEpoch != epoch) {
                    surface.drawings.reset()
                    surface.items.reset()
                    surface.tooltips.reset()
                    backend.reset()
                    overlayRenderer?.reset()
                    seenResourceEpoch = epoch
                }
                if (surface.createOverlayRenderer == null && backend.needsFrame) active.invalidate()
                current
            }
        val time = clock.next()
        var layout = 0L
        fun laidOut() {
            if (layout == 0L) layout = ++layouts
            surface.items.laidOut(layout)
            surface.tooltips.laidOut(layout)
            surface.drawings.laidOut(layout)
        }
        // Composition and layout come first: they tell the platform which slots, icons and tooltips this frame shows.
        fun compose() =
            frameProfiler.measureCpu(CpuPhase.RECORD) {
                frameProfiler.measureDetail(CpuDetail.COMPOSE) { active.update(time) }
            }
        var composed = compose()
        if (frameProfiler.measureCpu(CpuPhase.HOST) { prepareFrameContent() }) {
            // What the platform read for this layout is composed and laid out at the same frame time.
            composed = compose() || composed
        }
        if (composed) laidOut()
        val itemsChanged =
            frameProfiler.measureCpu(CpuPhase.ITEMS) { surface.items.prepare(System.nanoTime(), current) }
        val tooltipChanged =
            frameProfiler.measureCpu(CpuPhase.TOOLTIP) { surface.tooltips.prepare(System.nanoTime(), current) }
        val drawingsChanged =
            frameProfiler.measureCpu(CpuPhase.ITEMS) { surface.drawings.prepare(System.nanoTime(), current) }
        val overlayFactory = surface.createOverlayRenderer
        val layers =
            frameProfiler.measureCpu(CpuPhase.RECORD) {
                if (itemsChanged || tooltipChanged || drawingsChanged) {
                    // A new native image can also change geometry, e.g. a tooltip reporting its size.
                    active.invalidate()
                    frameProfiler.measureDetail(CpuDetail.COMPOSE) { active.update(time) }
                    laidOut()
                }
                frameProfiler.measureDetail(CpuDetail.DRAW) {
                    if (overlayFactory == null) active.record()?.let { RecordedLayers(it, null, null) }
                    else
                        active.recordLayers(
                            forceMain = backend.needsFrame,
                            forceOverlay = overlayRenderer?.needsFrame == true,
                        )
                }
            }
        if (layers != null) {
            try {
                overlayPlacement = layers.overlayPlacement
                val generation = layers.overlay?.generation ?: layers.main?.generation
                if (generation != null) {
                    frameProfiler?.recorded(generation)
                    frameProfiler.measureCpu(CpuPhase.RENDER) {
                        layers.main?.let(backend::render)
                        layers.overlay?.let { frame ->
                            val renderer =
                                overlayRenderer ?: checkNotNull(overlayFactory)().also { overlayRenderer = it }
                            renderer.render(frame)
                        }
                    }
                    frameProfiler?.rendered()
                }
                // Retain the allocation across short gaps between adjacent tooltips, but release it when idle.
                if (overlayPlacement != null) lastOverlayTime = System.nanoTime()
                else if (overlayRenderer != null && System.nanoTime() - lastOverlayTime >= 1_000_000_000L) {
                    overlayRenderer?.close()
                    overlayRenderer = null
                }
            } finally {
                frameProfiler.measureCpu(CpuPhase.FRAME_RELEASE) { layers.close() }
            }
        }
        frameProfiler.measureCpu(CpuPhase.HOST) {
            syncKeyboardFocus(active.hasKeyboardFocus)
            afterFrame(active, current)
        }
        return current
    }

    private fun present(graphics: G, current: ScreenMetrics) {
        val backend = surface?.renderer ?: return
        frameProfiler.measureCpu(CpuPhase.PRESENT) {
            beforePresent(graphics)
            backend.present(destination(graphics, current))
        }
        val active = session
        if (shown && active != null && !active.overlayOwnsPointer) {
            applyMainCursor(graphics, active.cursor)
        }
        overlayMetrics = current.takeIf { overlayPlacement != null }
        clock.presented()
        frameProfiler?.let(::profileResources)
    }

    /** Submit at most once, only after this frame's screen was actually presented. */
    fun renderOverlay(graphics: G) {
        val current = overlayMetrics ?: return
        overlayMetrics = null
        val placement = overlayPlacement ?: return
        beforePresent(graphics)
        overlayRenderer?.present(overlayDestination(graphics, current, placement))
        val active = session
        if (shown && active != null && active.overlayOwnsPointer) {
            applyOverlayCursor(graphics, active.cursor)
        }
    }

    /** Follows the window focus and flushes queued sounds; hosts call it every game tick. */
    fun tick() {
        updateWindowFocus()
        flushSounds()
        reportRejectedActions()
    }

    /**
     * Runs the content's pending tasks, samples its game state and then closes the host or opens the color editor if
     * the content asked to.
     */
    fun tickContent() {
        contentState.tick()
        runRequests()
    }

    /**
     * Closes the host: before the input event during which it was called returns, otherwise at the next [tickContent].
     * A close button in the content calls it from its click; from another thread, post it to the game thread.
     */
    fun requestClose() {
        thread.check()
        closeRequested = true
    }

    /**
     * Runs what the content asked for while Compose handled an input event, before the event returns, as vanilla
     * widgets act inside their input handlers: the tasks it queued, after which its game state refreshes, then a close
     * or color editor request. True when Compose [consumed] the event or the content closed the host, which then takes
     * nothing more from the event.
     */
    fun handled(consumed: Boolean): Boolean {
        // Another input event can reach a native overlay before the next frame.
        syncKeyboardFocus(session?.hasKeyboardFocus == true)
        contentState.runTasks()
        runRequests()
        return consumed || !contentState.isOpen
    }

    fun press(x: Double, y: Double, button: MouseButton?): Boolean {
        if (button == null) return false
        discardComposition(session)
        return pointer(PointerAction.PRESS, x, y, button)
    }

    fun release(x: Double, y: Double, button: MouseButton?): Boolean {
        if (button == null) return false
        return pointer(PointerAction.RELEASE, x, y, button)
    }

    fun move(x: Double, y: Double): Boolean = pointer(PointerAction.MOVE, x, y)

    fun scroll(x: Double, y: Double, scrollX: Double, scrollY: Double): Boolean =
        pointer(PointerAction.SCROLL, x, y, scrollX = -scrollX.toFloat(), scrollY = -scrollY.toFloat())

    /**
     * Offers Escape to a focusable overlay before the host's normal close binding. Null means no overlay was offered
     * the key; false means it declined, and the caller should try its native fallback without delivering to Compose
     * twice. The overlay decides whether this key actually dismisses it.
     */
    fun offerEscapeToKeyboardOverlay(dispatch: () -> Boolean): Boolean? {
        if (ownsOverlayEscape) return true
        val active = session ?: return null
        if (!shown || !active.hasKeyboardOverlay) return null
        val consumed = handled(dispatch())
        if (consumed && shown && session === active) ownsOverlayEscape = true
        return consumed
    }

    /** Completes an overlay-owned Escape without sending its release to the newly focused scene. */
    fun releaseOverlayEscape(): Boolean {
        if (!ownsOverlayEscape) return false
        ownsOverlayEscape = false
        heldKeys.remove(UiKey.ESCAPE)
        return true
    }

    fun key(input: KeyInput): Boolean {
        if (!shown) return false
        if (input.pressed) {
            heldKeys.add(input.key)
            dismissTransient()
        } else {
            heldKeys.remove(input.key)
        }
        val consumed = session?.key(input) == true
        flushSounds()
        return consumed
    }

    /**
     * Commits a typed UTF-16 unit. A high surrogate is held for its pair; it counts as consumed while a text input has
     * focus.
     */
    fun typeCharacter(character: Char): Boolean {
        if (!shown) return false
        val text = characters.accept(character) ?: return character.isHighSurrogate() && hasTextInputFocus
        return session?.commitText(text) == true
    }

    /** Commits typed text, such as one code point; true when Compose took any of it. */
    fun typeText(text: String): Boolean {
        if (!shown) return false
        var consumed = false
        text.forEach { character ->
            characters.accept(character)?.let { consumed = session?.commitText(it) == true || consumed }
        }
        return consumed
    }

    /** Releases the session and every owned resource. [open] can start a new session afterwards. */
    fun close() {
        overlayInput.reset()
        if (prepared != null) {
            prepared = null
            frameProfiler?.endFrame()
        }
        syncKeyboardFocus(false)
        beforeClose()
        closeRequested = false // A request ends with the session that made it.
        editorRequested = false
        pendingUri = null
        pendingSounds.clear()
        suspended = false
        exiting = false
        presence = null
        try {
            session?.close()
        } finally {
            session = null
            characters.reset()
            heldKeys.clear()
            ownsOverlayEscape = false
            // After the composition is disposed, so the content reads its state until the end.
            contentState.close()
            surface?.let { closing ->
                surface = null
                closeSurface(closing)
            }
        }
    }

    private fun closeSurface(closing: UiLayerSurface<D>) {
        try {
            closing.items.close()
        } finally {
            try {
                closing.tooltips.close()
            } finally {
                try {
                    closing.drawings.close()
                } finally {
                    try {
                        overlayRenderer?.let { overlay ->
                            overlayRenderer = null
                            overlay.close()
                        }
                    } finally {
                        overlayPlacement = null
                        overlayMetrics = null
                        try {
                            closing.renderer.close()
                        } finally {
                            closedStatistics = closing.renderer.statistics
                        }
                    }
                }
            }
        }
    }

    fun currentMetrics(width: Int, height: Int): ScreenMetrics {
        val fbWidth = framebufferWidth.coerceAtLeast(1)
        val fbHeight = framebufferHeight.coerceAtLeast(1)
        val rawScale = guiScale
        val scale = if (rawScale.isFinite()) rawScale.coerceAtLeast(1f) else 1f
        return ScreenMetrics(
            fbWidth,
            fbHeight,
            width.coerceAtLeast(1),
            height.coerceAtLeast(1),
            scale,
            guiUnitsPerDp(fbWidth, fbHeight, scale),
            minimumUiDensity,
        )
    }

    // Closing wins over a color editor requested in the same event.
    private fun runRequests() {
        val close = closeRequested
        val editor = editorRequested
        val uri = pendingUri
        closeRequested = false
        editorRequested = false
        pendingUri = null
        if (close) {
            if (uri != null) openUri(uri)
            closeHost()
        } else if (editor) {
            openColorEditor?.invoke()
        } else if (uri != null) {
            openUri(uri)
        }
    }

    private fun refreshSchemes() {
        val nextColors = colorSchemes
        if (shownColorSchemes !== nextColors) {
            shownColorSchemes = nextColors
            colorSchemesState.value = nextColors
        }
        val nextSounds = soundSchemes
        if (shownSoundSchemes !== nextSounds) {
            shownSoundSchemes = nextSounds
            soundSchemesState.value = nextSounds
        }
    }

    private fun flushSounds() {
        if (pendingSounds.isEmpty()) return
        val queued = pendingSounds.toList()
        pendingSounds.clear()
        queued.forEach(::playSound)
    }

    // A post() the queue refused loses its work. Say so once per session, without flooding the log.
    private fun reportRejectedActions() {
        if (rejectionsReported) return
        val rejected = contentState.rejectedTasks
        if (rejected == 0L) return
        rejectionsReported = true
        warn("UI content queued more tasks than its screen can hold; $rejected were rejected")
    }

    // Input reaches the session only while its host shows it.
    internal val shown
        get() = !suspended && !exiting

    private fun updateWindowFocus() {
        val now = !suspended && !exiting && windowFocused()
        if (now == windowFocus) return
        overlayInput.reset()
        characters.reset()
        heldKeys.clear()
        ownsOverlayEscape = false
        windowFocus = now
        if (!now) dismissTransient()
        session?.setFocused(now)
        if (!now) syncKeyboardFocus(false)
    }

    private fun pointer(
        action: PointerAction,
        x: Double,
        y: Double,
        button: MouseButton? = null,
        scrollX: Float = 0f,
        scrollY: Float = 0f,
    ): Boolean {
        if (!shown) return false
        val current = metrics ?: return false
        if (action == PointerAction.PRESS || action == PointerAction.SCROLL || action == PointerAction.EXIT) {
            dismissTransient()
        }
        val consumed =
            session?.pointer(
                PointerInput(action, current.pixelX(x), current.pixelY(y), button, scrollX, scrollY, pointerModifiers())
            ) ?: false
        flushSounds()
        return consumed
    }
}

/**
 * A session's frame times. They stay at the first recording's time until the session's first frame shows, and then go
 * on from there with the real time. Otherwise the time a slow first frame took to compose and draw, and frames recorded
 * before it such as [UiLayer.layout]'s, would count toward an entrance, which could be over before anyone saw it.
 */
private class FrameClock {
    private var start = Long.MIN_VALUE
    // The real time that passed before the first frame showed.
    private var hidden = 0L
    private var running = false

    /** The frame time for a frame recorded now. */
    fun next(): Long {
        val now = System.nanoTime()
        if (start == Long.MIN_VALUE) start = now
        return if (running) now - hidden else start
    }

    /** A frame showed; after the first one, time passes. */
    fun presented() {
        if (running) return
        running = true
        if (start != Long.MIN_VALUE) hidden = System.nanoTime() - start
    }
}
