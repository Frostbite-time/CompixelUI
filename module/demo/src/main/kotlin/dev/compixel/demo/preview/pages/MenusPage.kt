package dev.compixel.demo.preview.pages

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import dev.compixel.demo.preview.DemoModel
import dev.compixel.demo.preview.ShowcaseGroup
import dev.compixel.demo.preview.ShowcasePageHeader
import dev.compixel.demo.preview.ShowcaseScrollPage
import dev.compixel.demo.preview.componentBounds
import dev.compixel.ui.ore.button.OreButtonStyle
import dev.compixel.ui.ore.button.OreMenuButton
import dev.compixel.ui.ore.button.OreSplitButton
import dev.compixel.ui.ore.display.OreGlyph
import dev.compixel.ui.ore.display.OreIcon
import dev.compixel.ui.ore.display.OreText
import dev.compixel.ui.ore.layout.OreDivider
import dev.compixel.ui.ore.layout.OreSurface
import dev.compixel.ui.ore.layout.OreSurfaceStyle
import dev.compixel.ui.ore.overlay.OreContextMenuArea
import dev.compixel.ui.ore.overlay.OreMenuItem
import dev.compixel.ui.ore.theme.OreColors
import dev.compixel.ui.ore.theme.OreTheme

@Composable
internal fun MenusPage(model: DemoModel) {
    var showGrid by remember { mutableStateOf(true) }
    var sortAscending by remember { mutableStateOf(true) }
    val colors = OreTheme.colors
    val actions =
        listOf(
            OreMenuItem("copy", model.tr("Copy", "复制"), icon = { OreIcon(OreGlyph.Copy) }, shortcut = "Ctrl+C") {
                model.menuAction = model.tr("Copied", "已复制")
            },
            OreMenuItem("rename", model.tr("Rename", "重命名"), icon = { OreIcon(OreGlyph.Pencil) }) {
                model.menuAction = model.tr("Rename selected", "已选择重命名")
            },
            OreMenuItem("disabled", model.tr("Unavailable", "不可用"), enabled = false) {},
            OreMenuItem(
                "remove",
                model.tr("Remove", "删除"),
                icon = { OreIcon(OreGlyph.Trash) },
                danger = true,
                dividerBefore = true,
            ) {
                model.menuAction = model.tr("Removed", "已删除")
            },
        )
    val viewOptions =
        listOf(
            OreMenuItem("grid", model.tr("Show grid lines", "显示网格线"), checked = showGrid) {
                showGrid = !showGrid
                model.menuAction = model.tr("Toggled grid lines", "已切换网格线")
            },
            OreMenuItem("sort", model.tr("Sort ascending", "升序排列"), checked = sortAscending) {
                sortAscending = !sortAscending
                model.menuAction = model.tr("Toggled sort order", "已切换排序方向")
            },
            OreMenuItem(
                "pin",
                model.tr("Pin to toolbar", "固定到工具栏"),
                icon = { OreIcon(OreGlyph.Pin) },
                dividerBefore = true,
            ) {
                model.menuAction = model.tr("Pinned to toolbar", "已固定到工具栏")
            },
            OreMenuItem(
                "reset",
                model.tr("Reset view", "重置视图"),
                icon = { OreIcon(OreGlyph.Undo) },
                shortcut = "Ctrl+0",
                danger = true,
                dividerBefore = true,
            ) {
                showGrid = true
                sortAscending = true
                model.menuAction = model.tr("View reset", "已重置视图")
            },
        )
    ShowcaseScrollPage {
        ShowcasePageHeader(
            title = model.tr("Menu & Menu buttons", "弹出菜单与菜单按钮"),
            subtitle =
                model.tr(
                    "Flat transient menus, right-click context areas, standardized OreMenuButton triggers, and unified OreSplitButton combos.",
                    "扁平临时弹出菜单、右键菜单区域，以及标准化的菜单按钮（OreMenuButton）与连体拆分组合按钮（OreSplitButton）。",
                ),
            apiTag = "OreMenu · OreMenuButton · OreSplitButton",
        )
        ShowcaseGroup(
            title = model.tr("Menu buttons & Split combo buttons", "菜单按钮与连体拆分组合按钮"),
            description =
                model.tr(
                    "OreMenuButton manages expanded state and chevron flip automatically; OreSplitButton joins a primary action with a dropdown menu in one unified casing.",
                    "OreMenuButton 自动托管展开态与箭头翻转；OreSplitButton 将左侧高频主动作与右侧下拉菜单合为一体，方向键可上下导航。",
                ),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OreMenuButton(
                    text = model.tr("Open menu", "打开菜单"),
                    items = actions,
                    modifier = Modifier.componentBounds(model, "menu-button"),
                    style = OreButtonStyle.Secondary,
                )
                OreMenuButton(
                    text = model.tr("View options", "视图选项"),
                    items = viewOptions,
                    style = OreButtonStyle.Outlined,
                    leadingIcon = { OreIcon(OreGlyph.Sliders) },
                )
                OreSplitButton(
                    text = model.tr("Save", "保存"),
                    onClick = { model.menuAction = model.tr("Saved immediately", "已直接执行保存") },
                    items = actions,
                    style = OreButtonStyle.Primary,
                    leadingIcon = { OreIcon(OreGlyph.Save) },
                    menuDescription = model.tr("More save actions", "更多操作"),
                )
                OreSplitButton(
                    text = model.tr("Export", "导出"),
                    onClick = { model.menuAction = model.tr("Exported file", "已执行默认导出") },
                    items = viewOptions,
                    style = OreButtonStyle.Secondary,
                    menuDescription = model.tr("Export options", "导出选项"),
                )
            }
        }
        OreDivider()
        ShowcaseGroup(
            title = model.tr("Context menu region (OreContextMenuArea)", "右键菜单区域（OreContextMenuArea）"),
            description =
                model.tr(
                    "Right-click anywhere inside the target box below to spawn the menu at the cursor.",
                    "在下方目标区域任意位置点击鼠标右键，菜单将在指针处弹出。",
                ),
        ) {
            OreContextMenuArea(actions, Modifier.fillMaxWidth().height(84.dp).componentBounds(model, "menu-area")) {
                OreSurface(Modifier.fillMaxSize(), style = OreSurfaceStyle.Recessed) {
                    Column(
                        Modifier.fillMaxSize().padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        OreIcon(
                            OreGlyph.EllipsisVertical,
                            Modifier.size(14.dp),
                            colors[OreColors.mutedText],
                            Color.Transparent,
                        )
                        OreText(model.tr("Right-click this area", "右键点击此区域"))
                        OreText(
                            model.tr("Supports keyboard navigation after opening", "弹出后可直接用键盘方向键操作"),
                            style = OreTheme.typography.caption,
                            color = colors[OreColors.mutedText],
                        )
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                OreText(
                    model.tr("Last action:", "最近触发操作："),
                    style = OreTheme.typography.caption,
                    color = colors[OreColors.mutedText],
                )
                OreText(
                    model.menuAction.ifEmpty { "—" },
                    Modifier.componentBounds(model, "menu-result"),
                    style = OreTheme.typography.label,
                    color =
                        if (model.menuAction.isEmpty()) colors[OreColors.mutedText] else colors[OreColors.indicator],
                )
            }
        }
    }
}
