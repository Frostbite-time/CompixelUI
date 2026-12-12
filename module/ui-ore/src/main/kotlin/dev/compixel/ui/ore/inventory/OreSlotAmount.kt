package dev.compixel.ui.ore.inventory

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.em
import dev.compixel.ui.ore.theme.OreColors
import dev.compixel.ui.ore.theme.OreTheme

/** Size relative to the item area. A change in the quantity never changes the chosen size. */
enum class OreSlotAmountSize {
    /** Standard stack counts, 9 sp in a 16 dp item area at default font scale. */
    Normal,
    /** Longer storage labels such as `1.2K`, 6 sp in the same area. */
    Compact,
}

/**
 * A bottom-end count for a custom slot. Place it alongside the clipped item, using the item area's [contentSize]. The
 * glyphs leave room for a one-pixel shadow on the bottom and end edges of the frame. Longer labels extend towards the
 * start of the row.
 */
@Composable
fun OreSlotAmount(
    text: String,
    modifier: Modifier = Modifier,
    contentSize: Dp = OreTheme.metrics.slotCellSize,
    size: OreSlotAmountSize = OreSlotAmountSize.Normal,
) {
    if (text.isEmpty() || contentSize.value <= 0f) return
    val colors = OreTheme.colors
    val pixel =
        contentSize /
            when (size) {
                OreSlotAmountSize.Normal -> 16
                OreSlotAmountSize.Compact -> 24
            }
    val density = LocalDensity.current
    val shadow = with(density) { pixel.toPx() }
    val fontSize = with(density) { (pixel * 9).toSp() }
    Box(modifier.wrapContentWidth(Alignment.End, unbounded = true)) {
        BasicText(
            remember(text) { narrowDecimalPoints(text) },
            style =
                OreTheme.typography.body.copy(
                    color = colors[OreColors.slotAmount],
                    fontSize = fontSize,
                    lineHeight = fontSize,
                    shadow = Shadow(colors[OreColors.slotAmountShadow], Offset(shadow, shadow), 0f),
                ),
            maxLines = 1,
        )
    }
}

// Every Compixel glyph occupies a six-pixel cell; tightening the decimal point and the character before it by two
// pixels each puts the dot in a compact two-pixel advance.
private val NARROW = SpanStyle(letterSpacing = (-2f / 9f).em)

private fun narrowDecimalPoints(text: String): AnnotatedString = buildAnnotatedString {
    text.forEachIndexed { index, char ->
        if (char == '.' || text.getOrNull(index + 1) == '.') withStyle(NARROW) { append(char) } else append(char)
    }
}
