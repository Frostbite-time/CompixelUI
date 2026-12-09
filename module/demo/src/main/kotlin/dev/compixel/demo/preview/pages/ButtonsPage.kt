package dev.compixel.demo.preview.pages

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.dp
import dev.compixel.demo.preview.DemoModel
import dev.compixel.demo.preview.ShowcaseGroup
import dev.compixel.demo.preview.ShowcasePageHeader
import dev.compixel.demo.preview.ShowcaseScrollPage
import dev.compixel.ui.ore.button.OreButton
import dev.compixel.ui.ore.button.OreButtonStyle
import dev.compixel.ui.ore.button.OreIconButton
import dev.compixel.ui.ore.display.OreGlyph
import dev.compixel.ui.ore.display.OreIcon
import dev.compixel.ui.ore.layout.OreDivider
import dev.compixel.ui.ore.layout.OreVerticalDivider
import dev.compixel.ui.ore.selection.OreCheckbox
import dev.compixel.ui.ore.theme.OreTheme

@Composable
internal fun ButtonsPage(model: DemoModel) {
    var interactiveEnabled by remember { mutableStateOf(true) }
    var showIcons by remember { mutableStateOf(true) }
    var secondarySelected by remember { mutableStateOf(true) }
    var outlinedSelected by remember { mutableStateOf(true) }
    var ghostSelected by remember { mutableStateOf(true) }
    ShowcaseScrollPage {
        ShowcasePageHeader(
            title = model.tr("Button", "按钮"),
            subtitle =
                model.tr(
                    "Tactile 3D keycap actions, flat outlined/ghost variants, quiet inline micro-buttons, and icon buttons.",
                    "3D 立体键帽按钮、扁平描边/幽灵按钮、行内轻按钮与图标按钮全变体。",
                ),
            apiTag = "OreButton · OreIconButton",
        )
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OreCheckbox(interactiveEnabled, { interactiveEnabled = it }, label = model.tr("Enabled", "启用"))
            OreCheckbox(showIcons, { showIcons = it }, label = model.tr("Leading icons", "显示图标"))
        }
        ShowcaseGroup(
            title = model.tr("Standard styles", "标准按钮样式"),
            description =
                model.tr(
                    "Primary, Warning, Danger, and Secondary share the 2dp lower ledge; Outlined and Ghost stay flat.",
                    "主按钮、警告、危险与次要按钮带 2dp 立体底沿；描边与幽灵按钮保持扁平。",
                ),
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OreButton(
                    model.tr("Primary", "主要"),
                    {},
                    Modifier.weight(1f),
                    enabled = interactiveEnabled,
                    style = OreButtonStyle.Primary,
                    leadingIcon = if (showIcons) ({ OreIcon(OreGlyph.Checkmark) }) else null,
                )
                OreButton(
                    model.tr("Warning", "警告"),
                    {},
                    Modifier.weight(1f),
                    enabled = interactiveEnabled,
                    style = OreButtonStyle.Warning,
                    leadingIcon = if (showIcons) ({ OreIcon(OreGlyph.ExclamationTriangle) }) else null,
                )
                OreButton(
                    model.tr("Danger", "危险"),
                    {},
                    Modifier.weight(1f),
                    enabled = interactiveEnabled,
                    style = OreButtonStyle.Danger,
                    leadingIcon = if (showIcons) ({ OreIcon(OreGlyph.Trash) }) else null,
                )
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OreButton(
                    model.tr("Secondary", "次要"),
                    {},
                    Modifier.weight(1f),
                    enabled = interactiveEnabled,
                    style = OreButtonStyle.Secondary,
                    leadingIcon = if (showIcons) ({ OreIcon(OreGlyph.Gear) }) else null,
                )
                OreButton(
                    model.tr("Outlined", "描边"),
                    {},
                    Modifier.weight(1f),
                    enabled = interactiveEnabled,
                    style = OreButtonStyle.Outlined,
                )
                OreButton(
                    model.tr("Ghost", "幽灵"),
                    {},
                    Modifier.weight(1f),
                    enabled = interactiveEnabled,
                    style = OreButtonStyle.Ghost,
                )
            }
        }
        OreDivider()
        ShowcaseGroup(
            title = model.tr("Selected toggle states", "工具栏选中态"),
            description =
                model.tr(
                    "Secondary elevates to Primary; Outlined adds a tinted fill and indicator border; Ghost stays borderless with a subtle tint.",
                    "Secondary 切换为主色立体键帽；Outlined 显示浅主色底与指示色描边；Ghost 保持无边框，仅以浅主色底标示选中。",
                ),
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OreButton(
                    if (secondarySelected) model.tr("Secondary (on)", "次要（选中）")
                    else model.tr("Secondary (off)", "次要（未选）"),
                    { secondarySelected = !secondarySelected },
                    Modifier.weight(1f),
                    enabled = interactiveEnabled,
                    selected = secondarySelected,
                    style = OreButtonStyle.Secondary,
                    leadingIcon = if (showIcons) ({ OreIcon(OreGlyph.Pin) }) else null,
                )
                OreButton(
                    if (outlinedSelected) model.tr("Outlined (on)", "描边（选中）") else model.tr("Outlined (off)", "描边（未选）"),
                    { outlinedSelected = !outlinedSelected },
                    Modifier.weight(1f),
                    enabled = interactiveEnabled,
                    selected = outlinedSelected,
                    style = OreButtonStyle.Outlined,
                    leadingIcon = if (showIcons) ({ OreIcon(OreGlyph.Funnel) }) else null,
                )
                OreButton(
                    if (ghostSelected) model.tr("Ghost (on)", "幽灵（选中）") else model.tr("Ghost (off)", "幽灵（未选）"),
                    { ghostSelected = !ghostSelected },
                    Modifier.weight(1f),
                    enabled = interactiveEnabled,
                    selected = ghostSelected,
                    style = OreButtonStyle.Ghost,
                    leadingIcon = if (showIcons) ({ OreIcon(OreGlyph.Bookmark) }) else null,
                )
            }
        }
        OreDivider()
        ShowcaseGroup(
            title = model.tr("Inline micro-buttons", "行内紧凑微按钮"),
            description =
                model.tr(
                    "Quiet 14dp actions designed for list rows, card footers, and compact toolbars.",
                    "专为列表行尾、卡片底栏与工具栏设计的 14dp 轻量按钮。",
                ),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                OreButton(
                    model.tr("Inline primary", "行内主按钮"),
                    {},
                    enabled = interactiveEnabled,
                    style = OreButtonStyle.InlinePrimary,
                )
                OreIconButton(
                    model.tr("Inline primary icon", "行内主图标"),
                    {},
                    enabled = interactiveEnabled,
                    style = OreButtonStyle.InlinePrimary,
                ) {
                    OreIcon(OreGlyph.Plus)
                }
                OreButton(
                    model.tr("Inline tonal", "行内轻按钮"),
                    {},
                    enabled = interactiveEnabled,
                    style = OreButtonStyle.InlineTonal,
                )
                OreIconButton(
                    model.tr("Inline tonal icon", "行内轻图标"),
                    {},
                    enabled = interactiveEnabled,
                    style = OreButtonStyle.InlineTonal,
                ) {
                    OreIcon(OreGlyph.Gear)
                }
                OreButton(model.tr("Disabled", "禁用"), {}, enabled = false, style = OreButtonStyle.InlineTonal)
            }
        }
        OreDivider()
        ShowcaseGroup(
            title = model.tr("Icon buttons & custom slot", "图标按钮与自定义绘制槽"),
            description =
                model.tr(
                    "OreIconButton renders built-in OreGlyphs or arbitrary Canvas artwork across every button style.",
                    "OreIconButton 支持全部内置矢量图标及自定义 Canvas 图标槽。",
                ),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                for ((glyph, style, tip) in
                    listOf(
                        Triple(OreGlyph.Plus, OreButtonStyle.Primary, model.tr("Add", "添加")),
                        Triple(OreGlyph.Pencil, OreButtonStyle.Secondary, model.tr("Edit", "编辑")),
                        Triple(OreGlyph.ExclamationTriangle, OreButtonStyle.Warning, model.tr("Warning", "警告")),
                        Triple(OreGlyph.Trash, OreButtonStyle.Danger, model.tr("Delete", "删除")),
                        Triple(OreGlyph.Funnel, OreButtonStyle.Outlined, model.tr("Filter", "筛选")),
                        Triple(OreGlyph.Gear, OreButtonStyle.Ghost, model.tr("Settings", "设置")),
                    )) {
                    OreIconButton(tip, {}, enabled = interactiveEnabled, style = style) { OreIcon(glyph) }
                }
                OreVerticalDivider(Modifier.height(16.dp))
                for ((style, en) in
                    listOf(
                        OreButtonStyle.Primary to interactiveEnabled,
                        OreButtonStyle.Secondary to interactiveEnabled,
                        OreButtonStyle.Ghost to interactiveEnabled,
                        OreButtonStyle.Secondary to false,
                    )) {
                    OreIconButton(model.tr("Custom", "自定义"), {}, enabled = en, style = style) {
                        val contentColor = OreTheme.contentColor
                        Canvas(Modifier.size(8.dp)) {
                            drawRect(contentColor, Offset(size.width * .375f, 0f), Size(size.width * .25f, size.height))
                            drawRect(
                                contentColor,
                                Offset(0f, size.height * .375f),
                                Size(size.width, size.height * .25f),
                            )
                        }
                    }
                }
            }
        }
    }
}
