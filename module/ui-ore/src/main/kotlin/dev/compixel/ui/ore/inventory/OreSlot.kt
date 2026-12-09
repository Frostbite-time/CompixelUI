package dev.compixel.ui.ore.inventory

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import dev.compixel.ui.ore.theme.OreColors
import dev.compixel.ui.ore.theme.OreTheme
import kotlin.math.roundToInt

private val LocalInOreSlotGroup = compositionLocalOf { false }

/** Visual framing for an [OreSlot]. */
enum class OreSlotStyle {
    /** Uses [Flat] inside an [OreSlotGroup] for crisp 2dp gridlines at exact 18dp pitch, and [Recessed] standalone. */
    Auto,
    /**
     * OreUI v2 cutout pocket: 16 × 16dp well bordered by 1dp [OreColors.slotGrid] on all four sides, so adjacent slots
     * join seamlessly into a crisp 2dp thick gridline at exact 18dp Minecraft slot pitch.
     */
    Flat,
    /** Standalone 90° top-down carved socket with top shadow wall and subtle bottom catch-light. */
    Recessed,
}

/**
 * OreUI unified bay for contiguous inventory/storage slot grids. Draws a uniform 1dp low-saturation bright perimeter
 * ([OreColors.slotRim]) around all four outer edges, while child [OreSlot]s (with [OreSlotStyle.Auto]) join seamlessly
 * along crisp 2dp (`1dp + 1dp`) low-saturation dark interior gridlines ([OreColors.slotGrid]) at exact 18dp pitch.
 */
@Composable
fun OreSlotGroup(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val rimColor = OreTheme.colors[OreColors.slotRim]
    Box(
        modifier.drawWithContent {
            drawContent()
            if (size.width <= 0f || size.height <= 0f) return@drawWithContent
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
        CompositionLocalProvider(LocalInOreSlotGroup provides true) {
            content()
        }
    }
}

/**
 * An 18 × 18 inventory slot: a 16 × 16 content pocket surrounded by 1dp edges (joining into 2dp thick gridlines inside
 * [OreSlotGroup]). Content, resource identity and interaction are supplied by the host.
 */
@Composable
fun OreSlot(
    modifier: Modifier = Modifier,
    marked: Boolean = false,
    highlighted: Boolean = false,
    style: OreSlotStyle = OreSlotStyle.Auto,
    contentModifier: Modifier = Modifier.size(16.dp),
    content: @Composable BoxScope.() -> Unit,
) {
    val colors = OreTheme.colors
    val inGroup = LocalInOreSlotGroup.current
    val resolvedStyle =
        when (style) {
            OreSlotStyle.Auto -> if (inGroup) OreSlotStyle.Flat else OreSlotStyle.Recessed
            else -> style
        }
    val well = if (marked) colors[OreColors.markedSlot] else colors[OreColors.slot]
    val fill = if (highlighted) lerp(well, colors[OreColors.slotHover], if (marked) .65f else .85f) else well
    val outline = if (!highlighted) null else colors[OreColors.slotHoverEdge]
    val darkWell = well.luminance() < 0.25f
    val topShadow = if (marked) lerp(well, Color.Black, if (darkWell) .38f else .18f) else colors[OreColors.slotEdge]

    val frameMod =
        if (resolvedStyle == OreSlotStyle.Flat) {
            Modifier.oreFlatSlotFrame(
                fill = fill,
                gridLine = colors[OreColors.slotGrid],
                topShadow = topShadow,
                outline = outline,
            )
        } else {
            Modifier.oreRecessedSlotFrame(
                fill = fill,
                gridLine = colors[OreColors.slotGrid],
                dark = topShadow,
                light =
                    if (marked) lerp(colors[OreColors.slotRim], colors[OreColors.primary], .24f)
                    else colors[OreColors.slotRim],
                outline = outline,
            )
        }

    Box(
        modifier
            .defaultMinSize(18.dp, 18.dp)
            .then(frameMod)
            .oreSlotContentClip(flat = resolvedStyle == OreSlotStyle.Flat)
            .padding(1.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(contentModifier, contentAlignment = Alignment.Center, content = content)
    }
}

/**
 * OreUI carved slot pocket inside [OreSlotGroup]: 1dp raised lattice [gridLine] on all four sides (adjacent slots join
 * into a crisp 2dp interior lattice while [OreSlotGroup] frames the outer 1dp perimeter with [OreColors.slotRim]), a
 * deeper recessed [fill] pocket with a 1dp 90° top-down [topShadow] cast along its top edge, and a closed 1dp inner
 * highlight [outline] on hover so hover rings never bleed across gridlines.
 */
private fun Modifier.oreFlatSlotFrame(
    fill: Color,
    gridLine: Color,
    topShadow: Color,
    outline: Color?,
): Modifier = drawBehind {
    val edge = 1.dp.toPx().roundToInt().coerceAtLeast(1).toFloat().coerceAtMost(minOf(size.width, size.height) / 2f)
    drawRect(gridLine)
    val iw = (size.width - 2 * edge).coerceAtLeast(0f)
    val ih = (size.height - 2 * edge).coerceAtLeast(0f)
    if (iw <= 0f || ih <= 0f) return@drawBehind
    drawRect(fill, Offset(edge, edge), Size(iw, ih))
    if (outline != null) {
        drawRect(outline, Offset(edge, edge), Size(iw, edge))
        drawRect(outline, Offset(edge, edge + ih - edge), Size(iw, edge))
        val sideH = (ih - 2 * edge).coerceAtLeast(0f)
        if (sideH > 0f) {
            drawRect(outline, Offset(edge, 2 * edge), Size(edge, sideH))
            drawRect(outline, Offset(edge + iw - edge, 2 * edge), Size(edge, sideH))
        }
    } else {
        drawRect(topShadow, Offset(edge, edge), Size(iw, edge.coerceAtMost(ih)))
    }
}

/** Standalone 90° top-down carved slot well with crisp 1dp outer grid border (no 45° diagonal bevels). */
private fun Modifier.oreRecessedSlotFrame(
    fill: Color,
    gridLine: Color,
    dark: Color,
    light: Color,
    outline: Color?,
): Modifier = drawBehind {
    val edge = slotEdge(size)
    drawRect(gridLine)
    val iw = (size.width - 2 * edge).coerceAtLeast(0f)
    val ih = (size.height - 2 * edge).coerceAtLeast(0f)
    if (iw <= 0f || ih <= 0f) return@drawBehind
    drawRect(fill, Offset(edge, edge), Size(iw, ih))
    if (outline != null) {
        drawRect(outline, Offset(edge, edge), Size(iw, edge))
        drawRect(outline, Offset(edge, edge + ih - edge), Size(iw, edge))
        val sideH = (ih - 2 * edge).coerceAtLeast(0f)
        if (sideH > 0f) {
            drawRect(outline, Offset(edge, 2 * edge), Size(edge, sideH))
            drawRect(outline, Offset(edge + iw - edge, 2 * edge), Size(edge, sideH))
        }
        return@drawBehind
    }
    drawRect(dark, Offset(edge, edge), Size(iw, edge.coerceAtMost(ih)))
    val lipH = (edge * 0.5f).roundToInt().coerceAtLeast(1).toFloat()
    if (ih > edge + lipH) {
        drawRect(light, Offset(edge, edge + ih - lipH), Size(iw, lipH))
    }
}

/** Keep enlarged slot content inside the same scaled 16 × 16 well. */
private fun Modifier.oreSlotContentClip(flat: Boolean): Modifier = drawWithContent {
    val edge =
        if (flat) 1.dp.toPx().roundToInt().coerceAtLeast(1).toFloat().coerceAtMost(minOf(size.width, size.height) / 2f)
        else slotEdge(size)
    if (size.width <= edge * 2 || size.height <= edge * 2) drawContent()
    else {
        val contentScope = this
        clipRect(edge, edge, size.width - edge, size.height - edge) { contentScope.drawContent() }
    }
}

/** One edge template pixel is one eighteenth of the rendered slot side. */
private fun slotEdge(size: Size): Float =
    (minOf(size.width, size.height) / 18f)
        .roundToInt()
        .coerceAtLeast(1)
        .toFloat()
        .coerceAtMost(minOf(size.width, size.height) / 2)
