package dev.compixel.ui.ore.display

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.painter.Painter
import dev.compixel.ui.ore.internal.CompixelIcons
import dev.compixel.ui.ore.theme.LocalOreContentColor
import dev.compixel.ui.ore.theme.LocalOreIconShadowColor
import dev.compixel.ui.ore.theme.LocalOreIconSize
import dev.compixel.ui.ore.theme.OreColors
import dev.compixel.ui.ore.theme.OreTheme
import dev.compixel.ui.resources.VectorIcon
import dev.compixel.ui.resources.drawVectorIcon
import dev.compixel.ui.resources.vectorIconResource
import dev.compixel.ui.theme.ColorValues
import kotlin.math.roundToInt

/**
 * A single-color pixel icon on Ore's 16x16 grid for consumer-defined inline domain icons. Original geometry only: no
 * third-party or game assets are redistributed.
 */
@Immutable
class OrePixelArt private constructor(private val cells: BooleanArray) {
    /** 16 rows of 16 characters, top to bottom: `#` fills a cell and `.` leaves it empty. */
    constructor(vararg rows: String) : this(parse(rows))

    /** Filled cells merged into rectangles, four values each: x, y, width and height in cells. */
    internal val rects: IntArray = merge(cells, SIZE)

    /** Exposed-underside 1-cell drop shadow (`shiftDown(1) \ fg`), safe beneath translucent foregrounds. */
    internal val shadowRects: IntArray = merge(computeShadow(cells, exposedOnly = true), SIZE + 1)

    /** Unioned 1-cell drop shadow (`shiftDown(1)`), avoiding seam bleed beneath opaque foregrounds. */
    internal val opaqueShadowRects: IntArray = merge(computeShadow(cells, exposedOnly = false), SIZE + 1)

    fun isFilled(x: Int, y: Int): Boolean {
        require(x in 0 until SIZE && y in 0 until SIZE) { "Cell ($x, $y) is outside the 16x16 grid" }
        return cells[y * SIZE + x]
    }

    /** The art flipped left to right. */
    fun mirrored(): OrePixelArt = OrePixelArt(BooleanArray(CELLS) { cells[it - it % SIZE + SIZE - 1 - it % SIZE] })

    /** The art turned clockwise by [quarterTurns] right angles. */
    fun rotated(quarterTurns: Int = 1): OrePixelArt {
        var turned = cells
        repeat(quarterTurns.mod(4)) {
            val source = turned
            turned = BooleanArray(CELLS) { source[(SIZE - 1 - it % SIZE) * SIZE + it / SIZE] }
        }
        return OrePixelArt(turned)
    }

    override fun equals(other: Any?) = other is OrePixelArt && cells.contentEquals(other.cells)

    override fun hashCode() = cells.contentHashCode()

    override fun toString() =
        (0 until SIZE).joinToString("\n") { y ->
            String(CharArray(SIZE) { x -> if (cells[y * SIZE + x]) '#' else '.' })
        }

    private companion object {
        const val SIZE = 16
        const val CELLS = SIZE * SIZE

        fun parse(rows: Array<out String>): BooleanArray {
            require(rows.size == SIZE && rows.all { it.length == SIZE }) { "Pixel art needs 16 rows of 16 characters" }
            return BooleanArray(CELLS) { index ->
                when (val cell = rows[index / SIZE][index % SIZE]) {
                    '#' -> true
                    '.' -> false
                    else -> throw IllegalArgumentException("Pixel art uses '#' and '.', not '$cell'")
                }
            }
        }

        private fun computeShadow(cells: BooleanArray, exposedOnly: Boolean): BooleanArray {
            val shadowHeight = SIZE + 1
            val out = BooleanArray(SIZE * shadowHeight)
            for (y in 0 until shadowHeight) {
                for (x in 0 until SIZE) {
                    val cast = y - 1 in 0 until SIZE && cells[(y - 1) * SIZE + x]
                    if (cast && (!exposedOnly || y >= SIZE || !cells[y * SIZE + x])) {
                        out[y * SIZE + x] = true
                    }
                }
            }
            return out
        }

        /** Row runs, extended downward while the next row repeats the same run. */
        fun merge(cells: BooleanArray, height: Int): IntArray {
            val rects = ArrayList<IntArray>()
            var open = emptyList<IntArray>()
            for (y in 0 until height) {
                val next = ArrayList<IntArray>()
                var x = 0
                while (x < SIZE) {
                    if (!cells[y * SIZE + x]) {
                        x++
                        continue
                    }
                    val start = x
                    while (x < SIZE && cells[y * SIZE + x]) x++
                    val above = open.firstOrNull { it[0] == start && it[2] == x - start }
                    if (above != null) {
                        above[3]++
                        next += above
                    } else
                        intArrayOf(start, y, x - start, 1).also {
                            rects += it
                            next += it
                        }
                }
                open = next
            }
            return IntArray(rects.size * 4) { rects[it / 4][it % 4] }
        }
    }
}

/**
 * Draws [art] in [color] at the active slot size ([LocalOreIconSize], `12.dp` standalone) unless [modifier] sets an
 * explicit size, with OreUI's 1-cell vertical drop shadow. Pass `shadowColor = Color.Transparent` to suppress shadow.
 */
@Composable
fun OreIcon(
    art: OrePixelArt,
    modifier: Modifier = Modifier,
    color: Color = LocalOreContentColor.current,
    shadowColor: Color? = LocalOreIconShadowColor.current,
) {
    val resolvedShadow = shadowColor ?: defaultOreIconShadowColor(OreTheme.colors, color)
    val defaultSize = LocalOreIconSize.current
    Canvas(modifier.size(defaultSize)) {
        fun drawMerged(rects: IntArray, tint: Color) {
            for (i in rects.indices step 4) {
                // Each edge snaps to a device pixel, so strokes keep equal widths at every size.
                val x1 = (rects[i] * size.width / 16).roundToInt().toFloat()
                val y1 = (rects[i + 1] * size.height / 16).roundToInt().toFloat()
                val x2 = ((rects[i] + rects[i + 2]) * size.width / 16).roundToInt().toFloat()
                val y2 = ((rects[i + 1] + rects[i + 3]) * size.height / 16).roundToInt().toFloat()
                drawRect(tint, Offset(x1, y1), Size(x2 - x1, y2 - y1))
            }
        }
        if (resolvedShadow.alpha > 0f) {
            val shadowRects = if (color.alpha >= 0.99f) art.opaqueShadowRects else art.shadowRects
            drawMerged(shadowRects, resolvedShadow)
        }
        drawMerged(art.rects, color)
    }
}

/**
 * Draws a resource-loaded [VectorIcon] in [color] at the active slot size ([LocalOreIconSize], `12.dp` standalone) with
 * OreUI's vertical drop shadow (`dy = 1/12` icon height, `1.0dp` at `12.dp`). Pass `shadowColor = Color.Transparent` to
 * suppress the shadow explicitly.
 */
@Composable
fun OreIcon(
    icon: VectorIcon,
    modifier: Modifier = Modifier,
    color: Color = LocalOreContentColor.current,
    shadowColor: Color? = LocalOreIconShadowColor.current,
) {
    val resolvedShadow = shadowColor ?: defaultOreIconShadowColor(OreTheme.colors, color)
    val defaultSize = LocalOreIconSize.current
    Canvas(modifier.size(defaultSize)) { drawVectorIcon(icon, color = color, shadowColor = resolvedShadow) }
}

/**
 * Draws a built-in [OreGlyph] loaded from Minecraft's resource-pack path (`compixel:icons/16/<iconId>.svg`), falling
 * back to the bundled SVG asset on hosts without resource packs. Resource reloads update icons live.
 */
@Composable
fun OreIcon(
    glyph: OreGlyph,
    modifier: Modifier = Modifier,
    color: Color = LocalOreContentColor.current,
    shadowColor: Color? = LocalOreIconShadowColor.current,
) {
    val icon = vectorIconResource(glyph.resourcePath, CompixelIcons.bundled(glyph.iconId))
    OreIcon(icon, modifier, color, shadowColor)
}

/**
 * Draws a monochrome SVG vector icon from a Minecraft resource path such as `mymod:icons/16/custom.svg`, updating live
 * when resources reload. Reserves active slot bounds if missing and no [fallback] is supplied.
 */
@Composable
fun OreIcon(
    resourcePath: String,
    modifier: Modifier = Modifier,
    color: Color = LocalOreContentColor.current,
    shadowColor: Color? = LocalOreIconShadowColor.current,
    fallback: VectorIcon? = null,
) {
    val icon = if (fallback != null) vectorIconResource(resourcePath, fallback) else vectorIconResource(resourcePath)
    if (icon != null) {
        OreIcon(icon, modifier, color, shadowColor)
    } else {
        Spacer(modifier.size(LocalOreIconSize.current))
    }
}

/**
 * Draws a Compose [Painter] (such as a raster bitmap from `painterResource("mymod:textures/gui/icon.png")`) centered
 * inside the active slot size ([LocalOreIconSize], `12.dp` standalone) while preserving its aspect ratio.
 *
 * - By default (`tint = Color.Unspecified`), original multi-color bitmap artwork is preserved with no silhouette
 *   shadow.
 * - Pass a [tint] (for example `tint = OreTheme.contentColor`) for monochrome mask bitmaps so the icon follows OreUI's
 *   active foreground color and automatically inherits OreUI's vertical drop shadow ([LocalOreIconShadowColor]).
 * - Pass an explicit [shadowColor] (or `null` for theme auto-shadow) to cast a drop shadow under full-color bitmaps as
 *   well, or `Color.Transparent` to suppress shadow explicitly.
 */
@Composable
fun OreIcon(
    painter: Painter,
    modifier: Modifier = Modifier,
    tint: Color = Color.Unspecified,
    shadowColor: Color? = if (tint == Color.Unspecified) Color.Transparent else LocalOreIconShadowColor.current,
) {
    val defaultSize = LocalOreIconSize.current
    val resolvedShadow =
        when {
            shadowColor != null -> shadowColor
            tint != Color.Unspecified -> defaultOreIconShadowColor(OreTheme.colors, tint)
            else -> defaultOreIconShadowColor(OreTheme.colors, Color.White)
        }
    Canvas(modifier.size(defaultSize)) {
        if (size.width <= 0f || size.height <= 0f) return@Canvas
        val src = painter.intrinsicSize
        val (drawW, drawH) =
            if (src.isSpecified && src.width > 0f && src.height > 0f) {
                val scale = minOf(size.width / src.width, size.height / src.height)
                (src.width * scale) to (src.height * scale)
            } else {
                size.width to size.height
            }
        val ox = ((size.width - drawW) * 0.5f).roundToInt().toFloat()
        val oy = ((size.height - drawH) * 0.5f).roundToInt().toFloat()
        val drawSize = Size(drawW, drawH)
        if (resolvedShadow.alpha > 0f) {
            val dy = (drawH / 12f).roundToInt().coerceAtLeast(1).toFloat()
            withTransform({ translate(left = ox, top = oy + dy) }) {
                with(painter) { draw(drawSize, colorFilter = ColorFilter.tint(resolvedShadow)) }
            }
        }
        withTransform({ translate(left = ox, top = oy) }) {
            val filter = if (tint != Color.Unspecified) ColorFilter.tint(tint) else null
            with(painter) { draw(drawSize, colorFilter = filter) }
        }
    }
}

internal fun defaultOreIconShadowColor(colors: ColorValues, color: Color): Color {
    if (color.alpha < 0.75f || color == colors[OreColors.disabledText]) return Color.Transparent
    val darkSurface = colors[OreColors.panel].luminance() < 0.35f
    val darkShadow = colors[OreColors.frameEdge].copy(alpha = 0.62f)
    return if (darkSurface) {
        if (color.luminance() < 0.08f) Color.White.copy(alpha = 0.38f) else darkShadow
    } else {
        if (color.luminance() > 0.5f) darkShadow else Color.White.copy(alpha = 0.68f)
    }
}
