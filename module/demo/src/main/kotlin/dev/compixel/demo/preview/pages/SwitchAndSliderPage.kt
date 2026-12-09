package dev.compixel.demo.preview.pages

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.compixel.demo.preview.DemoModel
import dev.compixel.demo.preview.ShowcaseGroup
import dev.compixel.demo.preview.ShowcasePageHeader
import dev.compixel.demo.preview.ShowcaseScrollPage
import dev.compixel.ui.ore.button.OreButton
import dev.compixel.ui.ore.button.OreButtonStyle
import dev.compixel.ui.ore.display.OreText
import dev.compixel.ui.ore.input.OreSlider
import dev.compixel.ui.ore.layout.OreCard
import dev.compixel.ui.ore.layout.OreCardStyle
import dev.compixel.ui.ore.layout.OreDivider
import dev.compixel.ui.ore.selection.OreSwitch
import dev.compixel.ui.ore.theme.OreColors
import dev.compixel.ui.ore.theme.OreTheme
import kotlin.math.roundToInt

@Composable
internal fun SwitchAndSliderPage(model: DemoModel) {
    var autoSaveDrafts by remember { mutableStateOf(true) }
    var soundAlerts by remember { mutableStateOf(false) }
    var sliderEnabled by remember { mutableStateOf(true) }
    var stepped by remember { mutableFloatStateOf(3f) }
    var columns by remember { mutableFloatStateOf(12f) }
    val colors = OreTheme.colors
    ShowcaseScrollPage {
        ShowcasePageHeader(
            title = model.tr("Switch & Slider", "开关与滑块"),
            subtitle =
                model.tr(
                    "Instant binary OreSwitch toggles paired with continuous and discrete snapping OreSlider controls.",
                    "即时生效的立体拨动开关（OreSwitch）与连续 / 分段磁吸滑块（OreSlider）。",
                ),
            apiTag = "OreSwitch · OreSlider",
        )
        ShowcaseGroup(
            title = model.tr("Toggle switch (OreSwitch)", "拨动开关（OreSwitch）"),
            description =
                model.tr(
                    "Instant on/off switches for live settings with clear 3D thumb travel and I/O track glyphs.",
                    "即时生效的设置开关，带立体拨块位移与 I/O 轨道符号。",
                ),
        ) {
            OreCard(Modifier.fillMaxWidth(), style = OreCardStyle.Filled) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        OreText(model.tr("Live notifications", "实时通知"))
                        OreText(
                            model.tr("Currently: ", "当前状态：") +
                                if (model.switched) model.tr("ON", "开启") else model.tr("OFF", "关闭"),
                            style = OreTheme.typography.caption,
                            color = colors[OreColors.mutedText],
                        )
                    }
                    OreSwitch(model.switched, { model.switched = it })
                }
                OreDivider()
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OreText(model.tr("Auto-save drafts while editing", "编辑时自动保存草稿"), Modifier.weight(1f))
                    OreSwitch(autoSaveDrafts, { autoSaveDrafts = it })
                }
                OreDivider()
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OreText(model.tr("Play completion chime", "完成时播放提示音"), Modifier.weight(1f))
                    OreSwitch(soundAlerts, { soundAlerts = it })
                }
                OreDivider()
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        Modifier.weight(1f),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OreText(model.tr("Disabled (off)", "禁用（关）"), color = colors[OreColors.disabledText])
                        OreSwitch(false, {}, enabled = false)
                    }
                    Row(
                        Modifier.weight(1f),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OreText(model.tr("Disabled (on)", "禁用（开）"), color = colors[OreColors.disabledText])
                        OreSwitch(true, {}, enabled = false)
                    }
                }
            }
        }
        OreDivider()
        ShowcaseGroup(
            title = model.tr("Continuous slider & switch linkage", "连续滑块与开关联动"),
            trailing = {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    for (preset in listOf(0f, 0.5f, 1f)) {
                        OreButton(
                            "${(preset * 100).toInt()}%",
                            { model.slider = preset },
                            enabled = sliderEnabled,
                            style = OreButtonStyle.InlineTonal,
                        )
                    }
                    OreText(
                        "${(model.slider * 100).roundToInt()}%",
                        style = OreTheme.typography.mono,
                        color = if (sliderEnabled) colors[OreColors.indicator] else colors[OreColors.disabledText],
                    )
                }
            },
        ) {
            OreCard(Modifier.fillMaxWidth(), style = OreCardStyle.Filled) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        OreText(model.tr("Enable master volume", "启用主音量"))
                        OreText(
                            model.tr(
                                "Toggle off to preview the disabled slider state live.",
                                "关闭开关可实时预览下方滑块的禁用态。",
                            ),
                            style = OreTheme.typography.caption,
                            color = colors[OreColors.mutedText],
                        )
                    }
                    OreSwitch(sliderEnabled, { sliderEnabled = it })
                }
                OreSlider(model.slider, { model.slider = it }, enabled = sliderEnabled)
            }
        }
        OreDivider()
        ShowcaseGroup(
            title = model.tr("Discrete stepped sliders", "分段吸附滑块"),
            description =
                model.tr(
                    "Drag smoothly under the cursor; releasing snaps magnetically to the nearest stop.",
                    "拖动时跟手顺滑，松手后磁吸至最近刻度。",
                ),
        ) {
            OreCard(Modifier.fillMaxWidth(), style = OreCardStyle.Filled) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    OreText(model.tr("Priority level (0–10, 10 steps)", "优先级（0–10，10 步）"))
                    OreText("${stepped.roundToInt()}", style = OreTheme.typography.mono)
                }
                OreSlider(stepped, { stepped = it }, valueRange = 0f..10f, steps = 10)
                OreDivider()
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    OreText(model.tr("Grid columns (4–16, 4 steps)", "网格列数（4–16，4 步）"))
                    OreText("${columns.roundToInt()} " + model.tr("cols", "列"), style = OreTheme.typography.mono)
                }
                OreSlider(columns, { columns = it }, valueRange = 4f..16f, steps = 4)
                OreDivider()
                OreText(
                    model.tr("Disabled discrete", "禁用分段滑块"),
                    style = OreTheme.typography.caption,
                    color = colors[OreColors.disabledText],
                )
                OreSlider(stepped, { stepped = it }, valueRange = 0f..10f, steps = 10, enabled = false)
            }
        }
    }
}
