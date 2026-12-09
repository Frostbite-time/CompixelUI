package dev.compixel.demo.preview

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.compixel.ui.ore.display.OreBadge
import dev.compixel.ui.ore.display.OreText
import dev.compixel.ui.ore.display.OreTone
import dev.compixel.ui.ore.layout.OreDivider
import dev.compixel.ui.ore.scroll.OreScrollbar
import dev.compixel.ui.ore.theme.OreColors
import dev.compixel.ui.ore.theme.OreTheme

/** Shared page header used across every component showcase page for uniform rhythm and typography. */
@Composable
internal fun ShowcasePageHeader(
    title: String,
    subtitle: String,
    apiTag: String? = null,
    trailing: (@Composable RowScope.() -> Unit)? = null,
) {
    val colors = OreTheme.colors
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            OreText(
                title,
                style = OreTheme.typography.headline,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (apiTag != null) OreBadge(apiTag, tone = OreTone.Neutral)
            Spacer(Modifier.weight(1f))
            if (trailing != null) trailing()
        }
        OreText(
            subtitle,
            style = OreTheme.typography.caption,
            color = colors[OreColors.mutedText],
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        OreDivider(Modifier.padding(top = 2.dp))
    }
}

/** Shared scrollable page frame with an aligned right-hand OreScrollbar and consistent vertical rhythm. */
@Composable
internal fun ShowcaseScrollPage(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val scroll = rememberScrollState()
    Box(modifier.fillMaxSize()) {
        Column(
            Modifier.fillMaxSize().padding(end = OreTheme.metrics.scrollbarWidth + 4.dp).verticalScroll(scroll),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            content = content,
        )
        OreScrollbar(scroll, Modifier.align(Alignment.CenterEnd).fillMaxHeight())
    }
}

/** Shared section heading block for grouping related component variants cleanly. */
@Composable
internal fun ShowcaseGroup(
    title: String,
    description: String? = null,
    trailing: (@Composable RowScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = OreTheme.colors
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                OreText(title, style = OreTheme.typography.title)
                if (description != null) {
                    OreText(
                        description,
                        style = OreTheme.typography.caption,
                        color = colors[OreColors.mutedText],
                    )
                }
            }
            if (trailing != null) trailing()
        }
        content()
    }
}

@Composable
internal fun Modifier.componentBounds(model: DemoModel, id: String): Modifier {
    DisposableEffect(model, id) { onDispose { model.bounds.remove(id) } }
    return onGloballyPositioned { model.bounds[id] = it.boundsInWindow() }
}

internal fun Modifier.demoBounds(model: DemoModel, key: String): Modifier = onGloballyPositioned {
    model.bounds[key] = it.boundsInRoot()
}
