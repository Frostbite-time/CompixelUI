package dev.compixel.demo.preview.pages

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.compixel.demo.preview.DemoModel
import dev.compixel.demo.preview.ShowcaseGroup
import dev.compixel.demo.preview.ShowcasePageHeader
import dev.compixel.demo.preview.ShowcaseScrollPage
import dev.compixel.demo.preview.demoBounds
import dev.compixel.ui.ore.button.OreButton
import dev.compixel.ui.ore.button.OreButtonStyle
import dev.compixel.ui.ore.display.OreBadge
import dev.compixel.ui.ore.display.OreCallout
import dev.compixel.ui.ore.display.OreText
import dev.compixel.ui.ore.display.OreTone
import dev.compixel.ui.ore.input.OreTextField
import dev.compixel.ui.ore.layout.OreSurface
import dev.compixel.ui.ore.layout.OreSurfaceStyle
import dev.compixel.ui.ore.overlay.OreDialog
import dev.compixel.ui.ore.scroll.OreScrollbar
import dev.compixel.ui.ore.theme.OreColors
import dev.compixel.ui.ore.theme.OreTheme

@Composable
internal fun ModalPage(model: DemoModel) {
    var presetName by remember { mutableStateOf("Night_Ocean_Theme") }
    var lastOutcome by remember { mutableStateOf("") }
    ShowcaseScrollPage {
        ShowcasePageHeader(
            title = model.tr("Modal dialog", "模态对话框"),
            subtitle =
                model.tr(
                    "Blocking Shell-framed overlays with dimmed scrim, Escape dismiss, and right-aligned actions.",
                    "带半透遮罩、Esc 关闭与右对齐操作栏的阻塞式模态对话框。",
                ),
            apiTag = "OreDialog",
        )
        ShowcaseGroup(
            title = model.tr("Dialog archetypes", "典型弹窗场景"),
            description =
                model.tr(
                    "Launch any variant below to test backdrop scrim, focus trapping, and action callbacks.",
                    "点击下方任意按钮体验遮罩、确认反馈、表单校验与长文本滚动弹窗。",
                ),
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OreButton(
                    model.tr("Confirm", "确认弹窗"),
                    { model.modalKind = 1 },
                    Modifier.weight(1f).demoBounds(model, "modal-confirm"),
                    style = OreButtonStyle.Primary,
                )
                OreButton(
                    model.tr("Danger", "危险确认"),
                    { model.modalKind = 2 },
                    Modifier.weight(1f),
                    style = OreButtonStyle.Danger,
                )
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OreButton(
                    model.tr("Form input", "表单弹窗"),
                    { model.modalKind = 3 },
                    Modifier.weight(1f),
                    style = OreButtonStyle.Secondary,
                )
                OreButton(
                    model.tr("Scrollable log", "滚动长内容"),
                    { model.modalKind = 4 },
                    Modifier.weight(1f),
                    style = OreButtonStyle.Outlined,
                )
            }
            if (lastOutcome.isNotEmpty()) {
                OreSurface(Modifier.fillMaxWidth(), style = OreSurfaceStyle.Recessed) {
                    Row(
                        Modifier.padding(6.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OreBadge(model.tr("RESULT", "回调结果"), tone = OreTone.Primary)
                        OreText(lastOutcome, style = OreTheme.typography.caption)
                    }
                }
            }
        }
    }
    if (model.modalKind == 1) {
        OreDialog(
            title = model.tr("Apply changes?", "应用更改？"),
            onDismissRequest = {
                lastOutcome = model.tr("Confirm dialog dismissed", "确认弹窗已取消")
                model.modalKind = 0
            },
            closeLabel = model.tr("Close", "关闭"),
            buttons = {
                OreButton(
                    model.tr("Cancel", "取消"),
                    {
                        lastOutcome = model.tr("Cancelled", "已取消")
                        model.modalKind = 0
                    },
                    style = OreButtonStyle.Secondary,
                )
                OreButton(
                    model.tr("Apply", "应用"),
                    {
                        lastOutcome = model.tr("Applied settings", "已应用设置")
                        model.modalKind = 0
                    },
                    style = OreButtonStyle.Primary,
                )
            },
        ) {
            OreText(model.tr("Your updated settings will take effect immediately.", "更新后的配置将立即生效。"))
        }
    }
    if (model.modalKind == 2) {
        OreDialog(
            title = model.tr("Delete preset?", "删除预设？"),
            onDismissRequest = {
                lastOutcome = model.tr("Delete cancelled", "已取消删除")
                model.modalKind = 0
            },
            closeLabel = model.tr("Close", "关闭"),
            buttons = {
                OreButton(
                    model.tr("Cancel", "取消"),
                    {
                        lastOutcome = model.tr("Delete cancelled", "已取消删除")
                        model.modalKind = 0
                    },
                    style = OreButtonStyle.Secondary,
                )
                OreButton(
                    model.tr("Delete", "删除"),
                    {
                        lastOutcome = model.tr("Preset deleted", "已删除预设")
                        model.modalKind = 0
                    },
                    style = OreButtonStyle.Danger,
                )
            },
        ) {
            OreCallout(model.tr("This action cannot be undone.", "此操作不可撤销。"), tone = OreTone.Danger)
        }
    }
    if (model.modalKind == 3) {
        OreDialog(
            title = model.tr("Export color pack", "导出配色包"),
            onDismissRequest = {
                lastOutcome = model.tr("Export dismissed", "已取消导出")
                model.modalKind = 0
            },
            closeLabel = model.tr("Close", "关闭"),
            buttons = {
                OreButton(
                    model.tr("Cancel", "取消"),
                    {
                        lastOutcome = model.tr("Export cancelled", "已取消导出")
                        model.modalKind = 0
                    },
                    style = OreButtonStyle.Secondary,
                )
                OreButton(
                    model.tr("Export", "导出"),
                    {
                        lastOutcome = model.tr("Exported \"$presetName\"", "已导出 “$presetName”")
                        model.modalKind = 0
                    },
                    enabled = presetName.isNotBlank(),
                    style = OreButtonStyle.Primary,
                )
            },
        ) {
            OreTextField(
                presetName,
                { presetName = it },
                Modifier.fillMaxWidth(),
                label = model.tr("Pack name", "资源包名称"),
                supportingText = if (presetName.isBlank()) model.tr("Name is required", "名称不能为空") else null,
                isError = presetName.isBlank(),
            )
        }
    }
    if (model.modalKind == 4) {
        val logScroll = rememberScrollState()
        OreDialog(
            title = model.tr("Build execution log", "任务执行日志"),
            onDismissRequest = {
                lastOutcome = model.tr("Log dialog closed", "已关闭日志弹窗")
                model.modalKind = 0
            },
            closeLabel = model.tr("Close", "关闭"),
            buttons = {
                OreButton(
                    model.tr("Done", "完成"),
                    {
                        lastOutcome = model.tr("Log reviewed", "已查阅日志")
                        model.modalKind = 0
                    },
                    style = OreButtonStyle.Primary,
                )
            },
        ) {
            OreSurface(Modifier.fillMaxWidth().height(92.dp), style = OreSurfaceStyle.Recessed) {
                Box(Modifier.fillMaxSize().padding(4.dp)) {
                    Column(
                        Modifier.fillMaxSize()
                            .padding(end = OreTheme.metrics.scrollbarWidth + 3.dp)
                            .verticalScroll(logScroll),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        repeat(14) { idx ->
                            OreText(
                                "[00:${(idx * 4).toString().padStart(2, '0')}] " +
                                    model.tr("Step ${idx + 1}: verified package checksum", "步骤 ${idx + 1}：已校验文件完整性"),
                                style = OreTheme.typography.mono,
                                color = OreTheme.colors[OreColors.mutedText],
                            )
                        }
                    }
                    OreScrollbar(logScroll, Modifier.align(Alignment.CenterEnd).fillMaxHeight())
                }
            }
        }
    }
}
