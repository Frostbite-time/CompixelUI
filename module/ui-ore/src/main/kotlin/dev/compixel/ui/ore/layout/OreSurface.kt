package dev.compixel.ui.ore.layout

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.compixel.ui.ore.internal.oreFlatFrame
import dev.compixel.ui.ore.internal.oreRaisedFrame
import dev.compixel.ui.ore.internal.oreShellFrame
import dev.compixel.ui.ore.internal.oreWellFrame
import dev.compixel.ui.ore.theme.OreColors
import dev.compixel.ui.ore.theme.OreTheme

enum class OreSurfaceStyle {
    /** Etched flat grouping container with a subtle 1dp seam border and 0dp ledge. */
    Flat,
    /**
     * Borderless carved well (list trays, trees, inputs, recessed sections) with strict 90° top cast shadow and subtle
     * bottom catch-light — zero nested dark outer border.
     */
    Recessed,
    /** Tactile raised surface with 1dp outer casing, uniform 1dp inner rim, and vertical bottom ledge (default 2dp). */
    Raised,
    /** Transparent or subtly tinted surface framed by a 1dp hairline border. */
    Outlined,
    /**
     * OreUI v2 Single Outer Casing: 1dp outer border, 1dp top highlight, soft side/bottom rim, and 2dp bottom ledge.
     */
    Shell,
}

@Composable
fun OreSurface(
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    borderColor: Color = Color.Unspecified,
    bottomLedge: Dp = Dp.Unspecified,
    ledgeColor: Color = Color.Unspecified,
    drawTopEdge: Boolean = true,
    drawEndEdge: Boolean = true,
    drawBottomEdge: Boolean = true,
    drawStartEdge: Boolean = true,
    style: OreSurfaceStyle = OreSurfaceStyle.Flat,
    content: @Composable BoxScope.() -> Unit,
) {
    val colors = OreTheme.colors
    val layoutDirection = LocalLayoutDirection.current
    val fill =
        if (color != Color.Unspecified) color
        else
            when (style) {
                OreSurfaceStyle.Shell -> colors[OreColors.panel]
                OreSurfaceStyle.Flat,
                OreSurfaceStyle.Raised -> colors[OreColors.raised]
                OreSurfaceStyle.Recessed -> colors[OreColors.canvas]
                OreSurfaceStyle.Outlined -> Color.Transparent
            }
    val edge =
        if (borderColor != Color.Unspecified) borderColor
        else
            when (style) {
                OreSurfaceStyle.Flat -> colors[OreColors.shadow]
                OreSurfaceStyle.Outlined -> colors[OreColors.border]
                OreSurfaceStyle.Recessed -> Color.Transparent
                OreSurfaceStyle.Raised,
                OreSurfaceStyle.Shell -> colors[OreColors.frameEdge]
            }
    val effectiveLedge =
        when {
            !drawBottomEdge -> 0.dp
            style == OreSurfaceStyle.Recessed || style == OreSurfaceStyle.Flat || style == OreSurfaceStyle.Outlined ->
                0.dp
            bottomLedge.value.isNaN() -> 2.dp
            else -> bottomLedge
        }
    require(effectiveLedge.value.isFinite() && effectiveLedge >= 0.dp)
    val effectiveLedgeColor = if (ledgeColor != Color.Unspecified) ledgeColor else colors[OreColors.panelLedge]

    val framed =
        when (style) {
            OreSurfaceStyle.Flat ->
                modifier.oreFlatFrame(
                    fill = fill,
                    border = edge,
                    topSheen = colors[OreColors.border],
                    drawTopEdge = drawTopEdge,
                    drawEndEdge = drawEndEdge,
                    drawBottomEdge = drawBottomEdge,
                    drawStartEdge = drawStartEdge,
                    layoutDirection = layoutDirection,
                )
            OreSurfaceStyle.Outlined ->
                modifier.oreFlatFrame(
                    fill = fill,
                    border = edge,
                    drawTopEdge = drawTopEdge,
                    drawEndEdge = drawEndEdge,
                    drawBottomEdge = drawBottomEdge,
                    drawStartEdge = drawStartEdge,
                    layoutDirection = layoutDirection,
                )
            OreSurfaceStyle.Recessed ->
                modifier.oreWellFrame(
                    fill = fill,
                    shadow = colors[OreColors.shadow],
                    bottomLip = colors[OreColors.wellLight],
                    topShadowDepth = 1.dp,
                    ringColor = if (borderColor != Color.Unspecified) borderColor else null,
                )
            OreSurfaceStyle.Raised ->
                modifier.oreRaisedFrame(
                    fill = fill,
                    highlight = colors[OreColors.secondaryHighlight],
                    ledgeColor = effectiveLedgeColor,
                    outerEdge = edge,
                    bottomLedge = effectiveLedge,
                )
            OreSurfaceStyle.Shell ->
                modifier.oreShellFrame(
                    fill = fill,
                    frameEdge = edge,
                    topHighlight = colors[OreColors.highlight],
                    faceEdge = colors[OreColors.panelRim],
                    ledgeColor = effectiveLedgeColor,
                    bottomLedge = effectiveLedge,
                    drawTopEdge = drawTopEdge,
                    drawEndEdge = drawEndEdge,
                    drawBottomEdge = drawBottomEdge,
                    drawStartEdge = drawStartEdge,
                    layoutDirection = layoutDirection,
                )
        }

    val startInset =
        when {
            !drawStartEdge -> 0.dp
            style == OreSurfaceStyle.Shell -> 2.dp
            style == OreSurfaceStyle.Recessed -> if (borderColor != Color.Unspecified) 1.dp else 0.dp
            else -> 1.dp
        }
    val endInset =
        when {
            !drawEndEdge -> 0.dp
            style == OreSurfaceStyle.Shell -> 2.dp
            style == OreSurfaceStyle.Recessed -> if (borderColor != Color.Unspecified) 1.dp else 0.dp
            else -> 1.dp
        }
    val topInset =
        when {
            !drawTopEdge -> 0.dp
            style == OreSurfaceStyle.Shell || style == OreSurfaceStyle.Raised -> 2.dp
            style == OreSurfaceStyle.Recessed -> if (borderColor != Color.Unspecified) 2.dp else 1.dp
            else -> 1.dp
        }
    val bottomInset =
        when {
            !drawBottomEdge -> 0.dp
            style == OreSurfaceStyle.Shell -> (if (effectiveLedge > 0.dp) 2.dp else 1.dp) + effectiveLedge
            style == OreSurfaceStyle.Raised -> 1.dp + effectiveLedge
            style == OreSurfaceStyle.Recessed -> 1.dp
            else -> 1.dp
        }

    Box(
        framed.padding(start = startInset, top = topInset, end = endInset, bottom = bottomInset),
        content = content,
    )
}
