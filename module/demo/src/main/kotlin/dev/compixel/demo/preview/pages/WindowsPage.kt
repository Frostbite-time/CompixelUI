package dev.compixel.demo.preview.pages

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import dev.compixel.demo.preview.DemoModel
import dev.compixel.demo.preview.ShowcasePageHeader
import dev.compixel.demo.preview.componentBounds
import dev.compixel.ui.ore.button.OreButton
import dev.compixel.ui.ore.button.OreButtonStyle
import dev.compixel.ui.ore.display.OreBadge
import dev.compixel.ui.ore.display.OreText
import dev.compixel.ui.ore.display.OreTone
import dev.compixel.ui.ore.input.OreSlider
import dev.compixel.ui.ore.input.OreTextField
import dev.compixel.ui.ore.layout.OreDivider
import dev.compixel.ui.ore.overlay.OreWindow
import dev.compixel.ui.ore.selection.OreCheckbox
import dev.compixel.ui.ore.selection.OreSegmentedButton
import dev.compixel.ui.ore.theme.OreColors
import dev.compixel.ui.ore.theme.OreTheme
import kotlin.math.roundToInt

@Composable
internal fun WindowsPage(model: DemoModel) {
    val colors = OreTheme.colors
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ShowcasePageHeader(
            title = model.tr("Floating window", "浮动窗口"),
            subtitle =
                model.tr(
                    "Non-modal draggable & 8-way resizable OreWindow overlaid freely across the full screen.",
                    "非模态可拖拽、八向缩放的 OreWindow 浮窗，可在整个屏幕范围内自由移动，背景保持可交互。",
                ),
            apiTag = "OreWindow",
        )
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            OreButton(
                model.tr("Open window", "打开窗口"),
                { model.windowOpen = true },
                Modifier.componentBounds(model, "window-open"),
                style = OreButtonStyle.Primary,
            )
            OreButton(
                model.tr("Reset layout", "重置位置"),
                {
                    model.windowState.position = DpOffset(180.dp, 128.dp)
                    model.windowState.size = DpSize(248.dp, 168.dp)
                    model.windowOpen = true
                },
                style = OreButtonStyle.Secondary,
            )
        }
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.BottomEnd) {
            OreText(
                model.tr(
                    "Drag titlebar to move · drag any edge or corner to resize",
                    "拖动标题栏移动 · 拖动四边或四角缩放",
                ),
                style = OreTheme.typography.caption,
                color = colors[OreColors.mutedText],
            )
        }
    }
}

@Composable
internal fun DemoFloatingInspectorWindow(model: DemoModel) {
    val colors = OreTheme.colors
    var snapToGrid by remember { mutableStateOf(true) }
    var showGuides by remember { mutableStateOf(false) }
    var priority by remember { mutableIntStateOf(1) }
    var opacity by remember { mutableFloatStateOf(0.92f) }
    var savedCount by remember { mutableIntStateOf(0) }
    val bodyScroll = rememberScrollState()
    OreWindow(
        model.tr("Quick inspector", "快捷检查器"),
        { model.windowOpen = false },
        model.windowState,
        minimumSize = DpSize(176.dp, 124.dp),
        closeLabel = model.tr("Close", "关闭"),
        moveLabel = model.tr("Move window", "移动窗口"),
        resizeLabel = model.tr("Resize window", "缩放窗口"),
    ) {
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(bodyScroll),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OreText(
                    model.tr("Layer properties", "图层属性"),
                    style = OreTheme.typography.label,
                    color = colors[OreColors.mutedText],
                )
                OreBadge(
                    text =
                        if (savedCount > 0) model.tr("Applied #$savedCount", "已应用 #$savedCount")
                        else model.tr("Live", "实时"),
                    tone = if (savedCount > 0) OreTone.Success else OreTone.Info,
                )
            }
            OreTextField(
                model.query,
                { model.query = it },
                Modifier.fillMaxWidth().componentBounds(model, "window-field"),
                placeholder = model.tr("Layer name...", "输入图层名称..."),
            )
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OreText(
                    model.tr("Opacity", "不透明度"),
                    style = OreTheme.typography.caption,
                    color = colors[OreColors.mutedText],
                )
                OreSlider(
                    value = opacity,
                    onValueChange = { opacity = it },
                    modifier = Modifier.weight(1f),
                    valueRange = 0.2f..1f,
                )
                OreText(
                    "${(opacity * 100).roundToInt()}%",
                    style = OreTheme.typography.mono,
                    color = colors[OreColors.mutedText],
                )
            }
            OreSegmentedButton(
                options =
                    listOf(
                        model.tr("Low", "低"),
                        model.tr("Normal", "中"),
                        model.tr("High", "高"),
                    ),
                selectedIndex = priority,
                onSelectionChange = { priority = it },
                modifier = Modifier.fillMaxWidth(),
            )
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OreCheckbox(snapToGrid, { snapToGrid = it }, label = model.tr("Snap grid", "网格吸附"))
                OreCheckbox(showGuides, { showGuides = it }, label = model.tr("Guides", "参考线"))
            }
        }
        OreDivider()
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OreButton(
                model.tr("Reset", "重置"),
                {
                    model.query = ""
                    opacity = 0.92f
                    priority = 1
                    snapToGrid = true
                    showGuides = false
                    savedCount = 0
                },
                style = OreButtonStyle.InlineTonal,
            )
            OreButton(
                model.tr("Apply", "应用"),
                { savedCount++ },
                style = OreButtonStyle.InlinePrimary,
            )
        }
    }
}
