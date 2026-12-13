package dev.compixel.ui.ore.inventory

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFontFamilyResolver
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalLocaleList
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.compixel.ui.ore.theme.OreColors
import dev.compixel.ui.ore.theme.OreMetrics
import dev.compixel.ui.ore.theme.OreTheme
import dev.compixel.ui.theme.ColorValues
import kotlin.math.roundToInt

private val LocalInOreSlotGroup = compositionLocalOf { false }

/** Precomputed slot palette, geometry, and shared count measurer provided once per [OreTheme]. */
@Immutable
internal class OreSlotSpec(
    val cellSize: Dp,
    val edgeDp: Dp,
    val pitchDp: Dp,
    val edgeRatio: Float,
    val slotFill: Color,
    val markedFill: Color,
    val slotHoverFill: Color,
    val markedHoverFill: Color,
    val slotTopShadow: Color,
    val markedTopShadow: Color,
    val hoverOutline: Color,
    val slotGrid: Color,
    val slotRim: Color,
    val markedRim: Color,
    val amountColor: Color,
    val shadowColor: Color,
    val baseStyle: TextStyle,
    val defaultNormalStyle: TextStyle,
    val defaultCompactStyle: TextStyle,
    val measurer: TextMeasurer,
)

internal val LocalOreSlotSpec = staticCompositionLocalOf<OreSlotSpec?> { null }

@Composable
internal fun rememberOreSlotSpec(
    colors: ColorValues,
    metrics: OreMetrics,
    bodyStyle: TextStyle,
): OreSlotSpec {
    val density = LocalDensity.current
    val direction = LocalLayoutDirection.current
    val localeList = LocalLocaleList.current
    val resolver = LocalFontFamilyResolver.current
    val measurer =
        remember(bodyStyle.fontFamily, localeList, density, direction) {
            OreSlotAmountCache.measurer(bodyStyle.fontFamily, resolver, localeList, density, direction)
        }
    return remember(colors, metrics, bodyStyle, density, measurer) {
        buildOreSlotSpec(colors, metrics, bodyStyle, density, measurer)
    }
}

private fun buildOreSlotSpec(
    colors: ColorValues,
    metrics: OreMetrics,
    bodyStyle: TextStyle,
    density: Density,
    measurer: TextMeasurer,
): OreSlotSpec {
    val cellSize = metrics.slotCellSize
    val edgeDp = (metrics.slotGridGap / 2).coerceAtLeast(0.dp)
    val pitchDp = (cellSize + edgeDp * 2).coerceAtLeast(1.dp)
    val edgeRatio = (edgeDp / pitchDp).coerceIn(0f, 0.5f)
    val slotFill = colors[OreColors.slot]
    val markedFill = colors[OreColors.markedSlot]
    val hoverTint = colors[OreColors.slotHover]
    val markedDark = markedFill.luminance() < 0.25f
    val slotRim = colors[OreColors.slotRim]
    val amountColor = colors[OreColors.slotAmount]
    val shadowColor = colors[OreColors.slotAmountShadow]

    fun defaultStyle(divisor: Int): TextStyle {
        val pixel = cellSize / divisor
        val shadow = with(density) { pixel.toPx() }
        val fontSize = with(density) { (pixel * 9).toSp() }
        return bodyStyle.copy(
            color = amountColor,
            fontSize = fontSize,
            lineHeight = fontSize,
            shadow = Shadow(shadowColor, Offset(shadow, shadow), 0f),
        )
    }

    return OreSlotSpec(
        cellSize = cellSize,
        edgeDp = edgeDp,
        pitchDp = pitchDp,
        edgeRatio = edgeRatio,
        slotFill = slotFill,
        markedFill = markedFill,
        slotHoverFill = lerp(slotFill, hoverTint, 0.85f),
        markedHoverFill = lerp(markedFill, hoverTint, 0.65f),
        slotTopShadow = colors[OreColors.slotEdge],
        markedTopShadow = lerp(markedFill, Color.Black, if (markedDark) 0.38f else 0.18f),
        hoverOutline = colors[OreColors.slotHoverEdge],
        slotGrid = colors[OreColors.slotGrid],
        slotRim = slotRim,
        markedRim = lerp(slotRim, colors[OreColors.primary], 0.24f),
        amountColor = amountColor,
        shadowColor = shadowColor,
        baseStyle = bodyStyle,
        defaultNormalStyle = defaultStyle(16),
        defaultCompactStyle = defaultStyle(24),
        measurer = measurer,
    )
}

/** Visual framing for an [OreSlot]. */
enum class OreSlotStyle {
    /** Uses [Flat] inside an [OreSlotGroup] for crisp 2dp gridlines at exact 18dp pitch, and [Recessed] standalone. */
    Auto,
    /**
     * Cutout slot pocket: 16 × 16dp well bordered by 1dp [OreColors.slotGrid] on all four sides, so adjacent slots join
     * seamlessly into a crisp 2dp raised interior lattice at exact 18dp slot pitch.
     */
    Flat,
    /** Standalone 90° top-down carved socket with top shadow wall and subtle bottom catch-light. */
    Recessed,
}

/**
 * OreUI unified bay for contiguous inventory/storage slot grids. Draws a uniform 1dp low-saturation bright perimeter
 * ([OreColors.slotRim]) around all four outer edges, while child [OreSlot]s (with [OreSlotStyle.Auto]) join seamlessly
 * along crisp 2dp (`1dp + 1dp`) low-saturation raised interior lattice lines ([OreColors.slotGrid]) at exact 18dp
 * pitch.
 */
@Composable
fun OreSlotGroup(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val spec = rememberOreSlotSpec(OreTheme.colors, OreTheme.metrics, OreTheme.typography.body)
    val rimColor = spec.slotRim
    val gridColor = spec.slotGrid
    Box(
        modifier.drawBehind {
            if (size.width <= 0f || size.height <= 0f) return@drawBehind
            // Paint both grid and rim under the wells so counts can overlap either edge.
            drawRect(gridColor)
            val edge = 1.dp.toPx().roundToInt().coerceAtLeast(1).toFloat()
            val hEdge = edge.coerceAtMost(size.height)
            val wEdge = edge.coerceAtMost(size.width)
            drawRect(rimColor, Offset.Zero, Size(size.width, hEdge))
            drawRect(rimColor, Offset(0f, (size.height - hEdge).coerceAtLeast(0f)), Size(size.width, hEdge))
            val sideH = (size.height - 2 * hEdge).coerceAtLeast(0f)
            if (sideH > 0f) {
                drawRect(rimColor, Offset(0f, hEdge), Size(wEdge, sideH))
                drawRect(rimColor, Offset((size.width - wEdge).coerceAtLeast(0f), hEdge), Size(wEdge, sideH))
            }
        }
    ) {
        CompositionLocalProvider(LocalInOreSlotGroup provides true, LocalOreSlotSpec provides spec) {
            content()
        }
    }
}

/**
 * An inventory slot defaulting to [OreTheme.metrics]'s `slotCellSize` inside a `slotCellSize + slotGridGap` frame (16 ×
 * 16 pocket inside an 18 × 18 pitch in [dev.compixel.ui.ore.theme.OreMetrics.Standard], joining into 2dp interior
 * lattice lines inside [OreSlotGroup]). Pass explicit size modifiers on [modifier] / [contentModifier] to customize an
 * individual slot. The formatted [amount] sits above the clipped item and does not affect measurement. [amountSize]
 * controls the font size. The text stays the same at every slot width.
 */
@Composable
fun OreSlot(
    modifier: Modifier = Modifier,
    marked: Boolean = false,
    highlighted: Boolean = false,
    style: OreSlotStyle = OreSlotStyle.Auto,
    contentModifier: Modifier = Modifier.size(OreTheme.metrics.slotCellSize),
    amount: String = "",
    amountSize: OreSlotAmountSize = OreSlotAmountSize.Normal,
    content: @Composable BoxScope.() -> Unit,
) {
    val spec =
        LocalOreSlotSpec.current
            ?: rememberOreSlotSpec(OreTheme.colors, OreTheme.metrics, OreTheme.typography.body)
    val inGroup = LocalInOreSlotGroup.current
    val gridLine = if (inGroup) null else spec.slotGrid
    val resolvedStyle =
        when (style) {
            OreSlotStyle.Auto -> if (inGroup) OreSlotStyle.Flat else OreSlotStyle.Recessed
            else -> style
        }
    val fill =
        when {
            marked && highlighted -> spec.markedHoverFill
            marked -> spec.markedFill
            highlighted -> spec.slotHoverFill
            else -> spec.slotFill
        }
    val outline = if (highlighted) spec.hoverOutline else null
    val topShadow = if (marked) spec.markedTopShadow else spec.slotTopShadow

    val frameMod =
        if (resolvedStyle == OreSlotStyle.Flat) {
            Modifier.oreFlatSlotFrame(
                fill = fill,
                gridLine = gridLine,
                topShadow = topShadow,
                outline = outline,
                edgeDp = spec.edgeDp,
            )
        } else {
            Modifier.oreRecessedSlotFrame(
                fill = fill,
                gridLine = gridLine,
                dark = topShadow,
                light = if (marked) spec.markedRim else spec.slotRim,
                outline = outline,
                edgeRatio = spec.edgeRatio,
            )
        }

    val amountMod =
        if (amount.isNotEmpty()) {
            Modifier.drawOreSlotAmount(
                amount = amount,
                amountSize = amountSize,
                edgeDp = spec.edgeDp,
                measurer = spec.measurer,
                baseStyle = spec.baseStyle,
                amountColor = spec.amountColor,
                shadowColor = spec.shadowColor,
                defaultCellSize = spec.cellSize,
                defaultNormalStyle = spec.defaultNormalStyle,
                defaultCompactStyle = spec.defaultCompactStyle,
            )
        } else {
            Modifier
        }

    Box(
        modifier
            .defaultMinSize(spec.pitchDp, spec.pitchDp)
            .then(amountMod)
            .then(frameMod)
            .oreSlotContentClip(
                flatEdge = if (resolvedStyle == OreSlotStyle.Flat) spec.edgeDp else null,
                edgeRatio = spec.edgeRatio,
            )
            .padding(spec.edgeDp),
        contentAlignment = Alignment.Center,
    ) {
        Box(contentModifier, contentAlignment = Alignment.Center, content = content)
    }
}

/**
 * OreUI carved slot pocket inside [OreSlotGroup]: raised lattice [gridLine] of width [edgeDp] on all four sides
 * (adjacent slots join into a `2 * edgeDp` interior lattice while [OreSlotGroup] frames the outer 1dp perimeter with
 * [OreColors.slotRim]), a deeper recessed [fill] pocket with a 1dp 90° top-down [topShadow] cast along its top edge,
 * and a closed 1dp outer highlight [outline] on hover along this slot's own lattice edge.
 */
private fun Modifier.oreFlatSlotFrame(
    fill: Color,
    gridLine: Color?,
    topShadow: Color,
    outline: Color?,
    edgeDp: Dp,
): Modifier = drawBehind {
    val px = 1.dp.toPx().roundToInt().coerceAtLeast(1).toFloat()
    val edge =
        if (edgeDp <= 0.dp) 0f
        else edgeDp.toPx().roundToInt().coerceAtLeast(1).toFloat().coerceAtMost(minOf(size.width, size.height) / 2f)
    if (edge > 0f && gridLine != null) drawRect(gridLine)
    val iw = (size.width - 2 * edge).coerceAtLeast(0f)
    val ih = (size.height - 2 * edge).coerceAtLeast(0f)
    if (iw <= 0f || ih <= 0f) return@drawBehind
    drawRect(fill, Offset(edge, edge), Size(iw, ih))
    if (outline != null) {
        val ring = (if (edge > 0f) edge else px).coerceAtMost(minOf(size.width, size.height) / 2f)
        drawRect(outline, Offset.Zero, Size(size.width, ring))
        drawRect(outline, Offset(0f, size.height - ring), Size(size.width, ring))
        val sideH = (size.height - 2 * ring).coerceAtLeast(0f)
        if (sideH > 0f) {
            drawRect(outline, Offset(0f, ring), Size(ring, sideH))
            drawRect(outline, Offset(size.width - ring, ring), Size(ring, sideH))
        }
    } else {
        val stroke = px.coerceAtMost(minOf(iw, ih) / 2f)
        drawRect(topShadow, Offset(edge, edge), Size(iw, stroke.coerceAtMost(ih)))
    }
}

/** Standalone 90° top-down carved slot well with crisp outer grid border (no 45° diagonal bevels). */
private fun Modifier.oreRecessedSlotFrame(
    fill: Color,
    gridLine: Color?,
    dark: Color,
    light: Color,
    outline: Color?,
    edgeRatio: Float,
): Modifier = drawBehind {
    val edge = slotEdge(size, edgeRatio)
    if (edge > 0f && gridLine != null) drawRect(gridLine)
    val iw = (size.width - 2 * edge).coerceAtLeast(0f)
    val ih = (size.height - 2 * edge).coerceAtLeast(0f)
    if (iw <= 0f || ih <= 0f) return@drawBehind
    drawRect(fill, Offset(edge, edge), Size(iw, ih))
    val stroke = if (edge > 0f) edge else 1.dp.toPx().roundToInt().coerceAtLeast(1).toFloat()
    if (outline != null) {
        val ring = stroke.coerceAtMost(minOf(size.width, size.height) / 2f)
        drawRect(outline, Offset.Zero, Size(size.width, ring))
        drawRect(outline, Offset(0f, size.height - ring), Size(size.width, ring))
        val sideH = (size.height - 2 * ring).coerceAtLeast(0f)
        if (sideH > 0f) {
            drawRect(outline, Offset(0f, ring), Size(ring, sideH))
            drawRect(outline, Offset(size.width - ring, ring), Size(ring, sideH))
        }
        return@drawBehind
    }
    drawRect(dark, Offset(edge, edge), Size(iw, stroke.coerceAtMost(ih)))
    val lipH = (stroke * 0.5f).roundToInt().coerceAtLeast(1).toFloat()
    if (ih > stroke + lipH) {
        drawRect(light, Offset(edge, edge + ih - lipH), Size(iw, lipH))
    }
}

/** Keep enlarged slot content inside the slot well. */
private fun Modifier.oreSlotContentClip(flatEdge: Dp?, edgeRatio: Float): Modifier = drawWithContent {
    val edge =
        if (flatEdge != null) {
            if (flatEdge <= 0.dp) 0f
            else
                flatEdge
                    .toPx()
                    .roundToInt()
                    .coerceAtLeast(1)
                    .toFloat()
                    .coerceAtMost(minOf(size.width, size.height) / 2f)
        } else {
            slotEdge(size, edgeRatio)
        }
    if (edge <= 0f || size.width <= edge * 2 || size.height <= edge * 2) drawContent()
    else {
        val contentScope = this
        clipRect(edge, edge, size.width - edge, size.height - edge) { contentScope.drawContent() }
    }
}

/** Scales the standalone slot's outer edge proportionally with the rendered slot size. */
private fun slotEdge(size: Size, edgeRatio: Float): Float =
    if (edgeRatio <= 0f) 0f
    else
        (minOf(size.width, size.height) * edgeRatio)
            .roundToInt()
            .coerceAtLeast(1)
            .toFloat()
            .coerceAtMost(minOf(size.width, size.height) / 2)
