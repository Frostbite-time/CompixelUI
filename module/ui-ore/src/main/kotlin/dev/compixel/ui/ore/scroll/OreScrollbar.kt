@file:OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)

package dev.compixel.ui.ore.scroll

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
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
import kotlinx.coroutines.launch

/** Visual style of an [OreScrollbar] or [OreScrollTrack]. */
enum class OreScrollbarStyle {
    /** Quiet OreUI v2 borderless recessed channel with a clean inset flat thumb (default). */
    Minimal,
    /** Classic Ore beveled scrollbar: framed narrow 4dp rail with a raised 6dp 3D keycap thumb. */
    Classic,
}

@Composable
fun OreScrollbar(
    state: LazyListState,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    thumbLength: Dp? = null,
    minimumThumbLength: Dp = 14.dp,
    style: OreScrollbarStyle = OreScrollbarStyle.Minimal,
) = OreScrollbar(state.oreScrollbarMetrics(), modifier, enabled, thumbLength, minimumThumbLength, style)

@Composable
fun OreScrollbar(
    state: ScrollState,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    thumbLength: Dp? = null,
    minimumThumbLength: Dp = 14.dp,
    style: OreScrollbarStyle = OreScrollbarStyle.Minimal,
) = OreScrollbar(state.oreScrollbarMetrics(), modifier, enabled, thumbLength, minimumThumbLength, style)

internal data class OreScrollbarMetrics(
    val visibleFraction: Float,
    val positionFraction: Float,
    val canScroll: Boolean,
    val scrollToFraction: suspend (Float) -> Unit,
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
) {
    require(minimumThumbLength > 0.dp) { "minimumThumbLength must be positive" }
    require(thumbLength == null || thumbLength > 0.dp) { "thumbLength must be positive" }

    val colors = OreTheme.colors
    val themeMetrics = OreTheme.metrics
    val callback by rememberUpdatedState(metrics.scrollToFraction)
    val visibleFraction by rememberUpdatedState(metrics.visibleFraction)
    val scrollScope = rememberCoroutineScope()
    val density = LocalDensity.current
    val requestedThumbLength = with(density) { thumbLength?.toPx() }
    val minimumThumbLengthPx = with(density) { minimumThumbLength.toPx() }
    val scrollable = enabled && metrics.canScroll
    var pointerY by remember { mutableStateOf<Float?>(null) }
    var dragging by remember { mutableStateOf(false) }
    val widthDp =
        if (style == OreScrollbarStyle.Classic) themeMetrics.scrollbarWidth.coerceAtLeast(6.dp)
        else themeMetrics.scrollbarWidth

    fun resolvedThumbLength(trackHeight: Float): Float {
        val requested =
            requestedThumbLength
                ?: if (scrollable) {
                    max(trackHeight * visibleFraction, minimumThumbLengthPx)
                } else {
                    minimumThumbLengthPx
                }
        return requested.coerceIn(0f, trackHeight.coerceAtLeast(0f))
    }

    Box(
        modifier
            .width(widthDp)
            .onPointerEvent(PointerEventType.Enter) { pointerY = it.changes.firstOrNull()?.position?.y }
            .onPointerEvent(PointerEventType.Move) { pointerY = it.changes.firstOrNull()?.position?.y }
            .onPointerEvent(PointerEventType.Exit) { pointerY = null }
            .pointerInput(scrollable, requestedThumbLength, minimumThumbLengthPx, style) {
                if (scrollable)
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        fun move(y: Float) {
                            val px = 1.dp.toPx().roundToInt().coerceAtLeast(1).toFloat()
                            val topInset = if (style == OreScrollbarStyle.Classic) 0f else 2f * px
                            val bottomInset = if (style == OreScrollbarStyle.Classic) 0f else px
                            val trackHeight = (size.height.toFloat() - topInset - bottomInset).coerceAtLeast(0f)
                            val thumb = resolvedThumbLength(trackHeight)
                            val fraction =
                                ((y - topInset - thumb / 2f) / (trackHeight - thumb).coerceAtLeast(1f)).coerceIn(0f, 1f)
                            scrollScope.launch { callback(fraction) }
                        }
                        dragging = true
                        try {
                            move(down.position.y)
                            down.consume()
                            do {
                                val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                                move(change.position.y)
                                change.consume()
                            } while (change.pressed)
                        } finally {
                            dragging = false
                        }
                    }
            }
            .drawBehind {
                val px = 1.dp.toPx().roundToInt().coerceAtLeast(1).toFloat()
                when (style) {
                    OreScrollbarStyle.Minimal -> {
                        // Quiet borderless recessed channel: reserve 1dp track margin below the 1dp top cast shadow so
                        // the thumb never collides with the top shadow strip (matching left, right, and bottom insets).
                        drawRect(colors[OreColors.scrollTrack])
                        drawRect(colors[OreColors.shadow], Offset.Zero, Size(size.width, px.coerceAtMost(size.height)))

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
                                (dragging || pointerY?.let { it >= thumbTop && it <= thumbTop + thumbHeight } == true)
                        val thumbFill =
                            when {
                                !scrollable -> colors[OreColors.disabledEdge].copy(alpha = 0.45f)
                                dragging -> colors[OreColors.highlight]
                                thumbHovered -> lerp(colors[OreColors.scrollThumb], Color.White, 0.16f)
                                else -> colors[OreColors.scrollThumb]
                            }
                        val thumbW = (size.width - 2 * px).coerceAtLeast(px)
                        drawRect(thumbFill, Offset(px, thumbTop), Size(thumbW, thumbHeight))
                    }
                    OreScrollbarStyle.Classic -> {
                        // Classic Ore beveled scrollbar: centered 4dp framed recessed rail + 6dp 3D keycap thumb
                        val mutedEdge = lerp(colors[OreColors.frameEdge], colors[OreColors.panel], 0.45f)
                        val trackWidth = (4f * px).coerceAtMost(size.width)
                        val trackLeft = ((size.width - trackWidth) / 2f).roundToInt().toFloat().coerceAtLeast(0f)
                        val trackEdge = if (scrollable) colors[OreColors.frameEdge] else mutedEdge
                        val railFill = if (scrollable) colors[OreColors.canvas] else colors[OreColors.panel]
                        drawRect(trackEdge, Offset(trackLeft, 0f), Size(trackWidth, size.height))
                        val railW = (trackWidth - 2 * px).coerceAtLeast(0f)
                        val railH = (size.height - 2 * px).coerceAtLeast(0f)
                        if (railW > 0f && railH > 0f) {
                            drawRect(railFill, Offset(trackLeft + px, px), Size(railW, railH))
                        }

                        val thumbHeight = resolvedThumbLength(size.height).roundToInt().toFloat()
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
                                (dragging || pointerY?.let { it >= thumbTop && it <= thumbTop + thumbHeight } == true)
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
                    }
                }
            }
    )
}
