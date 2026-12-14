package dev.compixel.ui.ore.selection

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.triStateToggleable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.dp
import dev.compixel.platform.SoundSpec
import dev.compixel.ui.ore.display.OreText
import dev.compixel.ui.ore.internal.drawBeveledFace
import dev.compixel.ui.ore.internal.oreDisabled
import dev.compixel.ui.ore.internal.oreDisabledCasing
import dev.compixel.ui.ore.internal.oreOutline
import dev.compixel.ui.ore.internal.orePointerCursor
import dev.compixel.ui.ore.internal.oreTrackPointerFocus
import dev.compixel.ui.ore.internal.rememberOreFocusState
import dev.compixel.ui.ore.theme.OreColors
import dev.compixel.ui.ore.theme.OreSounds
import dev.compixel.ui.ore.theme.OreTheme
import dev.compixel.ui.theme.LocalSoundPlayer
import kotlin.math.roundToInt

@Composable
fun OreCheckbox(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    label: String? = null,
    sound: SoundSpec = OreTheme.sounds[OreSounds.toggle],
) =
    OreCheckbox(
        if (checked) ToggleableState.On else ToggleableState.Off,
        { onCheckedChange(!checked) },
        modifier,
        enabled,
        label,
        sound,
    )

/** Indeterminate represents a mixed group. The caller chooses the next state on activation. */
@Composable
fun OreCheckbox(
    state: ToggleableState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    label: String? = null,
    sound: SoundSpec = OreTheme.sounds[OreSounds.toggle],
) {
    val checked = state != ToggleableState.Off
    val interactions = remember { MutableInteractionSource() }
    val focusState = rememberOreFocusState(interactions)
    val hovered by interactions.collectIsHoveredAsState()
    val pressed by interactions.collectIsPressedAsState()
    val checkPath = remember { Path() }
    val colors = OreTheme.colors
    val metrics = OreTheme.metrics
    val soundPlayer = LocalSoundPlayer.current

    val darkScheme = colors[OreColors.panel].luminance() < 0.25f
    val panel = colors[OreColors.panel]
    val edge = if (enabled) colors[OreColors.frameEdge] else oreDisabledCasing(colors)
    val normalUncheckedFill = if (darkScheme) colors[OreColors.switchTrack] else colors[OreColors.secondary]
    val normalUncheckedRim = if (darkScheme) colors[OreColors.trackEmptyLight] else colors[OreColors.secondaryHighlight]
    val fill =
        when {
            !enabled && checked -> colors[OreColors.primary].oreDisabled(panel, 0.72f)
            !enabled -> normalUncheckedFill.oreDisabled(panel, 0.55f)
            checked && pressed -> colors[OreColors.primaryPressed]
            checked && hovered -> colors[OreColors.primaryHover]
            checked -> colors[OreColors.primary]
            darkScheme && pressed -> colors[OreColors.pressed]
            darkScheme && hovered -> lerp(colors[OreColors.switchTrack], Color.White, 0.12f)
            darkScheme -> colors[OreColors.switchTrack]
            pressed -> colors[OreColors.secondaryPressed]
            hovered -> colors[OreColors.secondaryHover]
            else -> colors[OreColors.secondary]
        }
    val rim =
        when {
            !enabled && checked -> colors[OreColors.primaryHighlight].oreDisabled(panel, 0.68f)
            !enabled -> normalUncheckedRim.oreDisabled(panel, 0.55f)
            checked -> colors[OreColors.primaryHighlight]
            darkScheme && pressed -> lerp(fill, Color.White, 0.10f)
            darkScheme && hovered -> lerp(colors[OreColors.trackEmptyLight], Color.White, 0.12f)
            darkScheme -> colors[OreColors.trackEmptyLight]
            else -> colors[OreColors.secondaryHighlight]
        }
    val markColor = if (enabled) colors[OreColors.onPrimary] else colors[OreColors.disabledText].copy(alpha = 0.85f)

    Row(
        modifier.heightIn(min = 16.dp).oreTrackPointerFocus(focusState).orePointerCursor(enabled).triStateToggleable(
            state,
            interactions,
            indication = null,
            enabled = enabled,
            role = Role.Checkbox,
        ) {
            onClick()
            soundPlayer.play(sound)
        },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(
            Modifier.size(metrics.checkboxSize)
                .drawBehind {
                    val px = 1.dp.toPx().roundToInt().coerceAtLeast(1).toFloat()
                    drawRect(edge)
                    val iw = (size.width - 2 * px).coerceAtLeast(0f)
                    val ih = (size.height - 2 * px).coerceAtLeast(0f)
                    drawBeveledFace(px, px, iw, ih, px, fill, rim)

                    val cavityLeft = 2 * px
                    val cavityTop = 2 * px
                    val cavityW = (size.width - 4 * px).coerceAtLeast(0f)
                    val cavityH = (size.height - 4 * px).coerceAtLeast(0f)
                    if (cavityW <= 0f || cavityH <= 0f) return@drawBehind

                    when (state) {
                        ToggleableState.On -> {
                            val stroke = (px * 1.15f).coerceIn(1f, (cavityW * 0.22f).coerceAtLeast(1f))
                            checkPath.reset()
                            checkPath.moveTo(cavityLeft + cavityW * 0.20f, cavityTop + cavityH * 0.50f)
                            checkPath.lineTo(cavityLeft + cavityW * 0.40f, cavityTop + cavityH * 0.70f)
                            checkPath.lineTo(cavityLeft + cavityW * 0.80f, cavityTop + cavityH * 0.30f)
                            drawPath(
                                path = checkPath,
                                color = markColor,
                                style = Stroke(width = stroke, cap = StrokeCap.Square, join = StrokeJoin.Miter),
                            )
                        }
                        ToggleableState.Indeterminate -> {
                            val barW = (cavityW - 2 * px).coerceAtLeast(px)
                            val barH = px
                            val barX = cavityLeft + ((cavityW - barW) * 0.5f).roundToInt().toFloat()
                            val barY = cavityTop + ((cavityH - barH) * 0.5f).roundToInt().toFloat()
                            drawRect(markColor, Offset(barX, barY), Size(barW, barH))
                        }
                        ToggleableState.Off -> Unit
                    }
                }
                .oreOutline(if (focusState.visible && enabled) colors[OreColors.focus] else null)
        )
        if (label != null)
            OreText(label, color = if (enabled) colors[OreColors.text] else colors[OreColors.disabledText])
    }
}
