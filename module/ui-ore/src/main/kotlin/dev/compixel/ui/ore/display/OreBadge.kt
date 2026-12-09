package dev.compixel.ui.ore.display

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.compixel.ui.ore.theme.LocalOreContentColor
import dev.compixel.ui.ore.theme.LocalOreIconSize
import dev.compixel.ui.ore.theme.OreColors
import dev.compixel.ui.ore.theme.OreTheme
import dev.compixel.ui.theme.ColorValues

/** Semantic color tone shared by badges, callouts, progress bars, and loading indicators. */
enum class OreTone {
    Neutral,
    Primary,
    Info,
    Success,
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
        OreTone.Neutral -> {
            val panel = colors[OreColors.panel]
            val dark = panel.luminance() < 0.25f
            val container = if (dark) lerp(panel, colors[OreColors.raised], 0.65f) else lerp(panel, Color.White, 0.34f)
            val border =
                if (dark) lerp(colors[OreColors.border], colors[OreColors.mutedText], 0.38f)
                else colors[OreColors.shadow]
            val content =
                if (dark) lerp(colors[OreColors.mutedText], colors[OreColors.text], 0.35f)
                else colors[OreColors.mutedText]
            val solid = if (dark) colors[OreColors.border] else colors[OreColors.shadow]
            val onSolid = if (solid.luminance() > 0.24f) colors[OreColors.text] else Color.White
            OreToneColors(
                container = container,
                border = border,
                content = content,
                solid = solid,
                onSolid = onSolid,
            )
        }
        OreTone.Primary ->
            OreToneColors(
                container = colors[OreColors.primaryContainer],
                border = colors[OreColors.primary],
                content = colors[OreColors.onPrimaryContainer],
                solid = colors[OreColors.primary],
                onSolid = colors[OreColors.onPrimary],
            )
        OreTone.Info ->
            OreToneColors(
                container = colors[OreColors.infoContainer],
                border = colors[OreColors.info],
                content = colors[OreColors.onInfoContainer],
                solid = colors[OreColors.info],
                onSolid = colors[OreColors.onInfo],
            )
        OreTone.Success ->
            OreToneColors(
                container = colors[OreColors.successContainer],
                border = colors[OreColors.success],
                content = colors[OreColors.onSuccessContainer],
                solid = colors[OreColors.success],
                onSolid = colors[OreColors.onSuccess],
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
                onSolid = colors[OreColors.onDanger],
            )
    }

/** Compact borderless OreUI v2 status badge (solid semantic fill, 0dp ledge, zero heavy border clutter). */
@Composable
fun OreBadge(
    text: String,
    modifier: Modifier = Modifier,
    tone: OreTone = OreTone.Neutral,
    leadingIcon: (@Composable () -> Unit)? = null,
) {
    val palette = oreToneColors(OreTheme.colors, tone)
    Row(
        modifier.background(palette.solid).padding(horizontal = 4.dp, vertical = 1.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        if (leadingIcon != null) {
            CompositionLocalProvider(
                LocalOreContentColor provides palette.onSolid,
                LocalOreIconSize provides 6.dp,
            ) {
                leadingIcon()
            }
        }
        OreText(
            text,
            color = palette.onSolid,
            style = OreTheme.typography.caption,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
