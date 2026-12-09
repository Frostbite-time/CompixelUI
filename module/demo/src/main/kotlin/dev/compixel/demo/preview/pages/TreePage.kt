package dev.compixel.demo.preview.pages

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.compixel.demo.preview.DemoModel
import dev.compixel.demo.preview.ShowcasePageHeader
import dev.compixel.demo.preview.componentBounds
import dev.compixel.ui.ore.button.OreButton
import dev.compixel.ui.ore.button.OreButtonStyle
import dev.compixel.ui.ore.display.OreGlyph
import dev.compixel.ui.ore.display.OreIcon
import dev.compixel.ui.ore.display.OreText
import dev.compixel.ui.ore.navigation.OreTreeNode
import dev.compixel.ui.ore.navigation.OreTreeView
import dev.compixel.ui.ore.selection.OreCheckbox
import dev.compixel.ui.ore.theme.OreColors
import dev.compixel.ui.ore.theme.OreTheme

private fun buildDemoTreeNodes(model: DemoModel): List<OreTreeNode> {
    if (model.largeTree) {
        // Real 3-level nested hierarchy (~1,000+ nodes: 16 Groups × 8 Folders × 8 Files), NOT a flat list.
        return List(16) { r ->
            val groupId = if (r == 0) "world" else "group-$r"
            val groupLabel = if (r == 0) model.tr("Workspace (Group 0)", "工作区（分组 0）") else model.tr("Group $r", "分组 $r")
            OreTreeNode(
                groupId,
                groupLabel,
                List(8) { s ->
                    OreTreeNode(
                        "$groupId-s$s",
                        model.tr("Folder $r.$s", "目录 $r.$s"),
                        List(8) { n ->
                            OreTreeNode(
                                "$groupId-s$s-n$n",
                                model.tr("Document $r.$s.$n", "文档 $r.$s.$n"),
                                enabled = !(s == 2 && n == 3),
                            )
                        },
                    )
                },
            )
        }
    }
    return listOf(
        OreTreeNode(
            "world",
            model.tr("Workspace", "工作区配置"),
            listOf(
                OreTreeNode("general", model.tr("General", "通用设置")),
                OreTreeNode(
                    "render",
                    model.tr("Appearance", "外观与显示"),
                    listOf(
                        OreTreeNode("lighting", model.tr("Color Theme", "主题配色")),
                        OreTreeNode("particles", model.tr("Animations", "交互动效")),
                        OreTreeNode("shaders", model.tr("Font & Scale", "字体与缩放")),
                    ),
                ),
                OreTreeNode(
                    "modules",
                    model.tr("Modules", "功能模块"),
                    listOf(
                        OreTreeNode("editor", model.tr("Code Editor", "代码编辑器")),
                        OreTreeNode("terminal", model.tr("Terminal", "内置终端")),
                        OreTreeNode("explorer", model.tr("File Explorer", "文件浏览器")),
                    ),
                ),
                OreTreeNode("server", model.tr("Admin Policy (locked)", "管理员策略（已锁定）"), enabled = false),
            ),
        ),
        OreTreeNode(
            "packs",
            model.tr("Extensions", "扩展与主题包"),
            listOf(
                OreTreeNode("pack-ore", model.tr("CompixelUI Ore Theme", "CompixelUI Ore 主题")),
                OreTreeNode("pack-icons", model.tr("16px SVG Icon Atlas", "16px 矢量图标集")),
                OreTreeNode("pack-fonts", model.tr("Compixel Pixel & Modern", "Compixel 像素 / 现代字体")),
            ),
        ),
        OreTreeNode(
            "network",
            model.tr("Cloud Services", "云端服务"),
            listOf(
                OreTreeNode("net-cells", model.tr("File Storage (10)", "云盘空间（10）")),
                OreTreeNode("net-cpus", model.tr("Worker Nodes (4)", "工作节点（4）")),
                OreTreeNode("net-buses", model.tr("Sync Channels", "同步通道")),
            ),
        ),
    )
}

private fun collectBranchIds(nodes: List<OreTreeNode>, out: MutableSet<String>) {
    for (node in nodes) {
        if (node.children.isNotEmpty()) {
            out += node.id
            collectBranchIds(node.children, out)
        }
    }
}

@Composable
internal fun TreePage(model: DemoModel) {
    val colors = OreTheme.colors
    val nodes = remember(model.locale, model.largeTree) { buildDemoTreeNodes(model) }
    val allBranchIds = remember(nodes) { buildSet { collectBranchIds(nodes, this) } }
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        ShowcasePageHeader(
            title = model.tr("Tree view", "树形视图"),
            subtitle =
                model.tr(
                    "Multi-level hierarchical tree with disclosure carets, contextual icons, disabled leaves, and full keyboard navigation.",
                    "多级层级树视图：支持折叠箭头、节点图标、禁用分支、键盘方向键展开/收起与大规模嵌套树。",
                ),
            apiTag = "OreTreeView",
        )
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OreButton(
                model.tr("Expand all", "全部展开"),
                { model.expandedTree = allBranchIds },
                style = OreButtonStyle.InlineTonal,
            )
            OreButton(
                model.tr("Collapse all", "全部折叠"),
                { model.expandedTree = emptySet() },
                style = OreButtonStyle.InlineTonal,
            )
            OreCheckbox(model.treeZebra, { model.treeZebra = it }, label = model.tr("Zebra rows", "斑马纹"))
            OreCheckbox(
                model.largeTree,
                { next ->
                    model.largeTree = next
                    if (next) model.expandedTree = setOf("world", "world-s0")
                    else model.expandedTree = setOf("world", "render", "packs")
                },
                label = model.tr("Deep tree (1,000+)", "大规模嵌套树（1,000+）"),
            )
        }
        OreTreeView(
            nodes = nodes,
            selectedId = model.treeSelection,
            onSelectionChange = { model.treeSelection = it },
            expandedIds = model.expandedTree,
            onExpandedChange = { id, open ->
                model.expandedTree = if (open) model.expandedTree + id else model.expandedTree - id
            },
            modifier = Modifier.weight(1f).fillMaxWidth().componentBounds(model, "tree"),
            striped = model.treeZebra,
            nodeContent = { node ->
                val icon =
                    when {
                        !node.enabled -> OreGlyph.Lock
                        node.children.isNotEmpty() -> OreGlyph.Folder
                        else -> OreGlyph.Document
                    }
                OreIcon(icon, Modifier.size(10.dp), shadowColor = Color.Transparent)
                OreText(
                    node.label,
                    Modifier.weight(1f).componentBounds(model, "tree-${node.id}"),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (node.children.isNotEmpty()) {
                    OreText(
                        "${node.children.size}",
                        style = OreTheme.typography.caption,
                        color = colors[OreColors.mutedText],
                    )
                }
            },
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            OreText(
                model.tr("Selected node: ", "已选节点：") + (model.treeSelection ?: "—"),
                style = OreTheme.typography.caption,
                color = colors[OreColors.mutedText],
            )
            OreText(
                model.tr("←/→ expand & collapse · ↑/↓ move · Enter select", "←/→ 展开折叠 · ↑/↓ 移动 · Enter 选择"),
                style = OreTheme.typography.caption,
                color = colors[OreColors.mutedText],
            )
        }
    }
}
