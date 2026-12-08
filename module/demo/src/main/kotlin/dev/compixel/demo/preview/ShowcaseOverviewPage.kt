package dev.compixel.demo.preview

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.compixel.ui.ore.display.OreBadge
import dev.compixel.ui.ore.display.OreIcon
import dev.compixel.ui.ore.display.OreText
import dev.compixel.ui.ore.display.OreTone
import dev.compixel.ui.ore.layout.OreCard
import dev.compixel.ui.ore.layout.OreCardStyle
import dev.compixel.ui.ore.layout.OreSurface
import dev.compixel.ui.ore.layout.OreSurfaceStyle
import dev.compixel.ui.ore.navigation.OreTab
import dev.compixel.ui.ore.navigation.OreTabRow
import dev.compixel.ui.ore.scroll.OreScrollbar
import dev.compixel.ui.ore.theme.OreColors
import dev.compixel.ui.ore.theme.OreTheme

/**
 * IBM Carbon-inspired Components Overview gallery: header with Ready/Planned totals, status filter tabs, and a
 * responsive 2–4 column clickable card grid with miniature wireframe thumbnails.
 */
@Composable
internal fun ShowcaseOverviewPage(
    model: DemoModel,
    hasNativeItems: Boolean,
    label: (String, String) -> String,
) {
    val zh = model.locale == "zh_cn"
    val colors = OreTheme.colors
    val allEntries = showcaseCatalog.filter { hasNativeItems || !it.requiresNativeItems }
    val readyCount = allEntries.count { it.status == ShowcaseStatus.Ready }
    val plannedCount = allEntries.count { it.status == ShowcaseStatus.Planned }
    val activeFilter = model.navFilter.ifBlank { model.query }
    val filtered = allEntries.filter { entry ->
        val statusMatch =
            when (model.overviewFilter) {
                1 -> entry.status == ShowcaseStatus.Ready
                2 -> entry.status == ShowcaseStatus.Planned
                else -> true
            }
        statusMatch && entry.matches(activeFilter)
    }

    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        // Carbon-style hero header
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                OreText(label("Components overview", "组件展览馆"), style = OreTheme.typography.headline)
                OreText(
                    label(
                        "IBM Carbon-structured index of CompixelUI components and planned slots.",
                        "参考 IBM Carbon 结构的 CompixelUI 全量组件索引（含待补齐占位）。",
                    ),
                    style = OreTheme.typography.caption,
                    color = colors[OreColors.mutedText],
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            OreBadge("$readyCount " + label("Ready", "已实现"), tone = OreTone.Primary)
            OreBadge("$plannedCount " + label("Planned", "占位"), tone = OreTone.Neutral)
        }

        // Carbon-style section tabs (All / Ready / Planned)
        OreTabRow {
            OreTab(
                label("All (${allEntries.size})", "全部（${allEntries.size}）"),
                model.overviewFilter == 0,
                { model.overviewFilter = 0 },
            )
            OreTab(
                label("Ready ($readyCount)", "已实现（$readyCount）"),
                model.overviewFilter == 1,
                { model.overviewFilter = 1 },
            )
            OreTab(
                label("Planned ($plannedCount)", "规划占位（$plannedCount）"),
                model.overviewFilter == 2,
                { model.overviewFilter = 2 },
            )
        }

        // Responsive card grid with real OreScrollbar
        if (filtered.isEmpty()) {
            OreSurface(Modifier.weight(1f).fillMaxWidth(), style = OreSurfaceStyle.Recessed) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    OreText(
                        label("No components match \"$activeFilter\"", "没有匹配 “$activeFilter” 的组件"),
                        color = colors[OreColors.mutedText],
                    )
                }
            }
        } else {
            val scroll = rememberScrollState()
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                val columns =
                    when {
                        maxWidth >= 430.dp -> 4
                        maxWidth >= 300.dp -> 3
                        maxWidth >= 190.dp -> 2
                        else -> 1
                    }
                val rows = filtered.chunked(columns)
                Column(
                    Modifier.fillMaxSize().padding(end = OreTheme.metrics.scrollbarWidth + 3.dp).verticalScroll(scroll),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    rows.forEach { rowEntries ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            rowEntries.forEach { entry ->
                                OverviewComponentCard(
                                    entry = entry,
                                    zh = zh,
                                    label = label,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        if (entry.planned != null) model.plannedComponent = entry.planned
                                        model.page = entry.page
                                    },
                                )
                            }
                            repeat(columns - rowEntries.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
                OreScrollbar(scroll, Modifier.align(Alignment.CenterEnd).fillMaxHeight())
            }
        }
    }
}

@Composable
private fun OverviewComponentCard(
    entry: ShowcaseEntry,
    zh: Boolean,
    label: (String, String) -> String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val colors = OreTheme.colors
    val planned = entry.status == ShowcaseStatus.Planned
    OreCard(
        modifier = modifier,
        style = if (planned) OreCardStyle.Outlined else OreCardStyle.Filled,
        onClick = onClick,
        contentPadding = PaddingValues(5.dp),
    ) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            OreText(
                entry.title(zh),
                Modifier.weight(1f),
                style = OreTheme.typography.label,
                color = if (planned) colors[OreColors.mutedText] else colors[OreColors.text],
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (planned) {
                Box(Modifier.background(colors[OreColors.canvas]).padding(horizontal = 3.dp, vertical = 0.5.dp)) {
                    OreText(
                        label("TODO", "待补"),
                        style = OreTheme.typography.caption,
                        color = colors[OreColors.disabledText],
                    )
                }
            }
        }
        // Miniature Carbon-style preview thumbnail inside a calm recessed box
        OreSurface(Modifier.fillMaxWidth().height(30.dp), style = OreSurfaceStyle.Recessed) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                OverviewThumbnail(entry)
            }
        }
        OreText(
            entry.subtitle(zh),
            style = OreTheme.typography.caption,
            color = if (planned) colors[OreColors.disabledText] else colors[OreColors.mutedText],
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun OverviewThumbnail(entry: ShowcaseEntry) {
    val colors = OreTheme.colors
    val planned = entry.status == ShowcaseStatus.Planned
    val ink = if (planned) colors[OreColors.disabledText] else colors[OreColors.mutedText]
    val accent = if (planned) colors[OreColors.disabledText] else colors[OreColors.accent]
    val primary = if (planned) colors[OreColors.border] else colors[OreColors.primary]

    when (entry.id) {
        "accordion" -> {
            Column(Modifier.size(54.dp, 22.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Box(Modifier.fillMaxWidth().height(5.dp).background(colors[OreColors.rowSelected]))
                Box(Modifier.fillMaxWidth().height(1.dp).background(colors[OreColors.border]))
                Box(Modifier.fillMaxWidth(0.75f).height(4.dp).background(colors[OreColors.panel]))
                Box(Modifier.fillMaxWidth().height(1.dp).background(colors[OreColors.border]))
                Box(Modifier.fillMaxWidth(0.6f).height(4.dp).background(colors[OreColors.panel]))
            }
        }
        "button" -> {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(24.dp, 9.dp).background(primary))
                Box(Modifier.size(20.dp, 9.dp).background(colors[OreColors.secondary]))
            }
        }
        "checkbox" -> {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(9.dp).background(primary))
                Row(
                    Modifier.size(22.dp, 10.dp).background(primary).padding(1.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(8.dp).background(colors[OreColors.thumbOn]))
                }
            }
        }
        "color-picker" -> {
            Column(Modifier.size(52.dp, 20.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(Modifier.fillMaxWidth().height(11.dp)) {
                    Box(Modifier.weight(1f).fillMaxHeight().background(Color(0xFF42A5F5)))
                    Box(Modifier.weight(1f).fillMaxHeight().background(Color(0xFF4CAF50)))
                    Box(Modifier.weight(1f).fillMaxHeight().background(Color(0xFFFFCA28)))
                    Box(Modifier.weight(1f).fillMaxHeight().background(Color(0xFFEF5350)))
                }
                Box(Modifier.fillMaxWidth().height(4.dp).background(colors[OreColors.panel]))
            }
        }
        "contained-list" -> {
            Column(Modifier.size(56.dp, 22.dp)) {
                Row(Modifier.fillMaxWidth().height(7.dp).background(colors[OreColors.rowSelected])) {
                    Box(Modifier.size(2.dp, 7.dp).background(accent))
                }
                Box(Modifier.fillMaxWidth().height(7.dp).background(colors[OreColors.rowZebra]))
                Box(Modifier.fillMaxWidth().height(7.dp))
            }
        }
        "content-switcher" -> {
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(16.dp, 9.dp).background(primary))
                Box(Modifier.size(16.dp, 9.dp).background(colors[OreColors.panel]))
                Box(Modifier.size(16.dp, 9.dp).background(colors[OreColors.panel]))
            }
        }
        "inventory-slots" -> {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                repeat(2) { r ->
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        repeat(4) { c ->
                            val tint = if (r == 0 && c == 1) colors[OreColors.markedSlot] else colors[OreColors.panel]
                            Box(Modifier.size(9.dp).background(tint))
                        }
                    }
                }
            }
        }
        "modal" -> {
            Box(Modifier.size(54.dp, 22.dp).background(colors[OreColors.shadow]), contentAlignment = Alignment.Center) {
                Column(
                    Modifier.size(36.dp, 16.dp).background(colors[OreColors.panel]).padding(2.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Box(
                        Modifier.fillMaxWidth(0.6f).height(2.5.dp).background(colors[OreColors.text].copy(alpha = 0.7f))
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        Box(Modifier.size(10.dp, 4.dp).background(primary))
                    }
                }
            }
        }
        "number-input" -> {
            Row(
                Modifier.size(54.dp, 11.dp).background(colors[OreColors.panel]),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(10.dp, 11.dp).background(colors[OreColors.secondary]))
                Box(Modifier.weight(1f).padding(horizontal = 4.dp)) {
                    Box(
                        Modifier.fillMaxWidth(0.6f).height(2.5.dp).background(colors[OreColors.text].copy(alpha = 0.7f))
                    )
                }
                Box(Modifier.size(10.dp, 11.dp).background(colors[OreColors.secondary]))
            }
        }
        "slider" -> {
            Canvas(Modifier.size(54.dp, 12.dp)) {
                val trackY = size.height * 0.42f
                val trackH = 2.dp.toPx()
                drawRect(colors[OreColors.switchTrack], Offset(0f, trackY), Size(size.width, trackH))
                drawRect(primary, Offset(0f, trackY), Size(size.width * 0.6f, trackH))
                drawRect(
                    colors[OreColors.thumbOn],
                    Offset(size.width * 0.54f, 1.dp.toPx()),
                    Size(7.dp.toPx(), 9.dp.toPx()),
                )
            }
        }
        "progress-bar" -> {
            Canvas(Modifier.size(54.dp, 7.dp)) {
                drawRect(colors[OreColors.panel], Offset.Zero, size)
                drawRect(primary, Offset.Zero, Size(size.width * 0.68f, size.height))
            }
        }
        "tabs" -> {
            Canvas(Modifier.size(56.dp, 13.dp)) {
                drawRect(colors[OreColors.border], Offset(0f, size.height - 1.dp.toPx()), Size(size.width, 1.dp.toPx()))
                drawRect(
                    colors[OreColors.rowSelected],
                    Offset(0f, 2.dp.toPx()),
                    Size(22.dp.toPx(), size.height - 2.dp.toPx()),
                )
                drawRect(accent, Offset(0f, size.height - 2.dp.toPx()), Size(22.dp.toPx(), 2.dp.toPx()))
            }
        }
        "text-input" -> {
            Column(Modifier.size(54.dp, 16.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Box(Modifier.size(22.dp, 2.5.dp).background(colors[OreColors.mutedText].copy(alpha = 0.7f)))
                Box(
                    Modifier.fillMaxWidth()
                        .height(10.dp)
                        .background(colors[OreColors.panel])
                        .padding(horizontal = 3.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Box(Modifier.size(24.dp, 2.dp).background(colors[OreColors.text].copy(alpha = 0.65f)))
                }
            }
        }
        "tooltip" -> {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Box(Modifier.size(40.dp, 10.dp).background(colors[OreColors.frameEdge]).padding(2.dp)) {
                    Box(
                        Modifier.fillMaxWidth(0.75f)
                            .height(2.5.dp)
                            .background(colors[OreColors.text].copy(alpha = 0.75f))
                    )
                }
                Box(Modifier.size(22.dp, 7.dp).background(colors[OreColors.secondary]))
            }
        }
        "tree-view" -> {
            Column(Modifier.size(54.dp, 22.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Box(Modifier.size(3.dp).background(accent))
                    Box(Modifier.size(26.dp, 3.dp).background(colors[OreColors.text].copy(alpha = 0.75f)))
                }
                Box(
                    Modifier.padding(start = 8.dp)
                        .size(26.dp, 3.dp)
                        .background(colors[OreColors.mutedText].copy(alpha = 0.6f))
                )
                Box(
                    Modifier.padding(start = 16.dp)
                        .size(22.dp, 3.dp)
                        .background(colors[OreColors.mutedText].copy(alpha = 0.5f))
                )
                Box(Modifier.size(22.dp, 3.dp).background(colors[OreColors.mutedText].copy(alpha = 0.6f)))
            }
        }
        "notification" -> {
            Row(
                Modifier.size(56.dp, 13.dp).background(colors[OreColors.warningContainer]),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(2.dp, 13.dp).background(colors[OreColors.warning]))
                Spacer(Modifier.size(4.dp))
                Box(Modifier.size(32.dp, 3.dp).background(colors[OreColors.onWarningContainer]))
            }
        }
        "menu" -> {
            Column(
                Modifier.size(42.dp, 22.dp).background(colors[OreColors.panel]).padding(3.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Box(Modifier.fillMaxWidth().height(2.5.dp).background(colors[OreColors.text].copy(alpha = 0.7f)))
                Box(
                    Modifier.fillMaxWidth(0.7f)
                        .height(2.5.dp)
                        .background(colors[OreColors.mutedText].copy(alpha = 0.6f))
                )
                Box(Modifier.fillMaxWidth().height(1.dp).background(colors[OreColors.border]))
                Box(Modifier.fillMaxWidth(0.55f).height(2.5.dp).background(colors[OreColors.danger]))
            }
        }
        "ui-shell" -> {
            Row(Modifier.size(54.dp, 22.dp).background(colors[OreColors.panel])) {
                Column(
                    Modifier.size(11.dp, 22.dp).background(colors[OreColors.shadow]).padding(vertical = 2.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Row(Modifier.fillMaxWidth().height(5.dp).background(colors[OreColors.rowSelected])) {
                        Box(Modifier.size(1.5.dp, 5.dp).background(accent))
                    }
                    Box(Modifier.fillMaxWidth().height(4.dp))
                }
                Box(Modifier.weight(1f).fillMaxHeight().padding(4.dp)) {
                    Box(Modifier.fillMaxWidth().height(4.dp).background(colors[OreColors.border]))
                }
            }
        }
        "window" -> {
            Box(Modifier.size(54.dp, 22.dp).padding(2.dp)) {
                Column(Modifier.size(38.dp, 18.dp).align(Alignment.CenterEnd).background(colors[OreColors.panel])) {
                    Box(Modifier.fillMaxWidth().height(5.dp).background(colors[OreColors.rowSelected]))
                    Box(Modifier.fillMaxWidth().height(1.dp).background(colors[OreColors.border]))
                }
            }
        }
        else -> {
            OreIcon(entry.icon, Modifier.size(12.dp), color = ink, shadowColor = Color.Transparent)
        }
    }
}
