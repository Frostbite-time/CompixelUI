package dev.compixel.demo.preview.pages

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.dp
import dev.compixel.demo.preview.DemoModel
import dev.compixel.demo.preview.ShowcaseGroup
import dev.compixel.demo.preview.ShowcasePageHeader
import dev.compixel.demo.preview.ShowcaseScrollPage
import dev.compixel.demo.preview.componentBounds
import dev.compixel.ui.ore.button.OreButton
import dev.compixel.ui.ore.button.OreButtonStyle
import dev.compixel.ui.ore.display.OreGlyph
import dev.compixel.ui.ore.display.OreIcon
import dev.compixel.ui.ore.display.OreText
import dev.compixel.ui.ore.layout.OreDivider
import dev.compixel.ui.ore.selection.OreCheckbox
import dev.compixel.ui.ore.selection.OreChip
import dev.compixel.ui.ore.selection.OreChipGroup
import dev.compixel.ui.ore.selection.OreRadioButton
import dev.compixel.ui.ore.selection.OreSegmentedButton
import dev.compixel.ui.ore.selection.OreSelect
import dev.compixel.ui.ore.theme.OreColors
import dev.compixel.ui.ore.theme.OreTheme

@Composable
internal fun SelectionPage(model: DemoModel) {
    val choices = listOf(model.tr("Low", "低"), model.tr("Medium", "中"), model.tr("High", "高"), model.tr("Ultra", "极高"))
    var dismissedTags by remember { mutableStateOf(setOf<Int>()) }
    val colors = OreTheme.colors
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val twoColumns = maxWidth >= 320.dp
        ShowcaseScrollPage {
            ShowcasePageHeader(
                title = model.tr("Selection & Select", "选择控件集"),
                subtitle =
                    model.tr(
                        "Dropdown select, pixel-diamond radio group, segmented control, filter chips, and boolean/tri-state checkboxes.",
                        "下拉框、像素菱形单选框、分段切换、多选/可关闭筛选标签与二态/三态复选框。",
                    ),
                apiTag = "Select · Radio · Checkbox · Chip",
            )
            @Composable
            fun SelectAndRadioColumn(colModifier: Modifier) {
                Column(colModifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ShowcaseGroup(title = model.tr("Dropdown (OreSelect)", "下拉选择（OreSelect）")) {
                        OreSelect(
                            choices.indices.toList(),
                            model.choice,
                            { model.choice = it },
                            Modifier.fillMaxWidth().componentBounds(model, "choices-select"),
                            optionLabel = { choices[it] },
                        )
                        OreSelect(
                            choices.indices.toList(),
                            model.choice,
                            {},
                            Modifier.fillMaxWidth(),
                            enabled = false,
                            optionLabel = { "${choices[it]} (${model.tr("Disabled", "禁用")})" },
                        )
                    }
                    ShowcaseGroup(title = model.tr("Radio group (OreRadioButton)", "单选框组（OreRadioButton）")) {
                        Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            choices.forEachIndexed { index, text ->
                                OreRadioButton(
                                    model.choice == index,
                                    { model.choice = index },
                                    Modifier.componentBounds(model, "radio-$index"),
                                    label = text,
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OreRadioButton(false, {}, enabled = false, label = model.tr("Disabled", "禁用"))
                            OreRadioButton(true, {}, enabled = false, label = model.tr("Disabled selected", "禁用选中"))
                        }
                    }
                }
            }
            @Composable
            fun SegmentedChipsAndTriStateColumn(colModifier: Modifier) {
                Column(colModifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ShowcaseGroup(title = model.tr("Segmented (OreSegmentedButton)", "分段选择（OreSegmentedButton）")) {
                        OreSegmentedButton(
                            choices,
                            model.choice,
                            { model.choice = it },
                            Modifier.fillMaxWidth().componentBounds(model, "choices-tabs"),
                        )
                    }
                    ShowcaseGroup(title = model.tr("Filter chips (OreChipGroup)", "筛选标签（OreChipGroup）")) {
                        OreChipGroup {
                            choices.forEachIndexed { idx, text ->
                                val checked = idx in model.multiChipSelection
                                OreChip(
                                    text,
                                    checked,
                                    {
                                        model.multiChipSelection =
                                            if (checked) model.multiChipSelection - idx
                                            else model.multiChipSelection + idx
                                    },
                                )
                            }
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            val tags = listOf(model.tr("Photos", "图片"), model.tr("Docs", "文档"), model.tr("Audio", "音频"))
                            tags.forEachIndexed { idx, tag ->
                                if (idx !in dismissedTags) {
                                    OreChip(
                                        label = tag,
                                        selected = idx == 0,
                                        onClick = {},
                                        leadingIcon = { OreIcon(OreGlyph.Funnel) },
                                        showCheckbox = false,
                                        onDismiss = { dismissedTags = dismissedTags + idx },
                                    )
                                }
                            }
                            if (dismissedTags.isNotEmpty()) {
                                OreButton(
                                    model.tr("Restore", "恢复"),
                                    { dismissedTags = emptySet() },
                                    style = OreButtonStyle.InlineTonal,
                                )
                            }
                        }
                    }
                    ShowcaseGroup(
                        title = model.tr("Checkbox & tri-state (OreCheckbox)", "复选框与三态联动（OreCheckbox）"),
                        description =
                            model.tr(
                                "Parent box reflects Off / Indeterminate / On; disabled states shown below.",
                                "父级框自动同步未选 / 部分选中 / 全选，下方对比三种禁用态。",
                            ),
                    ) {
                        val state =
                            when (model.mixedSelection.size) {
                                0 -> ToggleableState.Off
                                3 -> ToggleableState.On
                                else -> ToggleableState.Indeterminate
                            }
                        OreCheckbox(
                            state,
                            { model.mixedSelection = if (state == ToggleableState.On) emptySet() else setOf(0, 1, 2) },
                            Modifier.componentBounds(model, "mixed"),
                            label = model.tr("All categories", "全部类别"),
                        )
                        listOf(
                                model.tr("Documents", "文档"),
                                model.tr("Media files", "媒体文件"),
                                model.tr("Backups", "备份"),
                            )
                            .forEachIndexed { index, text ->
                                OreCheckbox(
                                    index in model.mixedSelection,
                                    { on ->
                                        model.mixedSelection =
                                            if (on) model.mixedSelection + index else model.mixedSelection - index
                                    },
                                    Modifier.padding(start = 14.dp),
                                    label = text,
                                )
                            }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OreCheckbox(false, {}, enabled = false, label = model.tr("Off", "未选"))
                            OreCheckbox(true, {}, enabled = false, label = model.tr("On", "已选"))
                            OreCheckbox(
                                ToggleableState.Indeterminate,
                                {},
                                enabled = false,
                                label = model.tr("Mixed", "部分"),
                            )
                        }
                    }
                }
            }
            if (twoColumns) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SelectAndRadioColumn(Modifier.weight(0.88f))
                    SegmentedChipsAndTriStateColumn(Modifier.weight(1.12f))
                }
            } else {
                SelectAndRadioColumn(Modifier.fillMaxWidth())
                OreDivider()
                SegmentedChipsAndTriStateColumn(Modifier.fillMaxWidth())
            }
            OreText(
                model.tr("Current choice: ", "当前选项：") + choices[model.choice],
                style = OreTheme.typography.caption,
                color = colors[OreColors.mutedText],
            )
        }
    }
}
