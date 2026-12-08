package dev.compixel.ui.ore.layout

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.compixel.ui.ore.button.OreButtonStyle
import dev.compixel.ui.ore.button.OreIconButton
import dev.compixel.ui.ore.display.OreGlyph
import dev.compixel.ui.ore.display.OreIcon
import dev.compixel.ui.ore.display.OreText
import dev.compixel.ui.ore.theme.OreColors
import dev.compixel.ui.ore.theme.OreTheme

enum class OreTitleBarStyle {
    /** AE2 / modern OreUI integrated header: title and actions sit seamlessly on the unified panel face. */
    Integrated,
    /** Subtle raised header band separated by a 1dp hairline divider. */
    Banded,
}

/**
 * Primary OreUI window/panel shell with AE2-inspired integrated titlebar, 1dp hairline separation, and a tactile 2dp
 * outer bottom ledge. When [showTitleBar] is false, the titlebar occupies no space.
 */
@Composable
fun OrePanel(
    title: String,
    modifier: Modifier = Modifier,
    onClose: (() -> Unit)? = null,
    closeLabel: String = "Close",
    leading: (@Composable RowScope.() -> Unit)? = null,
    actions: (@Composable RowScope.() -> Unit)? = null,
    footer: (@Composable RowScope.() -> Unit)? = null,
    contentPadding: PaddingValues? = null,
    showTitleBar: Boolean = true,
    showHeaderDivider: Boolean = true,
    titleBarStyle: OreTitleBarStyle = OreTitleBarStyle.Integrated,
    titleAlign: TextAlign = TextAlign.Start,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = OreTheme.colors
    val metrics = OreTheme.metrics
    val bodyPadding = contentPadding ?: PaddingValues(metrics.panelPadding)
    OreSurface(
        modifier = modifier,
        style = OreSurfaceStyle.Shell,
        bottomLedge = 2.dp,
    ) {
        Column(Modifier.fillMaxSize()) {
            if (showTitleBar) {
                val headerBg =
                    if (titleBarStyle == OreTitleBarStyle.Banded) colors[OreColors.raised] else Color.Transparent
                Row(
                    Modifier.fillMaxWidth()
                        .background(headerBg)
                        .heightIn(min = metrics.headerMinHeight)
                        .padding(horizontal = metrics.panelPadding, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(metrics.spacing),
                ) {
                    if (leading != null) leading()
                    OreText(
                        title,
                        Modifier.weight(1f),
                        style = OreTheme.typography.title,
                        textAlign = titleAlign,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (actions != null) actions()
                    if (onClose != null)
                        OreIconButton(closeLabel, onClose, style = OreButtonStyle.Ghost) { OreIcon(OreGlyph.Cross) }
                }
                if (showHeaderDivider) OreDivider()
            }
            Column(
                Modifier.weight(1f).fillMaxWidth().padding(bodyPadding),
                verticalArrangement = Arrangement.spacedBy(metrics.spacing),
                content = content,
            )
            if (footer != null) {
                OreDivider()
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = metrics.panelPadding, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(metrics.spacing),
                    content = footer,
                )
            }
        }
    }
}
