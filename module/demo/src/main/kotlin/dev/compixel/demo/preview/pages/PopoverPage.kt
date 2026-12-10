package dev.compixel.demo.preview.pages

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.compixel.demo.preview.DemoModel
import dev.compixel.demo.preview.DemoPage
import dev.compixel.demo.preview.ShowcaseGroup
import dev.compixel.demo.preview.ShowcasePageHeader
import dev.compixel.demo.preview.ShowcaseScrollPage
import dev.compixel.demo.preview.demoBounds
import dev.compixel.ui.ore.button.OreButton
import dev.compixel.ui.ore.button.OreButtonStyle
import dev.compixel.ui.ore.display.OreGlyph
import dev.compixel.ui.ore.display.OreIcon
import dev.compixel.ui.ore.display.OreText
import dev.compixel.ui.ore.input.OreSlider
import dev.compixel.ui.ore.layout.OreDivider
import dev.compixel.ui.ore.navigation.OreLink
import dev.compixel.ui.ore.overlay.OrePopover
import dev.compixel.ui.ore.selection.OreCheckbox
import dev.compixel.ui.ore.theme.OreColors
import dev.compixel.ui.ore.theme.OreTheme

@Composable
internal fun PopoverPage(model: DemoModel) {
    val colors = OreTheme.colors
    var quickOpen by remember { mutableStateOf(false) }
    var threshold by remember { mutableFloatStateOf(0.5f) }

    ShowcaseScrollPage {
        ShowcasePageHeader(
            title = model.tr("Popover", "气泡浮层"),
            subtitle =
                model.tr(
                    "Controlled general-purpose floating surface (2 dp rounding, hairline border, soft shadow, optional caret) for interactive mini-forms and quick controls.",
                    "独立受控弹出气泡容器（2dp 轻圆角、细描边、单层柔影、可选指向箭头），可承载筛选表单、滑块与快捷操作。",
                ),
            apiTag = "OrePopover",
        )
        ShowcaseGroup(
            title = model.tr("Interactive form popover (with caret)", "交互表单气泡（带指向箭头）"),
            description =
                model.tr(
                    "Click the button to open; dismiss by clicking Apply, clicking outside, or pressing Escape.",
                    "点击按钮弹出，支持点击应用、点击外部空白处或按 Esc 关闭。",
                ),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Box {
                    OreButton(
                        model.tr("Filter options", "筛选条件"),
                        { model.popoverFilterOpen = !model.popoverFilterOpen },
                        Modifier.demoBounds(model, "popover-trigger"),
                        style = OreButtonStyle.Primary,
                        leadingIcon = { OreIcon(OreGlyph.Funnel) },
                    )
                    OrePopover(
                        expanded = model.popoverFilterOpen,
                        onDismissRequest = { model.popoverFilterOpen = false },
                        caret = true,
                        maxWidth = 196.dp,
                    ) {
                        OreText(model.tr("Filter messages", "筛选列表"), style = OreTheme.typography.title)
                        OreCheckbox(
                            checked = model.popoverOnlyUnread,
                            onCheckedChange = { model.popoverOnlyUnread = it },
                            label = model.tr("Unread only", "仅显示未读"),
                        )
                        OreCheckbox(
                            checked = model.popoverIncludeArchived,
                            onCheckedChange = { model.popoverIncludeArchived = it },
                            modifier = Modifier.demoBounds(model, "popover-archived"),
                            label = model.tr("Include archived", "包含已归档"),
                        )
                        OreDivider()
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.End),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            OreButton(
                                model.tr("Reset", "重置"),
                                {
                                    model.popoverOnlyUnread = true
                                    model.popoverIncludeArchived = false
                                },
                                style = OreButtonStyle.InlineTonal,
                            )
                            OreButton(
                                model.tr("Apply", "应用"),
                                {
                                    model.popoverAppliedSummary =
                                        model.tr(
                                            "Applied: unread=${model.popoverOnlyUnread}, archived=${model.popoverIncludeArchived}",
                                            "已应用：仅未读=${model.popoverOnlyUnread}，含归档=${model.popoverIncludeArchived}",
                                        )
                                    model.popoverFilterOpen = false
                                },
                                Modifier.demoBounds(model, "popover-apply"),
                                style = OreButtonStyle.InlinePrimary,
                            )
                        }
                    }
                }
                Box {
                    OreButton(
                        model.tr("Quick settings (no caret)", "快捷调节（无箭头）"),
                        { quickOpen = !quickOpen },
                        style = OreButtonStyle.Secondary,
                        leadingIcon = { OreIcon(OreGlyph.Sliders) },
                    )
                    OrePopover(
                        expanded = quickOpen,
                        onDismissRequest = { quickOpen = false },
                        caret = false,
                        maxWidth = 184.dp,
                    ) {
                        OreText(model.tr("Playback volume", "播放音量上限"), style = OreTheme.typography.label)
                        OreSlider(
                            value = threshold,
                            onValueChange = { threshold = it },
                            modifier = Modifier.width(156.dp),
                        )
                        OreText(
                            "${(threshold * 100).toInt()}%",
                            style = OreTheme.typography.mono,
                            color = colors[OreColors.mutedText],
                        )
                    }
                }
            }
            if (model.popoverAppliedSummary.isNotEmpty()) {
                OreText(
                    model.popoverAppliedSummary,
                    style = OreTheme.typography.caption,
                    color = colors[OreColors.indicator],
                )
            }
        }
        OreDivider()
        ShowcaseGroup(
            title = model.tr("Relation to OreToggletip", "与 OreToggletip 的关系"),
            description =
                model.tr(
                    "OreToggletip is a click-toggle convenience built directly on OrePopover for help icons and persistent tips.",
                    "OreToggletip 直接基于 OrePopover 封装，专门用于问号图标点击展开的说明气泡。",
                ),
        ) {
            OreLink(
                model.tr("Jump to Tooltip & Toggletip showcase →", "前往「悬停提示与点击提示」页查看 OreToggletip →"),
                onClick = { model.page = DemoPage.Tooltips },
            )
        }
    }
}
