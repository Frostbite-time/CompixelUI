package dev.compixel.ui.ore.selection

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import dev.compixel.platform.SoundSpec
import dev.compixel.ui.ore.internal.drawBeveledFace
import dev.compixel.ui.ore.internal.drawKeycapBlock
import dev.compixel.ui.ore.internal.orePointerCursor
import dev.compixel.ui.ore.internal.oreTrackPointerFocus
import dev.compixel.ui.ore.internal.rememberOreFocusState
import dev.compixel.ui.ore.theme.OreColors
import dev.compixel.ui.ore.theme.OreSounds
import dev.compixel.ui.ore.theme.OreTheme
import dev.compixel.ui.theme.LocalSoundPlayer
import kotlin.math.roundToInt

/**
 * OreUI pixel-exact mechanical switch (28×15dp):
 * - Square raised keycap thumb (15×15dp) overhanging 2dp above a 13dp framed track.
 * - Complete 4-side 1dp inner rim around the exposed track half.
 * - Dead-centered integer-pixel state icons (`1×6` vertical bar for ON, `6×6` chamfered ring for OFF).
 */
@Composable
fun OreSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    sound: SoundSpec = OreTheme.sounds[OreSounds.toggle],
) {
    val interactions = remember { MutableInteractionSource() }
    val hovered by interactions.collectIsHoveredAsState()
    val pressed by interactions.collectIsPressedAsState()
    val focusState = rememberOreFocusState(interactions)
    val colors = OreTheme.colors
    val metrics = OreTheme.metrics
    val soundPlayer = LocalSoundPlayer.current
    val progress by
        animateFloatAsState(
            targetValue = if (checked) 1f else 0f,
            animationSpec = spring(dampingRatio = .82f, stiffness = Spring.StiffnessMediumLow),
            label = "OreSwitchThumbProgress",
        )

    Box(
        modifier
            .size(metrics.switchWidth, metrics.switchHeight)
            .oreTrackPointerFocus(focusState)
            .orePointerCursor(enabled)
            .toggleable(
                checked,
                interactions,
                indication = null,
                enabled = enabled,
                role = Role.Switch,
            ) {
                onCheckedChange(it)
                soundPlayer.play(sound)
            }
            .drawBehind {
                val px = 1.dp.toPx().roundToInt().coerceAtLeast(1).toFloat()
                val ledge = metrics.buttonLedge.toPx().roundToInt().coerceAtLeast(1).toFloat()
                // Disabled switch keeps a visibly darker outer casing so track, thumb, and rim never melt together.
                val edge =
                    if (enabled) colors[OreColors.frameEdge]
                    else lerp(colors[OreColors.frameEdge], colors[OreColors.panel], 0.42f)

                val thumbW = size.height.roundToInt().toFloat().coerceAtMost(size.width * 0.6f)
                val exposedSpan = (size.width - thumbW).coerceAtLeast(0f)
                val thumbX = (exposedSpan * progress).roundToInt().toFloat()

                // Track sits flush at bottom, 2dp shorter than the square raised thumb cap
                val trackTop = (2 * px).coerceAtMost((size.height - 6 * px).coerceAtLeast(0f))
                val trackH = (size.height - trackTop).coerceAtLeast(0f)
                val isOn = progress >= 0.5f
                val trackFill =
                    when {
                        !enabled && isOn -> lerp(colors[OreColors.panel], colors[OreColors.primary], 0.22f)
                        !enabled -> lerp(colors[OreColors.canvas], colors[OreColors.panel], 0.35f)
                        isOn -> colors[OreColors.primary]
                        else -> colors[OreColors.switchTrack]
                    }
                val trackRim =
                    when {
                        !enabled -> lerp(trackFill, colors[OreColors.border], 0.28f)
                        isOn -> colors[OreColors.primaryHighlight]
                        else -> colors[OreColors.trackEmptyLight]
                    }

                // Full framed track with uniform 1dp inner face rim (no extra vertical seam against the thumb)
                drawRect(edge, Offset(0f, trackTop), Size(size.width, trackH))
                val innerW = (size.width - 2 * px).coerceAtLeast(0f)
                val innerH = (trackH - 2 * px).coerceAtLeast(0f)
                if (innerW > 0f && innerH > 0f) {
                    drawBeveledFace(px, trackTop + px, innerW, innerH, px, trackFill, trackRim)
                }

                // Pixel-exact state icons centered strictly inside each exposed half's inner cavity:
                // Left cavity: [2*px, exposedSpan]; Right cavity: [thumbW, size.width - 2*px].
                val cavityTop = trackTop + 2 * px
                val cavityH = (trackH - 4 * px).coerceAtLeast(0f)
                val cavityW = (exposedSpan - 2 * px).coerceAtLeast(0f)
                if (cavityW >= 6 * px && cavityH >= 6 * px) {
                    val onInk =
                        if (enabled) colors[OreColors.onPrimary] else colors[OreColors.disabledText].copy(alpha = 0.80f)
                    val offInk =
                        if (enabled) colors[OreColors.switchOffGlyph]
                        else colors[OreColors.disabledText].copy(alpha = 0.80f)
                    val glyphY = (cavityTop + (cavityH - 6 * px) * 0.5f).roundToInt().toFloat()
                    if (thumbX >= exposedSpan * 0.6f) {
                        val ix = (2 * px + (cavityW - px) * 0.5f).roundToInt().toFloat()
                        drawRect(onInk, Offset(ix, glyphY), Size(px, 6 * px))
                    }
                    if (size.width - (thumbX + thumbW) >= exposedSpan * 0.6f) {
                        val ox = (thumbW + (cavityW - 6 * px) * 0.5f).roundToInt().toFloat()
                        drawRect(offInk, Offset(ox + px, glyphY), Size(4 * px, px))
                        drawRect(offInk, Offset(ox + px, glyphY + 5 * px), Size(4 * px, px))
                        drawRect(offInk, Offset(ox, glyphY + px), Size(px, 4 * px))
                        drawRect(offInk, Offset(ox + 5 * px, glyphY + px), Size(px, 4 * px))
                    }
                }

                // Flush overhanging keycap thumb (drops 1dp when pressed)
                val tFill =
                    when {
                        !enabled -> lerp(colors[OreColors.panel], colors[OreColors.thumbOn], 0.45f)
                        hovered -> colors[OreColors.thumbOnHover]
                        else -> colors[OreColors.thumbOn]
                    }
                val tRim =
                    if (enabled) colors[OreColors.thumbOnHighlight] else lerp(tFill, colors[OreColors.highlight], 0.25f)
                val tLedge =
                    if (enabled) colors[OreColors.thumbOnLedge] else lerp(tFill, colors[OreColors.shadow], 0.55f)
                val pressDrop = if (pressed && enabled) px else 0f

                drawKeycapBlock(
                    x = thumbX,
                    y = pressDrop,
                    width = thumbW,
                    height = (size.height - pressDrop).coerceAtLeast(0f),
                    px = px,
                    ledge = (ledge - pressDrop).coerceAtLeast(px),
                    outerEdge = if (focusState.visible && enabled) colors[OreColors.focus] else edge,
                    fill = tFill,
                    rim = tRim,
                    ledgeColor = tLedge,
                    depressed = false,
                )
            }
    )
}
