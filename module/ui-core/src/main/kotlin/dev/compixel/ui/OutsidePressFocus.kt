@file:OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)

package dev.compixel.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.onPointerEvent
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalFocusManager

private class OutsidePressFocusEntry(var focusManager: FocusManager) {
    var focused: Boolean = false
}

private class OutsidePressFocusCoordinator {
    private val entries = ArrayList<OutsidePressFocusEntry>()
    private val hitEntries = ArrayList<OutsidePressFocusEntry>()
    private var preserved = false

    fun register(entry: OutsidePressFocusEntry) {
        entries += entry
    }

    fun unregister(entry: OutsidePressFocusEntry) {
        entries -= entry
        hitEntries -= entry
    }

    fun beginPress() {
        hitEntries.clear()
        preserved = false
    }

    fun markHit(entry: OutsidePressFocusEntry) {
        if (entry !in hitEntries) hitEntries += entry
    }

    fun preserveFocus() {
        preserved = true
    }

    fun finishPress() {
        val keep = preserved
        preserved = false
        if (keep || entries.isEmpty()) {
            hitEntries.clear()
            return
        }
        var target: FocusManager? = null
        for (i in entries.indices) {
            val entry = entries[i]
            if (entry.focused && entry !in hitEntries) {
                target = entry.focusManager
                break
            }
        }
        hitEntries.clear()
        target?.clearFocus()
    }
}

private val LocalOutsidePressFocus = staticCompositionLocalOf<OutsidePressFocusCoordinator?> { null }

/**
 * Coordinates opt-in [clearFocusOnOutsidePress] and [keepFocusOnPress] modifiers across a full viewport. Installed
 * automatically by CompixelUI's `UiSession`; outside one, wrap a root composable with this host to enable them. Without
 * any [clearFocusOnOutsidePress] modifier in its subtree, pointer presses leave focus untouched.
 */
@Composable
fun OutsidePressFocusHost(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val coordinator = remember { OutsidePressFocusCoordinator() }
    CompositionLocalProvider(LocalOutsidePressFocus provides coordinator) {
        Layout(
            content = content,
            modifier =
                modifier
                    .onPointerEvent(PointerEventType.Press, PointerEventPass.Initial) { coordinator.beginPress() }
                    .onPointerEvent(PointerEventType.Press, PointerEventPass.Final) { coordinator.finishPress() },
        ) { measurables, constraints ->
            val placeables = measurables.map { it.measure(constraints) }
            val width =
                if (constraints.hasBoundedWidth) constraints.maxWidth
                else placeables.maxOfOrNull { it.width } ?: constraints.minWidth
            val height =
                if (constraints.hasBoundedHeight) constraints.maxHeight
                else placeables.maxOfOrNull { it.height } ?: constraints.minHeight
            layout(width, height) { placeables.forEach { it.placeRelative(0, 0) } }
        }
    }
}

/**
 * Clears focus when a pointer press lands outside this element (or focusable subtree) while focus is inside it.
 *
 * Opt-in: controls without this modifier keep their focus on outside presses. Presses on another focusable control
 * transfer focus normally, and presses on an element marked with [keepFocusOnPress] leave focus unchanged.
 */
@Composable
fun Modifier.clearFocusOnOutsidePress(enabled: Boolean = true): Modifier {
    if (!enabled) return this
    val coordinator = LocalOutsidePressFocus.current ?: return this
    val focusManager = LocalFocusManager.current
    val entry = remember(coordinator) { OutsidePressFocusEntry(focusManager) }
    entry.focusManager = focusManager
    DisposableEffect(coordinator, entry) {
        coordinator.register(entry)
        onDispose { coordinator.unregister(entry) }
    }
    return this.onFocusChanged { entry.focused = it.hasFocus }
        .onPointerEvent(PointerEventType.Press, PointerEventPass.Initial) { coordinator.markHit(entry) }
}

/**
 * Prevents a pointer press on this element from stealing focus or triggering [clearFocusOnOutsidePress] on another
 * focused control, while keeping keyboard focus traversal intact. Useful for toolbar actions (such as inserting a
 * search token or toggling a filter) that act on an active input.
 */
@Composable
fun Modifier.keepFocusOnPress(enabled: Boolean = true): Modifier {
    if (!enabled) return this
    val coordinator = LocalOutsidePressFocus.current
    val pressing = remember { BooleanArray(1) }
    return this.focusProperties { if (pressing[0]) canFocus = false }
        .onPointerEvent(PointerEventType.Press, PointerEventPass.Initial) {
            pressing[0] = true
            coordinator?.preserveFocus()
        }
        .onPointerEvent(PointerEventType.Press, PointerEventPass.Final) { pressing[0] = false }
        .onPointerEvent(PointerEventType.Release, PointerEventPass.Initial) { pressing[0] = true }
        .onPointerEvent(PointerEventType.Release, PointerEventPass.Final) { pressing[0] = false }
}
