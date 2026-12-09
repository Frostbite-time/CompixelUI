package dev.compixel.demo.preview.pages

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.compixel.demo.preview.DemoModel
import dev.compixel.demo.preview.ShowcaseGroup
import dev.compixel.demo.preview.ShowcasePageHeader
import dev.compixel.demo.preview.ShowcaseScrollPage
import dev.compixel.ui.ore.button.OreButtonStyle
import dev.compixel.ui.ore.button.OreIconButton
import dev.compixel.ui.ore.display.OreGlyph
import dev.compixel.ui.ore.display.OreIcon
import dev.compixel.ui.ore.display.OreText
import dev.compixel.ui.ore.input.OreSlider
import dev.compixel.ui.ore.layout.OreDivider
import dev.compixel.ui.ore.layout.OreSurface
import dev.compixel.ui.ore.layout.OreSurfaceStyle
import dev.compixel.ui.ore.navigation.OreBreadcrumb
import dev.compixel.ui.ore.navigation.OreListItem
import dev.compixel.ui.ore.selection.OreSegmentedButton
import dev.compixel.ui.ore.theme.OreColors
import dev.compixel.ui.ore.theme.OreTheme
import kotlin.math.roundToInt

private data class DemoPathNode(
    val id: String,
    val en: String,
    val zh: String,
    val isFolder: Boolean = true,
    val metaEn: String = "",
    val metaZh: String = "",
    val children: List<DemoPathNode> = emptyList(),
)

private val demoHierarchyRoot =
    DemoPathNode(
        id = "root",
        en = "This PC",
        zh = "此电脑",
        children =
            listOf(
                DemoPathNode(
                    id = "projects",
                    en = "Projects",
                    zh = "项目目录",
                    children =
                        listOf(
                            DemoPathNode(
                                id = "app",
                                en = "NotesApp",
                                zh = "笔记应用",
                                children =
                                    listOf(
                                        DemoPathNode(
                                            id = "src",
                                            en = "Source Code",
                                            zh = "源代码",
                                            children =
                                                listOf(
                                                    DemoPathNode(
                                                        id = "ui",
                                                        en = "UI Components",
                                                        zh = "界面组件",
                                                        children =
                                                            listOf(
                                                                DemoPathNode(
                                                                    id = "navigation",
                                                                    en = "Navigation",
                                                                    zh = "导航模块",
                                                                    children =
                                                                        listOf(
                                                                            DemoPathNode(
                                                                                id = "breadcrumb",
                                                                                en = "Breadcrumb",
                                                                                zh = "面包屑目录",
                                                                                children =
                                                                                    listOf(
                                                                                        DemoPathNode(
                                                                                            id = "themes",
                                                                                            en = "Style Presets",
                                                                                            zh = "样式预设",
                                                                                            children =
                                                                                                listOf(
                                                                                                    DemoPathNode(
                                                                                                        id =
                                                                                                            "dark-theme",
                                                                                                        en =
                                                                                                            "default_theme.json",
                                                                                                        zh =
                                                                                                            "default_theme.json",
                                                                                                        isFolder =
                                                                                                            false,
                                                                                                        metaEn =
                                                                                                            "Config · 2.4 KB",
                                                                                                        metaZh =
                                                                                                            "配置 · 2.4 KB",
                                                                                                    ),
                                                                                                    DemoPathNode(
                                                                                                        id =
                                                                                                            "light-theme",
                                                                                                        en =
                                                                                                            "light_theme.json",
                                                                                                        zh =
                                                                                                            "light_theme.json",
                                                                                                        isFolder =
                                                                                                            false,
                                                                                                        metaEn =
                                                                                                            "Config · 1.7 KB",
                                                                                                        metaZh =
                                                                                                            "配置 · 1.7 KB",
                                                                                                    ),
                                                                                                    DemoPathNode(
                                                                                                        id =
                                                                                                            "layout-tokens",
                                                                                                        en =
                                                                                                            "layout_tokens.css",
                                                                                                        zh =
                                                                                                            "layout_tokens.css",
                                                                                                        isFolder =
                                                                                                            false,
                                                                                                        metaEn =
                                                                                                            "Style · 890 B",
                                                                                                        metaZh =
                                                                                                            "样式 · 890 B",
                                                                                                    ),
                                                                                                ),
                                                                                        ),
                                                                                        DemoPathNode(
                                                                                            id = "breadcrumb-bar",
                                                                                            en = "BreadcrumbBar.kt",
                                                                                            zh = "BreadcrumbBar.kt",
                                                                                            isFolder = false,
                                                                                            metaEn = "Source · 5.4 KB",
                                                                                            metaZh = "源码 · 5.4 KB",
                                                                                        ),
                                                                                    ),
                                                                            ),
                                                                            DemoPathNode(
                                                                                id = "sidebar-kt",
                                                                                en = "Sidebar.kt",
                                                                                zh = "Sidebar.kt",
                                                                                isFolder = false,
                                                                                metaEn = "Source · 3.2 KB",
                                                                                metaZh = "源码 · 3.2 KB",
                                                                            ),
                                                                        ),
                                                                ),
                                                                DemoPathNode(
                                                                    id = "theme-kt",
                                                                    en = "Theme.kt",
                                                                    zh = "Theme.kt",
                                                                    isFolder = false,
                                                                    metaEn = "Source · 2.9 KB",
                                                                    metaZh = "源码 · 2.9 KB",
                                                                ),
                                                            ),
                                                    ),
                                                    DemoPathNode(
                                                        id = "utils",
                                                        en = "Utilities",
                                                        zh = "工具函数",
                                                        children =
                                                            listOf(
                                                                DemoPathNode(
                                                                    id = "date-format",
                                                                    en = "DateFormat.kt",
                                                                    zh = "DateFormat.kt",
                                                                    isFolder = false,
                                                                    metaEn = "Source · 1.5 KB",
                                                                    metaZh = "源码 · 1.5 KB",
                                                                ),
                                                                DemoPathNode(
                                                                    id = "file-hash",
                                                                    en = "FileHash.kt",
                                                                    zh = "FileHash.kt",
                                                                    isFolder = false,
                                                                    metaEn = "Source · 1.2 KB",
                                                                    metaZh = "源码 · 1.2 KB",
                                                                ),
                                                            ),
                                                    ),
                                                    DemoPathNode(
                                                        id = "main-kt",
                                                        en = "Main.kt",
                                                        zh = "Main.kt",
                                                        isFolder = false,
                                                        metaEn = "Source · 4.1 KB",
                                                        metaZh = "源码 · 4.1 KB",
                                                    ),
                                                ),
                                        ),
                                        DemoPathNode(
                                            id = "assets",
                                            en = "Static Assets",
                                            zh = "静态资源",
                                            children =
                                                listOf(
                                                    DemoPathNode(
                                                        id = "app-icon",
                                                        en = "app_icon.svg",
                                                        zh = "app_icon.svg",
                                                        isFolder = false,
                                                        metaEn = "Vector · 1.5 KB",
                                                        metaZh = "矢量 · 1.5 KB",
                                                    ),
                                                    DemoPathNode(
                                                        id = "splash-banner",
                                                        en = "splash_banner.png",
                                                        zh = "splash_banner.png",
                                                        isFolder = false,
                                                        metaEn = "Image · 48.2 KB",
                                                        metaZh = "图片 · 48.2 KB",
                                                    ),
                                                ),
                                        ),
                                        DemoPathNode(
                                            id = "package-json",
                                            en = "package.json",
                                            zh = "package.json",
                                            isFolder = false,
                                            metaEn = "Config · 1.8 KB",
                                            metaZh = "配置 · 1.8 KB",
                                        ),
                                    ),
                            ),
                            DemoPathNode(
                                id = "gallery",
                                en = "Photo Gallery",
                                zh = "相册整理",
                                children =
                                    listOf(
                                        DemoPathNode(
                                            id = "album-index",
                                            en = "album_index.json",
                                            zh = "album_index.json",
                                            isFolder = false,
                                            metaEn = "Config · 980 B",
                                            metaZh = "配置 · 980 B",
                                        ),
                                        DemoPathNode(
                                            id = "export-presets",
                                            en = "export_presets.cfg",
                                            zh = "export_presets.cfg",
                                            isFolder = false,
                                            metaEn = "Config · 1.4 KB",
                                            metaZh = "配置 · 1.4 KB",
                                        ),
                                    ),
                            ),
                            DemoPathNode(
                                id = "workspace-json",
                                en = "workspace.json",
                                zh = "workspace.json",
                                isFolder = false,
                                metaEn = "Config · 3.6 KB",
                                metaZh = "配置 · 3.6 KB",
                            ),
                        ),
                ),
                DemoPathNode(
                    id = "documents",
                    en = "Documents",
                    zh = "我的文档",
                    children =
                        listOf(
                            DemoPathNode(
                                id = "weekly-notes",
                                en = "weekly_notes.md",
                                zh = "weekly_notes.md",
                                isFolder = false,
                                metaEn = "Doc · 4.1 KB",
                                metaZh = "文档 · 4.1 KB",
                            ),
                            DemoPathNode(
                                id = "budget",
                                en = "budget_2026.csv",
                                zh = "budget_2026.csv",
                                isFolder = false,
                                metaEn = "Sheet · 12.4 KB",
                                metaZh = "表格 · 12.4 KB",
                            ),
                        ),
                ),
                DemoPathNode(
                    id = "readme",
                    en = "README.md",
                    zh = "README.md",
                    isFolder = false,
                    metaEn = "Doc · 5.6 KB",
                    metaZh = "文档 · 5.6 KB",
                ),
            ),
    )

private fun resolveNodePath(ids: List<String>): List<DemoPathNode> {
    val chain = mutableListOf(demoHierarchyRoot)
    var current = demoHierarchyRoot
    for (i in 1 until ids.size) {
        val next = current.children.firstOrNull { it.isFolder && it.id == ids[i] } ?: break
        chain += next
        current = next
    }
    return chain
}

@Composable
internal fun BreadcrumbPage(model: DemoModel) {
    val colors = OreTheme.colors
    var pathIds by remember { mutableStateOf(listOf("root", "projects", "app", "src")) }
    var selectedFileId by remember { mutableStateOf<String?>(null) }
    var collapseMode by remember { mutableIntStateOf(0) } // 0 = auto width, 1 = max 3, 2 = max 4
    var barWidthFraction by remember { mutableFloatStateOf(1f) }
    val chain = remember(pathIds) { resolveNodePath(pathIds) }
    val current = chain.last()
    val maxVisible: Int? =
        when (collapseMode) {
            0 -> null
            1 -> 3
            else -> 4
        }
    val selectedFile =
        remember(current, selectedFileId) {
            current.children.firstOrNull { !it.isFolder && it.id == selectedFileId }
        }

    ShowcaseScrollPage {
        ShowcasePageHeader(
            title = model.tr("Breadcrumb", "面包屑"),
            subtitle =
                model.tr(
                    "Single-line path trail that automatically collapses into `...` when exceeding available width.",
                    "单行路径导航：宽度超出容器时自动折叠中间层级进 `...` 下拉菜单，也可指定最大可见级数。",
                ),
            apiTag = "OreBreadcrumb",
        )
        ShowcaseGroup(
            title = model.tr("File explorer drill-down", "文件浏览器风格层级钻取"),
            description =
                model.tr(
                    "Click folders below to browse deeper, click any ancestor or `...` in the address bar to jump back, or drag the width slider to test automatic width collapsing.",
                    "点击下方文件夹进入子级、点击文件选中，点击地址栏父级或 `...` 跨级回跳；拖动宽度滑块可实时查看超宽自动折叠效果。",
                ),
        ) {
            OreSegmentedButton(
                options =
                    listOf(
                        model.tr("Auto width", "自动折叠"),
                        model.tr("Max 3", "限 3 级"),
                        model.tr("Max 4", "限 4 级"),
                    ),
                selectedIndex = collapseMode,
                onSelectionChange = { collapseMode = it },
                modifier = Modifier.fillMaxWidth(),
            )
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OreText(
                    model.tr("Explorer width", "模拟窗口宽度"),
                    style = OreTheme.typography.label,
                    color = colors[OreColors.mutedText],
                )
                OreSlider(
                    value = barWidthFraction,
                    onValueChange = { barWidthFraction = it },
                    modifier = Modifier.weight(1f),
                    valueRange = 0.45f..1f,
                )
                OreText(
                    "${(barWidthFraction * 100).roundToInt()}%",
                    style = OreTheme.typography.mono,
                    color = colors[OreColors.mutedText],
                )
            }
            OreSurface(Modifier.fillMaxWidth(barWidthFraction), style = OreSurfaceStyle.Flat) {
                Column(Modifier.fillMaxWidth()) {
                    // Explorer address bar: [↑] [Home] [ Recessed OreBreadcrumb ]
                    Row(
                        Modifier.fillMaxWidth().padding(6.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OreIconButton(
                            model.tr("Up one level", "返回上一级"),
                            {
                                if (pathIds.size > 1) {
                                    pathIds = pathIds.dropLast(1)
                                    selectedFileId = null
                                }
                            },
                            enabled = pathIds.size > 1,
                            style = OreButtonStyle.InlineTonal,
                        ) {
                            OreIcon(OreGlyph.ArrowUp)
                        }
                        OreIconButton(
                            model.tr("This PC", "此电脑"),
                            {
                                pathIds = listOf("root")
                                selectedFileId = null
                            },
                            enabled = pathIds.size > 1,
                            style = OreButtonStyle.InlineTonal,
                        ) {
                            OreIcon(OreGlyph.Home)
                        }
                        OreSurface(Modifier.weight(1f), style = OreSurfaceStyle.Recessed) {
                            Box(Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 3.dp)) {
                                OreBreadcrumb(
                                    items = chain,
                                    onSelect = { index ->
                                        pathIds = pathIds.take(index + 1)
                                        selectedFileId = null
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    itemLabel = { model.tr(it.en, it.zh) },
                                    maxVisibleItems = maxVisible,
                                )
                            }
                        }
                    }
                    OreDivider()
                    // Explorer Details column header
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 3.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OreText(
                            model.tr("Name", "名称"),
                            style = OreTheme.typography.caption,
                            color = colors[OreColors.mutedText],
                        )
                        OreText(
                            model.tr("Type / Size", "类型 / 大小"),
                            style = OreTheme.typography.caption,
                            color = colors[OreColors.mutedText],
                        )
                    }
                    OreDivider()
                    // Folder & file entries
                    current.children.forEachIndexed { index, entry ->
                        val isSelected = !entry.isFolder && selectedFileId == entry.id
                        OreListItem(
                            selected = isSelected,
                            onClick = {
                                if (entry.isFolder) {
                                    pathIds = pathIds + entry.id
                                    selectedFileId = null
                                } else {
                                    selectedFileId = entry.id
                                }
                            },
                            striped = index % 2 == 1,
                        ) {
                            OreIcon(
                                if (entry.isFolder) OreGlyph.Folder else OreGlyph.Document,
                                Modifier.size(10.dp),
                                color =
                                    if (entry.isFolder) colors[OreColors.indicator] else colors[OreColors.mutedText],
                            )
                            OreText(
                                model.tr(entry.en, entry.zh),
                                Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            val meta =
                                if (entry.isFolder) {
                                    model.tr("${entry.children.size} items", "${entry.children.size} 项")
                                } else {
                                    model.tr(entry.metaEn, entry.metaZh)
                                }
                            OreText(
                                meta,
                                style = OreTheme.typography.caption,
                                color = colors[OreColors.mutedText],
                                maxLines = 1,
                            )
                            if (entry.isFolder) {
                                OreIcon(OreGlyph.ChevronRight, Modifier.size(7.dp), color = colors[OreColors.mutedText])
                            }
                        }
                    }
                    OreDivider()
                    // Explorer status bar
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val statusText =
                            if (selectedFile != null) {
                                model.tr(
                                    "${current.children.size} items · Selected: ${selectedFile.en}",
                                    "共 ${current.children.size} 项 · 已选中：${selectedFile.zh}",
                                )
                            } else {
                                model.tr(
                                    "${current.children.size} items · Click a folder to open",
                                    "共 ${current.children.size} 项 · 点击文件夹进入下一级",
                                )
                            }
                        OreText(
                            statusText,
                            style = OreTheme.typography.caption,
                            color = colors[OreColors.mutedText],
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}
