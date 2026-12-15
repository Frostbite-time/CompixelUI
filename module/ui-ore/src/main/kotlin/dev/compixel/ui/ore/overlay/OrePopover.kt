package dev.compixel.ui.ore.overlay

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import dev.compixel.platform.SoundSpec
import dev.compixel.ui.LocalOverlayVisibility
import dev.compixel.ui.ore.button.OreButtonStyle
import dev.compixel.ui.ore.button.OreIconButton
import dev.compixel.ui.ore.display.OreGlyph
import dev.compixel.ui.ore.display.OreIcon
import dev.compixel.ui.ore.display.OreText
import dev.compixel.ui.ore.theme.LocalOreColors
import dev.compixel.ui.ore.theme.LocalOreContentColor
import dev.compixel.ui.ore.theme.LocalOreTextStyle
import dev.compixel.ui.ore.theme.OreColors
import dev.compixel.ui.ore.theme.OreSounds
import dev.compixel.ui.ore.theme.OreTheme

private class PopoverPlacement {
    var above by mutableStateOf(false)
    var caretCenterX by mutableFloatStateOf(-1f)
}

private class PopoverPopupPosition(
    private val gapPx: Int,
    private val caretHeightPx: Int,
    private val shadowPadPx: Int,
    private val placement: PopoverPlacement,
) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ): IntOffset {
        val cardW = (popupContentSize.width - 2 * shadowPadPx).coerceAtLeast(0)
        val cardH = (popupContentSize.height - 2 * shadowPadPx).coerceAtLeast(0)
        val rawCardLeft = if (layoutDirection == LayoutDirection.Rtl) anchorBounds.right - cardW else anchorBounds.left
        val popupX =
            (rawCardLeft - shadowPadPx).coerceIn(0, (windowSize.width - popupContentSize.width).coerceAtLeast(0))
        val actualCardLeft = popupX + shadowPadPx

        val belowCardTop = anchorBounds.bottom + gapPx + caretHeightPx
        val aboveCardTop = anchorBounds.top - gapPx - caretHeightPx - cardH
        val placeAbove = belowCardTop + cardH > windowSize.height && aboveCardTop >= 0
        val desiredCardTop = if (placeAbove) aboveCardTop else belowCardTop
        val popupY =
            (desiredCardTop - shadowPadPx).coerceIn(0, (windowSize.height - popupContentSize.height).coerceAtLeast(0))

        placement.above = placeAbove
        placement.caretCenterX = (anchorBounds.center.x - actualCardLeft).toFloat()
        return IntOffset(popupX, popupY)
    }
}

/**
 * Controlled transient floating surface sharing [OreTooltip] and [OreMenu]'s lightweight flat overlay aesthetic (2 dp
 * rounding, 1 px hairline silhouette, single soft downward shadow, and optional pointing caret). Place inside the
 * anchor's `Box`. Dismisses on Escape or clicking outside while allowing arbitrary interactive controls inside (such as
 * filter forms, sliders, links, and action buttons).
 */
@Composable
fun OrePopover(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    caret: Boolean = true,
    maxWidth: Dp = 220.dp,
    maxHeight: Dp = 240.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    require(maxWidth > 0.dp && maxHeight > 0.dp)
    if (!expanded) return

    val placement = remember { PopoverPlacement() }
    val caretPath = remember { Path() }
    val caretEdgePath = remember { Path() }
    val density = LocalDensity.current
    val window = LocalWindowInfo.current
    val visibility = LocalOverlayVisibility.current?.animate()
    val shadowPad = if (caret) OreTooltipShadowPad else OreMenuShadowPad
    val caretWidth = 6.dp
    val caretHeight = if (caret) 3.dp else 0.dp
    val position =
        remember(density, placement, caret) {
            with(density) {
                PopoverPopupPosition(
                    gapPx = 2.dp.roundToPx(),
                    caretHeightPx = caretHeight.roundToPx(),
                    shadowPadPx = shadowPad.roundToPx(),
                    placement = placement,
                )
            }
        }

    Popup(
        popupPositionProvider = position,
        onDismissRequest = onDismissRequest,
        properties = PopupProperties(focusable = true, dismissOnBackPress = true, dismissOnClickOutside = true),
    ) {
        val available = with(density) { DpSize(window.containerSize.width.toDp(), window.containerSize.height.toDp()) }
        val colors = OreTheme.colors
        val overlay = resolveOreFloatingOverlayColors(colors)
        val contentColors = remember(colors, overlay) { resolveOreFloatingContentColors(colors, overlay) }
        val corner = OreFloatingCorner
        val shape = RoundedCornerShape(corner)
        val effectiveMaxW = minOf(maxWidth, (available.width - shadowPad * 2).coerceAtLeast(0.dp))
        val effectiveMaxH = minOf(maxHeight, (available.height - shadowPad * 2).coerceAtLeast(0.dp))

        CompositionLocalProvider(
            LocalOreColors provides contentColors,
            LocalOreContentColor provides contentColors[OreColors.text],
            LocalOreTextStyle provides OreTheme.typography.body,
        ) {
            Box(
                Modifier.padding(shadowPad)
                    .then(if (visibility == null) Modifier else Modifier.graphicsLayer { alpha = visibility.value })
            ) {
                Box(
                    modifier
                        .widthIn(max = effectiveMaxW)
                        .heightIn(max = effectiveMaxH)
                        .drawBehind {
                            val r = corner.toPx()
                            drawOreFloatingShadow(r, overlay.darkScheme)
                            drawRoundRect(color = overlay.fill, cornerRadius = CornerRadius(r, r))
                            drawOreFloatingHairline(overlay.hairline, r)
                            if (caret) {
                                drawOreFloatingCaret(
                                    caretPath = caretPath,
                                    caretEdgePath = caretEdgePath,
                                    overlay = overlay,
                                    cornerPx = r,
                                    caretWidthPx = caretWidth.toPx(),
                                    caretHeightPx = caretHeight.toPx(),
                                    above = placement.above,
                                    caretCenterX = placement.caretCenterX,
                                )
                            }
                        }
                        .clip(shape)
                        .onPreviewKeyEvent {
                            if (it.type == KeyEventType.KeyDown && it.key == Key.Escape) {
                                onDismissRequest()
                                true
                            } else false
                        }
                ) {
                    Column(
                        Modifier.width(IntrinsicSize.Max).verticalScroll(rememberScrollState()).padding(contentPadding),
                        verticalArrangement = Arrangement.spacedBy(OreTheme.metrics.spacing),
                        content = content,
                    )
                }
            }
        }
    }
}

/**
 * Click-toggled persistent info bubble built directly over [OrePopover]. Unlike hover-triggered [OreTooltip], a
 * toggletip stays open until the user clicks the trigger again, clicks outside, invokes `dismiss()`, or presses Escape,
 * making it ideal for help icons and interactive links or buttons inside explanatory tips.
 */
@Composable
fun OreToggletip(
    tip: @Composable ColumnScope.(dismiss: () -> Unit) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    maxWidth: Dp = 188.dp,
    trigger: @Composable (open: Boolean, toggle: () -> Unit) -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    val dismiss = { open = false }
    Box(modifier) {
        trigger(open && enabled) { if (enabled) open = !open }
        OrePopover(
            expanded = open && enabled,
            onDismissRequest = dismiss,
            caret = true,
            maxWidth = maxWidth,
            contentPadding = PaddingValues(horizontal = 7.dp, vertical = 5.dp),
        ) {
            CompositionLocalProvider(LocalOreTextStyle provides OreTheme.typography.label) { tip(dismiss) }
        }
    }
}

/**
 * Help-icon convenience for [OreToggletip]: renders a quiet ghost [OreIconButton] (defaulting to [OreGlyph.Help]) that
 * toggles the persistent tip bubble on click. Optionally supplies a short [hoverTooltip] shown only when hovering the
 * icon itself while the toggletip is closed.
 */
@Composable
fun OreToggletip(
    tip: @Composable ColumnScope.(dismiss: () -> Unit) -> Unit,
    modifier: Modifier = Modifier,
    icon: @Composable () -> Unit = { OreIcon(OreGlyph.Help) },
    contentDescription: String = "More information",
    hoverTooltip: String? = null,
    enabled: Boolean = true,
    maxWidth: Dp = 188.dp,
    sound: SoundSpec = OreTheme.sounds[OreSounds.button],
) {
    OreToggletip(tip = tip, modifier = modifier, enabled = enabled, maxWidth = maxWidth) { open, toggle ->
        val button: @Composable () -> Unit = {
            OreIconButton(
                contentDescription = contentDescription,
                onClick = toggle,
                enabled = enabled,
                style = OreButtonStyle.Ghost,
                selected = open,
                sound = sound,
                icon = icon,
            )
        }
        if (hoverTooltip != null && !open) {
            OreTooltip(hoverTooltip, enabled = enabled, mode = OreTooltipMode.Immediate, content = button)
        } else {
            button()
        }
    }
}

/** Text-only convenience for [OreToggletip] using the default help icon trigger. */
@Composable
fun OreToggletip(
    text: String,
    modifier: Modifier = Modifier,
    icon: @Composable () -> Unit = { OreIcon(OreGlyph.Help) },
    contentDescription: String = "More information",
    hoverTooltip: String? = null,
    enabled: Boolean = true,
    maxWidth: Dp = 188.dp,
    sound: SoundSpec = OreTheme.sounds[OreSounds.button],
) {
    OreToggletip(
        tip = { OreText(text, style = OreTheme.typography.caption) },
        modifier = modifier,
        icon = icon,
        contentDescription = contentDescription,
        hoverTooltip = hoverTooltip,
        enabled = enabled && text.isNotBlank(),
        maxWidth = maxWidth,
        sound = sound,
    )
}
