package dev.compixel.ui.ore.scroll

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/** Vertical scroll track for remotely paged or virtualized data without a Compose [LazyListState]. */
@Composable
fun OreScrollTrack(
    position: Int,
    maximum: Int,
    visibleFraction: Float,
    onPositionChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    thumbLength: Dp? = null,
    minimumThumbLength: Dp = 15.dp,
    style: OreScrollbarStyle = OreScrollbarStyle.Minimal,
) {
    require(visibleFraction.isFinite()) { "visibleFraction must be finite" }
    val callback by rememberUpdatedState(onPositionChange)
    val currentPosition by rememberUpdatedState(position)
    val maxPosition = maximum.coerceAtLeast(0)
    val fraction = visibleFraction.coerceIn(0f, 1f)
    OreScrollbar(
        metrics =
            OreScrollbarMetrics(
                visibleFraction = fraction,
                positionFraction =
                    if (maxPosition > 0) position.coerceIn(0, maxPosition).toFloat() / maxPosition else 0f,
                canScroll = maxPosition > 0 && fraction < 1f,
                scrollToFraction = { ratio -> callback((ratio * maxPosition).roundToInt().coerceIn(0, maxPosition)) },
                scrollByPixels = { deltaPx ->
                    if (maxPosition > 0 && deltaPx != 0f) {
                        val step = if (deltaPx > 0f) 1 else -1
                        callback((currentPosition + step).coerceIn(0, maxPosition))
                    }
                },
            ),
        modifier = modifier,
        enabled = enabled,
        thumbLength = thumbLength,
        minimumThumbLength = minimumThumbLength,
        style = style,
    )
}

/** Horizontal scroll track for remotely paged or virtualized horizontal data without a Compose [LazyListState]. */
@Composable
fun OreHorizontalScrollTrack(
    position: Int,
    maximum: Int,
    visibleFraction: Float,
    onPositionChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    thumbLength: Dp? = null,
    minimumThumbLength: Dp = 15.dp,
    style: OreScrollbarStyle = OreScrollbarStyle.Minimal,
) {
    require(visibleFraction.isFinite()) { "visibleFraction must be finite" }
    val callback by rememberUpdatedState(onPositionChange)
    val currentPosition by rememberUpdatedState(position)
    val maxPosition = maximum.coerceAtLeast(0)
    val fraction = visibleFraction.coerceIn(0f, 1f)
    OreHorizontalScrollbar(
        metrics =
            OreScrollbarMetrics(
                visibleFraction = fraction,
                positionFraction =
                    if (maxPosition > 0) position.coerceIn(0, maxPosition).toFloat() / maxPosition else 0f,
                canScroll = maxPosition > 0 && fraction < 1f,
                scrollToFraction = { ratio -> callback((ratio * maxPosition).roundToInt().coerceIn(0, maxPosition)) },
                scrollByPixels = { deltaPx ->
                    if (maxPosition > 0 && deltaPx != 0f) {
                        val step = if (deltaPx > 0f) 1 else -1
                        callback((currentPosition + step).coerceIn(0, maxPosition))
                    }
                },
            ),
        modifier = modifier,
        enabled = enabled,
        thumbLength = thumbLength,
        minimumThumbLength = minimumThumbLength,
        style = style,
    )
}
