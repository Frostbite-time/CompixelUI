package dev.compixel.demo.preview.pages

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import dev.compixel.demo.preview.demoBounds
import dev.compixel.ui.ore.button.OreButton
import dev.compixel.ui.ore.button.OreButtonStyle
import dev.compixel.ui.ore.display.OreBadge
import dev.compixel.ui.ore.display.OreDataTable
import dev.compixel.ui.ore.display.OreGlyph
import dev.compixel.ui.ore.display.OreIcon
import dev.compixel.ui.ore.display.OreMultiSelectDataTable
import dev.compixel.ui.ore.display.OreSingleSelectDataTable
import dev.compixel.ui.ore.display.OreTableColumn
import dev.compixel.ui.ore.display.OreTableSort
import dev.compixel.ui.ore.display.OreText
import dev.compixel.ui.ore.display.OreTone
import dev.compixel.ui.ore.display.oreSortableColumn
import dev.compixel.ui.ore.input.OreTextField
import dev.compixel.ui.ore.selection.OreCheckbox
import dev.compixel.ui.ore.selection.OreSegmentedButton
import dev.compixel.ui.ore.theme.OreColors
import dev.compixel.ui.ore.theme.OreTheme

private data class DemoServiceRow(
    val id: String,
    val nameEn: String,
    val nameZh: String,
    val cpu: Int,
    val memoryMb: Int,
    val statusEn: String,
    val statusZh: String,
    val tone: OreTone,
)

private val demoServices =
    listOf(
        DemoServiceRow("api-gateway", "API Gateway", "API 网关", 94, 480, "High", "高负载", OreTone.Warning),
        DemoServiceRow("auth-service", "Auth Service", "认证服务", 36, 120, "Running", "运行中", OreTone.Success),
        DemoServiceRow("search-index", "Search Indexer", "搜索索引", 68, 240, "Running", "运行中", OreTone.Success),
        DemoServiceRow("mail-worker", "Mail Worker", "邮件队列", 12, 60, "Idle", "空闲", OreTone.Neutral),
        DemoServiceRow("media-encoder", "Media Encoder", "媒体转码", 100, 520, "Overload", "过载", OreTone.Danger),
        DemoServiceRow("cache-store", "Cache Store", "缓存服务", 54, 320, "Running", "运行中", OreTone.Success),
        DemoServiceRow("backup-sync", "Backup Sync", "自动备份", 81, 160, "Syncing", "同步中", OreTone.Info),
        DemoServiceRow("log-collector", "Log Collector", "日志采集", 29, 110, "Running", "运行中", OreTone.Success),
        DemoServiceRow("metrics-hub", "Metrics Hub", "监控指标", 44, 190, "Running", "运行中", OreTone.Success),
        DemoServiceRow("cdn-edge", "CDN Edge", "边缘缓存", 63, 275, "Running", "运行中", OreTone.Success),
        DemoServiceRow("task-runner", "Task Runner", "定时调度", 18, 85, "Idle", "空闲", OreTone.Neutral),
    )

@Composable
internal fun DataTablePage(model: DemoModel) {
    val colors = OreTheme.colors
    var showSearch by remember { mutableStateOf(true) }
    var showSelectionBar by remember { mutableStateOf(true) }
    var sortable by remember { mutableStateOf(true) }
    var sort by remember { mutableStateOf<OreTableSort?>(null) }

    val filtered =
        remember(model.dataTableFilter, showSearch, model.locale) {
            val q = if (showSearch) model.dataTableFilter.trim() else ""
            if (q.isEmpty()) demoServices
            else demoServices.filter { it.nameEn.contains(q, true) || it.nameZh.contains(q, true) }
        }

    fun togglePaused(ids: Collection<Any>) {
        if (ids.isEmpty()) return
        val allPaused = ids.all { it in model.dataTablePaused }
        model.dataTablePaused = if (allPaused) model.dataTablePaused - ids.toSet() else model.dataTablePaused + ids
    }

    val columns =
        listOf(
            if (sortable) {
                oreSortableColumn<DemoServiceRow, String>(
                    id = "name",
                    header = model.tr("Service", "服务名称"),
                    sortBy = { model.tr(it.nameEn, it.nameZh) },
                    weight = 1.6f,
                ) {
                    OreText(model.tr(it.nameEn, it.nameZh), maxLines = 1)
                }
            } else {
                OreTableColumn<DemoServiceRow>(
                    id = "name",
                    header = model.tr("Service", "服务名称"),
                    weight = 1.6f,
                ) {
                    OreText(model.tr(it.nameEn, it.nameZh), maxLines = 1)
                }
            },
            if (sortable) {
                oreSortableColumn<DemoServiceRow, Int>(
                    id = "cpu",
                    header = model.tr("CPU", "CPU"),
                    sortBy = { it.cpu },
                    width = 48.dp,
                    alignment = Alignment.End,
                ) {
                    OreText("${it.cpu}%", style = OreTheme.typography.mono)
                }
            } else {
                OreTableColumn<DemoServiceRow>(
                    id = "cpu",
                    header = model.tr("CPU", "CPU"),
                    width = 48.dp,
                    alignment = Alignment.End,
                ) {
                    OreText("${it.cpu}%", style = OreTheme.typography.mono)
                }
            },
            if (sortable) {
                oreSortableColumn<DemoServiceRow, Int>(
                    id = "memory",
                    header = model.tr("Mem", "内存"),
                    sortBy = { it.memoryMb },
                    width = 56.dp,
                    alignment = Alignment.End,
                ) {
                    OreText("${it.memoryMb}M", style = OreTheme.typography.mono, color = colors[OreColors.mutedText])
                }
            } else {
                OreTableColumn<DemoServiceRow>(
                    id = "memory",
                    header = model.tr("Mem", "内存"),
                    width = 56.dp,
                    alignment = Alignment.End,
                ) {
                    OreText("${it.memoryMb}M", style = OreTheme.typography.mono, color = colors[OreColors.mutedText])
                }
            },
            OreTableColumn<DemoServiceRow>(
                id = "status",
                header = model.tr("Status", "状态"),
                width = 54.dp,
                alignment = Alignment.End,
            ) { row ->
                val paused = row.id in model.dataTablePaused
                OreBadge(
                    text = if (paused) model.tr("Paused", "已暂停") else model.tr(row.statusEn, row.statusZh),
                    tone = if (paused) OreTone.Neutral else row.tone,
                )
            },
        )

    val toolbarSlot: (@Composable androidx.compose.foundation.layout.RowScope.() -> Unit)? =
        if (showSearch) {
            {
                OreTextField(
                    value = model.dataTableFilter,
                    onValueChange = { model.dataTableFilter = it },
                    modifier = Modifier.weight(1f).demoBounds(model, "datatable-search"),
                    placeholder = model.tr("Filter services...", "筛选服务..."),
                    leadingIcon = { OreIcon(OreGlyph.MagnifyingGlass) },
                )
                OreText(
                    "${filtered.size} " + model.tr("rows", "项"),
                    style = OreTheme.typography.caption,
                    color = colors[OreColors.mutedText],
                )
            }
        } else {
            null
        }

    val activeSort = if (sortable) sort else null
    val apiTag =
        when (model.dataTableSelectionMode) {
            0 -> "OreDataTable"
            1 -> "OreSingleSelectDataTable"
            else -> "OreMultiSelectDataTable"
        }

    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ShowcasePageHeader(
            title = model.tr("Data table", "数据表格"),
            subtitle =
                model.tr(
                    "Shared table engine composed into base, single-select, and multi-select variants with configurable search, selection bar, and header sorting.",
                    "共享同一底层表格内核，按需组合基础表、单选表与多选表，支持灵活开关搜索栏、已选操作栏与表头排序。",
                ),
            apiTag = apiTag,
        )
        OreSegmentedButton(
            options =
                listOf(
                    model.tr("No selection", "无选择"),
                    model.tr("Single select", "单选"),
                    model.tr("Multi select", "多选"),
                ),
            selectedIndex = model.dataTableSelectionMode,
            onSelectionChange = { model.dataTableSelectionMode = it },
            modifier = Modifier.fillMaxWidth().demoBounds(model, "datatable-mode"),
        )
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OreCheckbox(showSearch, { showSearch = it }, label = model.tr("Search bar", "搜索框"))
            OreCheckbox(
                showSelectionBar,
                { showSelectionBar = it },
                enabled = model.dataTableSelectionMode != 0,
                label = model.tr("Selection bar", "已选栏"),
            )
            OreCheckbox(sortable, { sortable = it }, label = model.tr("Header sort", "表头排序"))
        }
        when (model.dataTableSelectionMode) {
            0 ->
                OreDataTable(
                    items = filtered,
                    columns = columns,
                    key = { it.id },
                    modifier = Modifier.fillMaxWidth().weight(1f).demoBounds(model, "datatable-table"),
                    sort = activeSort,
                    onSortChange = { sort = it },
                    toolbar = toolbarSlot,
                )
            1 ->
                OreSingleSelectDataTable(
                    items = filtered,
                    columns = columns,
                    key = { it.id },
                    selectedKey = model.dataTableSingleSelected,
                    onSelectionChange = { model.dataTableSingleSelected = it },
                    modifier = Modifier.fillMaxWidth().weight(1f).demoBounds(model, "datatable-table"),
                    sort = activeSort,
                    onSortChange = { sort = it },
                    toolbar = toolbarSlot,
                    selectionActions =
                        if (showSelectionBar) {
                            { selectedKey, clear ->
                                val isPaused = selectedKey != null && selectedKey in model.dataTablePaused
                                OreButton(
                                    if (isPaused) model.tr("Resume", "恢复") else model.tr("Pause", "暂停"),
                                    { selectedKey?.let { togglePaused(listOf(it)) } },
                                    enabled = selectedKey != null,
                                    style = OreButtonStyle.InlinePrimary,
                                    leadingIcon = { OreIcon(if (isPaused) OreGlyph.Play else OreGlyph.Pause) },
                                )
                                OreButton(
                                    model.tr("Clear", "取消"),
                                    clear,
                                    enabled = selectedKey != null,
                                    style = OreButtonStyle.InlineTonal,
                                )
                            }
                        } else {
                            null
                        },
                    selectionSummary = { key ->
                        val row = demoServices.firstOrNull { it.id == key }
                        if (row != null) {
                            model.tr("Selected: ${row.nameEn}", "已选：${row.nameZh}")
                        } else {
                            model.tr("None selected", "未选择")
                        }
                    },
                )
            else ->
                OreMultiSelectDataTable(
                    items = filtered,
                    columns = columns,
                    key = { it.id },
                    modifier = Modifier.fillMaxWidth().weight(1f).demoBounds(model, "datatable-table"),
                    selectedKeys = model.dataTableSelected,
                    onSelectionChange = { model.dataTableSelected = it },
                    sort = activeSort,
                    onSortChange = { sort = it },
                    toolbar = toolbarSlot,
                    batchActions =
                        if (showSelectionBar) {
                            { count, clear ->
                                val allPaused = count > 0 && model.dataTableSelected.all { it in model.dataTablePaused }
                                OreButton(
                                    if (allPaused) model.tr("Resume", "批量恢复") else model.tr("Pause", "批量暂停"),
                                    { togglePaused(model.dataTableSelected) },
                                    Modifier.demoBounds(model, "datatable-pause"),
                                    enabled = count > 0,
                                    style = OreButtonStyle.InlinePrimary,
                                    leadingIcon = { OreIcon(if (allPaused) OreGlyph.Play else OreGlyph.Pause) },
                                )
                                OreButton(
                                    model.tr("Cancel", "取消"),
                                    clear,
                                    enabled = count > 0,
                                    style = OreButtonStyle.InlineTonal,
                                )
                            }
                        } else {
                            null
                        },
                    selectionSummary = { n -> model.tr("$n selected", "已选 $n 项") },
                )
        }
    }
}
