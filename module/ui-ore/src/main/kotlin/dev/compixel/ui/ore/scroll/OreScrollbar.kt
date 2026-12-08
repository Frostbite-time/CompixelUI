@file:OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)

package dev.compixel.ui.ore.scroll

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.rememberScrollbarAdapter
import androidx.compose.foundation.v2.ScrollbarAdapter
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.onPointerEvent
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.compixel.ui.ore.internal.drawKeycapBlock
import dev.compixel.ui.ore.theme.OreColors
import dev.compixel.ui.ore.theme.OreTheme
import kotlin.math.max
import kotlin.math.roundToInt
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** Visual style of an [OreScrollbar], [OreHorizontalScrollbar], [OreScrollTrack], or [OreHorizontalScrollTrack]. */
enum class OreScrollbarStyle {
    /** Quiet OreUI v2 borderless recessed channel with a clean centered inset flat thumb (default). */
    Minimal,
    /** Classic Ore beveled scrollbar: framed narrow 4dp rail with a raised 6dp 3D keycap thumb. */
    Classic,
}

/** Vertical OreUI scrollbar for a [LazyListState] (`LazyColumn`). */
@Composable
fun OreScrollbar(
    state: LazyListState,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    thumbLength: Dp? = null,
    minimumThumbLength: Dp = 14.dp,
    style: OreScrollbarStyle = OreScrollbarStyle.Minimal,
) = OreScrollbar(state.oreScrollbarMetrics(), modifier, enabled, thumbLength, minimumThumbLength, style)

/** Vertical OreUI scrollbar for a [ScrollState] (`verticalScroll`). */
@Composable
fun OreScrollbar(
    state: ScrollState,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    thumbLength: Dp? = null,
    minimumThumbLength: Dp = 14.dp,
    style: OreScrollbarStyle = OreScrollbarStyle.Minimal,
) = OreScrollbar(state.oreScrollbarMetrics(), modifier, enabled, thumbLength, minimumThumbLength, style)

/**
 * Horizontal OreUI scrollbar for a horizontal [LazyListState] (`LazyRow`), matching [OreScrollbar]'s
 * [OreScrollbarStyle.Minimal] and [OreScrollbarStyle.Classic] styles.
 */
@Composable
fun OreHorizontalScrollbar(
    state: LazyListState,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    thumbLength: Dp? = null,
    minimumThumbLength: Dp = 14.dp,
    style: OreScrollbarStyle = OreScrollbarStyle.Minimal,
) = OreHorizontalScrollbar(state.oreScrollbarMetrics(), modifier, enabled, thumbLength, minimumThumbLength, style)

/**
 * Horizontal OreUI scrollbar for a horizontally scrollable [ScrollState] (`horizontalScroll`), matching
 * [OreScrollbar]'s [OreScrollbarStyle.Minimal] and [OreScrollbarStyle.Classic] styles.
 */
@Composable
fun OreHorizontalScrollbar(
    state: ScrollState,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    thumbLength: Dp? = null,
    minimumThumbLength: Dp = 14.dp,
    style: OreScrollbarStyle = OreScrollbarStyle.Minimal,
) = OreHorizontalScrollbar(state.oreScrollbarMetrics(), modifier, enabled, thumbLength, minimumThumbLength, style)

internal data class OreScrollbarMetrics(
    val visibleFraction: Float,
    val positionFraction: Float,
    val canScroll: Boolean,
    val scrollToFraction: suspend (Float) -> Unit,
    val scrollByPixels: suspend (Float) -> Unit,
)

@Composable
internal fun LazyListState.oreScrollbarMetrics(): OreScrollbarMetrics =
    rememberScrollbarAdapter(this).oreScrollbarMetrics()

@Composable
internal fun ScrollState.oreScrollbarMetrics(): OreScrollbarMetrics =
    rememberScrollbarAdapter(this).oreScrollbarMetrics()

@Composable
private fun ScrollbarAdapter.oreScrollbarMetrics(): OreScrollbarMetrics {
    val content = contentSize.coerceAtLeast(0.0)
    val viewport = viewportSize.coerceAtLeast(0.0)
    val maximum = (content - viewport).coerceAtLeast(0.0)
    val canScroll = maximum > 0.0 && viewport > 0.0
    return OreScrollbarMetrics(
        visibleFraction = if (content > 0.0) (viewport / content).toFloat().coerceIn(0f, 1f) else 1f,
        positionFraction = if (canScroll) (scrollOffset / maximum).toFloat().coerceIn(0f, 1f) else 0f,
        canScroll = canScroll,
        scrollToFraction = { fraction -> scrollTo(fraction.coerceIn(0f, 1f) * maximum) },
        scrollByPixels = { deltaPx ->
            if (canScroll) scrollTo((scrollOffset + deltaPx).coerceIn(0.0, maximum))
        },
    )
}

/**
 * OreUI vertical scrollbar supporting both [OreScrollbarStyle.Minimal] (quiet borderless recessed channel + flat inset
 * thumb) and [OreScrollbarStyle.Classic] (framed narrow rail + beveled 3D Ore keycap thumb).
 */
@Composable
internal fun OreScrollbar(
    metrics: OreScrollbarMetrics,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    thumbLength: Dp? = null,
    minimumThumbLength: Dp = 14.dp,
    style: OreScrollbarStyle = OreScrollbarStyle.Minimal,
) =
    OreScrollbarCore(
        metrics = metrics,
        isHorizontal = false,
        modifier = modifier,
        enabled = enabled,
        thumbLength = thumbLength,
        minimumThumbLength = minimumThumbLength,
        style = style,
    )

/** OreUI horizontal scrollbar supporting both [OreScrollbarStyle.Minimal] and [OreScrollbarStyle.Classic]. */
@Composable
internal fun OreHorizontalScrollbar(
    metrics: OreScrollbarMetrics,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    thumbLength: Dp? = null,
    minimumThumbLength: Dp = 14.dp,
    style: OreScrollbarStyle = OreScrollbarStyle.Minimal,
) =
    OreScrollbarCore(
        metrics = metrics,
        isHorizontal = true,
        modifier = modifier,
        enabled = enabled,
        thumbLength = thumbLength,
        minimumThumbLength = minimumThumbLength,
        style = style,
    )

@Composable
private fun OreScrollbarCore(
    metrics: OreScrollbarMetrics,
    isHorizontal: Boolean,
    modifier: Modifier,
    enabled: Boolean,
    thumbLength: Dp?,
    minimumThumbLength: Dp,
    style: OreScrollbarStyle,
) {
    require(minimumThumbLength > 0.dp) { "minimumThumbLength must be positive" }
    require(thumbLength == null || thumbLength > 0.dp) { "thumbLength must be positive" }

    val colors = OreTheme.colors
    val themeMetrics = OreTheme.metrics
    val callback by rememberUpdatedState(metrics.scrollToFraction)
    val scrollByPixels by rememberUpdatedState(metrics.scrollByPixels)
    val visibleFraction by rememberUpdatedState(metrics.visibleFraction)
    val positionFraction by rememberUpdatedState(metrics.positionFraction)
    val scrollScope = rememberCoroutineScope()
    val density = LocalDensity.current
    val requestedThumbLength = with(density) { thumbLength?.toPx() }
    val minimumThumbLengthPx = with(density) { minimumThumbLength.toPx() }
    val scrollable = enabled && metrics.canScroll
    var pointerPos by remember { mutableStateOf<Float?>(null) }
    var dragging by remember { mutableStateOf(false) }
    val thicknessDp =
        if (style == OreScrollbarStyle.Classic) themeMetrics.scrollbarWidth.coerceAtLeast(6.dp)
        else themeMetrics.scrollbarWidth

    fun resolvedThumbLength(trackSpan: Float): Float {
        val safeSpan = trackSpan.coerceAtLeast(0f)
        val requested =
            requestedThumbLength
                ?: if (scrollable) {
                    max(safeSpan * visibleFraction, minimumThumbLengthPx)
                } else {
                    minimumThumbLengthPx
                }
        return requested.coerceIn(0f, safeSpan).roundToInt().toFloat().coerceIn(0f, safeSpan)
    }

    val sizeModifier = if (isHorizontal) Modifier.height(thicknessDp) else Modifier.width(thicknessDp)

    Box(
        modifier
            .then(sizeModifier)
            .onPointerEvent(PointerEventType.Enter) { event ->
                pointerPos = event.changes.firstOrNull()?.position?.let { if (isHorizontal) it.x else it.y }
            }
            .onPointerEvent(PointerEventType.Move) { event ->
                pointerPos = event.changes.firstOrNull()?.position?.let { if (isHorizontal) it.x else it.y }
            }
            .onPointerEvent(PointerEventType.Exit) { pointerPos = null }
            .onPointerEvent(PointerEventType.Scroll) { event ->
                if (!scrollable || event.changes.any { it.isConsumed }) return@onPointerEvent
                val delta =
                    event.changes
                        .sumOf { change ->
                            (if (isHorizontal) change.scrollDelta.x else change.scrollDelta.y).toDouble()
                        }
                        .toFloat()
                if (delta != 0f) {
                    val stepPx = with(density) { 20.dp.toPx() }
                    scrollScope.launch { scrollByPixels(delta * stepPx) }
                    event.changes.forEach { it.consume() }
                }
            }
            .pointerInput(scrollable, requestedThumbLength, minimumThumbLengthPx, style, isHorizontal) {
                if (scrollable) {
                    var scrollJob: Job? = null
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        val px = 1.dp.toPx().roundToInt().coerceAtLeast(1).toFloat()
                        val startInset =
                            when {
                                style == OreScrollbarStyle.Classic -> 0f
                                isHorizontal -> px
                                else -> 2f * px
                            }
                        val endInset = if (style == OreScrollbarStyle.Classic) 0f else px
                        val axisLength = if (isHorizontal) size.width.toFloat() else size.height.toFloat()
                        val trackSpan = (axisLength - startInset - endInset).coerceAtLeast(0f)
                        val thumb = resolvedThumbLength(trackSpan)
                        val travel = (trackSpan - thumb).coerceAtLeast(0f)
                        val currentThumbStart = startInset + (travel * positionFraction).roundToInt().toFloat()
                        val downPos = if (isHorizontal) down.position.x else down.position.y
                        val hitThumb = downPos >= currentThumbStart && downPos <= currentThumbStart + thumb
                        val grabOffset = if (hitThumb) downPos - currentThumbStart else thumb / 2f

                        fun moveTo(pos: Float) {
                            if (travel <= 0f) return
                            val fraction = ((pos - startInset - grabOffset) / travel).coerceIn(0f, 1f)
                            scrollJob?.cancel()
                            scrollJob = scrollScope.launch { callback(fraction) }
                        }

                        dragging = true
                        try {
                            if (!hitThumb) {
                                moveTo(downPos)
                            }
                            down.consume()
                            var lastPos = downPos
                            do {
                                val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                                val pos = if (isHorizontal) change.position.x else change.position.y
                                if (change.pressed && pos != lastPos) {
                                    lastPos = pos
                                    moveTo(pos)
                                }
                                change.consume()
                            } while (change.pressed)
                        } finally {
                            dragging = false
                        }
                    }
                }
            }
            .drawBehind {
                val px = 1.dp.toPx().roundToInt().coerceAtLeast(1).toFloat()
                when (style) {
                    OreScrollbarStyle.Minimal -> {
                        drawRect(colors[OreColors.scrollTrack])
                        if (!isHorizontal) {
                            // Vertical channel keeps its 1dp top-cap cast shadow plus 1dp clearance before the thumb.
                            drawRect(
                                colors[OreColors.shadow],
                                Offset.Zero,
                                Size(size.width, px.coerceAtMost(size.height)),
                            )
                            val innerTop = 2f * px
                            val innerH = (size.height - 3f * px).coerceAtLeast(0f)
                            val thumbHeight = resolvedThumbLength(innerH)
                            val thumbTop =
                                innerTop +
                                    if (scrollable) {
                                        ((innerH - thumbHeight).coerceAtLeast(0f) * metrics.positionFraction)
                                            .roundToInt()
                                            .toFloat()
                                    } else {
                                        0f
                                    }
                            val thumbHovered =
                                scrollable &&
                                    (dragging ||
                                        pointerPos?.let { it >= thumbTop && it <= thumbTop + thumbHeight } == true)
                            val thumbFill =
                                when {
                                    !scrollable -> colors[OreColors.disabledEdge].copy(alpha = 0.45f)
                                    dragging -> colors[OreColors.highlight]
                                    thumbHovered -> lerp(colors[OreColors.scrollThumb], Color.White, 0.16f)
                                    else -> colors[OreColors.scrollThumb]
                                }
                            val thumbW = (size.width - 2f * px).coerceAtLeast(px)
                            val thumbLeft = ((size.width - thumbW) / 2f).roundToInt().toFloat()
                            drawRect(thumbFill, Offset(thumbLeft, thumbTop), Size(thumbW, thumbHeight))
                        } else {
                            // Horizontal channel uses symmetric 1dp insets on all four sides so the thumb stays
                            // vertically centered at the exact same thickness as the vertical Minimal scrollbar.
                            val innerLeft = px
                            val innerW = (size.width - 2f * px).coerceAtLeast(0f)
                            val thumbWidth = resolvedThumbLength(innerW)
                            val thumbLeft =
                                innerLeft +
                                    if (scrollable) {
                                        ((innerW - thumbWidth).coerceAtLeast(0f) * metrics.positionFraction)
                                            .roundToInt()
                                            .toFloat()
                                    } else {
                                        0f
                                    }
                            val thumbHovered =
                                scrollable &&
                                    (dragging ||
                                        pointerPos?.let { it >= thumbLeft && it <= thumbLeft + thumbWidth } == true)
                            val thumbFill =
                                when {
                                    !scrollable -> colors[OreColors.disabledEdge].copy(alpha = 0.45f)
                                    dragging -> colors[OreColors.highlight]
                                    thumbHovered -> lerp(colors[OreColors.scrollThumb], Color.White, 0.16f)
                                    else -> colors[OreColors.scrollThumb]
                                }
                            val thumbH = (size.height - 2f * px).coerceAtLeast(px)
                            val thumbTop = ((size.height - thumbH) / 2f).roundToInt().toFloat()
                            drawRect(thumbFill, Offset(thumbLeft, thumbTop), Size(thumbWidth, thumbH))
                        }
                    }
                    OreScrollbarStyle.Classic -> {
                        val mutedEdge = lerp(colors[OreColors.frameEdge], colors[OreColors.panel], 0.45f)
                        val trackEdge = if (scrollable) colors[OreColors.frameEdge] else mutedEdge
                        val railFill = if (scrollable) colors[OreColors.canvas] else colors[OreColors.panel]
                        if (!isHorizontal) {
                            val trackWidth = (4f * px).coerceAtMost(size.width)
                            val trackLeft = ((size.width - trackWidth) / 2f).roundToInt().toFloat().coerceAtLeast(0f)
                            drawRect(trackEdge, Offset(trackLeft, 0f), Size(trackWidth, size.height))
                            val railW = (trackWidth - 2 * px).coerceAtLeast(0f)
                            val railH = (size.height - 2 * px).coerceAtLeast(0f)
                            if (railW > 0f && railH > 0f) {
                                drawRect(railFill, Offset(trackLeft + px, px), Size(railW, railH))
                            }

                            val thumbHeight = resolvedThumbLength(size.height)
                            val thumbTop =
                                if (scrollable) {
                                    ((size.height - thumbHeight).coerceAtLeast(0f) * metrics.positionFraction)
                                        .roundToInt()
                                        .toFloat()
                                } else {
                                    0f
                                }
                            val thumbHovered =
                                scrollable &&
                                    (dragging ||
                                        pointerPos?.let { it >= thumbTop && it <= thumbTop + thumbHeight } == true)
                            val thumbEdge = if (scrollable) colors[OreColors.frameEdge] else mutedEdge
                            val thumbFace =
                                when {
                                    !scrollable -> lerp(colors[OreColors.panel], colors[OreColors.secondary], 0.45f)
                                    dragging -> colors[OreColors.secondaryPressed]
                                    thumbHovered -> colors[OreColors.secondaryHover]
                                    else -> colors[OreColors.secondary]
                                }
                            val thumbRim =
                                when {
                                    !scrollable -> lerp(thumbFace, colors[OreColors.highlight], 0.25f)
                                    dragging || thumbHovered ->
                                        lerp(colors[OreColors.secondaryHighlight], Color.White, 0.22f)
                                    else -> colors[OreColors.secondaryHighlight]
                                }
                            val thumbLedge =
                                if (scrollable) colors[OreColors.secondaryEdge]
                                else lerp(thumbFace, colors[OreColors.shadow], 0.55f)
                            val ledgeHeight = (2f * px).coerceAtMost((thumbHeight - 3f * px).coerceAtLeast(0f))

                            drawKeycapBlock(
                                x = 0f,
                                y = thumbTop,
                                width = size.width,
                                height = thumbHeight,
                                px = px,
                                ledge = ledgeHeight,
                                outerEdge = thumbEdge,
                                fill = thumbFace,
                                rim = thumbRim,
                                ledgeColor = thumbLedge,
                                depressed = false,
                            )
                        } else {
                            val trackHeight = (4f * px).coerceAtMost(size.height)
                            val trackTop = ((size.height - trackHeight) / 2f).roundToInt().toFloat().coerceAtLeast(0f)
                            drawRect(trackEdge, Offset(0f, trackTop), Size(size.width, trackHeight))
                            val railW = (size.width - 2 * px).coerceAtLeast(0f)
                            val railH = (trackHeight - 2 * px).coerceAtLeast(0f)
                            if (railW > 0f && railH > 0f) {
                                drawRect(railFill, Offset(px, trackTop + px), Size(railW, railH))
                            }

                            val thumbWidth = resolvedThumbLength(size.width)
                            val thumbLeft =
                                if (scrollable) {
                                    ((size.width - thumbWidth).coerceAtLeast(0f) * metrics.positionFraction)
                                        .roundToInt()
                                        .toFloat()
                                } else {
                                    0f
                                }
                            val thumbHovered =
                                scrollable &&
                                    (dragging ||
                                        pointerPos?.let { it >= thumbLeft && it <= thumbLeft + thumbWidth } == true)
                            val thumbEdge = if (scrollable) colors[OreColors.frameEdge] else mutedEdge
                            val thumbFace =
                                when {
                                    !scrollable -> lerp(colors[OreColors.panel], colors[OreColors.secondary], 0.45f)
                                    dragging -> colors[OreColors.secondaryPressed]
                                    thumbHovered -> colors[OreColors.secondaryHover]
                                    else -> colors[OreColors.secondary]
                                }
                            val thumbRim =
                                when {
                                    !scrollable -> lerp(thumbFace, colors[OreColors.highlight], 0.25f)
                                    dragging || thumbHovered ->
                                        lerp(colors[OreColors.secondaryHighlight], Color.White, 0.22f)
                                    else -> colors[OreColors.secondaryHighlight]
                                }
                            val thumbLedge =
                                if (scrollable) colors[OreColors.secondaryEdge]
                                else lerp(thumbFace, colors[OreColors.shadow], 0.55f)
                            val ledgeHeight = (1f * px).coerceAtMost((size.height - 3f * px).coerceAtLeast(0f))

                            drawKeycapBlock(
                                x = thumbLeft,
                                y = 0f,
                                width = thumbWidth,
                                height = size.height,
                                px = px,
                                ledge = ledgeHeight,
                                outerEdge = thumbEdge,
                                fill = thumbFace,
                                rim = thumbRim,
                                ledgeColor = thumbLedge,
                                depressed = false,
                            )
                        }
                    }
                }
            }
    )
}
