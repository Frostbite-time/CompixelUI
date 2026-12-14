package dev.compixel.ui.ore.navigation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.compixel.platform.SoundSpec
import dev.compixel.ui.ore.display.OreGlyph
import dev.compixel.ui.ore.display.OreIcon
import dev.compixel.ui.ore.display.OreText
import dev.compixel.ui.ore.internal.oreOutline
import dev.compixel.ui.ore.internal.orePointerCursor
import dev.compixel.ui.ore.internal.oreTrackPointerFocus
import dev.compixel.ui.ore.internal.rememberOreFocusState
import dev.compixel.ui.ore.theme.LocalOreContentColor
import dev.compixel.ui.ore.theme.LocalOreIconSize
import dev.compixel.ui.ore.theme.OreColors
import dev.compixel.ui.ore.theme.OreSounds
import dev.compixel.ui.ore.theme.OreTheme
import dev.compixel.ui.theme.LocalSoundPlayer

/**
 * Pure text navigation link with zero button frame or padding bloat. Uses [OreColors.link] foreground, underlines on
 * hover (or persistently when [inline] is true for prose links), renders a crisp focus outline on keyboard navigation,
 * and plays [sound] when clicked.
 */
@Composable
fun OreLink(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    trailingIcon: (@Composable () -> Unit)? = null,
    style: TextStyle = OreTheme.typography.body,
    inline: Boolean = false,
    sound: SoundSpec = OreTheme.sounds[OreSounds.button],
) {
    val interactions = remember { MutableInteractionSource() }
    val hovered by interactions.collectIsHoveredAsState()
    val pressed by interactions.collectIsPressedAsState()
    val focusState = rememberOreFocusState(interactions)
    val colors = OreTheme.colors
    val soundPlayer = LocalSoundPlayer.current

    val ink =
        when {
            !enabled -> colors[OreColors.disabledText]
            pressed -> colors[OreColors.linkPressed]
            hovered -> colors[OreColors.linkHover]
            else -> colors[OreColors.link]
        }
    val underlined = enabled && (inline || hovered || focusState.visible)
    val effectiveStyle =
        if (underlined) style.copy(textDecoration = TextDecoration.Underline)
        else style.copy(textDecoration = TextDecoration.None)

    Row(
        modifier
            .oreTrackPointerFocus(focusState)
            .oreOutline(if (focusState.visible && enabled) colors[OreColors.focus] else null)
            .orePointerCursor(enabled)
            .clickable(interactions, indication = null, enabled = enabled, role = Role.Button) {
                onClick()
                soundPlayer.play(sound)
            }
            .padding(horizontal = 1.dp, vertical = 1.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        OreText(text, color = ink, style = effectiveStyle, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (trailingIcon != null) {
            CompositionLocalProvider(
                LocalOreContentColor provides ink,
                LocalOreIconSize provides 8.dp,
            ) {
                trailingIcon()
            }
        }
    }
}

/**
 * External URL convenience overload for [OreLink]: delegates directly to Compose's [LocalUriHandler], inheriting host
 * URI handling and any enclosing [dev.compixel.ui.ore.overlay.ProvideConfirmUriHandler] confirmation dialog.
 */
@Composable
fun OreLink(
    text: String,
    url: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    trailingIcon: (@Composable () -> Unit)? = { OreIcon(OreGlyph.Link) },
    style: TextStyle = OreTheme.typography.body,
    inline: Boolean = false,
    sound: SoundSpec = OreTheme.sounds[OreSounds.button],
) {
    val uriHandler = LocalUriHandler.current
    OreLink(
        text = text,
        onClick = { uriHandler.openUri(url) },
        modifier = modifier,
        enabled = enabled && url.isNotBlank(),
        trailingIcon = trailingIcon,
        style = style,
        inline = inline,
        sound = sound,
    )
}
