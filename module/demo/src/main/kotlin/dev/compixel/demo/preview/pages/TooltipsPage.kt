package dev.compixel.demo.preview.pages

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import dev.compixel.demo.preview.DemoModel
import dev.compixel.demo.preview.DemoPage
import dev.compixel.demo.preview.ShowcaseGroup
import dev.compixel.demo.preview.ShowcasePageHeader
import dev.compixel.demo.preview.ShowcaseScrollPage
import dev.compixel.demo.preview.componentBounds
import dev.compixel.ui.ore.button.OreButton
import dev.compixel.ui.ore.button.OreButtonStyle
import dev.compixel.ui.ore.button.OreIconButton
import dev.compixel.ui.ore.display.OreGlyph
import dev.compixel.ui.ore.display.OreIcon
import dev.compixel.ui.ore.display.OreText
import dev.compixel.ui.ore.layout.OreDivider
import dev.compixel.ui.ore.navigation.OreLink
import dev.compixel.ui.ore.overlay.OreToggletip
import dev.compixel.ui.ore.overlay.OreTooltip
import dev.compixel.ui.ore.overlay.OreTooltipMode
import dev.compixel.ui.ore.theme.OreColors
import dev.compixel.ui.ore.theme.OreTheme

@Composable
internal fun TooltipsPage(model: DemoModel, item: (@Composable (Modifier) -> Unit)?) {
    val colors = OreTheme.colors
    ShowcaseScrollPage {
        ShowcasePageHeader(
            title = model.tr("Tooltip & Toggletip", "悬停提示与点击提示"),
            subtitle =
                model.tr(
                    "Hover tooltips (immediate & lockable 3-layer nested) alongside click-toggled OreToggletip bubbles built on OrePopover.",
                    "带指向箭头的悬停提示（即时与三层可锁定嵌套）以及基于 OrePopover 的点击常驻提示（OreToggletip）。",
                ),
            apiTag = "OreTooltip · OreToggletip · OrePopover",
        )
        ShowcaseGroup(
            title = model.tr("Immediate tooltips & Icon toggletip", "即时悬停提示与图标点击提示"),
            description =
                model.tr(
                    "Immediate tooltips close on leave; the `?` icon pairs a hover hint on the icon itself with a click-toggled OreToggletip.",
                    "即时提示移开即收起；右侧 `?` 帮助图标仅在鼠标移到图标本身时显简短提示，点击后展开常驻交互说明气泡。",
                ),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OreTooltip(
                    model.tr("This hint closes as soon as you leave the button.", "离开按钮时，这条提示立即关闭。"),
                    mode = OreTooltipMode.Immediate,
                ) {
                    OreButton(model.tr("Immediate hint", "即时提示"), {}, style = OreButtonStyle.Secondary)
                }
                OreTooltip(
                    model.tr("Refresh data from server", "刷新并同步最新数据"),
                    mode = OreTooltipMode.Immediate,
                ) {
                    OreIconButton(model.tr("Sync", "同步"), {}, style = OreButtonStyle.Outlined) {
                        OreIcon(OreGlyph.CycleArrows)
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OreToggletip(
                        tip = { dismiss ->
                            OreText(
                                model.tr(
                                    "Toggletips stay open after clicking the help icon so you can read details or activate links inside.",
                                    "点击提示由问号图标点击开关，展开后保持常驻，方便阅读长说明或点击内部链接。",
                                ),
                                style = OreTheme.typography.caption,
                            )
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                OreLink(
                                    model.tr("Open Popover page →", "查看独立 Popover →"),
                                    onClick = {
                                        dismiss()
                                        model.page = DemoPage.Popover
                                    },
                                    style = OreTheme.typography.caption,
                                )
                                OreLink(
                                    model.tr("Close", "关闭"),
                                    onClick = dismiss,
                                    style = OreTheme.typography.caption,
                                )
                            }
                        },
                        contentDescription = model.tr("Show details", "查看说明"),
                        hoverTooltip = model.tr("Click for details (OreToggletip)", "点击展开常驻说明（OreToggletip）"),
                    )
                    OreText(
                        model.tr("Icon help", "点击图标说明"),
                        style = OreTheme.typography.caption,
                        color = colors[OreColors.mutedText],
                    )
                }
            }
        }
        OreDivider()
        ShowcaseGroup(
            title = model.tr("Delayed & 3-layer nested tooltips (OreTooltipMode.Delayed)", "延迟锁定与三层嵌套提示"),
            description =
                model.tr(
                    "Locks once the bottom accent progress line fills, letting you move inside to inspect nested terms and actions.",
                    "底部主题色进度线走满后自动锁定，可将指针移入提示内部继续展开多层词条与按钮。",
                ),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                OreTooltip(
                    tooltip = {
                        OreText(
                            model.tr("First layer", "第一层提示"),
                            Modifier.componentBounds(model, "tooltip-level-1"),
                            style = OreTheme.typography.body,
                        )
                        OreText(
                            model.tr("This hint stays open while you explore its contents.", "鼠标在提示内部时会持续保持显示。"),
                            color = colors[OreColors.mutedText],
                        )
                        OreTooltip(
                            tooltip = {
                                OreText(
                                    model.tr("Second layer", "第二层提示"),
                                    Modifier.componentBounds(model, "tooltip-level-2"),
                                    style = OreTheme.typography.body,
                                )
                                OreTooltip(
                                    tooltip = {
                                        OreText(
                                            model.tr("Third layer", "第三层提示"),
                                            Modifier.componentBounds(model, "tooltip-level-3"),
                                        )
                                        OreButton(
                                            model.tr("Inspect", "查看"),
                                            { model.tooltipClicks++ },
                                            Modifier.componentBounds(model, "tooltip-action"),
                                            style = OreButtonStyle.InlinePrimary,
                                        )
                                    },
                                    modifier = Modifier.componentBounds(model, "tooltip-item"),
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        if (item != null) item(Modifier.size(16.dp))
                                        else OreIcon(DemoNetworkArt, Modifier.size(14.dp))
                                        OreText(model.tr("Inspect this entry", "查看这条记录"))
                                    }
                                }
                            },
                            modifier = Modifier.componentBounds(model, "tooltip-term"),
                        ) {
                            OreText(
                                model.tr("Hover this term for details →", "悬停这个词条查看详情 →"),
                                color = colors[OreColors.indicator],
                            )
                        }
                    },
                    modifier = Modifier.componentBounds(model, "tooltip-anchor"),
                ) {
                    OreButton(model.tr("Hover here", "悬停这里"), {}, style = OreButtonStyle.Primary)
                }
                OreText(
                    model.tr("Nested inspections: ", "嵌套点击次数：") + model.tooltipClicks,
                    style = OreTheme.typography.mono,
                    color = colors[OreColors.mutedText],
                )
            }
            OreText(
                model.tr(
                    "Leaving before lock closes immediately; after locking, a brief grace period lets you cross cleanly into the next layer.",
                    "锁定前移出立即关闭；锁定后保留短暂宽限时间，方便鼠标平滑移入下一层。",
                ),
                style = OreTheme.typography.caption,
                color = colors[OreColors.mutedText],
            )
        }
    }
}
