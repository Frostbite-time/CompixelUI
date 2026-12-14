package dev.compixel.ui.ore.navigation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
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
import androidx.compose.ui.unit.dp
import dev.compixel.platform.SoundSpec
import dev.compixel.ui.ore.display.OreText
import dev.compixel.ui.ore.internal.oreDisabled
import dev.compixel.ui.ore.internal.oreOutline
import dev.compixel.ui.ore.internal.orePointerCursor
import dev.compixel.ui.ore.internal.oreTrackPointerFocus
import dev.compixel.ui.ore.internal.oreWellFrame
import dev.compixel.ui.ore.internal.rememberOreFocusState
import dev.compixel.ui.ore.theme.LocalOreContentColor
import dev.compixel.ui.ore.theme.LocalOreIconSize
import dev.compixel.ui.ore.theme.OreColors
import dev.compixel.ui.ore.theme.OreSounds
import dev.compixel.ui.ore.theme.OreTheme
import dev.compixel.ui.theme.LocalSoundPlayer
import kotlin.math.roundToInt

private val LocalInOreTabRow = compositionLocalOf { false }

enum class OreTabStyle {
    /**
     * Docked OreUI tab: framed active tab face ([OreColors.rowSelected]) with a 3-side tab outline and crisp 2dp bottom
     * [OreColors.indicator] indicator sitting on a continuous bottom tab baseline.
     */
    Underline,
    /** Calm, un-striped sidebar navigation row: [OreColors.rowSelected] + crisp leading [OreColors.indicator] bar. */
    Sidebar,
}

/** Recessed horizontal tab bar hosting docked [OreTab] entries along a continuous bottom baseline. */
@Composable
fun OreTabRow(
    modifier: Modifier = Modifier,
    showDivider: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) {
    val colors = OreTheme.colors
    Column(modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth()
                .oreWellFrame(
                    fill = colors[OreColors.canvas],
                    shadow = colors[OreColors.shadow],
                    bottomLip = if (showDivider) colors[OreColors.border] else Color.Transparent,
                    topShadowDepth = 1.dp,
                )
                .padding(start = 2.dp, end = 2.dp, top = 2.dp)
                .selectableGroup(),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            CompositionLocalProvider(LocalInOreTabRow provides true) {
                content()
            }
        }
    }
}

@Composable
fun OreTab(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    style: OreTabStyle = OreTabStyle.Underline,
    leadingIcon: (@Composable () -> Unit)? = null,
    sound: SoundSpec = OreTheme.sounds[OreSounds.tab],
) {
    val interactions = remember { MutableInteractionSource() }
    val hovered by interactions.collectIsHoveredAsState()
    val pressed by interactions.collectIsPressedAsState()
    val focusState = rememberOreFocusState(interactions)
    val inTabRow = LocalInOreTabRow.current
    val colors = OreTheme.colors
    val soundPlayer = LocalSoundPlayer.current

    val ink =
        when {
            !enabled -> colors[OreColors.disabledText]
            selected || hovered || pressed -> colors[OreColors.text]
            else -> colors[OreColors.mutedText]
        }

    val panel = colors[OreColors.panel]
    val chrome =
        when (style) {
            OreTabStyle.Underline -> {
                val bg =
                    when {
                        !enabled && selected -> colors[OreColors.rowSelected].copy(alpha = 0.55f)
                        !enabled -> if (inTabRow) Color.Transparent else colors[OreColors.canvas].copy(alpha = 0.45f)
                        selected -> colors[OreColors.rowSelected]
                        pressed -> colors[OreColors.rowSelected]
                        hovered -> colors[OreColors.rowHover]
                        inTabRow -> Color.Transparent
                        else -> colors[OreColors.canvas].copy(alpha = 0.65f)
                    }
                val tabEdge =
                    if (enabled) colors[OreColors.border] else colors[OreColors.border].oreDisabled(panel, 0.50f)
                val inactiveEdge = colors[OreColors.border].copy(alpha = 0.55f)
                val barColor =
                    if (enabled) colors[OreColors.indicator] else colors[OreColors.indicator].oreDisabled(panel, 0.68f)
                Modifier.drawBehind {
                    val px = 1.dp.toPx().roundToInt().coerceAtLeast(1).toFloat()
                    if (bg.alpha > 0f) drawRect(bg)
                    if (selected) {
                        // Physical 3-side tab frame (top + left + right) + crisp 2dp bottom accent underline
                        drawRect(tabEdge, Offset.Zero, Size(size.width, px))
                        val sideH = (size.height - px).coerceAtLeast(0f)
                        if (sideH > 0f) {
                            drawRect(tabEdge, Offset(0f, px), Size(px, sideH))
                            drawRect(tabEdge, Offset(size.width - px, px), Size(px, sideH))
                        }
                        val bar = (2.dp.toPx()).roundToInt().coerceAtLeast(1).toFloat()
                        drawRect(barColor, Offset(0f, size.height - bar), Size(size.width, bar))
                    } else {
                        if (!inTabRow) {
                            drawRect(inactiveEdge, Offset.Zero, Size(size.width, px))
                            val sideH = (size.height - 2 * px).coerceAtLeast(0f)
                            if (sideH > 0f) {
                                drawRect(inactiveEdge, Offset(0f, px), Size(px, sideH))
                                drawRect(inactiveEdge, Offset(size.width - px, px), Size(px, sideH))
                            }
                        }
                        // Continuous bottom baseline connecting inactive tabs into one tab strip
                        drawRect(tabEdge, Offset(0f, size.height - px), Size(size.width, px))
                    }
                }
            }
            OreTabStyle.Sidebar -> {
                val bg =
                    when {
                        !enabled && selected -> colors[OreColors.rowSelected].copy(alpha = 0.55f)
                        !enabled -> Color.Transparent
                        selected -> colors[OreColors.rowSelected]
                        pressed -> colors[OreColors.rowSelected]
                        hovered -> colors[OreColors.rowHover]
                        else -> Color.Transparent
                    }
                val barColor =
                    if (enabled) colors[OreColors.indicator] else colors[OreColors.indicator].oreDisabled(panel, 0.68f)
                Modifier.drawBehind {
                    if (bg.alpha > 0f) drawRect(bg)
                    if (selected) {
                        val bar = (1.5.dp.toPx()).roundToInt().coerceAtLeast(1).toFloat()
                        drawRect(barColor, Offset.Zero, Size(bar, size.height))
                    }
                }
            }
        }

    CompositionLocalProvider(LocalOreContentColor provides ink) {
        Row(
            modifier
                .heightIn(min = if (style == OreTabStyle.Sidebar) 15.dp else 16.dp)
                .oreTrackPointerFocus(focusState)
                .then(chrome)
                .oreOutline(if (focusState.visible && enabled) colors[OreColors.focus] else null)
                .semantics { semanticsSelected = selected }
                .orePointerCursor(enabled)
                .clickable(interactions, indication = null, enabled = enabled, role = Role.Tab) {
                    onClick()
                    soundPlayer.play(sound)
                }
                .padding(
                    horizontal = 7.dp,
                    vertical = if (style == OreTabStyle.Underline) 3.5.dp else 3.dp,
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement =
                if (style == OreTabStyle.Sidebar) Arrangement.spacedBy(4.dp, Alignment.Start)
                else Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
        ) {
            if (leadingIcon != null) {
                CompositionLocalProvider(LocalOreIconSize provides 7.dp) {
                    leadingIcon()
                }
            }
            OreText(
                text,
                color = ink,
                style = OreTheme.typography.label,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
