package dev.compixel.ui.ore.layout

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.compixel.ui.ore.theme.OreColors
import dev.compixel.ui.ore.theme.OreTheme

/**
 * Etched 1dp horizontal seam divider ([OreColors.shadow] upper half + [OreColors.border] lower half). Passing an
 * explicit [color] renders a solid hairline in that color instead.
 */
@Composable
fun OreDivider(
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    thickness: Dp = 1.dp,
) {
    val colors = OreTheme.colors
    val dark = if (color != Color.Unspecified) color else colors[OreColors.shadow]
    val light = if (color != Color.Unspecified) color else colors[OreColors.border]
    Box(
        modifier.fillMaxWidth().height(thickness).drawBehind {
            val half = (size.height / 2f).coerceAtLeast(1f)
            drawRect(dark, Offset.Zero, Size(size.width, half))
            if (size.height > half) {
                drawRect(light, Offset(0f, half), Size(size.width, size.height - half))
            }
        }
    )
}

/**
 * Etched 1dp vertical seam divider ([OreColors.shadow] leading half + [OreColors.border] trailing half) for split
 * panes.
 */
@Composable
fun OreVerticalDivider(
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    thickness: Dp = 1.dp,
) {
    val colors = OreTheme.colors
    val dark = if (color != Color.Unspecified) color else colors[OreColors.shadow]
    val light = if (color != Color.Unspecified) color else colors[OreColors.border]
    Box(
        modifier.fillMaxHeight().width(thickness).drawBehind {
            val half = (size.width / 2f).coerceAtLeast(1f)
            drawRect(dark, Offset.Zero, Size(half, size.height))
            if (size.width > half) {
                drawRect(light, Offset(half, 0f), Size(size.width - half, size.height))
            }
        }
    )
}
