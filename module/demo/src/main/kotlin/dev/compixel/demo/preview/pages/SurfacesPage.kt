package dev.compixel.demo.preview.pages

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import dev.compixel.demo.preview.DemoModel
import dev.compixel.demo.preview.ShowcaseGroup
import dev.compixel.demo.preview.ShowcasePageHeader
import dev.compixel.demo.preview.ShowcaseScrollPage
import dev.compixel.demo.preview.componentBounds
import dev.compixel.ui.ore.button.OreButton
import dev.compixel.ui.ore.button.OreButtonStyle
import dev.compixel.ui.ore.display.OreBadge
import dev.compixel.ui.ore.display.OreGlyph
import dev.compixel.ui.ore.display.OreIcon
import dev.compixel.ui.ore.display.OreText
import dev.compixel.ui.ore.display.OreTone
import dev.compixel.ui.ore.layout.OreCard
import dev.compixel.ui.ore.layout.OreCardStyle
import dev.compixel.ui.ore.layout.OreDivider
import dev.compixel.ui.ore.layout.OreSurface
import dev.compixel.ui.ore.layout.OreSurfaceStyle
import dev.compixel.ui.ore.layout.OreToolbar
import dev.compixel.ui.ore.scroll.OreHorizontalScrollbar
import dev.compixel.ui.ore.scroll.OreScrollbar
import dev.compixel.ui.ore.scroll.OreScrollbarStyle
import dev.compixel.ui.ore.theme.OreColors
import dev.compixel.ui.ore.theme.OreTheme

@Composable
internal fun SurfacesPage(model: DemoModel) {
    var toolbarMode by remember { mutableIntStateOf(0) }
    var selectableCard by remember { mutableStateOf(true) }
    val colors = OreTheme.colors
    ShowcaseScrollPage {
        ShowcasePageHeader(
            title = model.tr("Tiles, surfaces & scrollbars", "卡片、表面层级与滚动条"),
            subtitle =
                model.tr(
                    "Top-down 90° lit surfaces (Flat / Recessed / Raised), OreCard styles, OreToolbar, and OreScrollbar.",
                    "严格 90° 顶光表面（扁平 / 内凹 / 凸起）、三种 OreCard 卡片、交互工具栏与双风格滚动条。",
                ),
            apiTag = "OreSurface · OreCard",
        )
        ShowcaseGroup(title = model.tr("Interactive toolbar (OreToolbar)", "交互工具栏（OreToolbar）")) {
            OreToolbar {
                OreButton(
                    model.tr("Design", "设计"),
                    { toolbarMode = 0 },
                    style = OreButtonStyle.Secondary,
                    selected = toolbarMode == 0,
                )
                OreButton(
                    model.tr("Outline", "大纲"),
                    { toolbarMode = 1 },
                    style = OreButtonStyle.Secondary,
                    selected = toolbarMode == 1,
                )
                OreButton(
                    model.tr("Preview", "预览"),
                    { toolbarMode = 2 },
                    style = OreButtonStyle.Outlined,
                    selected = toolbarMode == 2,
                )
                Spacer(Modifier.weight(1f))
                OreButton(
                    model.tr("Run", "运行"),
                    {},
                    style = OreButtonStyle.Primary,
                    leadingIcon = { OreIcon(OreGlyph.Play) },
                )
            }
        }
        ShowcaseGroup(title = model.tr("Surface elevations (OreSurface)", "表面层级对比（OreSurface）")) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OreSurface(Modifier.weight(1f), style = OreSurfaceStyle.Flat) {
                    Column(Modifier.padding(6.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        OreText(model.tr("Flat", "扁平表面"), style = OreTheme.typography.label)
                        OreText(
                            model.tr("1px border · 0dp depth", "1px 细边框 · 零高度"),
                            style = OreTheme.typography.caption,
                            color = colors[OreColors.mutedText],
                        )
                    }
                }
                OreSurface(
                    Modifier.weight(1f).componentBounds(model, "surface-inset"),
                    style = OreSurfaceStyle.Recessed,
                ) {
                    Column(Modifier.padding(6.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        OreText(model.tr("Recessed", "内凹槽"), style = OreTheme.typography.label)
                        OreText(
                            model.tr("Top cast shadow well", "顶部投影下沉区"),
                            style = OreTheme.typography.caption,
                            color = colors[OreColors.mutedText],
                        )
                    }
                }
                OreSurface(Modifier.weight(1f), style = OreSurfaceStyle.Raised) {
                    Column(Modifier.padding(6.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        OreText(model.tr("Raised", "凸起面"), style = OreTheme.typography.label)
                        OreText(
                            model.tr("Top highlight + ledge", "顶高光 + 底沿"),
                            style = OreTheme.typography.caption,
                            color = colors[OreColors.mutedText],
                        )
                    }
                }
            }
        }
        OreDivider()
        ShowcaseGroup(title = model.tr("Cards & tiles (OreCard)", "卡片与结构化瓦片（OreCard）")) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OreCard(
                    Modifier.weight(1f).componentBounds(model, "surface-raised"),
                    style = OreCardStyle.Elevated,
                ) {
                    OreText(model.tr("Elevated (2dp)", "凸起卡片（2dp）"), style = OreTheme.typography.label)
                    OreText(
                        model.tr("Standalone tile", "独立凸起卡片"),
                        style = OreTheme.typography.caption,
                        color = colors[OreColors.mutedText],
                    )
                }
                OreCard(Modifier.weight(1f), style = OreCardStyle.Filled) {
                    OreText(model.tr("Filled (0dp)", "扁平卡片（0dp）"), style = OreTheme.typography.label)
                    OreText(
                        model.tr("Inspector card", "检查器内嵌卡片"),
                        style = OreTheme.typography.caption,
                        color = colors[OreColors.mutedText],
                    )
                }
                OreCard(
                    Modifier.weight(1f),
                    style = OreCardStyle.Outlined,
                    selected = selectableCard,
                    onClick = { selectableCard = !selectableCard },
                ) {
                    OreText(model.tr("Outlined tile", "描边可点卡片"), style = OreTheme.typography.label)
                    OreText(
                        if (selectableCard) model.tr("Selected (click)", "已选中（可点击）")
                        else model.tr("Click to select", "点击选中"),
                        style = OreTheme.typography.caption,
                        color = colors[OreColors.mutedText],
                    )
                }
            }
            OreCard(
                Modifier.fillMaxWidth(),
                style = OreCardStyle.Filled,
                header = {
                    OreIcon(OreGlyph.Gear, Modifier.size(9.dp), shadowColor = Color.Transparent)
                    OreText(
                        model.tr("Card with header & footer", "带页眉与页脚的结构化卡片"),
                        Modifier.weight(1f),
                        style = OreTheme.typography.label,
                    )
                    OreBadge("LIVE", tone = OreTone.Primary)
                },
                footer = {
                    OreText(
                        model.tr("Status: Active", "状态：运行中"),
                        Modifier.weight(1f),
                        style = OreTheme.typography.caption,
                        color = colors[OreColors.mutedText],
                    )
                    OreButton(model.tr("Details", "详情"), {}, style = OreButtonStyle.InlineTonal)
                },
            ) {
                OreText(
                    model.tr(
                        "Structured tile supporting header, body, and footer regions.",
                        "支持页眉、主体与页脚三段式分区的结构化卡片。",
                    ),
                    color = colors[OreColors.mutedText],
                )
            }
        }
        OreDivider()
        ShowcaseGroup(
            title = model.tr("Vertical & horizontal scrollbars", "纵向与横向滚动条"),
            description =
                model.tr(
                    "Both OreScrollbar and OreHorizontalScrollbar ship in Minimal and Classic styles; hold Shift + wheel to scroll horizontally.",
                    "OreScrollbar 与 OreHorizontalScrollbar 均提供简约扁平与经典立体两种风格，按住 Shift + 滚轮即可横向滚动。",
                ),
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val minimalScroll = rememberScrollState()
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    OreText(
                        model.tr("Minimal (vertical)", "简约扁平（纵向）"),
                        style = OreTheme.typography.caption,
                        color = colors[OreColors.mutedText],
                    )
                    OreSurface(Modifier.fillMaxWidth().height(56.dp), style = OreSurfaceStyle.Recessed) {
                        Row(Modifier.fillMaxSize().padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Column(
                                Modifier.weight(1f).verticalScroll(minimalScroll),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                repeat(12) { OreText(model.tr("Scrollable line ${it + 1}", "滚动示例第 ${it + 1} 行")) }
                            }
                            OreScrollbar(minimalScroll, Modifier.fillMaxHeight(), style = OreScrollbarStyle.Minimal)
                        }
                    }
                }
                val classicScroll = rememberScrollState()
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    OreText(
                        model.tr("Classic Ore (vertical)", "经典立体（纵向）"),
                        style = OreTheme.typography.caption,
                        color = colors[OreColors.mutedText],
                    )
                    OreSurface(Modifier.fillMaxWidth().height(56.dp), style = OreSurfaceStyle.Recessed) {
                        Row(Modifier.fillMaxSize().padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Column(
                                Modifier.weight(1f).verticalScroll(classicScroll),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                repeat(12) { OreText(model.tr("Scrollable line ${it + 1}", "滚动示例第 ${it + 1} 行")) }
                            }
                            OreScrollbar(classicScroll, Modifier.fillMaxHeight(), style = OreScrollbarStyle.Classic)
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val minimalHScroll = rememberScrollState()
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    OreText(
                        model.tr("Minimal (horizontal)", "简约扁平（横向）"),
                        style = OreTheme.typography.caption,
                        color = colors[OreColors.mutedText],
                    )
                    OreSurface(Modifier.fillMaxWidth(), style = OreSurfaceStyle.Recessed) {
                        Column(
                            Modifier.fillMaxWidth().padding(4.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Row(
                                Modifier.fillMaxWidth().horizontalScroll(minimalHScroll),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                repeat(8) {
                                    OreText(
                                        model.tr("Column ${it + 1}", "横向栏目 ${it + 1}"),
                                        maxLines = 1,
                                    )
                                }
                            }
                            OreHorizontalScrollbar(
                                minimalHScroll,
                                Modifier.fillMaxWidth(),
                                style = OreScrollbarStyle.Minimal,
                            )
                        }
                    }
                }
                val classicHScroll = rememberScrollState()
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    OreText(
                        model.tr("Classic Ore (horizontal)", "经典立体（横向）"),
                        style = OreTheme.typography.caption,
                        color = colors[OreColors.mutedText],
                    )
                    OreSurface(Modifier.fillMaxWidth(), style = OreSurfaceStyle.Recessed) {
                        Column(
                            Modifier.fillMaxWidth().padding(4.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Row(
                                Modifier.fillMaxWidth().horizontalScroll(classicHScroll),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                repeat(8) {
                                    OreText(
                                        model.tr("Column ${it + 1}", "横向栏目 ${it + 1}"),
                                        maxLines = 1,
                                    )
                                }
                            }
                            OreHorizontalScrollbar(
                                classicHScroll,
                                Modifier.fillMaxWidth(),
                                style = OreScrollbarStyle.Classic,
                            )
                        }
                    }
                }
            }
        }
    }
}
