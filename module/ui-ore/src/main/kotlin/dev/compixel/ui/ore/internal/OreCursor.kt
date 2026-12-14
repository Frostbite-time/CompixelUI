package dev.compixel.ui.ore.internal

import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerHoverIcon
import dev.compixel.ui.UiCursors

/** Semantic pointer cursor for interactive Ore controls (`Hand` when enabled, `NotAllowed` when disabled). */
internal fun Modifier.orePointerCursor(enabled: Boolean = true): Modifier =
    pointerHoverIcon(if (enabled) UiCursors.Hand else UiCursors.NotAllowed)
