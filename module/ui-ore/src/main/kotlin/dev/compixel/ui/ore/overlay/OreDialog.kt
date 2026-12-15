package dev.compixel.ui.ore.overlay

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import dev.compixel.ui.LocalOverlayVisibility
import dev.compixel.ui.ore.button.OreButtonStyle
import dev.compixel.ui.ore.button.OreIconButton
import dev.compixel.ui.ore.display.OreGlyph
import dev.compixel.ui.ore.display.OreIcon
import dev.compixel.ui.ore.display.OreText
import dev.compixel.ui.ore.layout.OreDivider
import dev.compixel.ui.ore.layout.OreSurface
import dev.compixel.ui.ore.layout.OreSurfaceStyle
import dev.compixel.ui.ore.theme.OreColors
import dev.compixel.ui.ore.theme.OreTheme

/**
 * Modal OreUI dialog using the unified [OreSurfaceStyle.Shell] with an integrated header, 1dp hairline dividers, and a
 * clean horizontal right-aligned action bar.
 */
@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
@Composable
fun OreDialog(
    title: String,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    closeLabel: String = "Close",
    buttons: @Composable RowScope.() -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val visibility = LocalOverlayVisibility.current?.animate()
    val shown = visibility?.value ?: 1f
    val colors = OreTheme.colors
    val metrics = OreTheme.metrics
    val scrim = colors[OreColors.scrim]

    Dialog(
        onDismissRequest,
        properties =
            DialogProperties(
                usePlatformDefaultWidth = false,
                animateTransition = false,
                scrimColor = scrim.copy(alpha = scrim.alpha * shown),
            ),
    ) {
        OreOverlayBack(onDismissRequest)
        OreSurface(
            modifier =
                modifier
                    .widthIn(max = 240.dp)
                    .fillMaxWidth()
                    .then(if (visibility == null) Modifier else Modifier.graphicsLayer { alpha = visibility.value }),
            style = OreSurfaceStyle.Shell,
            bottomLedge = 2.dp,
        ) {
            Column(Modifier.fillMaxWidth()) {
                Row(
                    Modifier.fillMaxWidth()
                        .heightIn(min = metrics.headerMinHeight)
                        .padding(horizontal = metrics.panelPadding, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(metrics.spacing),
                ) {
                    OreText(
                        title,
                        Modifier.weight(1f),
                        style = OreTheme.typography.title,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    OreIconButton(closeLabel, onDismissRequest, style = OreButtonStyle.Ghost) {
                        OreIcon(OreGlyph.Cross)
                    }
                }
                OreDivider()
                Column(
                    Modifier.fillMaxWidth().padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(metrics.spacing),
                    content = content,
                )
                OreDivider()
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = metrics.panelPadding, vertical = 5.dp),
                    horizontalArrangement = Arrangement.spacedBy(metrics.spacing, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically,
                    content = buttons,
                )
            }
        }
    }
}
