package dev.compixel.ui.ore.overlay

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import dev.compixel.ui.ore.theme.OreColors
import dev.compixel.ui.theme.ColorValues
import kotlin.math.abs

/** Outer transparent padding reserving room for caret tips and soft downward shadows. */
internal val OreTooltipShadowPad = 4.dp

/** Tight outer padding reserving room for [OreMenu]'s single soft downward shadow. */
internal val OreMenuShadowPad = 2.dp

/**
 * Intentional subtle rounding distinguishing transient popups ([OreTooltip], [OrePopover], [OreMenu]) from permanent
 * UI.
 */
internal val OreFloatingCorner = 2.dp

internal data class OreFloatingOverlayColors(
    val darkScheme: Boolean,
    val fill: Color,
    val hairline: Color,
    val divider: Color,
)

internal fun resolveOreFloatingOverlayColors(colors: ColorValues): OreFloatingOverlayColors {
    val darkScheme = colors[OreColors.panel].luminance() < 0.25f
    val fill =
        if (darkScheme) lerp(colors[OreColors.canvas], colors[OreColors.shadow], 0.35f)
        else lerp(colors[OreColors.panel], Color.White, 0.85f)
    val hairline = if (darkScheme) Color.White.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.10f)
    val divider = if (darkScheme) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.10f)
    return OreFloatingOverlayColors(darkScheme = darkScheme, fill = fill, hairline = hairline, divider = divider)
}

/**
 * Adapts [colors] for interactive descendants hosted inside a floating overlay ([OrePopover]): when
 * [OreColors.rowHover] blends into [overlay]'s card fill with imperceptible contrast (such as light-theme white hover
 * over a near-white popover card), substitutes [OreMenu]'s hover tint locally without altering the outer theme.
 */
internal fun resolveOreFloatingContentColors(colors: ColorValues, overlay: OreFloatingOverlayColors): ColorValues {
    val hover = colors[OreColors.rowHover]
    if (hover.alpha <= 0f) return colors
    val blended = hover.compositeOver(overlay.fill)
    val delta =
        maxOf(
            abs(blended.red - overlay.fill.red),
            abs(blended.green - overlay.fill.green),
            abs(blended.blue - overlay.fill.blue),
        )
    if (delta >= FLOATING_ROW_HOVER_MIN_DELTA) return colors
    val fallback = if (overlay.darkScheme) Color.White.copy(alpha = 0.09f) else Color.Black.copy(alpha = 0.07f)
    val overrides =
        Array(OreColors.roles.size) { index ->
            val role = OreColors.roles[index]
            role to if (role == OreColors.rowHover) fallback else colors[role]
        }
    return OreColors.values(*overrides)
}

private const val FLOATING_ROW_HOVER_MIN_DELTA = 0.045f

/**
 * Draws a single, soft downward shadow with zero horizontal spill so transient overlays ([OreTooltip], [OrePopover],
 * and [OreMenu]) stay lightweight and flat without overpowering OreUI's square architecture.
 */
internal fun DrawScope.drawOreFloatingShadow(cornerPx: Float, darkScheme: Boolean) {
    val drop = 1.5.dp.toPx()
    val alpha = if (darkScheme) 0.20f else 0.10f
    drawRoundRect(
        color = Color.Black.copy(alpha = alpha),
        topLeft = Offset(0f, drop),
        size = size,
        cornerRadius = CornerRadius(cornerPx, cornerPx),
    )
}

/** Draws the whisper-thin 1 px rounded silhouette hairline around a transient floating overlay card. */
internal fun DrawScope.drawOreFloatingHairline(hairline: Color, cornerPx: Float) {
    val hPx = 1f
    val hr = (cornerPx - hPx * 0.5f).coerceAtLeast(0f)
    drawRoundRect(
        color = hairline,
        topLeft = Offset(hPx * 0.5f, hPx * 0.5f),
        size = Size((size.width - hPx).coerceAtLeast(0f), (size.height - hPx).coerceAtLeast(0f)),
        cornerRadius = CornerRadius(hr, hr),
        style = Stroke(width = hPx),
    )
}

/** Draws a seamless triangular caret tip pointing toward the anchor above or below a floating overlay card. */
internal fun DrawScope.drawOreFloatingCaret(
    caretPath: Path,
    caretEdgePath: Path,
    overlay: OreFloatingOverlayColors,
    cornerPx: Float,
    caretWidthPx: Float,
    caretHeightPx: Float,
    above: Boolean,
    caretCenterX: Float,
) {
    val hPx = 1f
    val half = caretWidthPx * 0.5f
    val minCx = (cornerPx + half).coerceAtMost(size.width * 0.5f)
    val maxCx = (size.width - cornerPx - half).coerceAtLeast(size.width * 0.5f)
    val rawCx = if (caretCenterX >= 0f) caretCenterX else size.width * 0.5f
    val cx = rawCx.coerceIn(minCx, maxCx)
    val overlap = 1.dp.toPx()
    caretPath.reset()
    caretEdgePath.reset()
    if (above) {
        val baseY = size.height - hPx * 0.5f
        caretPath.moveTo(cx - half, size.height - overlap)
        caretPath.lineTo(cx - half, baseY)
        caretPath.lineTo(cx, size.height + caretHeightPx)
        caretPath.lineTo(cx + half, baseY)
        caretPath.lineTo(cx + half, size.height - overlap)
        caretEdgePath.moveTo(cx - half, baseY)
        caretEdgePath.lineTo(cx, size.height + caretHeightPx)
        caretEdgePath.lineTo(cx + half, baseY)
    } else {
        val baseY = hPx * 0.5f
        caretPath.moveTo(cx - half, overlap)
        caretPath.lineTo(cx - half, baseY)
        caretPath.lineTo(cx, -caretHeightPx)
        caretPath.lineTo(cx + half, baseY)
        caretPath.lineTo(cx + half, overlap)
        caretEdgePath.moveTo(cx - half, baseY)
        caretEdgePath.lineTo(cx, -caretHeightPx)
        caretEdgePath.lineTo(cx + half, baseY)
    }
    caretPath.close()
    drawPath(caretPath, overlay.fill)
    drawPath(
        caretEdgePath,
        overlay.hairline,
        style = Stroke(width = hPx, cap = StrokeCap.Butt, join = StrokeJoin.Miter),
    )
}
