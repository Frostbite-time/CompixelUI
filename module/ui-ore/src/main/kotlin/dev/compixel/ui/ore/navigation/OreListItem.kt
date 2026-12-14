package dev.compixel.ui.ore.navigation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected as semanticsSelected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.compixel.platform.SoundSpec
import dev.compixel.ui.ore.display.OreText
import dev.compixel.ui.ore.internal.oreDisabled
import dev.compixel.ui.ore.internal.oreOutline
import dev.compixel.ui.ore.internal.orePointerCursor
import dev.compixel.ui.ore.internal.oreTrackPointerFocus
import dev.compixel.ui.ore.internal.rememberOreFocusState
import dev.compixel.ui.ore.theme.LocalOreContentColor
import dev.compixel.ui.ore.theme.OreColors
import dev.compixel.ui.ore.theme.OreSounds
import dev.compixel.ui.ore.theme.OreTheme
import dev.compixel.ui.theme.LocalSoundPlayer
import kotlin.math.roundToInt

/**
 * Borderless zebra list row (`Selected > Hovered > Zebra > Transparent`). Zero nested row borders: alternating rows
 * pass `striped = index % 2 == 1`, hovered rows brighten calmly with [OreColors.rowHover], and selected rows use
 * [OreColors.rowSelected] plus a crisp leading [OreColors.indicator] bar.
 *
 * Leave [onClick] as `null` for a read-only display row: text keeps normal contrast and [striped] zebra striping, while
 * row-level click, hover highlight, focus outline, and sound are disabled (controls inside [leading] or [trailing]
 * remain independently interactive).
 */
@Composable
fun OreListItem(
    headline: String,
    selected: Boolean = false,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    supportingText: String? = null,
    leading: (@Composable RowScope.() -> Unit)? = null,
    trailing: (@Composable RowScope.() -> Unit)? = null,
    striped: Boolean = false,
    sound: SoundSpec = OreTheme.sounds[OreSounds.item],
) {
    val colors = OreTheme.colors
    OreListItem(selected, onClick, modifier, enabled, striped = striped, sound = sound) {
        if (leading != null) leading()
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            OreText(headline, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (supportingText != null) {
                OreText(
                    supportingText,
                    style = OreTheme.typography.caption,
                    color = if (enabled) colors[OreColors.mutedText] else colors[OreColors.disabledText],
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (trailing != null) trailing()
    }
}

/**
 * Custom-content borderless zebra OreUI list row. Leave [onClick] as `null` for a read-only row without click/hover
 * chrome.
 */
@Composable
fun OreListItem(
    selected: Boolean = false,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    striped: Boolean = false,
    sound: SoundSpec = OreTheme.sounds[OreSounds.item],
    content: @Composable RowScope.() -> Unit,
) =
    OreListItem(
        selected = selected,
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        minimumHeight = OreTheme.metrics.listItemMinHeight,
        framed = true,
        striped = striped,
        leadingIndicator = selected,
        sound = sound,
        content = content,
    )

/**
 * Internal overload shared by lists, menus, and editors. [framed] controls standard vs compact padding; visual styling
 * is always borderless zebra (`Selected > Hovered > Zebra > Transparent`).
 */
@Composable
internal fun OreListItem(
    selected: Boolean,
    onClick: (() -> Unit)?,
    modifier: Modifier,
    enabled: Boolean,
    minimumHeight: Dp,
    framed: Boolean = false,
    striped: Boolean = false,
    leadingIndicator: Boolean = selected,
    sound: SoundSpec = OreTheme.sounds[OreSounds.item],
    content: @Composable RowScope.() -> Unit,
) {
    val interactive = onClick != null
    val interactions = remember { MutableInteractionSource() }
    val hovered by interactions.collectIsHoveredAsState()
    val focusState = rememberOreFocusState(interactions)
    val pressed by interactions.collectIsPressedAsState()
    val colors = OreTheme.colors
    val soundPlayer = LocalSoundPlayer.current

    val fill =
        when {
            !enabled && selected -> colors[OreColors.rowSelected].copy(alpha = 0.55f)
            !enabled -> if (striped) colors[OreColors.rowZebra] else Color.Transparent
            selected -> colors[OreColors.rowSelected]
            interactive && pressed -> colors[OreColors.rowSelected]
            interactive && hovered -> colors[OreColors.rowHover]
            striped -> colors[OreColors.rowZebra]
            else -> Color.Transparent
        }
    val indicatorColor =
        if (!leadingIndicator) null
        else if (!enabled) colors[OreColors.indicator].oreDisabled(colors[OreColors.panel], 0.68f)
        else colors[OreColors.indicator]

    val ink = if (!enabled) colors[OreColors.disabledText] else colors[OreColors.text]

    val rowModifier =
        modifier
            .heightIn(min = minimumHeight)
            .then(if (interactive) Modifier.oreTrackPointerFocus(focusState) else Modifier)
            .drawBehind {
                if (fill.alpha > 0f) drawRect(fill)
                if (indicatorColor != null) {
                    val barW = (1.5.dp.toPx()).roundToInt().coerceAtLeast(1).toFloat()
                    drawRect(indicatorColor, Offset.Zero, Size(barW, size.height))
                }
            }
            .then(
                if (interactive)
                    Modifier.oreOutline(if (focusState.visible && enabled) colors[OreColors.focus] else null)
                else Modifier
            )
            .then(if (interactive) Modifier.semantics { semanticsSelected = selected } else Modifier)
            .then(
                if (onClick != null) {
                    Modifier.orePointerCursor(enabled).clickable(
                        interactions,
                        indication = null,
                        enabled = enabled,
                        role = Role.Button,
                    ) {
                        onClick()
                        soundPlayer.play(sound)
                    }
                } else {
                    Modifier
                }
            )
            .padding(
                start = if (framed) 6.dp else 5.dp,
                end = if (framed) 6.dp else 5.dp,
                top = if (framed) 3.dp else 2.dp,
                bottom = if (framed) 3.dp else 2.dp,
            )

    CompositionLocalProvider(LocalOreContentColor provides ink) {
        Row(
            rowModifier,
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (framed) 5.dp else 4.dp),
            content = content,
        )
    }
}
