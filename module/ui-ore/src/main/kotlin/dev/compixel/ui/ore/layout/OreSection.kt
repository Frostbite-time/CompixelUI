package dev.compixel.ui.ore.layout

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.compixel.platform.SoundSpec
import dev.compixel.ui.ore.display.OreGlyph
import dev.compixel.ui.ore.display.OreIcon
import dev.compixel.ui.ore.display.OreText
import dev.compixel.ui.ore.theme.OreColors
import dev.compixel.ui.ore.theme.OreSounds
import dev.compixel.ui.ore.theme.OreTheme
import dev.compixel.ui.theme.LocalSoundPlayer

/**
 * Titled section for inspectors, sidebars, and settings pages. Supply [onExpandedChange] to make the header
 * collapsible.
 */
@Composable
fun OreSection(
    title: String,
    modifier: Modifier = Modifier,
    expanded: Boolean = true,
    onExpandedChange: ((Boolean) -> Unit)? = null,
    trailing: (@Composable RowScope.() -> Unit)? = null,
    showDivider: Boolean = false,
    sound: SoundSpec = OreTheme.sounds[OreSounds.section],
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = OreTheme.colors
    val metrics = OreTheme.metrics
    val soundPlayer = LocalSoundPlayer.current
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(metrics.spacingTight)) {
        Row(
            Modifier.fillMaxWidth()
                .then(
                    if (onExpandedChange != null)
                        Modifier.clickable(indication = null, interactionSource = null) {
                            onExpandedChange(!expanded)
                            soundPlayer.play(sound)
                        }
                    else Modifier
                )
                .padding(vertical = 1.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (onExpandedChange != null) {
                OreIcon(
                    if (expanded) OreGlyph.ChevronDown else OreGlyph.ChevronRight,
                    Modifier.size(7.dp),
                    color = colors[OreColors.mutedText],
                )
            }
            OreText(
                title,
                Modifier.weight(1f),
                color = colors[OreColors.mutedText],
                style = OreTheme.typography.label,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (trailing != null) trailing()
        }
        if (showDivider) OreDivider()
        if (expanded) {
            Column(
                Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(metrics.spacingTight),
                content = content,
            )
        }
    }
}
