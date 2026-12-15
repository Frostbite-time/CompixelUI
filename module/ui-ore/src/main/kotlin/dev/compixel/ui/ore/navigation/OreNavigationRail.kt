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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected as semanticsSelected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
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

/** Flat uses a full-height leading bar. Docked joins the selected tab to the adjoining panel. */
enum class OreNavigationRailStyle {
    Flat,
    Docked,
}

// null = Flat; Unspecified = Docked without a divider.
private val LocalDockedSeam = staticCompositionLocalOf<Color?> { null }

/** Flat navigation rail. The original overload keeps existing consumers and their layout unchanged. */
@Composable
fun OreNavigationRail(
    modifier: Modifier = Modifier,
    width: Dp = 28.dp,
    showDivider: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) = OreNavigationRail(OreNavigationRailStyle.Flat, modifier, width, showDivider, content)

/**
 * [width] excludes the optional 1dp divider. In Docked mode the divider sits behind the entries: a selected entry turns
 * it along its top and bottom, leaving the content side open. Keep at least 1dp between entries in custom nested
 * columns. Place the rail against an [OreColors.panel] surface without another divider or gap.
 */
@Composable
fun OreNavigationRail(
    style: OreNavigationRailStyle,
    modifier: Modifier = Modifier,
    width: Dp = 28.dp,
    showDivider: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = OreTheme.colors
    val docked = style == OreNavigationRailStyle.Docked
    val seam = if (showDivider && docked) 1.dp else 0.dp
    val seamColor =
        if (docked && showDivider) {
            // One neutral stroke for both the spine and the two returns, independent of the accent.
            val mix = if (colors[OreColors.panel].luminance() < 0.25f) 0.07f else 0.20f
            lerp(colors[OreColors.border], colors[OreColors.text], mix)
        } else Color.Unspecified
    CompositionLocalProvider(LocalDockedSeam provides if (docked) seamColor else null) {
        Row(modifier.fillMaxHeight()) {
            // The returns occupy the gaps. Clipping drops the first/last return at a flush outer edge,
            // including a pinned entry, without tracking layout coordinates or scroll state.
            val bounds = if (docked && showDivider) Modifier.clipToBounds() else Modifier
            Box(bounds.width(width + seam).fillMaxHeight().background(colors[OreColors.canvas])) {
                if (seamColor.isSpecified) {
                    Box(Modifier.align(Alignment.CenterEnd).fillMaxHeight().width(seam).background(seamColor))
                }
                Column(
                    Modifier.fillMaxSize().selectableGroup().padding(vertical = if (docked) 0.dp else 3.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(if (docked) 1.dp else 2.dp),
                    content = content,
                )
            }
            if (showDivider && !docked) OreVerticalDivider()
        }
    }
}

/** Icon entry using its parent rail's presentation, or Flat when used standalone. */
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

    val dockedSeam = LocalDockedSeam.current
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
                    if (dockedSeam != null) {
                        // Only a selected row bridges the seam; hover never opens it.
                        val px = 1.dp.roundToPx().toFloat().coerceAtMost(size.width)
                        if (selected) {
                            drawRect(panel)
                            if (dockedSeam.isSpecified) {
                                val edge = Size(size.width, px)
                                drawRect(dockedSeam, Offset(0f, -px), edge)
                                drawRect(dockedSeam, Offset(0f, size.height), edge)
                            }
                        } else if (bg.alpha > 0f) {
                            val seam = if (dockedSeam.isSpecified) px else 0f
                            val rtl = layoutDirection == LayoutDirection.Rtl
                            drawRect(bg, Offset(if (rtl) seam else 0f, 0f), Size(size.width - seam, size.height))
                        }
                        return@drawBehind
                    }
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
