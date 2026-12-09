package dev.compixel.demo.preview.pages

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
import dev.compixel.demo.preview.DemoModel
import dev.compixel.demo.preview.ShowcaseCategory
import dev.compixel.demo.preview.ShowcaseEntry
import dev.compixel.demo.preview.showcaseCatalog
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

@Composable
internal fun OverviewPage(
    model: DemoModel,
    hasNativeItems: Boolean,
    label: (String, String) -> String,
) {
    val zh = model.locale == "zh_cn"
    val colors = OreTheme.colors
    val allEntries = showcaseCatalog.filter { hasNativeItems || !it.requiresNativeItems }
    val activeFilter = model.navFilter.ifBlank { model.query }
    val filtered = allEntries.filter { entry ->
        val categoryMatch =
            when (model.overviewFilter) {
                1 ->
                    entry.category == ShowcaseCategory.Actions ||
                        entry.category == ShowcaseCategory.Inputs ||
                        entry.category == ShowcaseCategory.Selection
                2 -> entry.category == ShowcaseCategory.Navigation || entry.category == ShowcaseCategory.DataDisplay
                3 -> entry.category == ShowcaseCategory.Feedback || entry.category == ShowcaseCategory.Overlays
                4 -> entry.category == ShowcaseCategory.Layout || entry.category == ShowcaseCategory.Minecraft
                else -> true
            }
        categoryMatch && entry.matches(activeFilter)
    }

    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            OreText(
                label("Components overview", "组件展览馆"),
                Modifier.weight(1f),
                style = OreTheme.typography.headline,
            )
            OreBadge("${allEntries.size} " + label("Showcases", "个展厅"), tone = OreTone.Primary)
        }

        OreTabRow {
            OreTab(
                label("All (${allEntries.size})", "全部（${allEntries.size}）"),
                model.overviewFilter == 0,
                { model.overviewFilter = 0 },
            )
            OreTab(label("Inputs", "输入与选择"), model.overviewFilter == 1, { model.overviewFilter = 1 })
            OreTab(label("Navigation & Data", "导航与数据"), model.overviewFilter == 2, { model.overviewFilter = 2 })
            OreTab(label("Feedback & Overlays", "反馈与浮层"), model.overviewFilter == 3, { model.overviewFilter = 3 })
            OreTab(label("Layout & MC", "布局与 MC"), model.overviewFilter == 4, { model.overviewFilter = 4 })
        }

        if (filtered.isEmpty()) {
            OreSurface(Modifier.weight(1f).fillMaxWidth(), style = OreSurfaceStyle.Recessed) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    OreText(
                        label("No showcases match \"$activeFilter\"", "没有匹配 “$activeFilter” 的展厅"),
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
                                    modifier = Modifier.weight(1f),
                                    onClick = { model.page = entry.page },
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
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val colors = OreTheme.colors
    OreCard(
        modifier = modifier,
        style = OreCardStyle.Filled,
        onClick = onClick,
        contentPadding = PaddingValues(5.dp),
    ) {
        OreText(
            entry.title(zh),
            Modifier.fillMaxWidth(),
            style = OreTheme.typography.label,
            color = colors[OreColors.text],
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        OreSurface(Modifier.fillMaxWidth().height(30.dp), style = OreSurfaceStyle.Recessed) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                OverviewThumbnail(entry)
            }
        }
        OreText(
            entry.subtitle(zh),
            style = OreTheme.typography.caption,
            color = colors[OreColors.mutedText],
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun OverviewThumbnail(entry: ShowcaseEntry) {
    val colors = OreTheme.colors
    val ink = colors[OreColors.mutedText]
    val accent = colors[OreColors.indicator]
    val primary = colors[OreColors.primary]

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
        "breadcrumb" -> {
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(12.dp, 3.dp).background(accent))
                Box(Modifier.size(2.dp, 5.dp).background(ink))
                Box(Modifier.size(10.dp, 3.dp).background(accent))
                Box(Modifier.size(2.dp, 5.dp).background(ink))
                Box(Modifier.size(14.dp, 3.dp).background(colors[OreColors.text]))
            }
        }
        "button" -> {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(24.dp, 9.dp).background(primary))
                Box(Modifier.size(20.dp, 9.dp).background(colors[OreColors.secondary]))
            }
        }
        "code-snippet" -> {
            Row(
                Modifier.size(56.dp, 13.dp).background(colors[OreColors.panel]).padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Box(Modifier.size(32.dp, 2.5.dp).background(accent.copy(alpha = 0.85f)))
                Box(Modifier.size(6.dp, 6.dp).background(colors[OreColors.secondary]))
            }
        }
        "color-picker" -> {
            Column(Modifier.size(52.dp, 20.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(Modifier.fillMaxWidth().height(11.dp)) {
                    Box(Modifier.weight(1f).fillMaxHeight().background(colors[OreColors.info]))
                    Box(Modifier.weight(1f).fillMaxHeight().background(colors[OreColors.success]))
                    Box(Modifier.weight(1f).fillMaxHeight().background(colors[OreColors.warning]))
                    Box(Modifier.weight(1f).fillMaxHeight().background(colors[OreColors.danger]))
                }
                Box(Modifier.fillMaxWidth().height(4.dp).background(colors[OreColors.panel]))
            }
        }
        "list" -> {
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
        "data-table" -> {
            Column(Modifier.size(56.dp, 22.dp), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Box(Modifier.fillMaxWidth().height(5.dp).background(primary))
                Row(
                    Modifier.fillMaxWidth().height(5.dp).background(colors[OreColors.rowSelected]),
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Box(Modifier.size(4.dp, 5.dp).background(accent))
                    Box(Modifier.weight(1f).fillMaxHeight())
                }
                Box(Modifier.fillMaxWidth().height(5.dp).background(colors[OreColors.rowZebra]))
                Box(Modifier.fillMaxWidth().height(5.dp))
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
        "link" -> {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Box(Modifier.size(34.dp, 3.dp).background(accent))
                Box(Modifier.size(34.dp, 1.dp).background(accent.copy(alpha = 0.7f)))
            }
        }
        "loading" -> {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Canvas(Modifier.size(12.dp)) {
                    val s = size.width
                    drawRect(accent, Offset(s * 0.35f, 0f), Size(s * 0.3f, s * 0.25f))
                    drawRect(accent.copy(alpha = 0.75f), Offset(s * 0.75f, s * 0.35f), Size(s * 0.25f, s * 0.3f))
                    drawRect(accent.copy(alpha = 0.45f), Offset(s * 0.35f, s * 0.75f), Size(s * 0.3f, s * 0.25f))
                    drawRect(accent.copy(alpha = 0.22f), Offset(0f, s * 0.35f), Size(s * 0.25f, s * 0.3f))
                }
                Box(Modifier.size(22.dp, 3.dp).background(ink.copy(alpha = 0.75f)))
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
        "pagination" -> {
            Row(
                Modifier.size(56.dp, 12.dp).background(colors[OreColors.panel]).padding(horizontal = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Box(Modifier.size(18.dp, 3.dp).background(ink.copy(alpha = 0.75f)))
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    Box(Modifier.size(8.dp, 7.dp).background(colors[OreColors.secondary]))
                    Box(Modifier.size(8.dp, 7.dp).background(primary))
                }
            }
        }
        "popover" -> {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Box(Modifier.size(20.dp, 6.dp).background(primary))
                Column(
                    Modifier.size(44.dp, 14.dp).background(colors[OreColors.panel]).padding(2.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Box(
                        Modifier.fillMaxWidth(0.8f)
                            .height(2.5.dp)
                            .background(colors[OreColors.text].copy(alpha = 0.75f))
                    )
                    Box(Modifier.fillMaxWidth(0.55f).height(2.5.dp).background(accent))
                }
            }
        }
        "slider" -> {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    Modifier.size(20.dp, 8.dp).background(primary).padding(1.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(6.dp).background(colors[OreColors.thumbOn]))
                }
                Canvas(Modifier.size(54.dp, 9.dp)) {
                    val trackY = size.height * 0.42f
                    val trackH = 2.dp.toPx()
                    drawRect(colors[OreColors.switchTrack], Offset(0f, trackY), Size(size.width, trackH))
                    drawRect(primary, Offset(0f, trackY), Size(size.width * 0.6f, trackH))
                    drawRect(
                        colors[OreColors.thumbOn],
                        Offset(size.width * 0.54f, 0.5.dp.toPx()),
                        Size(6.dp.toPx(), 8.dp.toPx()),
                    )
                }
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
