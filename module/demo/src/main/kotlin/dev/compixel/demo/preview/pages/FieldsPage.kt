package dev.compixel.demo.preview.pages

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.*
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
import dev.compixel.demo.preview.componentBounds
import dev.compixel.ui.ore.display.OreGlyph
import dev.compixel.ui.ore.display.OreIcon
import dev.compixel.ui.ore.display.OreText
import dev.compixel.ui.ore.input.OreColorPicker
import dev.compixel.ui.ore.input.OreIntField
import dev.compixel.ui.ore.input.OreTextField
import dev.compixel.ui.ore.layout.OreDivider
import dev.compixel.ui.ore.layout.OreSurface
import dev.compixel.ui.ore.layout.OreSurfaceStyle
import dev.compixel.ui.ore.selection.OreSelect
import dev.compixel.ui.ore.theme.OreColors
import dev.compixel.ui.ore.theme.OreTheme

@Composable
internal fun FieldsPage(model: DemoModel) {
    var searchValue by remember { mutableStateOf("") }
    var helperValue by remember { mutableStateOf("project_alpha") }
    ShowcaseScrollPage {
        ShowcasePageHeader(
            title = model.tr("Text input", "文本输入与表单对比"),
            subtitle =
                model.tr(
                    "Recessed 16dp text fields across default, helper, read-only, error, and disabled states.",
                    "16dp 内凹文本框（标准、辅助说明、只读、校验错误、禁用）与同框表单高度对比。",
                ),
            apiTag = "OreTextField",
        )
        ShowcaseGroup(title = model.tr("Text field states", "文本框状态")) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OreTextField(
                    searchValue,
                    { searchValue = it },
                    Modifier.weight(1f),
                    label = model.tr("With leading icon", "带前缀图标"),
                    placeholder = model.tr("Type to filter…", "输入过滤…"),
                    leadingIcon = { OreIcon(OreGlyph.MagnifyingGlass) },
                )
                OreTextField(
                    helperValue,
                    { helperValue = it },
                    Modifier.weight(1f),
                    label = model.tr("With helper text", "带辅助提示"),
                    supportingText = model.tr("Lowercase letters and underscores", "仅限小写字母与下划线"),
                )
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OreTextField(
                    model.tr("Read-only snapshot", "只读快照值"),
                    {},
                    Modifier.weight(1f),
                    label = model.tr("Read only", "只读"),
                    readOnly = true,
                )
                OreTextField(
                    model.scrolledText,
                    { model.scrolledText = it },
                    modifier = Modifier.weight(1f).componentBounds(model, "field-error"),
                    label = model.tr("Error validation", "校验错误"),
                    placeholder = model.tr("Error state", "错误状态"),
                    supportingText = model.tr("Invalid value", "输入无效"),
                    isError = true,
                )
            }
            OreTextField(
                model.tr("Disabled input value", "禁用态内容"),
                {},
                Modifier.fillMaxWidth(),
                enabled = false,
                label = model.tr("Disabled", "禁用"),
            )
        }
        OreDivider()
        FormControlsComparisonSection(model)
    }
}

/**
 * Same-frame visual comparison of form controls (`OreTextField`, `OreIntField`, `OreSelect`, `OreColorPicker`) so
 * height and material differences are directly inspectable side by side.
 */
@Composable
private fun FormControlsComparisonSection(model: DemoModel) {
    val colors = OreTheme.colors
    val options = listOf(model.tr("Compact", "紧凑"), model.tr("Standard", "标准"), model.tr("Comfortable", "宽松"))
    var compareText by remember { mutableStateOf("Notes") }
    ShowcaseGroup(
        title = model.tr("Same-frame form alignment", "表单控件同框对齐对比"),
        description =
            model.tr(
                "Bottom-aligned row comparing 16dp recessed wells (TextField / IntField), 20dp raised OreSelect, and 24dp color swatch.",
                "底对齐同排展示：直观对比 16dp 内凹输入框、20dp 凸起下拉框与 24dp 选色色块的高度和材质差异。",
            ),
    ) {
        OreSurface(Modifier.fillMaxWidth(), style = OreSurfaceStyle.Flat) {
            Column(Modifier.padding(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    OreTextField(
                        compareText,
                        { compareText = it },
                        Modifier.weight(1f),
                        label = model.tr("OreTextField (16dp)", "文本框（16dp）"),
                        placeholder = model.tr("Filter…", "过滤…"),
                        leadingIcon = { OreIcon(OreGlyph.MagnifyingGlass) },
                    )
                    OreIntField(
                        model.intValue,
                        { model.intValue = it },
                        Modifier.weight(1f),
                        range = 0..100,
                        label = model.tr("OreIntField (16dp)", "整数框（16dp）"),
                    )
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        OreText(
                            model.tr("OreSelect (20dp)", "下拉框（20dp）"),
                            style = OreTheme.typography.label,
                            color = colors[OreColors.mutedText],
                        )
                        OreSelect(
                            options.indices.toList(),
                            model.formSelectChoice,
                            { model.formSelectChoice = it },
                            Modifier.fillMaxWidth(),
                            optionLabel = { options[it] },
                        )
                    }
                }
                OreDivider()
                OreText(
                    model.tr("OreColorPicker hex row (24dp swatch vs 16dp OreTextField)", "选色器底行（24dp 色块 vs 16dp 文本框）"),
                    style = OreTheme.typography.caption,
                    color = colors[OreColors.mutedText],
                )
                OreColorPicker(
                    model.color,
                    { model.color = it },
                    Modifier.fillMaxWidth(),
                    planeHeight = 36.dp,
                    showAlpha = false,
                )
            }
        }
    }
}
