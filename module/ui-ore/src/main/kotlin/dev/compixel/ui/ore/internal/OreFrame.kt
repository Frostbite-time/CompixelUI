package dev.compixel.ui.ore.internal

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import dev.compixel.ui.ore.theme.OreColors
import dev.compixel.ui.theme.ColorValues
import kotlin.math.roundToInt

/** Softens a normal color toward [panel] so disabled controls dim uniformly without inverting light/dark polarity. */
internal fun Color.oreDisabled(panel: Color, amount: Float = 0.55f): Color = lerp(this, panel, amount)

/**
 * Shared muted outer casing for disabled framed controls (`OreSwitch`, `OreCheckbox`, `OreSlider`, `OreRadioButton`,
 * raised buttons, tiles): dims [OreColors.frameEdge] toward [OreColors.panel] while preserving dark-casing polarity.
 */
internal fun oreDisabledCasing(colors: ColorValues): Color =
    lerp(colors[OreColors.frameEdge], colors[OreColors.panel], 0.42f)

/**
 * Draws a crisp OreUI v2 face with a single uniform 1dp closed inner [rim] around all four sides and [fill] inside `[x,
 * y, width, height]`. No split light/dark bevels or corner pixels.
 */
internal fun DrawScope.drawBeveledFace(
    x: Float,
    y: Float,
    width: Float,
    height: Float,
    px: Float,
    fill: Color,
    rim: Color,
) {
    if (width <= 0f || height <= 0f) return
    drawRect(fill, Offset(x, y), Size(width, height))
    if (rim.alpha <= 0f) return
    val stroke = px.coerceAtMost(minOf(width, height) / 2f)
    drawRect(rim, Offset(x, y), Size(width, stroke))
    drawRect(rim, Offset(x, y + height - stroke), Size(width, stroke))
    val sideH = (height - 2 * stroke).coerceAtLeast(0f)
    if (sideH > 0f) {
        drawRect(rim, Offset(x, y + stroke), Size(stroke, sideH))
        drawRect(rim, Offset(x + width - stroke, y + stroke), Size(stroke, sideH))
    }
}

/**
 * Draws a complete physical OreUI keycap block (1dp outer casing, solid [ledge] strip beneath the face, and a uniform
 * 1dp closed inner [rim] around the face) at `[x, y, width, height]`. When [depressed] is true, the entire cap
 * (including its top edge) drops down by [ledge].
 */
internal fun DrawScope.drawKeycapBlock(
    x: Float,
    y: Float,
    width: Float,
    height: Float,
    px: Float,
    ledge: Float,
    outerEdge: Color,
    fill: Color,
    rim: Color,
    ledgeColor: Color,
    depressed: Boolean = false,
) {
    val bodyTop = y + if (depressed) ledge else 0f
    val bodyHeight = (height - if (depressed) ledge else 0f).coerceAtLeast(0f)
    if (width <= 0f || bodyHeight <= 0f) return
    drawRect(outerEdge, Offset(x, bodyTop), Size(width, bodyHeight))
    val iw = (width - 2 * px).coerceAtLeast(0f)
    val ih = (bodyHeight - 2 * px).coerceAtLeast(0f)
    if (iw <= 0f || ih <= 0f) return
    val faceH = if (depressed) ih else (ih - ledge).coerceAtLeast(0f)
    if (!depressed && ledge > 0f) {
        drawRect(ledgeColor, Offset(x + px, bodyTop + px + faceH), Size(iw, ledge.coerceAtMost(ih)))
    }
    if (faceH > 0f) {
        val effRim = if (depressed) lerp(fill, rim, 0.70f) else rim
        drawBeveledFace(x + px, bodyTop + px, iw, faceH, px, fill, effRim)
    }
}

/**
 * OreUI v2 Single Outer Casing (`OrePanel`, `OreDialog`, `OreWindow`): strict 90° top-down lighting with 1dp crisp
 * outer casing, 2dp vertical bottom ledge, 1dp luminous [topHighlight] ONLY along the top edge, and soft [faceEdge]
 * along the sides and bottom of the face.
 */
internal fun Modifier.oreShellFrame(
    fill: Color,
    frameEdge: Color,
    topHighlight: Color,
    faceEdge: Color,
    ledgeColor: Color,
    bottomLedge: Dp = 2.dp,
    drawTopEdge: Boolean = true,
    drawEndEdge: Boolean = true,
    drawBottomEdge: Boolean = true,
    drawStartEdge: Boolean = true,
    layoutDirection: LayoutDirection = LayoutDirection.Ltr,
): Modifier = drawBehind {
    val px = 1.dp.toPx().roundToInt().coerceAtLeast(1).toFloat()
    val drawLeft = if (layoutDirection == LayoutDirection.Ltr) drawStartEdge else drawEndEdge
    val drawRight = if (layoutDirection == LayoutDirection.Ltr) drawEndEdge else drawStartEdge
    val left = if (drawLeft) px else 0f
    val top = if (drawTopEdge) px else 0f
    val right = if (drawRight) px else 0f
    val bottom = if (drawBottomEdge) px else 0f
    val iw = (size.width - left - right).coerceAtLeast(0f)
    val ih = (size.height - top - bottom).coerceAtLeast(0f)
    val ledge = if (drawBottomEdge) bottomLedge.toPx().roundToInt().coerceAtLeast(0).toFloat() else 0f
    val capH = (ih - ledge).coerceAtLeast(0f)

    if (drawTopEdge) drawRect(frameEdge, Offset.Zero, Size(size.width, px))
    if (drawBottomEdge) drawRect(frameEdge, Offset(0f, size.height - px), Size(size.width, px))
    if (drawLeft) drawRect(frameEdge, Offset(0f, top), Size(px, ih))
    if (drawRight) drawRect(frameEdge, Offset(size.width - px, top), Size(px, ih))
    if (iw <= 0f || ih <= 0f) return@drawBehind

    if (ledge > 0f) drawRect(ledgeColor, Offset(left, top + capH), Size(iw, ledge))
    drawRect(fill, Offset(left, top), Size(iw, capH))

    // Strict 90° top-down catch highlight across top edge; subtle face edge on left/right/bottom
    if (drawTopEdge && capH >= px) drawRect(topHighlight, Offset(left, top), Size(iw, px))
    val sideTop = top + if (drawTopEdge && capH >= px) px else 0f
    val sideH = (capH - if (drawTopEdge && capH >= px) px else 0f).coerceAtLeast(0f)
    if (faceEdge.alpha > 0f) {
        if (drawLeft && iw >= px && sideH > 0f) drawRect(faceEdge, Offset(left, sideTop), Size(px, sideH))
        if (drawRight && iw >= px && sideH > 0f) drawRect(faceEdge, Offset(left + iw - px, sideTop), Size(px, sideH))
        if (drawBottomEdge && capH >= 3 * px) {
            drawRect(faceEdge, Offset(left, top + capH - px), Size(iw, px))
        }
    }
}

/** Clean 1dp hairline container (`card-flat`, menus, popovers, tooltips, outlined buttons). Zero 3D ledge nesting. */
internal fun Modifier.oreFlatFrame(
    fill: Color,
    border: Color,
    topSheen: Color? = null,
    bottomLip: Color? = null,
    drawTopEdge: Boolean = true,
    drawEndEdge: Boolean = true,
    drawBottomEdge: Boolean = true,
    drawStartEdge: Boolean = true,
    layoutDirection: LayoutDirection = LayoutDirection.Ltr,
): Modifier = drawBehind {
    val px = 1.dp.toPx().roundToInt().coerceAtLeast(1).toFloat()
    val drawLeft = if (layoutDirection == LayoutDirection.Ltr) drawStartEdge else drawEndEdge
    val drawRight = if (layoutDirection == LayoutDirection.Ltr) drawEndEdge else drawStartEdge
    val left = if (drawLeft) px else 0f
    val top = if (drawTopEdge) px else 0f
    val right = if (drawRight) px else 0f
    val bottom = if (drawBottomEdge) px else 0f
    val iw = (size.width - left - right).coerceAtLeast(0f)
    val ih = (size.height - top - bottom).coerceAtLeast(0f)

    if (fill.alpha > 0f && iw > 0f && ih > 0f) {
        drawRect(fill, Offset(left, top), Size(iw, ih))
        if (topSheen != null && topSheen.alpha > 0f && drawTopEdge && ih > px) {
            drawRect(topSheen, Offset(left, top), Size(iw, px))
        }
        if (bottomLip != null && bottomLip.alpha > 0f && drawBottomEdge && ih > 2 * px) {
            drawRect(bottomLip, Offset(left, top + ih - px), Size(iw, px))
        }
    }
    if (border.alpha > 0f) {
        if (drawTopEdge) drawRect(border, Offset.Zero, Size(size.width, px))
        if (drawBottomEdge) drawRect(border, Offset(0f, size.height - px), Size(size.width, px))
        if (drawLeft) drawRect(border, Offset(0f, top), Size(px, ih))
        if (drawRight) drawRect(border, Offset(size.width - px, top), Size(px, ih))
    }
}

/**
 * OreUI v2 Borderless Carved Well (`OreSurfaceStyle.Recessed`, text inputs, Variant B steppers/segmented/chip rails,
 * list trays, trees): strict 90° top-down lighting with NO outer black frame — only solid [fill], top inner cast
 * [shadow], and subtle bottom catch-light [bottomLip].
 *
 * When [ringColor] is non-null (focused or error state on inputs), a completely closed 4-side 1dp ring is drawn ON TOP
 * along the perimeter, and the top cast shadow tucks neatly inside the ring so the top edge is never obscured.
 */
internal fun Modifier.oreWellFrame(
    fill: Color,
    shadow: Color,
    bottomLip: Color,
    topShadowDepth: Dp = 1.dp,
    ringColor: Color? = null,
): Modifier = drawBehind {
    val px = 1.dp.toPx().roundToInt().coerceAtLeast(1).toFloat()
    val shadowH = topShadowDepth.toPx().roundToInt().coerceAtLeast(1).toFloat()
    val w = size.width
    val h = size.height
    if (w <= 0f || h <= 0f) return@drawBehind

    drawRect(fill, Offset.Zero, Size(w, h))

    if (ringColor != null) {
        // Closed 4-side 1dp focus/error ring on top, with recessed top shadow tucked cleanly inside it.
        val innerW = (w - 2 * px).coerceAtLeast(0f)
        val innerH = (h - 2 * px).coerceAtLeast(0f)
        if (innerW > 0f && innerH > 0f) {
            drawRect(shadow, Offset(px, px), Size(innerW, shadowH.coerceAtMost(innerH)))
        }
        drawRect(ringColor, Offset.Zero, Size(w, px))
        drawRect(ringColor, Offset(0f, h - px), Size(w, px))
        val sideH = (h - 2 * px).coerceAtLeast(0f)
        if (sideH > 0f) {
            drawRect(ringColor, Offset(0f, px), Size(px, sideH))
            drawRect(ringColor, Offset(w - px, px), Size(px, sideH))
        }
    } else {
        drawRect(shadow, Offset.Zero, Size(w, shadowH.coerceAtMost(h)))
        if (bottomLip.alpha > 0f && h > shadowH + px) {
            val lipH = (px * 0.5f).roundToInt().coerceAtLeast(1).toFloat()
            drawRect(bottomLip, Offset(0f, h - lipH), Size(w, lipH))
        }
    }
}

/**
 * Tactile raised OreUI surface (buttons, elevated cards, floating nodes): 1dp outer casing, uniform 1dp closed inner
 * [highlight] rim around all four sides, and 1–2dp solid vertical bottom ledge. When [depressed] is true, the entire
 * block (including its top edge) physically drops into the ledge space.
 */
internal fun Modifier.oreRaisedFrame(
    fill: Color,
    highlight: Color,
    ledgeColor: Color,
    outerEdge: Color,
    bottomLedge: Dp = 2.dp,
    depressed: Boolean = false,
    focusColor: Color? = null,
): Modifier = drawBehind {
    val px = 1.dp.toPx().roundToInt().coerceAtLeast(1).toFloat()
    val ledge = bottomLedge.toPx().roundToInt().coerceAtLeast(0).toFloat()

    if (focusColor != null) {
        val bodyTop = if (depressed) ledge else 0f
        val bodyHeight = (size.height - bodyTop).coerceAtLeast(0f)
        if (size.width > 0f && bodyHeight > 0f) {
            drawRect(focusColor, Offset(0f, bodyTop), Size(size.width, bodyHeight))
            val innerW = (size.width - 2 * px).coerceAtLeast(0f)
            val innerH = (bodyHeight - 2 * px).coerceAtLeast(0f)
            if (innerW > 0f && innerH > 0f) {
                val innerLedge = if (depressed || ledge <= 0f) 0f else (ledge - px).coerceAtLeast(px)
                drawKeycapBlock(
                    x = px,
                    y = bodyTop + px,
                    width = innerW,
                    height = innerH,
                    px = px,
                    ledge = innerLedge,
                    outerEdge = outerEdge,
                    fill = fill,
                    rim = highlight,
                    ledgeColor = ledgeColor,
                    depressed = false,
                )
            }
        }
    } else {
        drawKeycapBlock(
            x = 0f,
            y = 0f,
            width = size.width,
            height = size.height,
            px = px,
            ledge = ledge,
            outerEdge = outerEdge,
            fill = fill,
            rim = highlight,
            ledgeColor = ledgeColor,
            depressed = depressed,
        )
    }
}

/** Quiet micro-tactile frame for inline list-row actions (`InlinePrimary` / `InlineTonal`) with a 1dp shallow ledge. */
internal fun Modifier.oreInlineButtonFrame(
    fill: Color,
    rim: Color,
    ledgeColor: Color,
    border: Color,
    depressed: Boolean = false,
    focusColor: Color? = null,
): Modifier = drawBehind {
    val px = 1.dp.toPx().roundToInt().coerceAtLeast(1).toFloat()
    val borderPx = (px * 0.5f).roundToInt().coerceAtLeast(1).toFloat()
    val bodyTop = if (depressed) px else 0f
    val bodyHeight = (size.height - bodyTop).coerceAtLeast(0f)
    if (size.width <= 0f || bodyHeight <= 0f) return@drawBehind
    val inset =
        if (focusColor != null) {
            drawRect(focusColor, Offset(0f, bodyTop), Size(size.width, bodyHeight))
            borderPx
        } else 0f
    val frameW = (size.width - 2 * inset).coerceAtLeast(0f)
    val frameH = (bodyHeight - 2 * inset).coerceAtLeast(0f)
    if (frameW <= 0f || frameH <= 0f) return@drawBehind
    drawRect(border, Offset(inset, bodyTop + inset), Size(frameW, frameH))
    val iw = (frameW - 2 * borderPx).coerceAtLeast(0f)
    val ih = (frameH - 2 * borderPx).coerceAtLeast(0f)
    if (iw <= 0f || ih <= 0f) return@drawBehind
    val effLedge = if (depressed) 0f else px.coerceAtMost(ih)
    val faceH = (ih - effLedge).coerceAtLeast(0f)
    if (effLedge > 0f) {
        drawRect(ledgeColor, Offset(inset + borderPx, bodyTop + inset + borderPx + faceH), Size(iw, effLedge))
    }
    if (faceH > 0f) {
        drawBeveledFace(inset + borderPx, bodyTop + inset + borderPx, iw, faceH, borderPx, fill, rim)
    }
}

/** An independent 1dp focus or error ring drawn cleanly along the component's outer edge. */
internal fun Modifier.oreOutline(color: Color?): Modifier =
    if (color == null) this
    else
        drawBehind {
            val px = 1.dp.toPx().roundToInt().coerceAtLeast(1).toFloat()
            drawRect(
                color,
                Offset(px / 2f, px / 2f),
                Size((size.width - px).coerceAtLeast(0f), (size.height - px).coerceAtLeast(0f)),
                style = Stroke(px),
            )
        }
