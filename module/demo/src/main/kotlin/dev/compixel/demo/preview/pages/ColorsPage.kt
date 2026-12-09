package dev.compixel.demo.preview.pages

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import dev.compixel.demo.preview.DemoModel
import dev.compixel.demo.preview.ShowcaseGroup
import dev.compixel.demo.preview.ShowcasePageHeader
import dev.compixel.demo.preview.ShowcaseScrollPage
import dev.compixel.demo.preview.componentBounds
import dev.compixel.ui.ore.display.OreText
import dev.compixel.ui.ore.input.OreColorPicker
import dev.compixel.ui.ore.layout.OreDivider
import dev.compixel.ui.ore.selection.OreCheckbox
import dev.compixel.ui.ore.theme.OreColors
import dev.compixel.ui.ore.theme.OreTheme
import kotlin.math.roundToInt

@Composable
internal fun ColorsPage(model: DemoModel) {
    val colors = OreTheme.colors
    val presets =
        listOf(
            Color(0xFF3368A6) to model.tr("Cobalt", "钴蓝"),
            Color(0xFF3A8026) to model.tr("Emerald", "翠绿"),
            Color(0xFFB47E14) to model.tr("Amber", "琥珀"),
            Color(0xFFB84248) to model.tr("Crimson", "绯红"),
            Color(0xCC3C8527) to model.tr("Translucent", "半透绿"),
            Color(0xFFECEEF5) to model.tr("White", "纯白"),
        )
    ShowcaseScrollPage {
        ShowcasePageHeader(
            title = model.tr("Color picker", "颜色与透明度选择"),
            subtitle =
                model.tr(
                    "HSV saturation/value plane, hue & opacity tracks, #RRGGBBAA hex input, and keyboard arrow nudging.",
                    "HSV 饱和度/明度色板、色相与透明度滑条、#RRGGBBAA 输入及键盘微调。",
                ),
            apiTag = "OreColorPicker",
        )
        OreColorPicker(
            model.color,
            { model.color = it },
            Modifier.fillMaxWidth().componentBounds(model, "color-picker"),
            showAlpha = model.colorShowAlpha,
            planeLabel = model.tr("Saturation and brightness", "饱和度与明度"),
            hueLabel = model.tr("Hue", "色相"),
            alphaLabel = model.tr("Opacity", "透明度"),
        )
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OreCheckbox(
                model.colorShowAlpha,
                { model.colorShowAlpha = it },
                label = model.tr("Show opacity track", "显示透明度滑条"),
            )
            Spacer(Modifier.weight(1f))
            val r = (model.color.red * 255).roundToInt()
            val g = (model.color.green * 255).roundToInt()
            val b = (model.color.blue * 255).roundToInt()
            val a = (model.color.alpha * 100).roundToInt()
            OreText(
                "RGBA($r, $g, $b, $a%)",
                style = OreTheme.typography.mono,
                color = colors[OreColors.mutedText],
            )
        }
        OreDivider()
        ShowcaseGroup(title = model.tr("Quick palette swatches", "快捷预设色板")) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                for ((swatch, name) in presets) {
                    val active = model.color == swatch
                    Row(
                        Modifier.background(if (active) colors[OreColors.rowSelected] else colors[OreColors.canvas])
                            .border(1.dp, if (active) colors[OreColors.indicator] else colors[OreColors.border])
                            .clickable { model.color = swatch }
                            .padding(horizontal = 5.dp, vertical = 3.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.size(9.dp).background(swatch).border(1.dp, colors[OreColors.frameEdge]))
                        OreText(name, style = OreTheme.typography.caption)
                    }
                }
            }
        }
    }
}
