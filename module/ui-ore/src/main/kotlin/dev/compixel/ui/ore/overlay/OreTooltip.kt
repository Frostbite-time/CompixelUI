@file:OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)

package dev.compixel.ui.ore.overlay

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.onPointerEvent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import dev.compixel.ui.ore.display.OreText
import dev.compixel.ui.ore.theme.LocalOreTextStyle
import dev.compixel.ui.ore.theme.OreColors
import dev.compixel.ui.ore.theme.OreTheme

enum class OreTooltipMode {
    /** Closes as soon as the pointer leaves the trigger, without a lock or exit grace period. */
    Immediate,
    /** Shows immediately and permits entering the popup after the dwell progress completes. */
    Delayed,
}

/** Text convenience over the same tooltip host. */
@Composable
fun OreTooltip(
    text: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    lockDelayMillis: Long = 600,
    exitDelayMillis: Long = 350,
    mode: OreTooltipMode = OreTooltipMode.Delayed,
    content: @Composable () -> Unit,
) =
    OreTooltip(
        tooltip = { OreText(text, style = OreTheme.typography.caption) },
        modifier = modifier,
        enabled = enabled && text.isNotBlank(),
        lockDelayMillis = lockDelayMillis,
        exitDelayMillis = exitDelayMillis,
        maxWidth = 150.dp,
        mode = mode,
        content = content,
    )

private class TooltipBranch(val depth: Int = 0) {
    var open by mutableStateOf(false)
    var anchor by mutableStateOf(false)
    var body by mutableStateOf(false)
    var focused by mutableStateOf(false)
    var pointerDriven by mutableStateOf(false)
    var locked by mutableStateOf(false)
    var children by mutableIntStateOf(0)
    var cardTopPx: Int = -1
    var cardBottomPx: Int = -1

    fun close() {
        open = false
        locked = false
        body = false
        cardTopPx = -1
        cardBottomPx = -1
    }
}

private class TooltipPlacement {
    var above by mutableStateOf(false)
    var caretCenterX by mutableFloatStateOf(-1f)
}

private class TooltipPopupPosition(
    private val gapPx: Int,
    private val caretHeightPx: Int,
    private val shadowPadPx: Int,
    private val parentClearancePx: Int,
    private val branch: TooltipBranch,
    private val parent: TooltipBranch?,
    private val placement: TooltipPlacement,
) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ): IntOffset {
        val cardW = (popupContentSize.width - 2 * shadowPadPx).coerceAtLeast(0)
        val cardH = (popupContentSize.height - 2 * shadowPadPx).coerceAtLeast(0)
        val rawCardLeft = if (layoutDirection == LayoutDirection.Rtl) anchorBounds.right - cardW else anchorBounds.left
        val popupX =
            (rawCardLeft - shadowPadPx).coerceIn(0, (windowSize.width - popupContentSize.width).coerceAtLeast(0))
        val actualCardLeft = popupX + shadowPadPx

        // When expanding from a trigger near the edge of a parent tooltip, clear the parent card cleanly so the child's
        // caret never pierces or overlaps the parent's bottom lock bar.
        val effectiveBottom =
            if (
                parent != null &&
                    parent.cardBottomPx > anchorBounds.bottom &&
                    parent.cardBottomPx - anchorBounds.bottom <= parentClearancePx
            ) {
                parent.cardBottomPx
            } else {
                anchorBounds.bottom
            }
        val effectiveTop =
            if (
                parent != null &&
                    parent.cardTopPx >= 0 &&
                    anchorBounds.top > parent.cardTopPx &&
                    anchorBounds.top - parent.cardTopPx <= parentClearancePx
            ) {
                parent.cardTopPx
            } else {
                anchorBounds.top
            }

        val belowCardTop = effectiveBottom + gapPx + caretHeightPx
        val aboveCardTop = effectiveTop - gapPx - caretHeightPx - cardH
        val placeAbove = belowCardTop + cardH > windowSize.height && aboveCardTop >= 0
        val desiredCardTop = if (placeAbove) aboveCardTop else belowCardTop
        val popupY =
            (desiredCardTop - shadowPadPx).coerceIn(0, (windowSize.height - popupContentSize.height).coerceAtLeast(0))

        branch.cardTopPx = popupY + shadowPadPx
        branch.cardBottomPx = popupY + shadowPadPx + cardH
        placement.above = placeAbove
        placement.caretCenterX = (anchorBounds.center.x - actualCardLeft).toFloat()
        return IntOffset(popupX, popupY)
    }
}

private val LocalTooltipBranch = staticCompositionLocalOf<TooltipBranch?> { null }

/**
 * Both modes show on hover. [OreTooltipMode.Immediate] closes when the pointer leaves the trigger and has no progress
 * line. The default [OreTooltipMode.Delayed] locks after [lockDelayMillis], permitting crossing the gap and retaining
 * the popup while its body or any descendant popup is in use, with [exitDelayMillis] to cross between them.
 */
@Composable
fun OreTooltip(
    tooltip: @Composable ColumnScope.() -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    lockDelayMillis: Long = 600,
    exitDelayMillis: Long = 350,
    maxWidth: Dp = 176.dp,
    mode: OreTooltipMode = OreTooltipMode.Delayed,
    content: @Composable () -> Unit,
) {
    require(lockDelayMillis in 0..60_000 && exitDelayMillis in 0..60_000 && maxWidth > 0.dp)
    val parent = LocalTooltipBranch.current
    val branch = remember(parent) { TooltipBranch(depth = if (parent == null) 0 else parent.depth + 1) }
    val placement = remember { TooltipPlacement() }
    val caretPath = remember { Path() }
    val caretEdgePath = remember { Path() }
    val window = LocalWindowInfo.current
    val density = LocalDensity.current
    val progress = remember { androidx.compose.animation.core.Animatable(0f) }
    val shadowPad = OreTooltipShadowPad
    val caretWidth = 6.dp
    val caretHeight = 3.dp
    val position =
        remember(density, placement, branch, parent) {
            with(density) {
                TooltipPopupPosition(
                    gapPx = 2.dp.roundToPx(),
                    caretHeightPx = caretHeight.roundToPx(),
                    shadowPadPx = shadowPad.roundToPx(),
                    parentClearancePx = 16.dp.roundToPx(),
                    branch = branch,
                    parent = parent,
                    placement = placement,
                )
            }
        }
    val canShow = enabled && window.isWindowFocused
    val keyboardFocused = branch.focused && !branch.pointerDriven
    val delayed = mode == OreTooltipMode.Delayed
    LaunchedEffect(canShow) { if (!canShow) branch.close() }
    LaunchedEffect(branch.open, branch.anchor, keyboardFocused, delayed, lockDelayMillis) {
        if (!branch.open || !delayed) {
            progress.snapTo(0f)
            branch.locked = false
            return@LaunchedEffect
        }
        if (!branch.locked && (branch.anchor || keyboardFocused)) {
            progress.snapTo(0f)
            progress.animateTo(
                1f,
                androidx.compose.animation.core.tween(
                    lockDelayMillis.toInt(),
                    easing = androidx.compose.animation.core.LinearEasing,
                ),
            )
            branch.locked = true
        }
    }
    LaunchedEffect(
        branch.open,
        branch.anchor,
        branch.body,
        keyboardFocused,
        branch.children,
        branch.locked,
        delayed,
        exitDelayMillis,
    ) {
        if (branch.open && !branch.anchor && !keyboardFocused && (!delayed || (!branch.body && branch.children == 0))) {
            if (delayed && branch.locked && exitDelayMillis > 0) {
                val start = withFrameNanos { it }
                do {
                    val elapsed = withFrameNanos { it } - start
                } while (elapsed < exitDelayMillis * 1_000_000L)
            }
            branch.close()
        }
    }
    Box(
        modifier
            .onFocusChanged {
                branch.focused = it.hasFocus
                if (it.hasFocus && canShow && !branch.pointerDriven) branch.open = true
            }
            .onPointerEvent(PointerEventType.Enter) {
                branch.pointerDriven = true
                branch.anchor = true
                if (canShow) branch.open = true
            }
            .onPointerEvent(PointerEventType.Exit) {
                branch.anchor = false
                if (!delayed || !branch.locked) branch.close()
            }
            .onPreviewKeyEvent {
                if (
                    it.type == KeyEventType.KeyDown && it.key == androidx.compose.ui.input.key.Key.Escape && branch.open
                ) {
                    branch.close()
                    true
                } else {
                    if (it.type == KeyEventType.KeyDown && branch.focused && canShow) {
                        branch.pointerDriven = false
                        branch.open = true
                    }
                    false
                }
            }
    ) {
        content()
        if (branch.open && canShow) {
            DisposableEffect(parent, branch) {
                if (parent != null) parent.children++
                onDispose { if (parent != null) parent.children-- }
            }
            Popup(
                position,
                onDismissRequest = { branch.close() },
                properties = PopupProperties(focusable = false, dismissOnClickOutside = false),
            ) {
                CompositionLocalProvider(
                    LocalTooltipBranch provides branch,
                    LocalOreTextStyle provides OreTheme.typography.label,
                ) {
                    val available =
                        with(density) { DpSize(window.containerSize.width.toDp(), window.containerSize.height.toDp()) }
                    val colors = OreTheme.colors
                    val overlay = resolveOreFloatingOverlayColors(colors)
                    val corner = OreFloatingCorner
                    val shape = RoundedCornerShape(corner)
                    // Carbon-inspired lightweight flat tooltip: subtle 2 dp rounding marking transient popups,
                    // consistent high-contrast surface across nested layers, whisper-thin 1 px hairline, single soft
                    // downward shadow, and a seamless caret tip.
                    Box(Modifier.padding(shadowPad)) {
                        Box(
                            Modifier.widthIn(
                                    max = minOf(maxWidth, (available.width - shadowPad * 2).coerceAtLeast(0.dp))
                                )
                                .heightIn(max = (available.height - shadowPad * 2).coerceAtLeast(0.dp))
                                .drawBehind {
                                    val r = corner.toPx()
                                    val cw = caretWidth.toPx()
                                    val ch = caretHeight.toPx()
                                    drawOreFloatingShadow(r, overlay.darkScheme)
                                    drawRoundRect(color = overlay.fill, cornerRadius = CornerRadius(r, r))
                                    drawOreFloatingHairline(overlay.hairline, r)
                                    // Seamless triangular caret tip (vertical plug covers base hairline cleanly)
                                    val hPx = 1f
                                    val half = cw * 0.5f
                                    val minCx = (r + half).coerceAtMost(size.width * 0.5f)
                                    val maxCx = (size.width - r - half).coerceAtLeast(size.width * 0.5f)
                                    val rawCx =
                                        if (placement.caretCenterX >= 0f) placement.caretCenterX else size.width * 0.5f
                                    val cx = rawCx.coerceIn(minCx, maxCx)
                                    val overlap = 1.dp.toPx()
                                    caretPath.reset()
                                    caretEdgePath.reset()
                                    if (placement.above) {
                                        val baseY = size.height - hPx * 0.5f
                                        caretPath.moveTo(cx - half, size.height - overlap)
                                        caretPath.lineTo(cx - half, baseY)
                                        caretPath.lineTo(cx, size.height + ch)
                                        caretPath.lineTo(cx + half, baseY)
                                        caretPath.lineTo(cx + half, size.height - overlap)
                                        caretEdgePath.moveTo(cx - half, baseY)
                                        caretEdgePath.lineTo(cx, size.height + ch)
                                        caretEdgePath.lineTo(cx + half, baseY)
                                    } else {
                                        val baseY = hPx * 0.5f
                                        caretPath.moveTo(cx - half, overlap)
                                        caretPath.lineTo(cx - half, baseY)
                                        caretPath.lineTo(cx, -ch)
                                        caretPath.lineTo(cx + half, baseY)
                                        caretPath.lineTo(cx + half, overlap)
                                        caretEdgePath.moveTo(cx - half, baseY)
                                        caretEdgePath.lineTo(cx, -ch)
                                        caretEdgePath.lineTo(cx + half, baseY)
                                    }
                                    caretPath.close()
                                    drawPath(caretPath, overlay.fill)
                                    drawPath(
                                        caretEdgePath,
                                        overlay.hairline,
                                        style = Stroke(width = hPx, cap = StrokeCap.Butt, join = StrokeJoin.Miter),
                                    )
                                }
                                .clip(shape)
                                .onPointerEvent(PointerEventType.Enter) { branch.body = true }
                                .onPointerEvent(PointerEventType.Exit) { branch.body = false }
                                .onPreviewKeyEvent {
                                    if (
                                        it.type == KeyEventType.KeyDown &&
                                            it.key == androidx.compose.ui.input.key.Key.Escape
                                    ) {
                                        branch.close()
                                        true
                                    } else false
                                }
                        ) {
                            Column(Modifier.width(IntrinsicSize.Max)) {
                                Column(
                                    Modifier.weight(1f, fill = false)
                                        .verticalScroll(rememberScrollState())
                                        .padding(horizontal = 6.dp, vertical = 4.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                    content = tooltip,
                                )
                                if (delayed) {
                                    Box(
                                        Modifier.fillMaxWidth()
                                            .height(1.dp)
                                            .background(colors[OreColors.accent].copy(alpha = 0.16f))
                                    ) {
                                        Box(
                                            Modifier.fillMaxWidth(if (branch.locked) 1f else progress.value)
                                                .height(1.dp)
                                                .background(colors[OreColors.accent])
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
