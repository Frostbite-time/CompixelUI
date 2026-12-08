package dev.compixel.ui.ore.display

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.compixel.ui.ore.theme.OreColors
import dev.compixel.ui.ore.theme.OreTheme
import dev.compixel.ui.theme.ColorValues

/** Semantic color tone shared by badges, callouts, and progress indicators. */
enum class OreTone {
    Neutral,
    Accent,
    Primary,
    Warning,
    Danger,
}

internal data class OreToneColors(
    val container: Color,
    val border: Color,
    val content: Color,
    val solid: Color,
    val onSolid: Color,
)

internal fun oreToneColors(colors: ColorValues, tone: OreTone): OreToneColors =
    when (tone) {
        OreTone.Neutral ->
            OreToneColors(
                container = colors[OreColors.panel],
                border = colors[OreColors.border],
                content = colors[OreColors.mutedText],
                solid = colors[OreColors.panel],
                onSolid = colors[OreColors.mutedText],
            )
        OreTone.Accent ->
            OreToneColors(
                container = colors[OreColors.accentContainer],
                border = colors[OreColors.accent],
                content = colors[OreColors.onAccentContainer],
                solid = colors[OreColors.primary],
                onSolid = colors[OreColors.onPrimary],
            )
        OreTone.Primary ->
            OreToneColors(
                container = colors[OreColors.primaryContainer],
                border = colors[OreColors.primary],
                content = colors[OreColors.onPrimaryContainer],
                solid = colors[OreColors.primary],
                onSolid = colors[OreColors.onPrimary],
            )
        OreTone.Warning ->
            OreToneColors(
                container = colors[OreColors.warningContainer],
                border = colors[OreColors.warning],
                content = colors[OreColors.onWarningContainer],
                solid = colors[OreColors.warning],
                onSolid = colors[OreColors.onWarning],
            )
        OreTone.Danger ->
            OreToneColors(
                container = colors[OreColors.dangerContainer],
                border = colors[OreColors.danger],
                content = colors[OreColors.onDangerContainer],
                solid = colors[OreColors.danger],
                onSolid = Color.White,
            )
    }

/** Compact borderless OreUI v2 status badge (solid semantic fill, 0dp ledge, zero heavy border clutter). */
@Composable
fun OreBadge(
    text: String,
    modifier: Modifier = Modifier,
    tone: OreTone = OreTone.Neutral,
    leadingIcon: OreGlyph? = null,
) {
    val palette = oreToneColors(OreTheme.colors, tone)
    Row(
        modifier.background(palette.solid).padding(horizontal = 4.dp, vertical = 1.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        if (leadingIcon != null) OreIcon(leadingIcon, Modifier.size(6.dp), color = palette.onSolid)
        OreText(
            text,
            color = palette.onSolid,
            style = OreTheme.typography.caption,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
