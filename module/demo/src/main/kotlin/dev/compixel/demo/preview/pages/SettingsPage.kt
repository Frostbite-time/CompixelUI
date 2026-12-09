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
import dev.compixel.demo.preview.demoBounds
import dev.compixel.ui.ore.button.OreButton
import dev.compixel.ui.ore.button.OreButtonStyle
import dev.compixel.ui.ore.display.OreText
import dev.compixel.ui.ore.input.OreIntField
import dev.compixel.ui.ore.input.OreSlider
import dev.compixel.ui.ore.input.OreTextField
import dev.compixel.ui.ore.layout.OreCard
import dev.compixel.ui.ore.layout.OreCardStyle
import dev.compixel.ui.ore.layout.OreDivider
import dev.compixel.ui.ore.selection.OreCheckbox
import dev.compixel.ui.ore.selection.OreSelect
import dev.compixel.ui.ore.selection.OreSwitch
import dev.compixel.ui.ore.theme.OreColors
import dev.compixel.ui.ore.theme.OreTheme
import kotlin.math.roundToInt

@Composable
internal fun SettingsPage(model: DemoModel) {
    val colors = OreTheme.colors
    val layoutModes = listOf(model.tr("Compact", "紧凑"), model.tr("Standard", "标准"), model.tr("Comfortable", "宽松"))
    var autoSaveMinutes by remember { mutableIntStateOf(10) }
    var autoSave by remember { mutableStateOf(true) }
    ShowcaseScrollPage {
        ShowcasePageHeader(
            title = model.tr("Form & Settings", "组合表单示例"),
            subtitle =
                model.tr(
                    "Composite settings screen combining text fields, numeric steppers, selects, switches, and sliders.",
                    "综合展示文本框、数值步进、下拉选择、开关与滑块协同排版的完整设置页。",
                ),
            trailing = {
                OreButton(
                    model.tr("Reset defaults", "恢复默认"),
                    {
                        model.query = ""
                        model.formSelectChoice = 1
                        autoSaveMinutes = 10
                        model.enabled = true
                        autoSave = true
                        model.volume = 0.65f
                    },
                    style = OreButtonStyle.InlineTonal,
                )
            },
        )
        ShowcaseGroup(title = model.tr("Workspace profile", "工作区配置")) {
            OreTextField(
                model.query,
                { model.query = it },
                label = model.tr("Profile name", "配置名称"),
                placeholder = model.tr("Enter a profile name…", "输入配置名称…"),
                supportingText =
                    model.tr(
                        "Shown in the launcher sidebar and exported presets.",
                        "用于启动列表展示及配置预设导出。",
                    ),
                modifier = Modifier.fillMaxWidth().demoBounds(model, "profile"),
            )
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    OreText(
                        model.tr("Interface density", "界面布局密度"),
                        style = OreTheme.typography.label,
                        color = colors[OreColors.mutedText],
                    )
                    OreSelect(
                        layoutModes.indices.toList(),
                        model.formSelectChoice,
                        { model.formSelectChoice = it },
                        Modifier.fillMaxWidth(),
                        optionLabel = { layoutModes[it] },
                    )
                }
                OreIntField(
                    autoSaveMinutes,
                    { autoSaveMinutes = it },
                    Modifier.weight(1f),
                    range = 1..60,
                    label = model.tr("Auto-save interval (min)", "自动保存间隔（分钟）"),
                )
            }
        }
        OreDivider()
        ShowcaseGroup(title = model.tr("Audio & preferences", "音频与偏好设置")) {
            OreCard(Modifier.fillMaxWidth(), style = OreCardStyle.Filled) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        OreText(model.tr("Notification sounds", "提示音效"))
                        OreText(
                            model.tr("Enables master volume control below.", "开启后可调节下方主音量滑块。"),
                            style = OreTheme.typography.caption,
                            color = colors[OreColors.mutedText],
                        )
                    }
                    OreSwitch(model.enabled, { model.enabled = it })
                }
                OreDivider()
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        OreText(model.tr("Master volume", "主音量"))
                        OreText(
                            "${(model.volume * 100).roundToInt()}%",
                            style = OreTheme.typography.mono,
                            color = colors[OreColors.mutedText],
                        )
                    }
                    OreSlider(model.volume, { model.volume = it }, enabled = model.enabled)
                }
                OreDivider()
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OreText(model.tr("Auto-save configuration", "自动保存配置"), Modifier.weight(1f))
                    OreSwitch(autoSave, { autoSave = it })
                }
            }
            OreCheckbox(
                model.enabled,
                { model.enabled = it },
                label = model.tr("Enable real-time preview effects", "启用实时预览效果"),
            )
        }
    }
}
