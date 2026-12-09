package dev.compixel.demo.preview.pages

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.dp
import dev.compixel.demo.preview.DemoModel
import dev.compixel.demo.preview.Fixture
import dev.compixel.demo.preview.ShowcasePageHeader
import dev.compixel.demo.preview.demoBounds
import dev.compixel.ui.ore.button.OreButton
import dev.compixel.ui.ore.button.OreButtonStyle
import dev.compixel.ui.ore.display.OreGlyph
import dev.compixel.ui.ore.display.OreIcon
import dev.compixel.ui.ore.display.OreText
import dev.compixel.ui.ore.input.OreTextField
import dev.compixel.ui.ore.layout.OreSurface
import dev.compixel.ui.ore.layout.OreSurfaceStyle
import dev.compixel.ui.ore.navigation.OreListItem
import dev.compixel.ui.ore.navigation.OreTab
import dev.compixel.ui.ore.navigation.OreTabRow
import dev.compixel.ui.ore.scroll.OreScrollbar
import dev.compixel.ui.ore.selection.OreSegmentedButton
import dev.compixel.ui.ore.theme.OreColors
import dev.compixel.ui.ore.theme.OreTheme

@Composable
internal fun CatalogPage(model: DemoModel) {
    val colors = OreTheme.colors
    val fixtures =
        listOf(
            Fixture.READY to model.tr("Ready", "正常"),
            Fixture.EMPTY to model.tr("Empty", "空状态"),
            Fixture.LOADING to model.tr("Loading", "加载中"),
            Fixture.ERROR to model.tr("Error", "错误"),
        )
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        ShowcasePageHeader(
            title = model.tr("Search & 100k Catalog", "搜索与十万级虚拟目录"),
            subtitle =
                model.tr(
                    "Virtualized search across 1k–100k rows with interactive Empty, Loading, and Error fixtures.",
                    "1k–100k 条目实时检索虚拟列表，支持现场切换正常 / 空 / 加载 / 错误视图。",
                ),
            apiTag = "LazyColumn",
        )
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OreTextField(
                model.query,
                { model.query = it },
                placeholder = model.tr("Search entries (e.g. 42)…", "搜索条目（例如 42）…"),
                leadingIcon = { OreIcon(OreGlyph.MagnifyingGlass) },
                modifier = Modifier.weight(1.15f),
            )
            OreSegmentedButton(
                options = fixtures.map { it.second },
                selectedIndex = fixtures.indexOfFirst { it.first == model.fixture }.coerceAtLeast(0),
                onSelectionChange = { model.fixture = fixtures[it].first },
                modifier = Modifier.weight(1f),
            )
        }
        OreTabRow {
            listOf(1000, 10000, 100000).forEach { count ->
                OreTab("${count / 1000}k", model.count == count, { model.count = count }, Modifier.weight(1f))
            }
        }
        val indices =
            remember(model.query, model.count) {
                if (model.query.isBlank()) (0 until model.count).toList()
                else (0 until model.count).filter { "Entry $it".contains(model.query, ignoreCase = true) }
            }
        when {
            model.fixture == Fixture.LOADING -> {
                OreSurface(Modifier.weight(1f).fillMaxWidth(), style = OreSurfaceStyle.Recessed) {
                    Column(
                        Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        OreIcon(
                            OreGlyph.CycleArrows,
                            Modifier.size(16.dp),
                            colors[OreColors.indicator],
                            Color.Transparent,
                        )
                        OreText(model.tr("Loading catalog index…", "正在加载目录索引…"), color = colors[OreColors.mutedText])
                    }
                }
            }
            model.fixture == Fixture.ERROR -> {
                OreSurface(Modifier.weight(1f).fillMaxWidth(), style = OreSurfaceStyle.Recessed) {
                    Column(
                        Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        OreIcon(
                            OreGlyph.ExclamationCircle,
                            Modifier.size(16.dp),
                            colors[OreColors.danger],
                            Color.Transparent,
                        )
                        OreText(model.tr("Unable to load entries", "无法加载目录条目"))
                        OreButton(
                            model.tr("Retry", "重试"),
                            { model.fixture = Fixture.READY },
                            style = OreButtonStyle.Primary,
                        )
                    }
                }
            }
            model.fixture == Fixture.EMPTY || indices.isEmpty() -> {
                OreSurface(Modifier.weight(1f).fillMaxWidth(), style = OreSurfaceStyle.Recessed) {
                    Column(
                        Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        OreIcon(
                            OreGlyph.MagnifyingGlass,
                            Modifier.size(16.dp),
                            colors[OreColors.disabledText],
                            Color.Transparent,
                        )
                        OreText(model.tr("No entries found", "没有找到匹配条目"), color = colors[OreColors.mutedText])
                    }
                }
            }
            else -> {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    OreText(
                        "${indices.size} " + model.tr("entries matched", "个匹配条目"),
                        style = OreTheme.typography.caption,
                        color = colors[OreColors.mutedText],
                    )
                    OreText(
                        model.tr("Selected: #", "已选条目：#") + model.selected,
                        style = OreTheme.typography.caption,
                        color = colors[OreColors.mutedText],
                    )
                }
                val list = rememberLazyListState()
                OreSurface(Modifier.weight(1f).fillMaxWidth(), style = OreSurfaceStyle.Recessed) {
                    Box(Modifier.fillMaxSize().padding(3.dp)) {
                        LazyColumn(
                            Modifier.fillMaxSize().padding(end = 9.dp).demoBounds(model, "list"),
                            state = list,
                            verticalArrangement = Arrangement.spacedBy(0.dp),
                        ) {
                            itemsIndexed(indices, key = { _, index -> index }) { position, index ->
                                DisposableEffect(index) { onDispose { model.visibleEntries.remove(index) } }
                                OreListItem(
                                    model.selected == index,
                                    { model.selected = index },
                                    Modifier.fillMaxWidth().onGloballyPositioned {
                                        model.visibleEntries[index] = it.boundsInRoot()
                                        if (position == list.firstVisibleItemIndex) model.firstVisibleEntry = index
                                    },
                                    striped = position % 2 == 1,
                                ) {
                                    OreIcon(DemoNetworkArt)
                                    OreText("Entry ${index.toString().padStart(5, '0')}", Modifier.weight(1f))
                                    OreText(
                                        "${(index * 37L % 4096) + 1}",
                                        style = OreTheme.typography.mono,
                                        color = colors[OreColors.mutedText],
                                    )
                                }
                            }
                        }
                        OreScrollbar(list, Modifier.align(Alignment.CenterEnd).fillMaxHeight())
                    }
                }
            }
        }
    }
}
