package dev.compixel.ui.ore.overlay

import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.window.PopupPositionProvider

internal class OrePopupPosition(
    private val point: IntOffset? = null,
    private val gap: Int = 3,
    private val shadowPadPx: Int = 0,
) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ): IntOffset {
        val cardW = (popupContentSize.width - 2 * shadowPadPx).coerceAtLeast(0)
        val cardH = (popupContentSize.height - 2 * shadowPadPx).coerceAtLeast(0)
        val desiredCardX =
            if (point != null) anchorBounds.left + point.x
            else if (layoutDirection == LayoutDirection.Rtl) anchorBounds.right - cardW else anchorBounds.left
        val belowCardY = if (point != null) anchorBounds.top + point.y else anchorBounds.bottom + gap
        val aboveCardY = if (point != null) belowCardY - cardH else anchorBounds.top - gap - cardH
        val desiredCardY = if (belowCardY + cardH <= windowSize.height || aboveCardY < 0) belowCardY else aboveCardY
        val maxPopupX = (windowSize.width - popupContentSize.width).coerceAtLeast(0)
        val maxPopupY = (windowSize.height - popupContentSize.height).coerceAtLeast(0)
        return IntOffset(
            (desiredCardX - shadowPadPx).coerceIn(0, maxPopupX),
            (desiredCardY - shadowPadPx).coerceIn(0, maxPopupY),
        )
    }
}
