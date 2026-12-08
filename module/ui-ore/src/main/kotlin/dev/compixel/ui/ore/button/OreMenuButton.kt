package dev.compixel.ui.ore.button

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected as semanticsSelected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.compixel.platform.SoundSpec
import dev.compixel.ui.ore.display.OreGlyph
import dev.compixel.ui.ore.display.OreIcon
import dev.compixel.ui.ore.display.OreText
import dev.compixel.ui.ore.internal.drawBeveledFace
import dev.compixel.ui.ore.internal.oreButtonContentColor
import dev.compixel.ui.ore.internal.oreButtonIconShadowColor
import dev.compixel.ui.ore.internal.oreButtonTextShadowColor
import dev.compixel.ui.ore.internal.oreOutline
import dev.compixel.ui.ore.internal.oreTrackPointerFocus
import dev.compixel.ui.ore.internal.rememberOreFocusState
import dev.compixel.ui.ore.overlay.OreMenu
import dev.compixel.ui.ore.overlay.OreMenuItem
import dev.compixel.ui.ore.theme.LocalOreContentColor
import dev.compixel.ui.ore.theme.LocalOreIconShadowColor
import dev.compixel.ui.ore.theme.LocalOreIconSize
import dev.compixel.ui.ore.theme.LocalOreTextStyle
import dev.compixel.ui.ore.theme.OreColors
import dev.compixel.ui.ore.theme.OreSounds
import dev.compixel.ui.ore.theme.OreTheme
import dev.compixel.ui.theme.ColorValues
import dev.compixel.ui.theme.LocalSoundPlayer
import kotlin.math.roundToInt

/**
 * Standardized OreUI menu button combining an [OreButton] trigger with an anchored [OreMenu]. Internally tracks
 * expanded state, keeps the trigger visually selected with a flipped chevron while open, and plays theme sounds.
 */
@Composable
fun OreMenuButton(
    text: String,
    items: List<OreMenuItem>,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    style: OreButtonStyle = OreButtonStyle.Secondary,
    leadingIcon: (@Composable () -> Unit)? = null,
    sound: SoundSpec = OreTheme.sounds[OreSounds.button],
    menuSound: SoundSpec = OreTheme.sounds[OreSounds.menu],
) {
    var expanded by remember { mutableStateOf(false) }
    val active = enabled && items.isNotEmpty()
    Box(modifier) {
        OreButton(
            text = text,
            onClick = { expanded = !expanded },
            enabled = active,
            style = style,
            selected = expanded && active,
            leadingIcon = leadingIcon,
            trailingIcon = { OreIcon(if (expanded && active) OreGlyph.ChevronUp else OreGlyph.ChevronDown) },
            sound = sound,
        )
        OreMenu(
            expanded = expanded && active,
            onDismissRequest = { expanded = false },
            items = items,
            sound = menuSound,
        )
    }
}

/**
 * OreUI split / combo button joining a primary action trigger on the left with an attached [OreMenu] chevron trigger on
 * the right inside a single unified casing with a crisp 1 dp internal seam. Each half responds independently to hover,
 * press drop, and keyboard focus.
 */
@Composable
fun OreSplitButton(
    text: String,
    onClick: () -> Unit,
    items: List<OreMenuItem>,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    menuEnabled: Boolean = enabled,
    style: OreButtonStyle = OreButtonStyle.Primary,
    leadingIcon: (@Composable () -> Unit)? = null,
    menuDescription: String = "More actions",
    sound: SoundSpec = OreTheme.sounds[OreSounds.button],
    menuSound: SoundSpec = OreTheme.sounds[OreSounds.menu],
) {
    var expanded by remember { mutableStateOf(false) }
    val primaryInteractions = remember { MutableInteractionSource() }
    val primaryHovered by primaryInteractions.collectIsHoveredAsState()
    val primaryPressed by primaryInteractions.collectIsPressedAsState()
    val primaryFocus = rememberOreFocusState(primaryInteractions)

    val menuInteractions = remember { MutableInteractionSource() }
    val menuHovered by menuInteractions.collectIsHoveredAsState()
    val menuPressed by menuInteractions.collectIsPressedAsState()
    val menuFocus = rememberOreFocusState(menuInteractions)

    val colors = OreTheme.colors
    val metrics = OreTheme.metrics
    val soundPlayer = LocalSoundPlayer.current
    val menuActive = menuEnabled && items.isNotEmpty()

    val isInline = style == OreButtonStyle.InlinePrimary || style == OreButtonStyle.InlineTonal
    val hasLedge = style != OreButtonStyle.Outlined && style != OreButtonStyle.Ghost
    val ledge =
        when {
            !hasLedge -> 0.dp
            isInline -> 1.dp
            else -> metrics.buttonLedge
        }
    val minHeight = if (isInline) metrics.inlineButtonHeight else metrics.buttonMinHeight.coerceAtLeast(20.dp)
    val iconSize = if (isInline) 8.dp else 10.dp
    val baseTextStyle = if (isInline) OreTheme.typography.label else OreTheme.typography.body
    val shadowOffsetPx =
        with(LocalDensity.current) { (if (isInline) 0.5.dp else 1.dp).toPx().roundToInt().coerceAtLeast(1).toFloat() }
    val primaryTextShadow =
        oreButtonTextShadowColor(colors, style, enabled, selected = false)?.let {
            Shadow(it, Offset(shadowOffsetPx, shadowOffsetPx), blurRadius = 0f)
        }
    val primaryDepressed = primaryPressed && enabled
    val menuDepressed = menuPressed && menuActive

    Box(modifier) {
        Row(Modifier.height(IntrinsicSize.Min).defaultMinSize(minHeight = minHeight)) {
            val primaryInk = oreButtonContentColor(colors, style, enabled, selected = false)
            val primaryIconShadow = oreButtonIconShadowColor(colors, style, enabled, selected = false)
            CompositionLocalProvider(
                LocalOreContentColor provides primaryInk,
                LocalOreIconShadowColor provides primaryIconShadow,
                LocalOreIconSize provides iconSize,
                LocalOreTextStyle provides baseTextStyle.copy(shadow = primaryTextShadow),
            ) {
                Row(
                    Modifier.fillMaxHeight()
                        .defaultMinSize(minHeight = minHeight)
                        .oreTrackPointerFocus(primaryFocus)
                        .oreSplitSegmentFrame(
                            colors = colors,
                            style = style,
                            enabled = enabled,
                            hovered = primaryHovered,
                            pressed = primaryDepressed,
                            focused = primaryFocus.visible,
                            selected = false,
                            ledge = ledge,
                            drawStartEdge = true,
                            drawEndEdge = true,
                        )
                        .clickable(primaryInteractions, indication = null, enabled = enabled, role = Role.Button) {
                            onClick()
                            soundPlayer.play(sound)
                        }
                        .padding(
                            top = 1.dp + if (primaryDepressed) ledge else 0.dp,
                            bottom = 1.dp + if (primaryDepressed) 0.dp else ledge,
                        )
                        .padding(horizontal = if (isInline) 4.dp else metrics.buttonHorizontalPadding),
                    horizontalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (leadingIcon != null) leadingIcon()
                    OreText(text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }

            val menuSelected = expanded && menuActive
            val menuInk = oreButtonContentColor(colors, style, menuActive, selected = menuSelected)
            val menuIconShadow = oreButtonIconShadowColor(colors, style, menuActive, selected = menuSelected)
            CompositionLocalProvider(
                LocalOreContentColor provides menuInk,
                LocalOreIconShadowColor provides menuIconShadow,
            ) {
                Box(
                    Modifier.fillMaxHeight()
                        .width(if (isInline) 15.dp else 18.dp)
                        .semantics {
                            contentDescription = menuDescription
                            if (menuSelected) semanticsSelected = true
                        }
                        .oreTrackPointerFocus(menuFocus)
                        .oreSplitSegmentFrame(
                            colors = colors,
                            style = style,
                            enabled = menuActive,
                            hovered = menuHovered,
                            pressed = menuDepressed,
                            focused = menuFocus.visible,
                            selected = menuSelected,
                            ledge = ledge,
                            drawStartEdge = false,
                            drawEndEdge = true,
                        )
                        .clickable(menuInteractions, indication = null, enabled = menuActive, role = Role.Button) {
                            expanded = !expanded
                            soundPlayer.play(sound)
                        }
                        .padding(
                            top = 1.dp + if (menuDepressed) ledge else 0.dp,
                            bottom = 1.dp + if (menuDepressed) 0.dp else ledge,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    OreIcon(
                        if (menuSelected) OreGlyph.ChevronUp else OreGlyph.ChevronDown,
                        Modifier.size(if (isInline) 7.dp else 8.dp),
                    )
                }
            }
        }
        OreMenu(
            expanded = expanded && menuActive,
            onDismissRequest = { expanded = false },
            items = items,
            sound = menuSound,
        )
    }
}

private data class SplitColors(val fill: Color, val rim: Color, val ledge: Color, val outerEdge: Color)

private fun resolveSplitColors(
    colors: ColorValues,
    style: OreButtonStyle,
    enabled: Boolean,
    hovered: Boolean,
    pressed: Boolean,
    selected: Boolean,
): SplitColors {
    if (!enabled) {
        val fill = lerp(colors[OreColors.panel], colors[OreColors.secondary], 0.45f)
        return SplitColors(
            fill = if (style == OreButtonStyle.Outlined || style == OreButtonStyle.Ghost) Color.Transparent else fill,
            rim = lerp(fill, colors[OreColors.highlight], 0.25f),
            ledge = lerp(fill, colors[OreColors.shadow], 0.55f),
            outerEdge =
                if (style == OreButtonStyle.Outlined) colors[OreColors.disabledEdge].copy(alpha = 0.70f)
                else lerp(colors[OreColors.frameEdge], colors[OreColors.panel], 0.42f),
        )
    }
    val effective = if (selected && style == OreButtonStyle.Secondary) OreButtonStyle.Primary else style
    return when (effective) {
        OreButtonStyle.Primary,
        OreButtonStyle.InlinePrimary ->
            SplitColors(
                fill =
                    when {
                        pressed -> colors[OreColors.primaryPressed]
                        hovered -> colors[OreColors.primaryHover]
                        else -> colors[OreColors.primary]
                    },
                rim = colors[OreColors.primaryHighlight],
                ledge = colors[OreColors.primaryEdge],
                outerEdge = colors[OreColors.frameEdge],
            )
        OreButtonStyle.Warning ->
            SplitColors(
                fill =
                    when {
                        pressed -> colors[OreColors.warningPressed]
                        hovered -> colors[OreColors.warningHover]
                        else -> colors[OreColors.warning]
                    },
                rim = colors[OreColors.warningHighlight],
                ledge = colors[OreColors.warningEdge],
                outerEdge = colors[OreColors.frameEdge],
            )
        OreButtonStyle.Danger ->
            SplitColors(
                fill =
                    when {
                        pressed -> colors[OreColors.dangerPressed]
                        hovered -> colors[OreColors.dangerHover]
                        else -> colors[OreColors.danger]
                    },
                rim = colors[OreColors.dangerHighlight],
                ledge = colors[OreColors.dangerEdge],
                outerEdge = colors[OreColors.frameEdge],
            )
        OreButtonStyle.InlineTonal ->
            SplitColors(
                fill =
                    when {
                        pressed -> colors[OreColors.pressed]
                        hovered -> colors[OreColors.inlineHover]
                        else -> colors[OreColors.inlineBg]
                    },
                rim = colors[OreColors.inlineRim],
                ledge = colors[OreColors.inlineEdge],
                outerEdge = colors[OreColors.inlineBorder],
            )
        OreButtonStyle.Outlined ->
            SplitColors(
                fill =
                    when {
                        pressed -> colors[OreColors.pressed]
                        selected -> colors[OreColors.primaryContainer]
                        hovered -> colors[OreColors.rowHover]
                        else -> Color.Transparent
                    },
                rim = Color.Transparent,
                ledge = Color.Transparent,
                outerEdge =
                    when {
                        selected -> colors[OreColors.indicator]
                        hovered -> colors[OreColors.highlight]
                        else -> colors[OreColors.border]
                    },
            )
        OreButtonStyle.Ghost ->
            SplitColors(
                fill =
                    when {
                        pressed -> colors[OreColors.canvas]
                        selected -> colors[OreColors.primaryContainer]
                        hovered -> colors[OreColors.rowHover]
                        else -> Color.Transparent
                    },
                rim = Color.Transparent,
                ledge = Color.Transparent,
                outerEdge = if (selected) colors[OreColors.indicator] else colors[OreColors.border].copy(alpha = 0.55f),
            )
        OreButtonStyle.Secondary ->
            SplitColors(
                fill =
                    when {
                        pressed -> colors[OreColors.secondaryPressed]
                        hovered -> colors[OreColors.secondaryHover]
                        else -> colors[OreColors.secondary]
                    },
                rim = colors[OreColors.secondaryHighlight],
                ledge = colors[OreColors.secondaryEdge],
                outerEdge = colors[OreColors.frameEdge],
            )
    }
}

private fun Modifier.oreSplitSegmentFrame(
    colors: ColorValues,
    style: OreButtonStyle,
    enabled: Boolean,
    hovered: Boolean,
    pressed: Boolean,
    focused: Boolean,
    selected: Boolean,
    ledge: Dp,
    drawStartEdge: Boolean,
    drawEndEdge: Boolean,
): Modifier {
    val resolved = resolveSplitColors(colors, style, enabled, hovered, pressed, selected)
    val isFlat = style == OreButtonStyle.Outlined || style == OreButtonStyle.Ghost
    val focusColor =
        when {
            !focused || !enabled -> null
            isFlat -> colors[OreColors.focus]
            else -> colors[OreColors.buttonFocus]
        }
    return this.drawBehind {
            val px = 1.dp.toPx().roundToInt().coerceAtLeast(1).toFloat()
            val ledgePx = if (isFlat) 0f else ledge.toPx().roundToInt().coerceAtLeast(0).toFloat()
            val bodyTop = if (pressed && !isFlat) ledgePx else 0f
            val bodyH = (size.height - bodyTop).coerceAtLeast(0f)
            if (size.width <= 0f || bodyH <= 0f) return@drawBehind

            if (style == OreButtonStyle.Ghost) {
                if (resolved.fill.alpha > 0f) drawRect(resolved.fill, Offset.Zero, size)
                if (drawEndEdge && drawStartEdge && resolved.outerEdge.alpha > 0f) {
                    // Internal seam between left and right ghost halves
                    drawRect(
                        resolved.outerEdge,
                        Offset(size.width - px, px * 2),
                        Size(px, (size.height - px * 4).coerceAtLeast(0f)),
                    )
                }
                return@drawBehind
            }

            val left = if (drawStartEdge) px else 0f
            val right = if (drawEndEdge) px else 0f
            val iw = (size.width - left - right).coerceAtLeast(0f)
            val ih = (bodyH - 2 * px).coerceAtLeast(0f)

            // Outer casing (top, bottom, and requested sides so the shared seam stays strictly 1dp)
            drawRect(resolved.outerEdge, Offset(0f, bodyTop), Size(size.width, px))
            drawRect(resolved.outerEdge, Offset(0f, bodyTop + bodyH - px), Size(size.width, px))
            if (drawStartEdge) drawRect(resolved.outerEdge, Offset(0f, bodyTop + px), Size(px, ih))
            if (drawEndEdge) drawRect(resolved.outerEdge, Offset(size.width - px, bodyTop + px), Size(px, ih))

            if (iw <= 0f || ih <= 0f) return@drawBehind
            if (isFlat) {
                if (resolved.fill.alpha > 0f) drawRect(resolved.fill, Offset(left, bodyTop + px), Size(iw, ih))
            } else {
                val effLedge = if (pressed) 0f else ledgePx.coerceAtMost(ih)
                val faceH = (ih - effLedge).coerceAtLeast(0f)
                if (effLedge > 0f) {
                    drawRect(resolved.ledge, Offset(left, bodyTop + px + faceH), Size(iw, effLedge))
                }
                if (faceH > 0f) {
                    val effRim = if (pressed) lerp(resolved.fill, resolved.rim, 0.70f) else resolved.rim
                    drawBeveledFace(left, bodyTop + px, iw, faceH, px, resolved.fill, effRim)
                }
            }
        }
        .oreOutline(focusColor)
}
