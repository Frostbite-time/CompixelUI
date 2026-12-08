package dev.compixel.ui.ore.display

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.compixel.ui.ore.layout.OreSurface
import dev.compixel.ui.ore.layout.OreSurfaceStyle
import dev.compixel.ui.ore.theme.OreColors
import dev.compixel.ui.ore.theme.OreTheme
import kotlin.math.floor
import kotlin.math.roundToInt

enum class OreLoadingSize(val indicatorSize: Dp) {
    Small(12.dp),
    Medium(20.dp),
    Large(28.dp),
}

enum class OreLoadingStatus {
    Active,
    Finished,
    Error,
}

/**
 * Pixel-snapped 8-segment OreUI loading indicator. When [overlay] is true, fills its container with a translucent
 * [OreColors.scrim] backdrop that intercepts pointer input and centers the spinner inside a crisp elevated card.
 */
@Composable
fun OreLoading(
    modifier: Modifier = Modifier,
    label: String? = null,
    size: OreLoadingSize = OreLoadingSize.Medium,
    tone: OreTone = OreTone.Primary,
    overlay: Boolean = false,
    description: String = label ?: "Loading",
) {
    val colors = OreTheme.colors
    val indicatorColor =
        when (tone) {
            OreTone.Neutral -> colors[OreColors.mutedText]
            OreTone.Primary -> colors[OreColors.indicator]
            OreTone.Info -> colors[OreColors.info]
            OreTone.Success -> colors[OreColors.success]
            OreTone.Warning -> colors[OreColors.warning]
            OreTone.Danger -> colors[OreColors.danger]
        }

    if (overlay) {
        Box(
            modifier
                .fillMaxSize()
                .background(colors[OreColors.scrim])
                .semantics { contentDescription = description }
                .clickable(remember { MutableInteractionSource() }, indication = null) {},
            contentAlignment = Alignment.Center,
        ) {
            OreSurface(style = OreSurfaceStyle.Shell, bottomLedge = 2.dp) {
                Column(
                    Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    OrePixelSpinner(size.indicatorSize, indicatorColor)
                    if (!label.isNullOrBlank()) {
                        OreText(label, style = OreTheme.typography.label, color = colors[OreColors.text])
                    }
                }
            }
        }
    } else {
        Column(
            modifier.semantics { contentDescription = description },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            OrePixelSpinner(size.indicatorSize, indicatorColor)
            if (!label.isNullOrBlank()) {
                OreText(label, style = OreTheme.typography.caption, color = colors[OreColors.mutedText])
            }
        }
    }
}

/**
 * Compact single-line inline asynchronous status feedback ([OreLoadingStatus.Active], [OreLoadingStatus.Finished], or
 * [OreLoadingStatus.Error]) designed to sit in place of a submit action or inside a list row without locking the
 * screen.
 */
@Composable
fun OreInlineLoading(
    status: OreLoadingStatus,
    description: String,
    modifier: Modifier = Modifier,
    tone: OreTone = OreTone.Primary,
) {
    val colors = OreTheme.colors
    val activeColor =
        when (tone) {
            OreTone.Neutral -> colors[OreColors.mutedText]
            OreTone.Primary -> colors[OreColors.indicator]
            OreTone.Info -> colors[OreColors.info]
            OreTone.Success -> colors[OreColors.success]
            OreTone.Warning -> colors[OreColors.warning]
            OreTone.Danger -> colors[OreColors.danger]
        }
    val textColor =
        when (status) {
            OreLoadingStatus.Active -> colors[OreColors.mutedText]
            OreLoadingStatus.Finished -> colors[OreColors.text]
            OreLoadingStatus.Error -> colors[OreColors.danger]
        }

    Row(
        modifier.semantics { contentDescription = description },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        when (status) {
            OreLoadingStatus.Active -> OrePixelSpinner(10.dp, activeColor)
            OreLoadingStatus.Finished ->
                OreIcon(OreGlyph.CheckmarkCircle, Modifier.size(10.dp), color = colors[OreColors.success])
            OreLoadingStatus.Error ->
                OreIcon(OreGlyph.ExclamationCircle, Modifier.size(10.dp), color = colors[OreColors.danger])
        }
        OreText(
            description,
            color = textColor,
            style = OreTheme.typography.caption,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Stepped 8-position pixel-aligned perimeter spinner shared by [OreLoading] and [OreInlineLoading]. Snaps every block
 * to integer device pixels so edges remain razor sharp at any GUI scale.
 */
@Composable
internal fun OrePixelSpinner(size: Dp, color: Color, modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "ore-spinner")
    val phase by
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 8f,
            animationSpec = infiniteRepeatable(tween(durationMillis = 800, easing = LinearEasing), RepeatMode.Restart),
            label = "ore-spinner-step",
        )
    val head = floor(phase).toInt().mod(8)

    Canvas(modifier.size(size)) {
        val side = minOf(this.size.width, this.size.height)
        if (side <= 0f) return@Canvas
        // 8 perimeter positions on a 4x4 grid: top-mid-left, top-right, mid-right, bottom-right, ...
        val cells =
            arrayOf(
                floatArrayOf(0.375f, 0.0f, 0.25f, 0.1875f), // 0: Top
                floatArrayOf(0.6875f, 0.125f, 0.1875f, 0.1875f), // 1: Top-Right
                floatArrayOf(0.8125f, 0.375f, 0.1875f, 0.25f), // 2: Right
                floatArrayOf(0.6875f, 0.6875f, 0.1875f, 0.1875f), // 3: Bottom-Right
                floatArrayOf(0.375f, 0.8125f, 0.25f, 0.1875f), // 4: Bottom
                floatArrayOf(0.125f, 0.6875f, 0.1875f, 0.1875f), // 5: Bottom-Left
                floatArrayOf(0.0f, 0.375f, 0.1875f, 0.25f), // 6: Left
                floatArrayOf(0.125f, 0.125f, 0.1875f, 0.1875f), // 7: Top-Left
            )
        for (i in 0 until 8) {
            val lag = (head - i).mod(8)
            val alpha = 1f - lag * 0.11f
            val c = cells[i]
            val x1 = (c[0] * side).roundToInt().toFloat()
            val y1 = (c[1] * side).roundToInt().toFloat()
            val x2 = ((c[0] + c[2]) * side).roundToInt().toFloat().coerceAtLeast(x1 + 1f)
            val y2 = ((c[1] + c[3]) * side).roundToInt().toFloat().coerceAtLeast(y1 + 1f)
            drawRect(color.copy(alpha = alpha.coerceIn(0.14f, 1f)), Offset(x1, y1), Size(x2 - x1, y2 - y1))
        }
    }
}
