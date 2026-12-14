package dev.compixel.testing.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.*
import dev.compixel.host.UiSession
import dev.compixel.platform.*
import dev.compixel.platform.ClipboardPort
import dev.compixel.platform.KeyInput
import dev.compixel.platform.Modifiers
import dev.compixel.platform.MouseButton
import dev.compixel.platform.PointerAction
import dev.compixel.platform.PointerInput
import dev.compixel.platform.UiKey
import dev.compixel.platform.Viewport
import dev.compixel.ui.ore.theme.OreTheme
import kotlin.test.*

internal typealias ModifierFactory = (String) -> Modifier

internal class ColumnFixture(
    clipboard: ClipboardPort = MemoryClipboard(),
    content: @Composable (ModifierFactory) -> Unit,
) : AutoCloseable {
    val bounds = mutableMapOf<String, Rect>()
    var time = 1_000_000_000L
    val session =
        UiSession(Viewport(400, 350), clipboard) {
            OreTheme {
                Column(Modifier.fillMaxSize()) {
                    content { id -> Modifier.onGloballyPositioned { bounds[id] = it.boundsInRoot() } }
                }
            }
        }

    init {
        frame()
    }

    fun frame() {
        time += 16_666_667
        session.frame(time)?.close()
    }

    fun point(id: String) = bounds.getValue(id).center

    fun click(id: String) {
        val p = point(id)
        session.pointer(PointerInput(PointerAction.MOVE, p.x, p.y))
        session.pointer(PointerInput(PointerAction.PRESS, p.x, p.y, MouseButton.LEFT))
        session.pointer(PointerInput(PointerAction.RELEASE, p.x, p.y, MouseButton.LEFT))
        frame()
    }

    fun key(key: UiKey, modifiers: Modifiers = Modifiers()) {
        session.key(KeyInput(key, true, modifiers))
        session.key(KeyInput(key, false, modifiers))
        frame()
    }

    override fun close() = session.close()
}

internal class BoxFixture(content: @Composable (@Composable (String) -> Modifier) -> Unit) : AutoCloseable {
    private val bounds = mutableMapOf<String, Rect>()
    private var time = 1_000_000_000L
    val session =
        UiSession(Viewport(480, 400)) {
            OreTheme {
                Box(Modifier.fillMaxSize()) {
                    content { id ->
                        DisposableEffect(id) { onDispose { bounds.remove(id) } }
                        Modifier.onGloballyPositioned { bounds[id] = it.boundsInWindow() }
                    }
                }
            }
        }

    init {
        frame()
        frame()
    }

    fun frame() {
        time += 20_000_000
        session.frame(time)?.close()
    }

    fun advance(count: Int) {
        repeat(count) { frame() }
    }

    fun has(id: String) = id in bounds

    fun rect(id: String) = bounds.getValue(id)

    fun point(id: String) = rect(id).center

    fun hover(id: String) = hoverAt(point(id))

    fun hoverAt(p: Offset) {
        session.pointer(PointerInput(PointerAction.MOVE, p.x, p.y))
        frame()
        frame()
    }

    fun click(id: String) = clickAt(point(id))

    fun clickAt(p: Offset, button: MouseButton = MouseButton.LEFT) {
        hoverAt(p)
        session.pointer(PointerInput(PointerAction.PRESS, p.x, p.y, button))
        session.pointer(PointerInput(PointerAction.RELEASE, p.x, p.y, button))
        frame()
        frame()
    }

    fun drag(a: Offset, b: Offset) {
        hoverAt(a)
        session.pointer(PointerInput(PointerAction.PRESS, a.x, a.y, MouseButton.LEFT))
        frame()
        session.pointer(PointerInput(PointerAction.MOVE, b.x, b.y))
        frame()
        session.pointer(PointerInput(PointerAction.RELEASE, b.x, b.y, MouseButton.LEFT))
        frame()
    }

    fun key(key: UiKey, modifiers: Modifiers = Modifiers()) {
        session.key(KeyInput(key, true, modifiers))
        session.key(KeyInput(key, false, modifiers))
        frame()
        frame()
    }

    fun replace(text: String) {
        key(UiKey.A, ctrlOrCmd)
        session.commitText(text)
        frame()
    }

    override fun close() = session.close()
}

internal class MemoryClipboard : ClipboardPort {
    var text = ""

    override fun readText(): String = text

    override fun writeText(text: String) {
        this.text = text
    }
}

internal fun clickAt(session: UiSession, rect: Rect) {
    session.frame()
    val p = rect.center
    session.pointer(PointerInput(PointerAction.MOVE, p.x, p.y))
    session.pointer(PointerInput(PointerAction.PRESS, p.x, p.y, MouseButton.LEFT))
    session.pointer(PointerInput(PointerAction.RELEASE, p.x, p.y, MouseButton.LEFT))
    session.frame()
}

internal fun clickTarget(session: UiSession, bounds: Map<String, Rect>, id: String) {
    session.frame()
    clickAt(session, bounds.getValue(id))
}
