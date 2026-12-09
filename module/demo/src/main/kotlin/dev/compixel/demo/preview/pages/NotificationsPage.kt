package dev.compixel.demo.preview.pages

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import dev.compixel.demo.preview.DemoModel
import dev.compixel.demo.preview.ShowcaseGroup
import dev.compixel.demo.preview.ShowcasePageHeader
import dev.compixel.demo.preview.ShowcaseScrollPage
import dev.compixel.ui.ore.button.OreButton
import dev.compixel.ui.ore.button.OreButtonStyle
import dev.compixel.ui.ore.button.OreIconButton
import dev.compixel.ui.ore.display.OreBadge
import dev.compixel.ui.ore.display.OreCallout
import dev.compixel.ui.ore.display.OreGlyph
import dev.compixel.ui.ore.display.OreIcon
import dev.compixel.ui.ore.display.OreText
import dev.compixel.ui.ore.display.OreTone
import dev.compixel.ui.ore.layout.OreDivider
import dev.compixel.ui.ore.theme.OreColors
import dev.compixel.ui.ore.theme.OreTheme

@Composable
internal fun NotificationsPage(model: DemoModel) {
    var dismissNotice by remember { mutableStateOf(false) }
    var lastAction by remember { mutableStateOf("") }
    ShowcaseScrollPage {
        ShowcasePageHeader(
            title = model.tr("Notifications & Badges", "通知横幅与状态徽章"),
            subtitle =
                model.tr(
                    "Semantic inline status banners (OreCallout) and compact status pills (OreBadge).",
                    "全语义行内通知横幅（OreCallout）与紧凑状态徽章（OreBadge）。",
                ),
            apiTag = "OreCallout · OreBadge",
        )
        ShowcaseGroup(
            title = model.tr("Inline callouts (OreCallout)", "行内通知横幅（OreCallout）"),
            description =
                model.tr(
                    "All 6 OreTone variants with independent Info & Success hues and optional trailing action buttons.",
                    "全部 6 种 OreTone 语义变体（含独立 Info 信息蓝与 Success 成功绿）及可选尾随操作按钮。",
                ),
        ) {
            OreCallout(
                model.tr("Neutral — background status note or secondary hint.", "Neutral — 常规背景说明或次要状态提示。"),
                tone = OreTone.Neutral,
            )
            OreCallout(
                model.tr("Primary — active theme highlight or brand announcement.", "Primary — 主题主色强调或品牌通知横幅。"),
                tone = OreTone.Primary,
            )
            OreCallout(
                model.tr("Info — informational note with dedicated blue status hue.", "Info — 独立信息蓝横幅，用于中性引导与状态说明。"),
                tone = OreTone.Info,
            )
            OreCallout(
                model.tr("Success — all files synced cleanly with zero errors.", "Success — 独立成功绿横幅，用于正向完成反馈。"),
                tone = OreTone.Success,
            )
            OreCallout(
                model.tr("Warning — 2 optional extensions have updates available.", "Warning — 有 2 个可选扩展待更新。"),
                tone = OreTone.Warning,
                action = {
                    OreButton(
                        model.tr("Inspect", "查看"),
                        { lastAction = model.tr("Opened extension update manager", "已打开扩展更新管理器") },
                        style = OreButtonStyle.InlineTonal,
                    )
                },
            )
            OreCallout(
                model.tr("Danger — local disk space is full (100%).", "Danger — 本地磁盘空间已满（100%），保存失败。"),
                tone = OreTone.Danger,
                action = {
                    OreButton(
                        model.tr("Clean up", "清理"),
                        { lastAction = model.tr("Opened disk cleanup assistant", "已打开磁盘清理助手") },
                        style = OreButtonStyle.InlinePrimary,
                    )
                },
            )
            if (!dismissNotice) {
                OreCallout(
                    model.tr("Dismissible notice — click close to hide this callout.", "可关闭提示 — 点击右侧关闭此通知横幅。"),
                    tone = OreTone.Neutral,
                    action = {
                        OreIconButton(
                            model.tr("Dismiss", "关闭"),
                            { dismissNotice = true },
                            style = OreButtonStyle.InlineTonal,
                        ) {
                            OreIcon(OreGlyph.Cross)
                        }
                    },
                )
            } else {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OreText(
                        model.tr("Notice dismissed.", "通知已关闭。"),
                        style = OreTheme.typography.caption,
                        color = OreTheme.colors[OreColors.mutedText],
                    )
                    OreButton(
                        model.tr("Restore", "恢复显示"),
                        { dismissNotice = false },
                        style = OreButtonStyle.InlineTonal,
                    )
                }
            }
            if (lastAction.isNotEmpty()) {
                OreText(lastAction, style = OreTheme.typography.caption, color = OreTheme.colors[OreColors.indicator])
            }
        }
        OreDivider()
        ShowcaseGroup(
            title = model.tr("Status badges (OreBadge)", "状态徽章（OreBadge）"),
            description =
                model.tr(
                    "Solid semantic labels with optional leading icons or numeric counters.",
                    "实心语义标签，支持纯文本、前缀图标与数字计数。",
                ),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                OreBadge("NEUTRAL", tone = OreTone.Neutral)
                OreBadge("PRIMARY", tone = OreTone.Primary)
                OreBadge("INFO", tone = OreTone.Info, leadingIcon = { OreIcon(OreGlyph.InformationCircle) })
                OreBadge("SUCCESS", tone = OreTone.Success, leadingIcon = { OreIcon(OreGlyph.Checkmark) })
                OreBadge("WARNING", tone = OreTone.Warning, leadingIcon = { OreIcon(OreGlyph.ExclamationTriangle) })
                OreBadge("DANGER", tone = OreTone.Danger, leadingIcon = { OreIcon(OreGlyph.ExclamationCircle) })
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                OreBadge("1.5s", tone = OreTone.Neutral)
                OreBadge("4", tone = OreTone.Info)
                OreBadge("OK", tone = OreTone.Success, leadingIcon = { OreIcon(OreGlyph.Checkmark) })
                OreBadge("12", tone = OreTone.Warning)
                OreBadge("99+", tone = OreTone.Danger)
                OreBadge("LIVE", tone = OreTone.Primary, leadingIcon = { OreIcon(OreGlyph.Play) })
            }
        }
    }
}
