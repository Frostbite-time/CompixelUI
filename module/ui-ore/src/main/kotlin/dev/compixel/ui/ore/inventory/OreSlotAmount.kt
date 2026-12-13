package dev.compixel.ui.ore.inventory

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.em
import dev.compixel.ui.ore.theme.OreColors
import dev.compixel.ui.ore.theme.OreTheme
import kotlin.math.abs
import kotlin.math.roundToInt

/** Size relative to the item area. A change in the quantity never changes the chosen size. */
enum class OreSlotAmountSize {
    /** Standard stack counts, 9 sp in a 16 dp item area at default font scale. */
    Normal,
    /** Longer storage labels such as `1.2K`, 6 sp in the same area. */
    Compact,
}

/**
 * Bounded cross-session [TextMeasurer] cache shared by [OreSlot] count labels. Clears whenever the active [FontFamily]
 * changes (resource pack reload or font switch) and keeps up to [MAX_BUCKETS] `(density, layoutDirection)` buckets so
 * screens at different GUI scales do not evict each other.
 */
internal object OreSlotAmountCache {
    private const val MAX_BUCKETS = 4
    private const val CACHE_SIZE = 512

    private data class BucketKey(
        val density: Density,
        val direction: LayoutDirection,
        val localeList: LocaleList,
    )

    private var cachedFont: FontFamily? = null
    private var cachedResolver: FontFamily.Resolver? = null
    private val buckets =
        object : LinkedHashMap<BucketKey, TextMeasurer>(MAX_BUCKETS + 1, 0.75f, true) {
            override fun removeEldestEntry(eldest: MutableMap.MutableEntry<BucketKey, TextMeasurer>): Boolean =
                size > MAX_BUCKETS
        }

    @Synchronized
    fun measurer(
        fontFamily: FontFamily?,
        resolver: FontFamily.Resolver,
        localeList: LocaleList,
        density: Density,
        direction: LayoutDirection,
    ): TextMeasurer {
        if (cachedFont != fontFamily) {
            buckets.clear()
            cachedFont = fontFamily
        }
        val key = BucketKey(density, direction, localeList)
        return buckets.getOrPut(key) {
            val sharedResolver = cachedResolver ?: resolver.also { cachedResolver = it }
            TextMeasurer(
                defaultFontFamilyResolver = sharedResolver,
                defaultLocaleList = localeList,
                defaultDensity = density,
                defaultLayoutDirection = direction,
                cacheSize = CACHE_SIZE,
            )
        }
    }
}

/**
 * Draws a bottom-end count directly over an [OreSlot] after its frame and clipped content, matching [OreSlotAmount]
 * pixel-for-pixel at any slot size without per-slot `BoxWithConstraints` subcomposition or `BasicText` layout nodes.
 */
internal fun Modifier.drawOreSlotAmount(
    amount: String,
    amountSize: OreSlotAmountSize,
    edgeDp: Dp,
    measurer: TextMeasurer,
    baseStyle: TextStyle,
    amountColor: Color,
    shadowColor: Color,
    defaultCellSize: Dp,
    defaultNormalStyle: TextStyle,
    defaultCompactStyle: TextStyle,
): Modifier {
    if (amount.isEmpty()) return this
    val formatted = narrowDecimalPoints(amount)
    return drawWithContent {
        drawContent()
        val sidePx = (minOf(size.width, size.height) - (edgeDp * 2).toPx()).coerceAtLeast(0f)
        if (sidePx <= 0f) return@drawWithContent
        val style =
            if (abs(sidePx - defaultCellSize.toPx()) < 0.5f) {
                if (amountSize == OreSlotAmountSize.Compact) defaultCompactStyle else defaultNormalStyle
            } else {
                val pixelPx = sidePx / if (amountSize == OreSlotAmountSize.Compact) 24f else 16f
                val fontSize = (pixelPx * 9f).toSp()
                baseStyle.copy(
                    color = amountColor,
                    fontSize = fontSize,
                    lineHeight = fontSize,
                    shadow = Shadow(shadowColor, Offset(pixelPx, pixelPx), 0f),
                )
            }
        val measured =
            synchronized(measurer) {
                measurer.measure(formatted, style = style, maxLines = 1, softWrap = false)
            }
        drawText(
            textLayoutResult = measured,
            topLeft =
                Offset(
                    (size.width - measured.size.width).roundToInt().toFloat(),
                    (size.height - measured.size.height).roundToInt().toFloat(),
                ),
        )
    }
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

internal fun narrowDecimalPoints(text: String): AnnotatedString {
    if ('.' !in text) return AnnotatedString(text)
    return buildAnnotatedString {
        text.forEachIndexed { index, char ->
            if (char == '.' || text.getOrNull(index + 1) == '.') withStyle(NARROW) { append(char) } else append(char)
        }
    }
}
