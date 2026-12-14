package dev.compixel.ui

import androidx.compose.runtime.Immutable
import androidx.compose.ui.input.pointer.PointerIcon
import dev.compixel.platform.UiCursor
import dev.compixel.platform.UiCursorCarrier

/**
 * Standard [PointerIcon] values supported across CompixelUI hosts (such as Minecraft 26.x and the desktop preview), for
 * use with Compose's [androidx.compose.ui.input.pointer.pointerHoverIcon].
 *
 * Standard Compose icons ([PointerIcon.Default], [PointerIcon.Hand], [PointerIcon.Text], [PointerIcon.Crosshair]) and
 * predefined AWT cursor icons work interchangeably.
 */
object UiCursors {
    val Default: PointerIcon = PointerIcon.Default
    val Hand: PointerIcon = PointerIcon.Hand
    val Text: PointerIcon = PointerIcon.Text
    val Crosshair: PointerIcon = PointerIcon.Crosshair
    val ResizeNS: PointerIcon = CarrierPointerIcon(UiCursor.RESIZE_NS)
    val ResizeEW: PointerIcon = CarrierPointerIcon(UiCursor.RESIZE_EW)
    val ResizeNWSE: PointerIcon = CarrierPointerIcon(UiCursor.RESIZE_NWSE)
    val ResizeNESW: PointerIcon = CarrierPointerIcon(UiCursor.RESIZE_NESW)
    val ResizeAll: PointerIcon = CarrierPointerIcon(UiCursor.RESIZE_ALL)
    val NotAllowed: PointerIcon = CarrierPointerIcon(UiCursor.NOT_ALLOWED)
}

@Immutable private data class CarrierPointerIcon(override val uiCursor: UiCursor) : PointerIcon, UiCursorCarrier
