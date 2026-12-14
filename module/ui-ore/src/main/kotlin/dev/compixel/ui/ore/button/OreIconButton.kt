package dev.compixel.ui.ore.button

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected as semanticsSelected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.compixel.platform.SoundSpec
import dev.compixel.ui.ore.internal.oreButtonContentColor
import dev.compixel.ui.ore.internal.oreButtonFrame
import dev.compixel.ui.ore.internal.oreButtonIconShadowColor
import dev.compixel.ui.ore.internal.orePointerCursor
import dev.compixel.ui.ore.internal.oreTrackPointerFocus
import dev.compixel.ui.ore.internal.rememberOreFocusState
import dev.compixel.ui.ore.overlay.OreTooltip
import dev.compixel.ui.ore.overlay.OreTooltipMode
import dev.compixel.ui.ore.theme.LocalOreContentColor
import dev.compixel.ui.ore.theme.LocalOreIconShadowColor
import dev.compixel.ui.ore.theme.LocalOreIconSize
import dev.compixel.ui.ore.theme.OreSounds
import dev.compixel.ui.ore.theme.OreTheme
import dev.compixel.ui.theme.LocalSoundPlayer

/**
 * An icon-only action button hosting caller-provided [icon] content (such as `OreIcon(OreGlyph.Plus)`,
 * `OreIcon("mymod:icons/16/custom.svg")`, `OreIcon(painterResource(...))`, or custom Compose drawing).
 *
 * Propagates active foreground ink (`OreTheme.contentColor`), button-semantic drop shadow, and slot icon size (`12dp`
 * for Standard `18×20dp` buttons, `8dp` for Inline `13×14dp` buttons). [contentDescription] labels the action and
 * supplies its immediate tooltip.
 */
@Composable
fun OreIconButton(
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    style: OreButtonStyle = OreButtonStyle.Secondary,
    selected: Boolean = false,
    sound: SoundSpec = OreTheme.sounds[OreSounds.button],
    icon: @Composable () -> Unit,
) {
    OreTooltip(contentDescription, enabled = enabled, mode = OreTooltipMode.Immediate) {
        val interactions = remember { MutableInteractionSource() }
        val hovered by interactions.collectIsHoveredAsState()
        val pressed by interactions.collectIsPressedAsState()
        val focusState = rememberOreFocusState(interactions)
        val colors = OreTheme.colors
        val metrics = OreTheme.metrics
        val soundPlayer = LocalSoundPlayer.current
        val depressed = pressed && enabled
        val isInline = style == OreButtonStyle.InlinePrimary || style == OreButtonStyle.InlineTonal
        val hasLedge = style != OreButtonStyle.Outlined && style != OreButtonStyle.Ghost
        val ledge =
            when {
                !hasLedge -> 0.dp
                isInline -> 1.dp
                else -> metrics.buttonLedge
            }
        // Reserve +ledge height below the square keycap face so raised icon buttons share the exact total height AND
        // content-area height of OreButton (Standard: 18×20dp / 16×16dp content; Inline: 13×14dp / 11×11dp content
        // with an exact square 12×12dp visual front face).
        val baseSize =
            if (isInline) (metrics.inlineButtonHeight - ledge).coerceAtLeast(10.dp)
            else metrics.iconButtonSize.coerceAtLeast(18.dp)
        val boxWidth = baseSize
        val boxHeight = baseSize + ledge
        val contentColor = oreButtonContentColor(colors, style, enabled, selected)
        val iconShadowColor = oreButtonIconShadowColor(colors, style, enabled, selected)
        val iconSize = if (isInline) 8.dp else 12.dp
        Box(
            modifier
                .size(width = boxWidth, height = boxHeight)
                .semantics {
                    this.contentDescription = contentDescription
                    if (selected) semanticsSelected = true
                }
                .oreTrackPointerFocus(focusState)
                .oreButtonFrame(
                    colors = colors,
                    style = style,
                    enabled = enabled,
                    hovered = hovered,
                    pressed = depressed,
                    focused = focusState.visible,
                    selected = selected,
                    ledge = ledge,
                )
                .clickable(interactions, indication = null, enabled = enabled, role = Role.Button) {
                    onClick()
                    soundPlayer.play(sound)
                }
                .orePointerCursor(enabled)
                .padding(
                    start = 1.dp,
                    end = 1.dp,
                    top = if (depressed) 1.dp + ledge else 1.dp,
                    bottom = if (depressed) 1.dp else 1.dp + ledge,
                ),
            contentAlignment = Alignment.Center,
        ) {
            CompositionLocalProvider(
                LocalOreContentColor provides contentColor,
                LocalOreIconShadowColor provides iconShadowColor,
                LocalOreIconSize provides iconSize,
            ) {
                icon()
            }
        }
    }
}
