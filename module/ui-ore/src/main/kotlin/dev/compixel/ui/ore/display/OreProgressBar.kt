package dev.compixel.ui.ore.display

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import dev.compixel.ui.ore.internal.oreWellFrame
import dev.compixel.ui.ore.theme.OreColors
import dev.compixel.ui.ore.theme.OreTheme
import kotlin.math.roundToInt

/** Determinate OreUI v2 progress bar: borderless carved well trough with a crisp top-lit fill bar. */
@Composable
fun OreProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    tone: OreTone = OreTone.Primary,
) {
    require(progress.isFinite()) { "Progress must be finite" }
    val colors = OreTheme.colors
    val metrics = OreTheme.metrics
    val fill = oreToneColors(colors, tone).solid
    val fillRim = lerp(fill, Color.White, 0.22f)
    Box(
        modifier
            .fillMaxWidth()
            .height(metrics.sliderTrackHeight)
            .oreWellFrame(
                fill = colors[OreColors.canvas],
                shadow = colors[OreColors.shadow],
                bottomLip = colors[OreColors.wellLight],
            )
            .drawBehind {
                val px = 1.dp.toPx().roundToInt().coerceAtLeast(1).toFloat()
                val filledW = (size.width * progress.coerceIn(0f, 1f)).roundToInt().toFloat()
                if (filledW > 0f) {
                    drawRect(fill, Offset.Zero, Size(filledW, size.height))
                    if (size.height > px) drawRect(fillRim, Offset.Zero, Size(filledW, px))
                }
            }
    )
}

/** Indeterminate OreUI v2 progress bar inside a borderless carved well trough. */
@Composable
fun OreProgressBar(
    modifier: Modifier = Modifier,
    tone: OreTone = OreTone.Primary,
) {
    val colors = OreTheme.colors
    val metrics = OreTheme.metrics
    val fill = oreToneColors(colors, tone).solid
    val fillRim = lerp(fill, Color.White, 0.22f)
    val transition = rememberInfiniteTransition(label = "OreProgressIndeterminate")
    val phase by
        transition.animateFloat(
            initialValue = -0.34f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(tween(1200, easing = LinearEasing), RepeatMode.Restart),
            label = "OreProgressPhase",
        )
    Box(
        modifier
            .fillMaxWidth()
            .height(metrics.sliderTrackHeight)
            .oreWellFrame(
                fill = colors[OreColors.canvas],
                shadow = colors[OreColors.shadow],
                bottomLip = colors[OreColors.wellLight],
            )
            .drawBehind {
                val px = 1.dp.toPx().roundToInt().coerceAtLeast(1).toFloat()
                val segStart = (phase * size.width).coerceIn(0f, size.width).roundToInt().toFloat()
                val segEnd = ((phase + 0.34f) * size.width).coerceIn(0f, size.width).roundToInt().toFloat()
                val segW = segEnd - segStart
                if (segW > 0f) {
                    drawRect(fill, Offset(segStart, 0f), Size(segW, size.height))
                    if (size.height > px) drawRect(fillRim, Offset(segStart, 0f), Size(segW, px))
                }
            }
    )
}
