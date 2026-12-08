package dev.compixel.ui.ore.button

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected as semanticsSelected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.compixel.platform.SoundSpec
import dev.compixel.ui.ore.display.OreGlyph
import dev.compixel.ui.ore.display.OreIcon
import dev.compixel.ui.ore.display.OreText
import dev.compixel.ui.ore.internal.oreButtonContentColor
import dev.compixel.ui.ore.internal.oreButtonFrame
import dev.compixel.ui.ore.internal.oreButtonIconShadowColor
import dev.compixel.ui.ore.internal.oreButtonTextShadowColor
import dev.compixel.ui.ore.internal.oreTrackPointerFocus
import dev.compixel.ui.ore.internal.rememberOreFocusState
import dev.compixel.ui.ore.theme.LocalOreContentColor
import dev.compixel.ui.ore.theme.LocalOreIconShadowColor
import dev.compixel.ui.ore.theme.OreSounds
import dev.compixel.ui.ore.theme.OreTheme
import dev.compixel.ui.theme.LocalSoundPlayer
import kotlin.math.roundToInt

enum class OreButtonStyle {
    /** High-emphasis primary CTA (e.g. Apply, Confirm) with semantic 1dp hard text shadow. */
    Primary,
    /** Caution / attention-requiring action (e.g. Override, Reset) with crisp white ink and 1dp amber ledge shadow. */
    Warning,
    /** Subdued tactile secondary button with uniform 1dp face rim and zero text shadow. */
    Secondary,
    /** Compact primary CTA inside a selected list row (1dp shallow ledge). */
    InlinePrimary,
    /** Quiet tonal action inside a zebra list row (1px soft border + 1dp shallow ledge). */
    InlineTonal,
    /** Flat hairline-outlined secondary action (0dp bottom ledge). */
    Outlined,
    /** Borderless quiet action for toolbars, headers, and hover-revealed row icons (0dp bottom ledge). */
    Ghost,
    /** Destructive / irreversible action with semantic 1dp hard text shadow. */
    Destructive,
}

@Composable
fun OreButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    style: OreButtonStyle = OreButtonStyle.Secondary,
    selected: Boolean = false,
    leadingIcon: OreGlyph? = null,
    trailingIcon: OreGlyph? = null,
    sound: SoundSpec = OreTheme.sounds[OreSounds.button],
) {
    val isInline = style == OreButtonStyle.InlinePrimary || style == OreButtonStyle.InlineTonal
    val iconSize = if (isInline) 8.dp else 10.dp
    val baseTextStyle = if (isInline) OreTheme.typography.label else OreTheme.typography.body
    val colors = OreTheme.colors
    val shadowColor = oreButtonTextShadowColor(colors, style, enabled, selected)
    val shadowOffsetPx =
        with(LocalDensity.current) { (if (isInline) 0.5.dp else 1.dp).toPx().roundToInt().coerceAtLeast(1).toFloat() }
    val textShadow = shadowColor?.let { Shadow(it, Offset(shadowOffsetPx, shadowOffsetPx), blurRadius = 0f) }

    OreButton(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        style = style,
        selected = selected,
        sound = sound,
    ) {
        if (leadingIcon != null) OreIcon(leadingIcon, Modifier.size(iconSize))
        OreText(text, style = baseTextStyle, shadow = textShadow, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (trailingIcon != null) OreIcon(trailingIcon, Modifier.size(iconSize))
    }
}

@Composable
fun OreButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    style: OreButtonStyle = OreButtonStyle.Secondary,
    selected: Boolean = false,
    role: Role = Role.Button,
    contentPadding: PaddingValues? = null,
    sound: SoundSpec = OreTheme.sounds[OreSounds.button],
    content: @Composable RowScope.() -> Unit,
) {
    val interactions = remember { MutableInteractionSource() }
    val hovered by interactions.collectIsHoveredAsState()
    val pressed by interactions.collectIsPressedAsState()
    val focusState = rememberOreFocusState(interactions)
    val colors = OreTheme.colors
    val metrics = OreTheme.metrics
    val soundPlayer = LocalSoundPlayer.current

    val isInline = style == OreButtonStyle.InlinePrimary || style == OreButtonStyle.InlineTonal
    val hasLedge = style != OreButtonStyle.Outlined && style != OreButtonStyle.Ghost
    val ledge =
        when {
            !hasLedge -> 0.dp
            isInline -> 1.dp
            else -> metrics.buttonLedge
        }
    val minHeight = if (isInline) metrics.inlineButtonHeight else metrics.buttonMinHeight.coerceAtLeast(20.dp)
    val padding =
        contentPadding
            ?: PaddingValues(
                horizontal = if (isInline) 4.dp else metrics.buttonHorizontalPadding,
                vertical = 0.dp,
            )
    val ink = oreButtonContentColor(colors, style, enabled, selected)
    val iconShadowColor = oreButtonIconShadowColor(colors, style, enabled, selected)
    val depressed = pressed && enabled

    CompositionLocalProvider(
        LocalOreContentColor provides ink,
        LocalOreIconShadowColor provides iconShadowColor,
    ) {
        Row(
            modifier
                .defaultMinSize(minWidth = minHeight, minHeight = minHeight)
                .then(if (selected) Modifier.semantics { semanticsSelected = true } else Modifier)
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
                .clickable(interactionSource = interactions, indication = null, enabled = enabled, role = role) {
                    onClick()
                    soundPlayer.play(sound)
                }
                .padding(
                    top = 1.dp + if (depressed) ledge else 0.dp,
                    bottom = 1.dp + if (depressed) 0.dp else ledge,
                )
                .padding(padding),
            horizontalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
            content = content,
        )
    }
}
