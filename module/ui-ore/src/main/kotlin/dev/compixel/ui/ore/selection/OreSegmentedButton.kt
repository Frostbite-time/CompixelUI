package dev.compixel.ui.ore.selection

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.compixel.platform.SoundSpec
import dev.compixel.ui.ore.display.OreText
import dev.compixel.ui.ore.internal.drawBeveledFace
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

/**
 * Single-select segmented control: a single borderless recessed well with crisp 1px internal vertical seams between
 * segments (unified with [dev.compixel.ui.ore.input.OreIntField]). The single selected choice fills solidly with
 * [OreColors.primary] and a uniform 1dp [OreColors.primaryHighlight] rim.
 */
@Composable
fun OreSegmentedButton(
    options: List<String>,
    selectedIndex: Int,
    onSelectionChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    optionEnabled: (Int) -> Boolean = { true },
    optionIcon: (@Composable (Int) -> Unit)? = null,
    sound: SoundSpec = OreTheme.sounds[OreSounds.toggle],
) {
    require(options.isNotEmpty() && selectedIndex in options.indices)
    val colors = OreTheme.colors
    val metrics = OreTheme.metrics
    val requesters = remember(options.size) { List(options.size) { FocusRequester() } }
    val soundPlayer = LocalSoundPlayer.current
    val segmentHeight = 13.dp

    val panel = colors[OreColors.panel]
    Row(
        modifier
            .height(IntrinsicSize.Min)
            .oreWellFrame(
                fill = if (enabled) colors[OreColors.canvas] else colors[OreColors.canvas].oreDisabled(panel, 0.45f),
                shadow = if (enabled) colors[OreColors.shadow] else colors[OreColors.shadow].oreDisabled(panel, 0.45f),
                bottomLip =
                    if (enabled) colors[OreColors.wellLight] else colors[OreColors.wellLight].oreDisabled(panel, 0.55f),
                topShadowDepth = 1.dp,
            )
            .padding(top = 1.dp, bottom = 0.5.dp)
            .selectableGroup(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        options.forEachIndexed { index, label ->
            val active = enabled && optionEnabled(index)
            val selected = index == selectedIndex
            val interactions = remember { MutableInteractionSource() }
            val hovered by interactions.collectIsHoveredAsState()
            val pressed by interactions.collectIsPressedAsState()
            val focusState = rememberOreFocusState(interactions)

            fun choose(next: Int, fromPointer: Boolean) {
                if (!fromPointer) focusState.pointerDriven = false
                requesters[next].requestFocus()
                if (next != selectedIndex) {
                    onSelectionChange(next)
                    soundPlayer.play(sound)
                }
            }

            val seamColor =
                if (enabled) colors[OreColors.shadow] else colors[OreColors.shadow].oreDisabled(panel, 0.45f)
            val fill =
                when {
                    !active && selected -> colors[OreColors.primary].oreDisabled(panel, 0.72f)
                    !active -> Color.Transparent
                    selected && pressed -> colors[OreColors.primaryPressed]
                    selected && hovered -> colors[OreColors.primaryHover]
                    selected -> colors[OreColors.primary]
                    pressed -> colors[OreColors.rowSelected]
                    hovered -> colors[OreColors.rowHover]
                    else -> Color.Transparent
                }
            val rim =
                when {
                    !selected -> Color.Transparent
                    active -> colors[OreColors.primaryHighlight]
                    else -> colors[OreColors.primaryHighlight].oreDisabled(panel, 0.68f)
                }
            val ink =
                when {
                    !active -> colors[OreColors.disabledText]
                    selected -> colors[OreColors.onPrimary]
                    hovered || pressed -> colors[OreColors.text]
                    else -> colors[OreColors.mutedText]
                }

            Row(
                Modifier.weight(1f)
                    .fillMaxHeight()
                    .heightIn(min = segmentHeight)
                    .oreTrackPointerFocus(focusState)
                    .focusRequester(requesters[index])
                    .onPreviewKeyEvent { event ->
                        if (!enabled || event.type != KeyEventType.KeyDown) false
                        else {
                            val candidates = options.indices.filter(optionEnabled)
                            val next =
                                when (event.key) {
                                    Key.DirectionLeft -> candidates.lastOrNull { it < index } ?: candidates.lastOrNull()
                                    Key.DirectionRight ->
                                        candidates.firstOrNull { it > index } ?: candidates.firstOrNull()
                                    Key.MoveHome -> candidates.firstOrNull()
                                    Key.MoveEnd -> candidates.lastOrNull()
                                    else -> null
                                }
                            if (next != null) {
                                choose(next, fromPointer = false)
                                true
                            } else false
                        }
                    }
                    .drawBehind {
                        val px = 1.dp.toPx().roundToInt().coerceAtLeast(1).toFloat()
                        val seamPx = (0.5.dp.toPx()).roundToInt().coerceAtLeast(1).toFloat()
                        if (selected) {
                            drawBeveledFace(0f, 0f, size.width, size.height, px, fill, rim)
                        } else {
                            if (fill.alpha > 0f) drawRect(fill)
                            if (index > 0) drawRect(seamColor, Offset.Zero, Size(seamPx, size.height))
                        }
                    }
                    .oreOutline(if (focusState.visible && active) colors[OreColors.focus] else null)
                    .orePointerCursor(active)
                    .selectable(selected, interactions, indication = null, enabled = active, role = Role.RadioButton) {
                        choose(index, fromPointer = focusState.pointerDriven)
                    }
                    .padding(horizontal = metrics.buttonHorizontalPadding, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterHorizontally),
            ) {
                if (optionIcon != null) {
                    CompositionLocalProvider(
                        LocalOreContentColor provides ink,
                        LocalOreIconSize provides 7.dp,
                    ) {
                        optionIcon(index)
                    }
                }
                OreText(
                    label,
                    color = ink,
                    style = OreTheme.typography.label,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
