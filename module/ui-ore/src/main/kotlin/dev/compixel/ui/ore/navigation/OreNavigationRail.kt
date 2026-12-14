package dev.compixel.ui.ore.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectableGroup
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected as semanticsSelected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.compixel.platform.SoundSpec
import dev.compixel.ui.ore.internal.oreDisabled
import dev.compixel.ui.ore.internal.oreOutline
import dev.compixel.ui.ore.internal.orePointerCursor
import dev.compixel.ui.ore.internal.oreTrackPointerFocus
import dev.compixel.ui.ore.internal.rememberOreFocusState
import dev.compixel.ui.ore.layout.OreVerticalDivider
import dev.compixel.ui.ore.overlay.OreTooltip
import dev.compixel.ui.ore.overlay.OreTooltipMode
import dev.compixel.ui.ore.theme.LocalOreContentColor
import dev.compixel.ui.ore.theme.LocalOreIconShadowColor
import dev.compixel.ui.ore.theme.LocalOreIconSize
import dev.compixel.ui.ore.theme.OreColors
import dev.compixel.ui.ore.theme.OreSounds
import dev.compixel.ui.ore.theme.OreTheme
import dev.compixel.ui.theme.LocalSoundPlayer
import kotlin.math.roundToInt

/**
 * Vertical flat mode navigation rail for multi-view tool workspaces. Sits flush on the recessed [OreColors.canvas] well
 * with an etched trailing [OreVerticalDivider], sharing the same flat leading-bar visual language as
 * [OreTabStyle.Sidebar].
 */
@Composable
fun OreNavigationRail(
    modifier: Modifier = Modifier,
    width: Dp = 28.dp,
    showDivider: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = OreTheme.colors
    Row(modifier.fillMaxHeight()) {
        Column(
            Modifier.width(width)
                .fillMaxHeight()
                .background(colors[OreColors.canvas])
                .selectableGroup()
                .padding(vertical = 3.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
            content = content,
        )
        if (showDivider) OreVerticalDivider()
    }
}

/**
 * Flat icon entry inside an [OreNavigationRail]. Selected items highlight calmly with [OreColors.rowSelected] and a
 * crisp leading [OreColors.indicator] bar (unified with [OreTabStyle.Sidebar]).
 */
@Composable
fun OreNavigationRailItem(
    icon: @Composable () -> Unit,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    sound: SoundSpec = OreTheme.sounds[OreSounds.tab],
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
            selected || hovered || pressed -> colors[OreColors.text]
            else -> colors[OreColors.mutedText]
        }

    val panel = colors[OreColors.panel]
    val bg =
        when {
            !enabled && selected -> colors[OreColors.rowSelected].copy(alpha = 0.55f)
            !enabled -> Color.Transparent
            selected || pressed -> colors[OreColors.rowSelected]
            hovered -> colors[OreColors.rowHover]
            else -> Color.Transparent
        }
    val barColor = if (enabled) colors[OreColors.indicator] else colors[OreColors.indicator].oreDisabled(panel, 0.68f)

    OreTooltip(label, enabled = enabled, mode = OreTooltipMode.Immediate) {
        Box(
            modifier
                .fillMaxWidth()
                .height(22.dp)
                .oreTrackPointerFocus(focusState)
                .drawBehind {
                    if (bg.alpha > 0f) drawRect(bg)
                    if (selected) {
                        val bar = (1.5.dp.toPx()).roundToInt().coerceAtLeast(1).toFloat()
                        drawRect(barColor, Offset.Zero, Size(bar, size.height))
                    }
                }
                .oreOutline(if (focusState.visible && enabled) colors[OreColors.focus] else null)
                .semantics {
                    contentDescription = label
                    semanticsSelected = selected
                }
                .orePointerCursor(enabled)
                .clickable(interactions, indication = null, enabled = enabled, role = Role.Tab) {
                    onClick()
                    soundPlayer.play(sound)
                },
            contentAlignment = Alignment.Center,
        ) {
            CompositionLocalProvider(
                LocalOreContentColor provides ink,
                LocalOreIconShadowColor provides Color.Transparent,
                LocalOreIconSize provides 12.dp,
            ) {
                icon()
            }
        }
    }
}
