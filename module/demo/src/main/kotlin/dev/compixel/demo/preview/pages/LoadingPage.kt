package dev.compixel.demo.preview.pages

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import dev.compixel.ui.ore.button.OreButton
import dev.compixel.ui.ore.button.OreButtonStyle
import dev.compixel.ui.ore.display.OreInlineLoading
import dev.compixel.ui.ore.display.OreLoading
import dev.compixel.ui.ore.display.OreLoadingSize
import dev.compixel.ui.ore.display.OreLoadingStatus
import dev.compixel.ui.ore.display.OreText
import dev.compixel.ui.ore.display.OreTone
import dev.compixel.ui.ore.layout.OreDivider
import dev.compixel.ui.ore.layout.OreSurface
import dev.compixel.ui.ore.layout.OreSurfaceStyle
import dev.compixel.ui.ore.navigation.OreLink
import dev.compixel.ui.ore.selection.OreSegmentedButton
import dev.compixel.ui.ore.theme.OreColors
import dev.compixel.ui.ore.theme.OreTheme
import kotlinx.coroutines.delay

@Composable
internal fun LoadingPage(model: DemoModel) {
    val colors = OreTheme.colors
    var simulateError by remember { mutableStateOf(false) }
    var actionStatus by remember { mutableStateOf<OreLoadingStatus?>(null) }
    var actionRun by remember { mutableIntStateOf(0) }
    var showOverlay by remember { mutableStateOf(false) }

    LaunchedEffect(actionRun) {
        if (actionRun > 0) {
            actionStatus = OreLoadingStatus.Active
            delay(1100)
            actionStatus = if (simulateError) OreLoadingStatus.Error else OreLoadingStatus.Finished
        }
    }

    ShowcaseScrollPage {
        ShowcasePageHeader(
            title = model.tr("Loading & Inline loading", "加载动画与行内加载"),
            subtitle =
                model.tr(
                    "Pixel spinner loaders, region overlays, and inline status feedback.",
                    "像素旋转加载、区域遮罩与行内三态反馈。",
                ),
            apiTag = "OreLoading · OreInlineLoading",
        )
        ShowcaseGroup(
            title = model.tr("Inline loading (OreInlineLoading)", "行内加载（OreInlineLoading）"),
            description =
                model.tr(
                    "Compact single-line async feedback (Active -> Finished / Error).",
                    "单行局部异步反馈（加载中 → 完成 / 失败）。",
                ),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OreSegmentedButton(
                    options = listOf(model.tr("Success", "模拟成功"), model.tr("Error", "模拟失败")),
                    selectedIndex = if (simulateError) 1 else 0,
                    onSelectionChange = { simulateError = it == 1 },
                    modifier = Modifier.width(136.dp),
                )
                if (actionStatus == null) {
                    OreButton(
                        model.tr("Export report", "导出报表"),
                        { actionRun++ },
                        style = OreButtonStyle.Primary,
                    )
                } else {
                    OreInlineLoading(
                        status = actionStatus!!,
                        description =
                            when (actionStatus!!) {
                                OreLoadingStatus.Active -> model.tr("Exporting report...", "正在导出报表...")
                                OreLoadingStatus.Finished -> model.tr("Exported successfully", "导出成功")
                                OreLoadingStatus.Error -> model.tr("Network unreachable", "网络连接失败")
                            },
                    )
                    if (actionStatus != OreLoadingStatus.Active) {
                        OreLink(model.tr("Reset", "重置"), { actionStatus = null })
                    }
                }
            }
            OreSurface(Modifier.fillMaxWidth(), style = OreSurfaceStyle.Recessed) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OreInlineLoading(OreLoadingStatus.Active, model.tr("Syncing...", "同步中..."))
                    OreInlineLoading(OreLoadingStatus.Finished, model.tr("Saved", "已保存"))
                    OreInlineLoading(OreLoadingStatus.Error, model.tr("Timed out", "连接超时"))
                }
            }
        }
        OreDivider()
        ShowcaseGroup(
            title = model.tr("Standalone & Overlay loading (OreLoading)", "独立加载与遮罩层（OreLoading）"),
            description =
                model.tr(
                    "Small / Medium / Large pixel-aligned spinners plus an optional scrim overlay that blocks interaction while loading.",
                    "提供小 / 中 / 大三种尺寸像素旋转器，并支持整块区域半透遮罩加载。",
                ),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(18.dp), verticalAlignment = Alignment.CenterVertically) {
                OreLoading(size = OreLoadingSize.Small, label = model.tr("Small", "小"))
                OreLoading(size = OreLoadingSize.Medium, label = model.tr("Medium", "中"))
                OreLoading(size = OreLoadingSize.Large, label = model.tr("Large", "大"), tone = OreTone.Primary)
                Spacer(Modifier.weight(1f))
                OreButton(
                    if (showOverlay) model.tr("Hide overlay", "关闭遮罩") else model.tr("Preview overlay", "演示遮罩层"),
                    { showOverlay = !showOverlay },
                    style = OreButtonStyle.Secondary,
                )
            }
            Box(Modifier.fillMaxWidth().height(76.dp)) {
                OreSurface(Modifier.fillMaxSize(), style = OreSurfaceStyle.Recessed) {
                    Column(Modifier.fillMaxSize().padding(8.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        OreText(model.tr("Project summary panel", "项目概览面板"), style = OreTheme.typography.label)
                        OreText(
                            model.tr(
                                "Underlying content stays visible behind the scrim while input is locked.",
                                "开启遮罩后底层内容隐约可见且输入被拦截。",
                            ),
                            style = OreTheme.typography.caption,
                            color = colors[OreColors.mutedText],
                        )
                    }
                }
                if (showOverlay) {
                    OreLoading(
                        label = model.tr("Loading summary...", "正在载入数据..."),
                        size = OreLoadingSize.Medium,
                        overlay = true,
                    )
                }
            }
        }
    }
}
