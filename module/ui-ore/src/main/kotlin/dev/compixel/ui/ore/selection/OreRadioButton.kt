package dev.compixel.ui.ore.selection

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import dev.compixel.platform.SoundSpec
import dev.compixel.ui.ore.display.OreText
import dev.compixel.ui.ore.internal.oreDisabled
import dev.compixel.ui.ore.internal.oreDisabledCasing
import dev.compixel.ui.ore.internal.orePointerCursor
import dev.compixel.ui.ore.internal.oreTrackPointerFocus
import dev.compixel.ui.ore.internal.rememberOreFocusState
import dev.compixel.ui.ore.theme.OreColors
import dev.compixel.ui.ore.theme.OreSounds
import dev.compixel.ui.ore.theme.OreTheme
import dev.compixel.ui.theme.LocalSoundPlayer
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt

/**
 * A controlled OreUI pixel-diamond radio button matching [OreCheckbox]'s tactile beveled polarity: unselected states
 * pair an [OreColors.frameEdge] outer diamond casing with a brighter uniform 1dp inner bevel rim and neutral gray face;
 * enabled selected states add a subtle primary-tinted outer hairline around the black casing, followed by a prominent
 * [OreColors.primaryHighlight] bevel, a crisp [OreColors.primary] ring, and a uniform [OreColors.onPrimary] center
 * diamond. Disabled states remain softly grayed out via `oreDisabled` without an outer accent hairline. Put related
 * choices in a `selectableGroup`.
 */
@Composable
fun OreRadioButton(
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    label: String? = null,
    sound: SoundSpec = OreTheme.sounds[OreSounds.toggle],
) {
    val interactions = remember { MutableInteractionSource() }
    val focusState = rememberOreFocusState(interactions)
    val hovered by interactions.collectIsHoveredAsState()
    val pressed by interactions.collectIsPressedAsState()
    val colors = OreTheme.colors
    val metrics = OreTheme.metrics
    val soundPlayer = LocalSoundPlayer.current

    Row(
        modifier.heightIn(min = 16.dp).oreTrackPointerFocus(focusState).orePointerCursor(enabled).selectable(
            selected,
            interactions,
            indication = null,
            enabled = enabled,
            role = Role.RadioButton,
        ) {
            if (!selected) {
                onClick()
                soundPlayer.play(sound)
            }
        },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        // Reserve 2dp around the diamond body for an independent 1dp focus diamond.
        Box(
            Modifier.size(metrics.radioSize + 4.dp).drawBehind {
                val darkScheme = colors[OreColors.panel].luminance() < 0.25f
                val panel = colors[OreColors.panel]
                val normalUncheckedFill = if (darkScheme) colors[OreColors.switchTrack] else colors[OreColors.secondary]
                val normalUncheckedRim =
                    if (darkScheme) colors[OreColors.trackEmptyLight] else colors[OreColors.secondaryHighlight]
                val face =
                    when {
                        !enabled && selected -> colors[OreColors.primary].oreDisabled(panel, 0.72f)
                        !enabled -> normalUncheckedFill.oreDisabled(panel, 0.55f)
                        selected && pressed -> colors[OreColors.primaryPressed]
                        selected && hovered -> colors[OreColors.primaryHover]
                        selected -> colors[OreColors.primary]
                        darkScheme && pressed -> colors[OreColors.pressed]
                        darkScheme && hovered -> lerp(colors[OreColors.switchTrack], Color.White, 0.12f)
                        darkScheme -> colors[OreColors.switchTrack]
                        pressed -> colors[OreColors.secondaryPressed]
                        hovered -> colors[OreColors.secondaryHover]
                        else -> colors[OreColors.secondary]
                    }
                val edge = if (enabled) colors[OreColors.frameEdge] else oreDisabledCasing(colors)
                val innerRim =
                    when {
                        !enabled && selected -> colors[OreColors.primaryHighlight].oreDisabled(panel, 0.68f)
                        !enabled -> normalUncheckedRim.oreDisabled(panel, 0.55f)
                        selected && pressed -> colors[OreColors.primary]
                        selected && hovered -> lerp(colors[OreColors.primaryHighlight], Color.White, 0.12f)
                        selected -> colors[OreColors.primaryHighlight]
                        darkScheme && pressed -> lerp(face, Color.White, 0.10f)
                        darkScheme && hovered -> lerp(colors[OreColors.trackEmptyLight], Color.White, 0.12f)
                        darkScheme -> colors[OreColors.trackEmptyLight]
                        else -> colors[OreColors.secondaryHighlight]
                    }
                val selectedOuterHalo =
                    if (selected && enabled) {
                        val tint =
                            when {
                                pressed -> colors[OreColors.primaryPressed]
                                hovered -> colors[OreColors.primaryHover]
                                else -> colors[OreColors.primary]
                            }
                        lerp(panel, tint, if (darkScheme) 0.50f else 0.45f)
                    } else null
                val upperInner = innerRim
                val lowerInner = innerRim

                val unit = size.minDimension / 17f
                val cx = size.width / 2f
                val cy = size.height / 2f
                fun span(radius: Float, y: Int): IntRange {
                    val half = radius - abs(y + .5f - cy)
                    if (half < 0f) return IntRange.EMPTY
                    return ceil(cx - half - .5f).toInt()..floor(cx + half - .5f).toInt()
                }
                fun strip(left: Int, right: Int, y: Int, color: Color) {
                    if (right >= left)
                        drawRect(color, Offset(left.toFloat(), y.toFloat()), Size((right - left + 1).toFloat(), 1f))
                }
                fun diamond(radius: Float, upper: Color, lower: Color = upper) {
                    for (y in 0 until size.height.roundToInt()) {
                        val row = span(radius, y)
                        if (!row.isEmpty()) strip(row.first, row.last, y, if (y + .5f > cy) lower else upper)
                    }
                }
                if (focusState.visible && enabled) {
                    for (y in 0 until size.height.roundToInt()) {
                        val outer = span(8.5f * unit, y)
                        val inner = span(7.5f * unit, y)
                        if (outer.isEmpty()) continue
                        if (inner.isEmpty()) strip(outer.first, outer.last, y, colors[OreColors.focus])
                        else {
                            strip(outer.first, inner.first - 1, y, colors[OreColors.focus])
                            strip(inner.last + 1, outer.last, y, colors[OreColors.focus])
                        }
                    }
                }
                if (selectedOuterHalo != null) diamond(7.0f * unit, selectedOuterHalo)
                diamond(6.5f * unit, edge)
                diamond(5.5f * unit, upperInner, lowerInner)
                diamond(if (selected) 4.15f * unit else 4.5f * unit, face)
                if (selected) {
                    diamond(
                        3.3f * unit,
                        if (enabled) colors[OreColors.onPrimary] else colors[OreColors.disabledText],
                    )
                }
            }
        )
        if (label != null)
            OreText(label, color = if (enabled) colors[OreColors.text] else colors[OreColors.disabledText])
    }
}
