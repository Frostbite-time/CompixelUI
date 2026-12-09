package dev.compixel.demo.preview.pages

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.compixel.demo.preview.DemoModel
import dev.compixel.demo.preview.ShowcasePageHeader
import dev.compixel.ui.ore.button.OreButton
import dev.compixel.ui.ore.button.OreButtonStyle
import dev.compixel.ui.ore.display.OreGlyph
import dev.compixel.ui.ore.display.OreIcon
import dev.compixel.ui.ore.display.OreText
import dev.compixel.ui.ore.layout.OreSurface
import dev.compixel.ui.ore.layout.OreSurfaceStyle
import dev.compixel.ui.ore.navigation.OreListItem
import dev.compixel.ui.ore.scroll.OreScrollbar
import dev.compixel.ui.ore.selection.OreSegmentedButton
import dev.compixel.ui.ore.theme.OreColors
import dev.compixel.ui.ore.theme.OreTheme

private data class DemoDeviceRow(
    val id: Int,
    val nameEn: String,
    val nameZh: String,
    val detailEn: String,
    val detailZh: String,
    val metric: String,
    val glyph: OreGlyph?,
    val enabled: Boolean = true,
)

private val demoListRows =
    listOf(
        DemoDeviceRow(
            0,
            "Core Router",
            "主路由器",
            "Wi-Fi 6 · 12 devices connected",
            "Wi-Fi 6 · 已连接 12 台设备",
            "ONLINE",
            null,
        ),
        DemoDeviceRow(
            1,
            "Cloud Drive",
            "云端网盘",
            "2 TB plan · 78% used",
            "2 TB 空间 · 已用 78%",
            "78%",
            OreGlyph.Folder,
        ),
        DemoDeviceRow(2, "Build Runner", "构建任务引擎", "6 workers active", "6 个工作线程运行中", "142/s", OreGlyph.Gear),
        DemoDeviceRow(3, "Download Manager", "下载管理器", "3 files downloading", "3 个文件正在下载", "64 MB/s", OreGlyph.Download),
        DemoDeviceRow(4, "Backup Uploader", "自动备份上传", "Nightly photo archive", "每日相册增量归档", "16 MB/s", OreGlyph.Upload),
        DemoDeviceRow(
            5,
            "Remote VPN Tunnel",
            "远程加密隧道",
            "Offline — certificate expired",
            "离线 — 证书已过期",
            "OFF",
            OreGlyph.Lock,
            enabled = false,
        ),
        DemoDeviceRow(
            6,
            "Project Notes",
            "项目笔记",
            "Markdown sync · 48 docs",
            "Markdown 同步 · 48 篇文档",
            "IDLE",
            OreGlyph.Document,
        ),
        DemoDeviceRow(
            7,
            "Invoice Archive",
            "账单与发票归档",
            "2026 Q4 reconciliation",
            "2026 第四季度核对中",
            "BUSY",
            OreGlyph.Document,
        ),
        DemoDeviceRow(
            8,
            "Media Player",
            "音乐播放器",
            "Focus playlist · 320 kbps",
            "专注歌单 · 播放中",
            "PLAY",
            OreGlyph.Play,
        ),
        DemoDeviceRow(9, "Podcast Queue", "播客队列", "Paused at 18:42", "暂停于 18:42", "IDLE", OreGlyph.Pause),
        DemoDeviceRow(10, "Smart Home Hub", "智能家居中枢", "Living room · 8 sensors", "客厅 · 8 个传感器在线", "24°C", null),
        DemoDeviceRow(
            11,
            "Legacy Printer (Locked)",
            "旧式打印机（已锁定）",
            "Disabled by administrator",
            "已被管理员禁用",
            "LOCK",
            OreGlyph.Lock,
            enabled = false,
        ),
        DemoDeviceRow(
            12,
            "Reading List",
            "稍后阅读书签",
            "Articles · Recipes · Guides",
            "文章 · 食谱 · 教程",
            "24",
            OreGlyph.Bookmark,
        ),
        DemoDeviceRow(
            13,
            "Local Snapshot",
            "本地系统快照",
            "Standby · saved 10m ago",
            "就绪 · 10 分钟前已保存",
            "RDY",
            OreGlyph.Save,
        ),
        DemoDeviceRow(
            14,
            "Favorites Index",
            "收藏夹索引",
            "Threshold: 500 items",
            "上限：500 条收藏",
            "HIGH",
            OreGlyph.Star,
        ),
        DemoDeviceRow(
            15,
            "Webhook Relay",
            "消息推送网关",
            "Active · 120 events/min",
            "运行中 · 120 条/分钟",
            "120/m",
            OreGlyph.Link,
        ),
    )

@Composable
internal fun ListsPage(model: DemoModel) {
    val colors = OreTheme.colors
    var inspectedRow by remember { mutableStateOf<Int?>(null) }
    val list = rememberLazyListState()
    val selectedDevice = demoListRows.firstOrNull { it.id == model.selected } ?: demoListRows.first()
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        ShowcasePageHeader(
            title = model.tr("List", "列表"),
            subtitle =
                model.tr(
                    "Borderless zebra or plain rows with leading accent selection bar, disabled rows, and trailing actions.",
                    "无边框斑马纹 / 纯净行、左侧选中强调条、禁用行与行尾紧凑操作。",
                ),
            apiTag = "OreListItem",
        )
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OreSegmentedButton(
                options = listOf(model.tr("Zebra striped", "斑马纹"), model.tr("Plain", "无斑马纹")),
                selectedIndex = if (model.listZebra) 0 else 1,
                onSelectionChange = { model.listZebra = it == 0 },
                modifier = Modifier.weight(1f),
            )
            OreSegmentedButton(
                options =
                    listOf(
                        model.tr("Single-line", "紧凑单行"),
                        model.tr("Detailed", "双行 + 操作"),
                        model.tr("Read-only", "只读行"),
                    ),
                selectedIndex = model.listDensityMode.coerceIn(0, 2),
                onSelectionChange = { model.listDensityMode = it },
                modifier = Modifier.weight(1.5f),
            )
        }
        OreSurface(Modifier.weight(1f).fillMaxWidth(), style = OreSurfaceStyle.Recessed) {
            Box(Modifier.fillMaxSize().padding(3.dp)) {
                LazyColumn(
                    Modifier.fillMaxSize().padding(end = OreTheme.metrics.scrollbarWidth + 3.dp),
                    state = list,
                    verticalArrangement = Arrangement.spacedBy(0.dp),
                ) {
                    itemsIndexed(demoListRows, key = { _, row -> row.id }) { index, device ->
                        val readOnly = model.listDensityMode == 2
                        val isSelected = !readOnly && model.selected == device.id
                        OreListItem(
                            selected = isSelected,
                            onClick = if (readOnly) null else ({ model.selected = device.id }),
                            modifier = Modifier.fillMaxWidth(),
                            enabled = if (readOnly) true else device.enabled,
                            striped = model.listZebra && index % 2 == 1,
                        ) {
                            if (device.glyph == null) {
                                OreIcon(DemoNetworkArt, Modifier.size(12.dp))
                            } else {
                                OreIcon(device.glyph, Modifier.size(11.dp), shadowColor = Color.Transparent)
                            }
                            if (model.listDensityMode == 0 || readOnly) {
                                OreText(
                                    model.tr(device.nameEn, device.nameZh),
                                    Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                OreText(
                                    device.metric,
                                    style = OreTheme.typography.mono,
                                    color =
                                        if (readOnly || device.enabled) colors[OreColors.mutedText]
                                        else colors[OreColors.disabledText],
                                )
                            } else {
                                Column(Modifier.weight(1f)) {
                                    OreText(
                                        model.tr(device.nameEn, device.nameZh),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    OreText(
                                        model.tr(device.detailEn, device.detailZh),
                                        style = OreTheme.typography.caption,
                                        color =
                                            if (device.enabled) colors[OreColors.mutedText]
                                            else colors[OreColors.disabledText],
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                OreText(
                                    device.metric,
                                    style = OreTheme.typography.mono,
                                    color =
                                        if (device.enabled) colors[OreColors.mutedText]
                                        else colors[OreColors.disabledText],
                                )
                                OreButton(
                                    model.tr("Inspect", "查看"),
                                    {
                                        model.selected = device.id
                                        inspectedRow = device.id
                                    },
                                    enabled = device.enabled,
                                    style =
                                        if (isSelected) OreButtonStyle.InlinePrimary else OreButtonStyle.InlineTonal,
                                )
                            }
                        }
                    }
                }
                OreScrollbar(list, Modifier.align(Alignment.CenterEnd).fillMaxHeight())
            }
        }
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OreText(
                model.tr("Selected: ", "当前选中：") + model.tr(selectedDevice.nameEn, selectedDevice.nameZh),
                style = OreTheme.typography.caption,
                color = colors[OreColors.mutedText],
            )
            if (inspectedRow != null) {
                val target = demoListRows.firstOrNull { it.id == inspectedRow }
                if (target != null) {
                    OreText(
                        model.tr("Inspected: ", "已查看：") + model.tr(target.nameEn, target.nameZh),
                        style = OreTheme.typography.caption,
                        color = colors[OreColors.indicator],
                    )
                }
            }
        }
    }
}
