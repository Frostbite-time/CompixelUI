package dev.compixel.demo.preview.pages

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.compixel.demo.preview.DemoModel
import dev.compixel.demo.preview.ShowcaseGroup
import dev.compixel.demo.preview.ShowcasePageHeader
import dev.compixel.demo.preview.ShowcaseScrollPage
import dev.compixel.ui.ore.display.OreGlyph
import dev.compixel.ui.ore.display.OreIcon
import dev.compixel.ui.ore.display.OreText
import dev.compixel.ui.ore.layout.OreDivider
import dev.compixel.ui.ore.layout.OreSurface
import dev.compixel.ui.ore.layout.OreSurfaceStyle
import dev.compixel.ui.ore.navigation.OreTab
import dev.compixel.ui.ore.navigation.OreTabRow
import dev.compixel.ui.ore.navigation.OreTabStyle
import dev.compixel.ui.ore.theme.OreColors
import dev.compixel.ui.ore.theme.OreTheme

@Composable
internal fun TabsPage(model: DemoModel) {
    var topTab by remember { mutableIntStateOf(0) }
    var sideTab by remember { mutableIntStateOf(0) }
    val colors = OreTheme.colors
    ShowcaseScrollPage {
        ShowcasePageHeader(
            title = model.tr("Tabs", "标签页"),
            subtitle =
                model.tr(
                    "Flat underline tabs (OreTabRow) and flush left-bar sidebar navigation (OreTabStyle.Sidebar).",
                    "扁平下划线标签栏（OreTabRow）与左侧强调条侧栏导航（OreTabStyle.Sidebar）。",
                ),
            apiTag = "OreTabRow · OreTab",
        )
        ShowcaseGroup(
            title = model.tr("Underline tabs (OreTabRow)", "下划线标签栏（OreTabRow）"),
            description =
                model.tr(
                    "Active tab displays a crisp 3-side outline and 2dp bottom accent bar.",
                    "激活态标签带三边细框与 2dp 底部强调线，无旧版 3D 凸起。",
                ),
        ) {
            OreTabRow {
                OreTab(
                    model.tr("Overview", "概览"),
                    topTab == 0,
                    { topTab = 0 },
                    leadingIcon = { OreIcon(OreGlyph.Home) },
                )
                OreTab(
                    model.tr("Guidelines", "设计规范"),
                    topTab == 1,
                    { topTab = 1 },
                    leadingIcon = { OreIcon(OreGlyph.Document) },
                )
                OreTab(
                    model.tr("Code", "代码示例"),
                    topTab == 2,
                    { topTab = 2 },
                    leadingIcon = { OreIcon(OreGlyph.Gear) },
                )
                OreTab(model.tr("Disabled", "禁用项"), false, {}, enabled = false)
            }
            OreSurface(Modifier.fillMaxWidth(), style = OreSurfaceStyle.Recessed) {
                Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    OreText(
                        when (topTab) {
                            0 -> model.tr("Overview panel", "概览面板")
                            1 -> model.tr("Guidelines panel", "设计规范面板")
                            else -> model.tr("Code example panel", "代码示例面板")
                        },
                        style = OreTheme.typography.label,
                    )
                    OreText(
                        when (topTab) {
                            0 ->
                                model.tr(
                                    "Use underline tabs to switch sibling views within the same workspace without changing pages.",
                                    "下划线标签用于在同一工作区内切换平级视图，保持轻盈扁平的导航层级。",
                                )
                            1 ->
                                model.tr(
                                    "Keep tab labels concise (1–2 words) and reserve icons for primary workspace sections.",
                                    "标签文案宜简短清晰；旧版 3D 凸起样式 OreTabStyle.Solid 已清理。",
                                )
                            else ->
                                model.tr(
                                    "OreTabRow { OreTab(label, selected, onClick, leadingIcon = ...) }",
                                    "OreTabRow { OreTab(label, selected, onClick, leadingIcon = ...) }",
                                )
                        },
                        style = if (topTab == 2) OreTheme.typography.mono else OreTheme.typography.body,
                        color = colors[OreColors.mutedText],
                    )
                }
            }
        }
        OreDivider()
        ShowcaseGroup(
            title = model.tr("Sidebar navigation tabs (OreTabStyle.Sidebar)", "侧栏扁平标签（OreTabStyle.Sidebar）"),
            description =
                model.tr(
                    "Vertical navigation list with flush leading accent bar paired beside a live detail pane.",
                    "带左侧贴边强调条的纵向扁平导航，右侧实时联动内容区。",
                ),
        ) {
            val sideItems =
                listOf(
                    Triple(
                        model.tr("General", "常规设置"),
                        OreGlyph.Gear,
                        model.tr(
                            "Language, UI density, and color scheme preferences.",
                            "语言、界面密度与主题配色等全局基础配置。",
                        ),
                    ),
                    Triple(
                        model.tr("Keybindings", "键位绑定"),
                        OreGlyph.Sliders,
                        model.tr(
                            "Custom shortcuts for global search, tab switching, and quick save.",
                            "自定义全局搜索、标签切换与快捷保存快捷键。",
                        ),
                    ),
                    Triple(
                        model.tr("Performance", "性能与缓存"),
                        OreGlyph.CycleArrows,
                        model.tr(
                            "Frame caching, hardware acceleration, and memory usage limits.",
                            "帧缓存策略、硬件加速与内存占用上限控制。",
                        ),
                    ),
                    Triple(model.tr("Locked", "已锁定"), OreGlyph.Lock, ""),
                )
            Row(Modifier.fillMaxWidth().height(96.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OreSurface(Modifier.width(136.dp).fillMaxHeight(), style = OreSurfaceStyle.Recessed) {
                    Column(Modifier.padding(3.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        sideItems.forEachIndexed { idx, (text, glyph, _) ->
                            OreTab(
                                text,
                                selected = sideTab == idx,
                                onClick = { sideTab = idx },
                                modifier = Modifier.fillMaxWidth(),
                                enabled = idx != 3,
                                leadingIcon = { OreIcon(glyph) },
                                style = OreTabStyle.Sidebar,
                            )
                        }
                    }
                }
                OreSurface(Modifier.weight(1f).fillMaxHeight(), style = OreSurfaceStyle.Flat) {
                    Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        OreText(sideItems[sideTab].first, style = OreTheme.typography.title)
                        OreText(sideItems[sideTab].third, color = colors[OreColors.mutedText])
                    }
                }
            }
        }
    }
}
