package dev.compixel.demo.preview.pages

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.compixel.demo.preview.DemoModel
import dev.compixel.demo.preview.ShowcaseGroup
import dev.compixel.demo.preview.ShowcasePageHeader
import dev.compixel.demo.preview.ShowcaseScrollPage
import dev.compixel.demo.preview.componentBounds
import dev.compixel.ui.ore.display.OreText
import dev.compixel.ui.ore.input.OreDoubleField
import dev.compixel.ui.ore.input.OreIntField
import dev.compixel.ui.ore.input.OreLongField
import dev.compixel.ui.ore.layout.OreDivider
import dev.compixel.ui.ore.theme.OreColors
import dev.compixel.ui.ore.theme.OreTheme

@Composable
internal fun NumbersPage(model: DemoModel) {
    val colors = OreTheme.colors
    ShowcaseScrollPage {
        ShowcasePageHeader(
            title = model.tr("Number input", "精确数值输入"),
            subtitle =
                model.tr(
                    "Int, 64-bit Long, and Double fields with stepper buttons, arrow/wheel stepping, and Shift/Ctrl multipliers.",
                    "整数、64 位长整数与双精度浮点输入框；Enter 提交、Esc 取消，方向键与滚轮支持 Shift/Ctrl 步进倍增。",
                ),
            apiTag = "OreInt / Long / DoubleField",
        )
        ShowcaseGroup(title = model.tr("64-bit integer & decimal", "64 位整数与高精度浮点")) {
            OreLongField(
                model.longValue,
                { model.longValue = it },
                Modifier.fillMaxWidth().componentBounds(model, "long-field"),
                label = model.tr("Signed 64-bit integer (OreLongField)", "64 位有符号整数（OreLongField）"),
            )
            OreText(
                model.tr("Committed: ", "当前提交值：") + model.longValue,
                style = OreTheme.typography.mono,
                color = colors[OreColors.mutedText],
            )
            OreDoubleField(
                model.doubleValue,
                { model.doubleValue = it },
                Modifier.fillMaxWidth().componentBounds(model, "double-field"),
                label = model.tr("Decimal / exponent (OreDoubleField)", "小数 / 科学计数法（OreDoubleField）"),
                step = .05,
                shiftStep = .5,
                controlStep = 5.0,
            )
            OreText(
                model.tr("Committed: ", "当前提交值：") + model.doubleValue,
                style = OreTheme.typography.mono,
                color = colors[OreColors.mutedText],
            )
        }
        OreDivider()
        ShowcaseGroup(title = model.tr("Integer steppers (OreIntField)", "整型步进框（OreIntField）")) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OreIntField(
                    model.intValue,
                    { model.intValue = it },
                    Modifier.weight(1f),
                    range = 1..64,
                    label = model.tr("Bounded count (1–64)", "限幅数量（1–64）"),
                )
                OreIntField(
                    model.intUnbounded,
                    { model.intUnbounded = it },
                    Modifier.weight(1f),
                    label = model.tr("Unbounded integer", "无上下限整数"),
                )
            }
            OreLongField(
                42,
                {},
                Modifier.fillMaxWidth(),
                enabled = false,
                label = model.tr("Disabled numeric field", "禁用态数值框"),
            )
        }
    }
}
