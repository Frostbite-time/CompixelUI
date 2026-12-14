package dev.compixel.ui.ore.layout

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.Role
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
import dev.compixel.ui.ore.theme.OreColors
import dev.compixel.ui.ore.theme.OreSounds
import dev.compixel.ui.ore.theme.OreTheme
import dev.compixel.ui.theme.LocalSoundPlayer

/** Placement of the disclosure chevron inside an [OreSection] header bar. */
enum class OreSectionChevronAlign {
    /** Trailing disclosure chevron (`ChevronUp` / `ChevronDown`) at the end of the header bar (default). */
    End,
    /**
     * Leading disclosure chevron (`ChevronDown` / `ChevronRight`) before the title, aligning body text under the title.
     */
    Start,
}

/**
 * Collapsible inspector / accordion section with a distinct tonal header band, hover/press feedback, keyboard
 * `:focus-visible` outline, a leading indicator bar while expanded, configurable disclosure chevron placement
 * ([chevronAlign]), and an optional bottom boundary divider ([showDivider]) for stacking multiple sections cleanly.
 */
@Composable
fun OreSection(
    title: String,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    trailing: (@Composable RowScope.() -> Unit)? = null,
    showDivider: Boolean = false,
    chevronAlign: OreSectionChevronAlign = OreSectionChevronAlign.End,
    sound: SoundSpec = OreTheme.sounds[OreSounds.section],
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = OreTheme.colors
    val metrics = OreTheme.metrics
    val soundPlayer = LocalSoundPlayer.current
    val isDark = colors[OreColors.panel].luminance() < 0.25f
    val leadingChevron = chevronAlign == OreSectionChevronAlign.Start

    val interactions = remember { MutableInteractionSource() }
    val hovered by interactions.collectIsHoveredAsState()
    val pressed by interactions.collectIsPressedAsState()
    val focusState = rememberOreFocusState(interactions)

    val headerBg =
        when {
            pressed -> if (isDark) Color.White.copy(alpha = 0.04f) else Color.Black.copy(alpha = 0.11f)
            hovered -> if (isDark) Color.White.copy(alpha = 0.13f) else Color.White.copy(alpha = 0.10f)
            expanded -> if (isDark) Color.White.copy(alpha = 0.09f) else Color.Black.copy(alpha = 0.09f)
            else -> if (isDark) Color.White.copy(alpha = 0.05f) else Color.Black.copy(alpha = 0.05f)
        }
    val leadingBarColor = if (expanded) colors[OreColors.indicator] else Color.Transparent

    Column(modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth()
                .heightIn(min = metrics.headerMinHeight)
                .drawBehind {
                    drawRect(headerBg)
                    if (leadingBarColor != Color.Transparent) {
                        val barWidth = 2.dp.toPx()
                        drawRect(leadingBarColor, Offset.Zero, Size(barWidth, size.height))
                    }
                }
                .oreTrackPointerFocus(focusState)
                .orePointerCursor()
                .clickable(interactions, indication = null, role = Role.Button) {
                    onExpandedChange(!expanded)
                    soundPlayer.play(sound)
                }
                .oreOutline(if (focusState.visible) colors[OreColors.focus] else null)
                .padding(horizontal = if (leadingChevron) 6.dp else 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (leadingChevron) 5.dp else 6.dp),
        ) {
            if (leadingChevron) {
                OreIcon(
                    if (expanded) OreGlyph.ChevronDown else OreGlyph.ChevronRight,
                    Modifier.size(8.dp),
                    color = colors[OreColors.mutedText],
                )
            }
            OreText(
                title,
                Modifier.weight(1f),
                color = colors[OreColors.text],
                style = OreTheme.typography.title,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (trailing != null) trailing()
            if (!leadingChevron) {
                OreIcon(
                    if (expanded) OreGlyph.ChevronUp else OreGlyph.ChevronDown,
                    Modifier.size(8.dp),
                    color = colors[OreColors.mutedText],
                )
            }
        }
        if (expanded) {
            Column(
                Modifier.fillMaxWidth()
                    .padding(
                        start = if (leadingChevron) 19.dp else 8.dp,
                        end = if (leadingChevron) 6.dp else 8.dp,
                        top = 5.dp,
                        bottom = 7.dp,
                    ),
                verticalArrangement = Arrangement.spacedBy(metrics.spacing),
                content = content,
            )
        }
        if (showDivider) OreDivider()
    }
}
