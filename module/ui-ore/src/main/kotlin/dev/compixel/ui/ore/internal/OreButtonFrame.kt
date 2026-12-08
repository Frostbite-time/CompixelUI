package dev.compixel.ui.ore.internal

import androidx.compose.foundation.background
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.compixel.ui.ore.button.OreButtonStyle
import dev.compixel.ui.ore.theme.OreColors
import dev.compixel.ui.theme.ColorValues

/**
 * Resolves foreground content color for an [dev.compixel.ui.ore.button.OreButton] /
 * [dev.compixel.ui.ore.button.OreIconButton].
 */
internal fun oreButtonContentColor(
    colors: ColorValues,
    style: OreButtonStyle,
    enabled: Boolean,
    selected: Boolean = false,
): Color =
    when {
        !enabled -> colors[OreColors.disabledText]
        selected && (style == OreButtonStyle.Outlined || style == OreButtonStyle.Ghost) ->
            colors[OreColors.onAccentContainer]
        selected -> colors[OreColors.onPrimary]
        style == OreButtonStyle.Primary || style == OreButtonStyle.InlinePrimary -> colors[OreColors.onPrimary]
        style == OreButtonStyle.Warning -> colors[OreColors.onWarning]
        style == OreButtonStyle.Secondary -> colors[OreColors.onSecondary]
        style == OreButtonStyle.InlineTonal -> colors[OreColors.text]
        style == OreButtonStyle.Destructive -> colors[OreColors.onDanger]
        style == OreButtonStyle.Ghost -> colors[OreColors.mutedText]
        else -> colors[OreColors.text]
    }

/**
 * Resolves the semantic 1dp hard text shadow color for hero CTA buttons (`Primary`, `Warning`, `Destructive`,
 * `InlinePrimary`).
 */
internal fun oreButtonTextShadowColor(
    colors: ColorValues,
    style: OreButtonStyle,
    enabled: Boolean,
    selected: Boolean = false,
): Color? {
    if (!enabled) return null
    val ink = oreButtonContentColor(colors, style, enabled = true, selected = selected)
    if (ink.luminance() <= 0.5f) return null
    return when {
        selected && style == OreButtonStyle.Secondary -> colors[OreColors.primaryEdge]
        style == OreButtonStyle.Primary || style == OreButtonStyle.InlinePrimary -> colors[OreColors.primaryEdge]
        style == OreButtonStyle.Warning -> colors[OreColors.warningEdge]
        style == OreButtonStyle.Destructive -> colors[OreColors.dangerEdge]
        else -> null
    }
}

/**
 * Resolves the AE2 vertical drop-shadow color for vector icons inside [dev.compixel.ui.ore.button.OreButton] and
 * [dev.compixel.ui.ore.button.OreIconButton]. Disabled buttons cast no shadow; light-theme dark ink gets a subtle
 * carved light etch; dark-surface light ink gets a `62%` deep shadow (or semantic ledge color on colored CTAs).
 */
internal fun oreButtonIconShadowColor(
    colors: ColorValues,
    style: OreButtonStyle,
    enabled: Boolean,
    selected: Boolean = false,
): Color {
    if (!enabled) return Color.Transparent
    val ink = oreButtonContentColor(colors, style, enabled = true, selected = selected)
    val effectiveStyle = if (selected && style == OreButtonStyle.Secondary) OreButtonStyle.Primary else style
    return when (effectiveStyle) {
        OreButtonStyle.Primary,
        OreButtonStyle.InlinePrimary ->
            if (ink.luminance() > 0.5f) colors[OreColors.primaryEdge] else Color.White.copy(alpha = 0.50f)
        OreButtonStyle.Warning ->
            if (ink.luminance() > 0.5f) colors[OreColors.warningEdge] else Color.White.copy(alpha = 0.50f)
        OreButtonStyle.Destructive ->
            if (ink.luminance() > 0.5f) colors[OreColors.dangerEdge] else Color.White.copy(alpha = 0.50f)
        else -> {
            val darkSurface = colors[OreColors.panel].luminance() < 0.35f
            if (darkSurface) {
                if (ink.luminance() < 0.08f) Color.White.copy(alpha = 0.38f) else Color(0xFF0A090E).copy(alpha = 0.62f)
            } else {
                if (ink.luminance() > 0.5f) Color(0xFF0A090E).copy(alpha = 0.62f) else Color.White.copy(alpha = 0.68f)
            }
        }
    }
}

/**
 * Shared button frame implementing OreUI v2 strict 90° top-down lighting, uniform 1dp face rim, and top-edge press
 * drop.
 */
internal fun Modifier.oreButtonFrame(
    colors: ColorValues,
    style: OreButtonStyle,
    enabled: Boolean,
    hovered: Boolean,
    pressed: Boolean,
    focused: Boolean = false,
    selected: Boolean = false,
    ledge: Dp = 2.dp,
): Modifier {
    val flatFocusColor = if (focused && enabled) colors[OreColors.focus] else null
    // Tactile raised buttons use crisp neutral white outer focus around their intact dark casing (OreUI style),
    // avoiding blue-on-blue / blue-on-red hue clashes on Primary, Accent, and Destructive keycaps.
    val keycapFocusColor = if (focused && enabled) Color.White else null
    if (!enabled) {
        return when (style) {
            OreButtonStyle.Ghost -> this
            OreButtonStyle.Outlined ->
                oreFlatFrame(
                    fill = Color.Transparent,
                    border = colors[OreColors.disabledEdge].copy(alpha = 0.70f),
                )
            OreButtonStyle.InlinePrimary,
            OreButtonStyle.InlineTonal -> {
                val fill = lerp(colors[OreColors.panel], colors[OreColors.secondary], 0.45f)
                oreInlineButtonFrame(
                    fill = fill,
                    rim = lerp(fill, colors[OreColors.highlight], 0.25f),
                    ledgeColor = lerp(fill, colors[OreColors.shadow], 0.55f),
                    border = lerp(colors[OreColors.frameEdge], colors[OreColors.panel], 0.42f),
                    depressed = false,
                    focusColor = null,
                )
            }
            else -> {
                val fill = lerp(colors[OreColors.panel], colors[OreColors.secondary], 0.45f)
                oreRaisedFrame(
                    fill = fill,
                    highlight = lerp(fill, colors[OreColors.highlight], 0.25f),
                    ledgeColor = lerp(fill, colors[OreColors.shadow], 0.55f),
                    outerEdge = lerp(colors[OreColors.frameEdge], colors[OreColors.panel], 0.42f),
                    bottomLedge = ledge,
                    depressed = false,
                    focusColor = null,
                )
            }
        }
    }

    val effectiveStyle = if (selected && style == OreButtonStyle.Secondary) OreButtonStyle.Primary else style

    return when (effectiveStyle) {
        OreButtonStyle.Ghost -> {
            val fill =
                when {
                    pressed -> colors[OreColors.canvas]
                    selected -> colors[OreColors.accentContainer]
                    hovered -> colors[OreColors.rowHover]
                    else -> Color.Transparent
                }
            val border = if (selected) colors[OreColors.accent] else null
            this.background(fill)
                .then(if (border != null) Modifier.oreOutline(border) else Modifier)
                .oreOutline(flatFocusColor)
        }
        OreButtonStyle.Outlined -> {
            val fill =
                when {
                    pressed -> colors[OreColors.pressed]
                    selected -> colors[OreColors.accentContainer]
                    hovered -> colors[OreColors.rowHover]
                    else -> Color.Transparent
                }
            val border =
                when {
                    flatFocusColor != null -> flatFocusColor
                    selected -> colors[OreColors.accent]
                    hovered -> colors[OreColors.highlight]
                    else -> colors[OreColors.border]
                }
            oreFlatFrame(fill = fill, border = border)
        }
        OreButtonStyle.InlineTonal ->
            oreInlineButtonFrame(
                fill =
                    when {
                        pressed -> colors[OreColors.pressed]
                        hovered -> colors[OreColors.inlineHover]
                        else -> colors[OreColors.inlineBg]
                    },
                rim = colors[OreColors.inlineRim],
                ledgeColor = colors[OreColors.inlineEdge],
                border = colors[OreColors.inlineBorder],
                depressed = pressed,
                focusColor = keycapFocusColor,
            )
        OreButtonStyle.InlinePrimary ->
            oreInlineButtonFrame(
                fill =
                    when {
                        pressed -> colors[OreColors.primaryPressed]
                        hovered -> colors[OreColors.primaryHover]
                        else -> colors[OreColors.primary]
                    },
                rim = colors[OreColors.primaryHighlight],
                ledgeColor = colors[OreColors.primaryEdge],
                border = colors[OreColors.frameEdge],
                depressed = pressed,
                focusColor = keycapFocusColor,
            )
        OreButtonStyle.Primary ->
            oreRaisedFrame(
                fill =
                    when {
                        pressed -> colors[OreColors.primaryPressed]
                        hovered -> colors[OreColors.primaryHover]
                        else -> colors[OreColors.primary]
                    },
                highlight = colors[OreColors.primaryHighlight],
                ledgeColor = colors[OreColors.primaryEdge],
                outerEdge = colors[OreColors.frameEdge],
                bottomLedge = ledge,
                depressed = pressed,
                focusColor = keycapFocusColor,
            )
        OreButtonStyle.Warning ->
            oreRaisedFrame(
                fill =
                    when {
                        pressed -> colors[OreColors.warningPressed]
                        hovered -> colors[OreColors.warningHover]
                        else -> colors[OreColors.warning]
                    },
                highlight = colors[OreColors.warningHighlight],
                ledgeColor = colors[OreColors.warningEdge],
                outerEdge = colors[OreColors.frameEdge],
                bottomLedge = ledge,
                depressed = pressed,
                focusColor = keycapFocusColor,
            )
        OreButtonStyle.Destructive ->
            oreRaisedFrame(
                fill =
                    when {
                        pressed -> colors[OreColors.dangerPressed]
                        hovered -> colors[OreColors.dangerHover]
                        else -> colors[OreColors.danger]
                    },
                highlight = colors[OreColors.dangerHighlight],
                ledgeColor = colors[OreColors.dangerEdge],
                outerEdge = colors[OreColors.frameEdge],
                bottomLedge = ledge,
                depressed = pressed,
                focusColor = keycapFocusColor,
            )
        OreButtonStyle.Secondary ->
            oreRaisedFrame(
                fill =
                    when {
                        pressed -> colors[OreColors.secondaryPressed]
                        hovered -> colors[OreColors.secondaryHover]
                        else -> colors[OreColors.secondary]
                    },
                highlight = colors[OreColors.secondaryHighlight],
                ledgeColor = colors[OreColors.secondaryEdge],
                outerEdge = colors[OreColors.frameEdge],
                bottomLedge = ledge,
                depressed = pressed,
                focusColor = keycapFocusColor,
            )
    }
}
