package dev.compixel.demo.preview.pages

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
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
import dev.compixel.demo.preview.ShowcaseScrollPage
import dev.compixel.ui.ore.button.OreButton
import dev.compixel.ui.ore.button.OreButtonStyle
import dev.compixel.ui.ore.display.OreBadge
import dev.compixel.ui.ore.display.OreText
import dev.compixel.ui.ore.display.OreTone
import dev.compixel.ui.ore.layout.OreSection
import dev.compixel.ui.ore.layout.OreSectionChevronAlign
import dev.compixel.ui.ore.layout.OreSurface
import dev.compixel.ui.ore.layout.OreSurfaceStyle
import dev.compixel.ui.ore.selection.OreCheckbox
import dev.compixel.ui.ore.selection.OreSegmentedButton
import dev.compixel.ui.ore.theme.OreColors
import dev.compixel.ui.ore.theme.OreTheme

@Composable
internal fun AccordionPage(model: DemoModel) {
    var showDividers by remember { mutableStateOf(true) }
    var chevronAlign by remember { mutableStateOf(OreSectionChevronAlign.End) }
    var lastAction by remember { mutableStateOf("") }
    val items =
        listOf(
            Triple(
                model.tr("Account & sync", "账号与云同步"),
                model.tr("Synced", "已同步"),
                model.tr(
                    "OreSection collapses cleanly on click with configurable chevron placement and optional trailing slot.",
                    "OreSection 支持点击折叠/展开、可配置左右指示箭头位置与尾随槽位。",
                ),
            ),
            Triple(
                model.tr("Workspace & layout", "工作区与布局"),
                model.tr("4 panels", "4 个面板"),
                model.tr(
                    "Nested controls such as buttons, inputs, and checkboxes keep full keyboard and pointer focus.",
                    "内部可自由嵌套按钮、输入框或复选框，保留完整键鼠交互。",
                ),
            ),
            Triple(
                model.tr("Diagnostics & hot reload", "诊断与热重载"),
                model.tr("Idle", "空闲"),
                model.tr(
                    "Resource-pack icons and typography reload live via F3+T without reopening screens.",
                    "图标和字体可通过 F3+T 实时热重载，无需重启界面。",
                ),
            ),
        )
    ShowcaseScrollPage {
        ShowcasePageHeader(
            title = model.tr("Accordion", "折叠面板"),
            subtitle =
                model.tr(
                    "Collapsible inspector groups with disclosure chevron, optional dividers, and trailing slots.",
                    "带展开指示箭头、可选分割线与尾随槽位的可折叠检查器分组。",
                ),
            apiTag = "OreSection",
        )
        FlowRow(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
        ) {
            Row(
                Modifier.align(Alignment.CenterVertically),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OreCheckbox(showDividers, { showDividers = it }, label = model.tr("Show dividers", "显示分割线"))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OreText(
                        model.tr("Chevron", "箭头"),
                        style = OreTheme.typography.label,
                        color = OreTheme.colors[OreColors.mutedText],
                    )
                    OreSegmentedButton(
                        options = listOf(model.tr("Left", "左侧"), model.tr("Right", "右侧")),
                        selectedIndex = if (chevronAlign == OreSectionChevronAlign.Start) 0 else 1,
                        onSelectionChange = {
                            chevronAlign = if (it == 0) OreSectionChevronAlign.Start else OreSectionChevronAlign.End
                        },
                        modifier = Modifier.width(96.dp),
                    )
                }
            }
            Row(
                Modifier.align(Alignment.CenterVertically),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OreButton(
                    model.tr("Expand all", "全部展开"),
                    { model.accordionOpen = items.indices.toSet() },
                    style = OreButtonStyle.InlineTonal,
                )
                OreButton(
                    model.tr("Collapse all", "全部折叠"),
                    { model.accordionOpen = emptySet() },
                    style = OreButtonStyle.InlineTonal,
                )
            }
        }
        OreSurface(Modifier.fillMaxWidth(), style = OreSurfaceStyle.Flat) {
            Column(Modifier.fillMaxWidth()) {
                items.forEachIndexed { index, (title, badge, body) ->
                    val open = index in model.accordionOpen
                    OreSection(
                        title = title,
                        expanded = open,
                        onExpandedChange = { next ->
                            model.accordionOpen = if (next) model.accordionOpen + index else model.accordionOpen - index
                        },
                        trailing = { OreBadge(badge, tone = if (open) OreTone.Primary else OreTone.Neutral) },
                        showDivider = showDividers && index < items.lastIndex,
                        chevronAlign = chevronAlign,
                    ) {
                        OreText(body, color = OreTheme.colors[OreColors.mutedText])
                        if (index == 1) {
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                OreButton(
                                    model.tr("Auto-arrange", "自动排布"),
                                    { lastAction = model.tr("Arranged 4 workspace panels", "已自动排布 4 个工作区面板") },
                                    style = OreButtonStyle.InlinePrimary,
                                )
                                OreButton(
                                    model.tr("Reset", "重置"),
                                    { lastAction = model.tr("Reset panel layout", "已重置面板布局") },
                                    style = OreButtonStyle.InlineTonal,
                                )
                            }
                        }
                    }
                }
            }
        }
        if (lastAction.isNotEmpty()) {
            OreText(lastAction, style = OreTheme.typography.caption, color = OreTheme.colors[OreColors.indicator])
        }
    }
}
