package dev.compixel.platform

import java.util.concurrent.atomic.AtomicReference

data class Viewport(val width: Int, val height: Int, val density: Float = 1f) {
    init {
        require(width > 0 && height > 0) { "Viewport must have positive pixel dimensions" }
        require(density.isFinite() && density > 0) { "Density must be finite and positive" }
    }

    fun guiToPixel(value: Double): Float = (value * density).toFloat()
}

interface ClipboardPort {
    fun readText(): String

    fun writeText(text: String)
}

class MemoryClipboard : ClipboardPort {
    private val text = AtomicReference("")

    override fun readText(): String = text.get()

    override fun writeText(text: String) {
        this.text.set(text)
    }
}

/** Opens an external URI on the host, such as a web page in the system browser. */
fun interface UriPort {
    fun openUri(uri: String)

    companion object {
        /** Discards URI open requests, for example in headless tests or HUD layers. */
        val None = UriPort {}
    }
}

/**
 * One UI sound playback specification: a sound [id] (either a host sound event such as `minecraft:ui.button.click` or a
 * direct audio resource path ending in `.ogg` or `.wav` such as `example:sounds/ui/click.ogg`), played at [volume]
 * (`0f..1f`, matching Minecraft's `SimpleSoundInstance.forUI` default of `0.25f`) and [pitch] (`0.5f..2f`).
 *
 * Use [None] to explicitly silence a sound role or an individual control.
 */
data class SoundSpec(
    val id: String,
    val volume: Float = DEFAULT_VOLUME,
    val pitch: Float = 1f,
) {
    init {
        require(volume.isFinite() && volume >= 0f) { "Sound volume must be finite and non-negative: $volume" }
        require(pitch.isFinite() && pitch > 0f) { "Sound pitch must be finite and positive: $pitch" }
    }

    /** True when playback should produce no audio. */
    val isSilent: Boolean
        get() = id.isEmpty() || volume == 0f

    /** True when [id] targets a direct audio file resource (`.ogg` or `.wav`) rather than a host sound event ID. */
    val isAudioResource: Boolean
        get() = id.endsWith(".ogg", ignoreCase = true) || id.endsWith(".wav", ignoreCase = true)

    companion object {
        /** Matches Minecraft's `SimpleSoundInstance.forUI(event, pitch)` default UI volume. */
        const val DEFAULT_VOLUME = 0.25f

        /** Explicit silence: suppresses playback for a role or a single control. */
        val None = SoundSpec("", volume = 0f, pitch = 1f)

        /** Standard UI button click (`minecraft:ui.button.click`), matching native screens. */
        val DefaultClick = SoundSpec("minecraft:ui.button.click", volume = DEFAULT_VOLUME, pitch = 1f)
    }
}

/** Plays a UI [SoundSpec] on the host, such as through Minecraft's SoundManager. */
fun interface SoundPort {
    fun play(sound: SoundSpec)

    companion object {
        /** Silent player, for example outside a host or in headless tests. */
        val None = SoundPort {}
    }
}

data class Modifiers(
    val shift: Boolean = false,
    val control: Boolean = false,
    val alt: Boolean = false,
    val meta: Boolean = false,
)

enum class PointerAction {
    MOVE,
    PRESS,
    RELEASE,
    SCROLL,
    EXIT,
}

enum class MouseButton {
    LEFT,
    RIGHT,
    MIDDLE,
}

/**
 * Standard mouse pointer shape requested by the UI while hovered or dragging. Hosts whose platform supports dynamic
 * cursors (such as Minecraft 26.x and desktop previews) map these to native system cursors; hosts whose vanilla UI uses
 * a fixed cursor ignore them.
 */
enum class UiCursor {
    DEFAULT,
    HAND,
    TEXT,
    CROSSHAIR,
    RESIZE_NS,
    RESIZE_EW,
    RESIZE_NWSE,
    RESIZE_NESW,
    RESIZE_ALL,
    NOT_ALLOWED,
}

/** Implemented by a Compose `PointerIcon` that carries an explicit [UiCursor]. */
interface UiCursorCarrier {
    val uiCursor: UiCursor
}

data class PointerInput(
    val action: PointerAction,
    val x: Float,
    val y: Float,
    val button: MouseButton? = null,
    val scrollX: Float = 0f,
    val scrollY: Float = 0f,
    val modifiers: Modifiers = Modifiers(),
    val timeMillis: Long = System.nanoTime() / 1_000_000,
)

/**
 * Host-neutral identity of a key on a standard keyboard, for key events and shortcuts. Typed text arrives separately as
 * committed characters. Letters and punctuation follow the active keyboard layout, as on common desktop platforms: a
 * host reports the key that types that character, and keeps the US position where the layout types no Latin character
 * there. Digits and every other key keep their US position.
 */
enum class UiKey {
    A,
    B,
    C,
    D,
    E,
    F,
    G,
    H,
    I,
    J,
    K,
    L,
    M,
    N,
    O,
    P,
    Q,
    R,
    S,
    T,
    U,
    V,
    W,
    X,
    Y,
    Z,
    DIGIT_0,
    DIGIT_1,
    DIGIT_2,
    DIGIT_3,
    DIGIT_4,
    DIGIT_5,
    DIGIT_6,
    DIGIT_7,
    DIGIT_8,
    DIGIT_9,
    MINUS,
    EQUALS,
    LEFT_BRACKET,
    RIGHT_BRACKET,
    BACKSLASH,
    SEMICOLON,
    APOSTROPHE,
    GRAVE,
    COMMA,
    PERIOD,
    SLASH,
    F1,
    F2,
    F3,
    F4,
    F5,
    F6,
    F7,
    F8,
    F9,
    F10,
    F11,
    F12,
    ENTER,
    ESCAPE,
    TAB,
    SPACE,
    BACKSPACE,
    DELETE,
    INSERT,
    LEFT,
    RIGHT,
    UP,
    DOWN,
    HOME,
    END,
    PAGE_UP,
    PAGE_DOWN,
    NUMPAD_0,
    NUMPAD_1,
    NUMPAD_2,
    NUMPAD_3,
    NUMPAD_4,
    NUMPAD_5,
    NUMPAD_6,
    NUMPAD_7,
    NUMPAD_8,
    NUMPAD_9,
    NUMPAD_DECIMAL,
    NUMPAD_DIVIDE,
    NUMPAD_MULTIPLY,
    NUMPAD_SUBTRACT,
    NUMPAD_ADD,
    NUMPAD_ENTER,
    NUMPAD_EQUALS,
    SHIFT_LEFT,
    SHIFT_RIGHT,
    CTRL_LEFT,
    CTRL_RIGHT,
    ALT_LEFT,
    ALT_RIGHT,
    META_LEFT,
    META_RIGHT,
    CAPS_LOCK,
    NUM_LOCK,
    SCROLL_LOCK,
    PRINT_SCREEN,
    PAUSE,
    MENU,
    UNKNOWN;

    /** Whether hosts resolve this key through the active layout with [layoutKey]. */
    val followsLayout: Boolean
        get() = this in A..Z || this in MINUS..SLASH

    companion object {
        /** The letter or punctuation key that types [codePoint] unshifted, or null for any other character. */
        fun layoutKey(codePoint: Int): UiKey? =
            when (val character = Character.toLowerCase(codePoint)) {
                in 'a'.code..'z'.code -> entries[A.ordinal + character - 'a'.code]
                '-'.code -> MINUS
                '='.code -> EQUALS
                '['.code -> LEFT_BRACKET
                ']'.code -> RIGHT_BRACKET
                '\\'.code -> BACKSLASH
                ';'.code -> SEMICOLON
                '\''.code -> APOSTROPHE
                '`'.code -> GRAVE
                ','.code -> COMMA
                '.'.code -> PERIOD
                '/'.code -> SLASH
                else -> null
            }
    }
}

data class KeyInput(val key: UiKey, val pressed: Boolean, val modifiers: Modifiers = Modifiers())

/**
 * Text an input method is composing but has not committed, such as pinyin before a candidate is chosen. Hosts show it
 * inside the focused text field; [cursor] is a UTF-16 index into [text].
 */
data class ComposingText(val text: String, val cursor: Int = text.length) {
    init {
        require(text.isNotEmpty() && cursor in 0..text.length) { "Composing text needs a cursor inside non-empty text" }
    }
}

/** A text field's caret in viewport pixels. Hosts place an input method's candidate window next to it. */
data class TextInputArea(val left: Float, val top: Float, val right: Float, val bottom: Float)

/**
 * The one thread a host runs its UI on: scenes, input, composition, layout and drawing all stay on it. In a game it is
 * the client thread, which also owns the window and the graphics context.
 */
interface UiThread {
    /** Whether the caller runs on this thread. */
    val isCurrent: Boolean

    /**
     * Runs [task] on this thread later, never inside this call. Any thread may call it. UI coroutines resume through
     * it, for example after a delay.
     */
    fun post(task: Runnable)

    /**
     * Runs the tasks posted so far, for a host whose thread has no task loop of its own; a UI session calls it before
     * each frame. A thread that runs its tasks by itself, as a game's client thread does, leaves this empty.
     */
    fun runPending() {}

    fun check() = check(isCurrent) { "The UI was accessed outside its thread" }

    companion object {
        private val confined = ThreadLocal.withInitial { UiThreadQueue() }

        /** The calling thread as a UI thread without a task loop: its sessions run what was posted. */
        fun current(): UiThread = confined.get()
    }
}

/** A [UiThread] for the thread that creates it, which runs posted tasks in [runPending]. */
class UiThreadQueue : UiThread {
    private val owner = Thread.currentThread()
    private val tasks = java.util.concurrent.ConcurrentLinkedQueue<Runnable>()

    override val isCurrent: Boolean
        get() = Thread.currentThread() === owner

    override fun post(task: Runnable) {
        tasks += task
    }

    /** Runs the tasks waiting on entry; those they post in turn wait for the next call. */
    override fun runPending() {
        check()
        repeat(tasks.size) { (tasks.poll() ?: return).run() }
    }
}
