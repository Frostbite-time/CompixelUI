package dev.compixel.ui.ore.overlay

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import dev.compixel.ui.ore.theme.OreColors
import dev.compixel.ui.theme.ColorValues

/** Outer transparent padding reserving room for [OreTooltip]'s caret tip and soft downward shadow. */
internal val OreTooltipShadowPad = 4.dp

/** Tight outer padding reserving room for [OreMenu]'s single soft downward shadow. */
internal val OreMenuShadowPad = 2.dp

/** Intentional subtle rounding distinguishing transient popups ([OreTooltip] and [OreMenu]) from permanent UI. */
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
 * Draws a single, soft downward shadow with zero horizontal spill so transient overlays ([OreTooltip] and [OreMenu])
 * stay lightweight and flat without overpowering OreUI's square architecture.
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
