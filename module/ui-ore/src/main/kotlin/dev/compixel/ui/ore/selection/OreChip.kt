package dev.compixel.ui.ore.selection

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected as semanticsSelected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.compixel.platform.SoundSpec
import dev.compixel.ui.ore.display.OreGlyph
import dev.compixel.ui.ore.display.OreIcon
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

private val LocalInOreChipGroup = compositionLocalOf { false }

/**
 * Multi-select chip strip: a single borderless recessed well that joins child [OreChip] items with crisp 1px internal
 * vertical seams (matching [OreSegmentedButton] and [dev.compixel.ui.ore.input.OreIntField]).
 */
@Composable
fun OreChipGroup(
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    val colors = OreTheme.colors
    Row(
        modifier
            .height(IntrinsicSize.Min)
            .oreWellFrame(
                fill = colors[OreColors.canvas],
                shadow = colors[OreColors.shadow],
                bottomLip = colors[OreColors.wellLight],
                topShadowDepth = 1.dp,
            )
            .padding(top = 1.dp, bottom = 0.5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CompositionLocalProvider(LocalInOreChipGroup provides true) {
            content()
        }
    }
}

/**
 * Multi-select filter/toggle chip. Place inside [OreChipGroup] for a joined recessed strip with 1px internal seams, or
 * standalone where it renders its own recessed well. Checked items highlight calmly with [OreColors.rowSelected], a
 * bottom [OreColors.indicator] bar, and a crisp pixel mini-checkbox. Supply [onDismiss] to show a trailing dismiss
 * glyph.
 */
@Composable
fun OreChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: (@Composable () -> Unit)? = null,
    onDismiss: (() -> Unit)? = null,
    dismissLabel: String = "Remove",
    showCheckbox: Boolean = true,
    sound: SoundSpec = OreTheme.sounds[OreSounds.toggle],
) {
    val colors = OreTheme.colors
    val inGroup = LocalInOreChipGroup.current
    val soundPlayer = LocalSoundPlayer.current
    val interactions = remember { MutableInteractionSource() }
    val hovered by interactions.collectIsHoveredAsState()
    val pressed by interactions.collectIsPressedAsState()
    val focusState = rememberOreFocusState(interactions)
    var hasLeadingSeam by remember { mutableStateOf(false) }

    val fill =
        when {
            !enabled && selected -> colors[OreColors.rowSelected].copy(alpha = 0.55f)
            !enabled -> Color.Transparent
            selected -> colors[OreColors.rowSelected]
            pressed -> colors[OreColors.rowSelected]
            hovered -> colors[OreColors.rowHover]
            else -> Color.Transparent
        }
    val ink =
        when {
            !enabled -> colors[OreColors.disabledText]
            selected || hovered || pressed -> colors[OreColors.text]
            else -> colors[OreColors.mutedText]
        }
    val panel = colors[OreColors.panel]
    val barColor = if (enabled) colors[OreColors.indicator] else colors[OreColors.indicator].oreDisabled(panel, 0.68f)
    val seamColor = colors[OreColors.shadow]
    val minHeight = 13.dp

    val containerMod =
        if (inGroup) {
            modifier.fillMaxHeight().onPlaced { hasLeadingSeam = it.positionInParent().x > 0.5f }
        } else {
            modifier
                .oreWellFrame(
                    fill =
                        if (enabled) colors[OreColors.canvas] else colors[OreColors.canvas].oreDisabled(panel, 0.45f),
                    shadow =
                        if (enabled) colors[OreColors.shadow] else colors[OreColors.shadow].oreDisabled(panel, 0.45f),
                    bottomLip =
                        if (enabled) colors[OreColors.wellLight]
                        else colors[OreColors.wellLight].oreDisabled(panel, 0.55f),
                    topShadowDepth = 1.dp,
                )
                .padding(top = 1.dp, bottom = 0.5.dp)
        }

    Row(
        containerMod
            .oreTrackPointerFocus(focusState)
            .heightIn(min = minHeight)
            .drawBehind {
                val seamPx =
                    if (inGroup && hasLeadingSeam) (0.5.dp.toPx()).roundToInt().coerceAtLeast(1).toFloat() else 0f
                val contentW = (size.width - seamPx).coerceAtLeast(0f)
                if (fill.alpha > 0f && contentW > 0f) {
                    drawRect(fill, Offset(seamPx, 0f), Size(contentW, size.height))
                }
                if (selected && contentW > 0f) {
                    val barH = (1.5.dp.toPx()).roundToInt().coerceAtLeast(1).toFloat()
                    drawRect(barColor, Offset(seamPx, size.height - barH), Size(contentW, barH))
                }
                if (seamPx > 0f) {
                    drawRect(seamColor, Offset.Zero, Size(seamPx, size.height))
                }
            }
            .oreOutline(if (focusState.visible && enabled) colors[OreColors.focus] else null)
            .semantics { semanticsSelected = selected }
            .orePointerCursor(enabled)
            .clickable(interactions, indication = null, enabled = enabled, role = Role.Checkbox) {
                onClick()
                soundPlayer.play(sound)
            }
            .padding(start = 5.dp, end = if (onDismiss != null) 3.dp else 5.dp, top = 2.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        if (showCheckbox) {
            val boxFill =
                when {
                    !selected -> Color.Transparent
                    enabled -> colors[OreColors.indicator]
                    else -> colors[OreColors.indicator].oreDisabled(panel, 0.68f)
                }
            val boxBorder =
                when {
                    selected -> boxFill
                    !enabled -> colors[OreColors.disabledText].copy(alpha = 0.65f)
                    hovered -> colors[OreColors.mutedText]
                    else -> colors[OreColors.disabledText]
                }
            Box(
                Modifier.size(7.dp).drawBehind {
                    val stroke = (0.5.dp.toPx()).roundToInt().coerceAtLeast(1).toFloat()
                    if (boxFill.alpha > 0f) {
                        drawRect(boxFill)
                    } else {
                        drawRect(boxBorder, Offset.Zero, Size(size.width, stroke))
                        drawRect(boxBorder, Offset(0f, size.height - stroke), Size(size.width, stroke))
                        val sideH = (size.height - 2 * stroke).coerceAtLeast(0f)
                        if (sideH > 0f) {
                            drawRect(boxBorder, Offset(0f, stroke), Size(stroke, sideH))
                            drawRect(boxBorder, Offset(size.width - stroke, stroke), Size(stroke, sideH))
                        }
                    }
                },
                contentAlignment = Alignment.Center,
            ) {
                if (selected) {
                    OreIcon(
                        OreGlyph.Checkmark,
                        Modifier.size(5.dp),
                        color = if (enabled) colors[OreColors.onIndicator] else colors[OreColors.disabledText],
                    )
                }
            }
        }
        if (leadingIcon != null) {
            CompositionLocalProvider(
                LocalOreContentColor provides ink,
                LocalOreIconSize provides 7.dp,
            ) {
                leadingIcon()
            }
        }
        OreText(label, color = ink, style = OreTheme.typography.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (onDismiss != null) {
            Box(
                Modifier.size(10.dp)
                    .semantics { contentDescription = dismissLabel }
                    .orePointerCursor(enabled)
                    .clickable(indication = null, interactionSource = null, enabled = enabled, role = Role.Button) {
                        onDismiss()
                        soundPlayer.play(sound)
                    },
                contentAlignment = Alignment.Center,
            ) {
                OreIcon(OreGlyph.Cross, Modifier.size(6.dp), color = ink)
            }
        }
    }
}
