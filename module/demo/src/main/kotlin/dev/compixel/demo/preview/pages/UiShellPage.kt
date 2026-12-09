package dev.compixel.demo.preview.pages

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.compixel.demo.preview.DemoModel
import dev.compixel.demo.preview.ShowcasePageHeader
import dev.compixel.demo.preview.ShowcaseScrollPage
import dev.compixel.ui.ore.button.OreButton
import dev.compixel.ui.ore.button.OreButtonStyle
import dev.compixel.ui.ore.button.OreIconButton
import dev.compixel.ui.ore.display.OreGlyph
import dev.compixel.ui.ore.display.OreIcon
import dev.compixel.ui.ore.display.OreText
import dev.compixel.ui.ore.layout.OrePanel
import dev.compixel.ui.ore.layout.OreTitleBarStyle
import dev.compixel.ui.ore.layout.OreToolbar
import dev.compixel.ui.ore.navigation.OreNavigationRail
import dev.compixel.ui.ore.navigation.OreNavigationRailItem
import dev.compixel.ui.ore.selection.OreCheckbox
import dev.compixel.ui.ore.theme.OreColors
import dev.compixel.ui.ore.theme.OreTheme

@Composable
internal fun UiShellPage(model: DemoModel) {
    var banded by remember { mutableStateOf(false) }
    var showHeaderDivider by remember { mutableStateOf(true) }
    var showFooter by remember { mutableStateOf(true) }
    val modes =
        listOf(
            Triple(
                OreGlyph.Home,
                model.tr("Overview", "总览"),
                model.tr(
                    "Flat icon rail highlights with a flush 1.5dp left accent bar matching sidebar tabs.",
                    "扁平图标导航栏采用与文字侧栏一致的 1.5dp 左侧强调条，彻底取代旧版 3D 凸起键帽。",
                ),
            ),
            Triple(
                OreGlyph.Folder,
                model.tr("Files", "文件"),
                model.tr(
                    "Hover any rail icon to inspect its immediate OreTooltip label.",
                    "悬停任意导航图标可查看即时 OreTooltip 标签。",
                ),
            ),
            Triple(
                OreGlyph.Funnel,
                model.tr("Filters", "过滤"),
                model.tr(
                    "Keyboard focus outlines use OreColors.focus across both Dark and Light themes.",
                    "键盘焦点统一使用 OreColors.focus，在深浅色主题下均清晰可见。",
                ),
            ),
            Triple(
                OreGlyph.Gear,
                model.tr("Settings", "设置"),
                model.tr(
                    "Toggle Integrated vs Banded titlebars, header divider, and footer above.",
                    "上方可实时切换一体化 / 抬升标题栏、标题分割线与底部栏。",
                ),
            ),
        )
    ShowcaseScrollPage {
        ShowcasePageHeader(
            title = model.tr("UI shell & navigation rail", "界面外壳与扁平导航栏"),
            subtitle =
                model.tr(
                    "Embedded workspace frame combining OrePanel, flat OreNavigationRail, and OreToolbar.",
                    "组合 OrePanel、扁平 OreNavigationRail 与 OreToolbar 的完整工作区外壳预览。",
                ),
            apiTag = "OrePanel · OreNavigationRail",
        )
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OreCheckbox(banded, { banded = it }, label = model.tr("Banded titlebar", "抬升条带标题栏"))
            OreCheckbox(
                showHeaderDivider,
                { showHeaderDivider = it },
                label = model.tr("Header divider", "标题分割线"),
            )
            OreCheckbox(showFooter, { showFooter = it }, label = model.tr("Show footer", "显示底栏"))
        }
        OrePanel(
            title = model.tr("Workspace Shell Preview", "工作区外壳预览"),
            modifier = Modifier.fillMaxWidth().height(184.dp),
            onClose = {},
            titleBarStyle = if (banded) OreTitleBarStyle.Banded else OreTitleBarStyle.Integrated,
            showHeaderDivider = showHeaderDivider,
            contentPadding = PaddingValues(0.dp),
            footer =
                if (showFooter) {
                    {
                        OreText(
                            model.tr("Section: ", "当前分区：") + modes[model.uiShellTab].second,
                            style = OreTheme.typography.caption,
                            color = OreTheme.colors[OreColors.mutedText],
                        )
                        Spacer(Modifier.weight(1f))
                        OreButton(model.tr("Sync", "同步"), {}, style = OreButtonStyle.InlinePrimary)
                    }
                } else null,
        ) {
            Row(Modifier.fillMaxSize()) {
                OreNavigationRail {
                    modes.forEachIndexed { idx, (glyph, title, _) ->
                        OreNavigationRailItem(
                            icon = { OreIcon(glyph) },
                            label = title,
                            selected = model.uiShellTab == idx,
                            onClick = { model.uiShellTab = idx },
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    OreNavigationRailItem(
                        icon = { OreIcon(OreGlyph.Lock) },
                        label = model.tr("Locked", "已锁定"),
                        selected = false,
                        onClick = {},
                        enabled = false,
                    )
                }
                Column(Modifier.weight(1f).fillMaxHeight()) {
                    OreToolbar {
                        OreText(modes[model.uiShellTab].second, style = OreTheme.typography.label)
                        Spacer(Modifier.weight(1f))
                        OreIconButton(model.tr("New", "新建"), {}, style = OreButtonStyle.InlinePrimary) {
                            OreIcon(OreGlyph.Plus)
                        }
                        OreIconButton(model.tr("Refresh", "刷新"), {}, style = OreButtonStyle.InlineTonal) {
                            OreIcon(OreGlyph.CycleArrows)
                        }
                    }
                    Column(Modifier.weight(1f).padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        OreText(modes[model.uiShellTab].second, style = OreTheme.typography.title)
                        OreText(modes[model.uiShellTab].third, color = OreTheme.colors[OreColors.mutedText])
                    }
                }
            }
        }
    }
}
