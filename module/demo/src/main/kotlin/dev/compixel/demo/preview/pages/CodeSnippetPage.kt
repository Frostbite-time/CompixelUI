package dev.compixel.demo.preview.pages

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import dev.compixel.demo.preview.DemoModel
import dev.compixel.demo.preview.ShowcaseGroup
import dev.compixel.demo.preview.ShowcasePageHeader
import dev.compixel.demo.preview.ShowcaseScrollPage
import dev.compixel.demo.preview.demoBounds
import dev.compixel.ui.ore.display.OreCodeSnippet
import dev.compixel.ui.ore.display.OreCodeSnippetStyle
import dev.compixel.ui.ore.display.OreText
import dev.compixel.ui.ore.layout.OreDivider
import dev.compixel.ui.ore.selection.OreCheckbox
import dev.compixel.ui.ore.theme.OreColors
import dev.compixel.ui.ore.theme.OreTheme

@Composable
internal fun CodeSnippetPage(model: DemoModel) {
    val colors = OreTheme.colors
    val copyText = model.tr("Copy", "复制")
    val copiedText = model.tr("Copied", "已复制")
    val expandText = model.tr("Show more", "展开全部")
    val collapseText = model.tr("Show less", "收起")

    val jsonSample =
        """
        {
          "format": 1,
          "name": "Soft UI Clicks",
          "extends": "default",
          "endpoint": "https://cdn.example.com/assets/themes/v3/sound-presets/soft-ui-clicks-manifest.json?locale=zh_cn&checksum=9f86d081",
          "sounds": {
            "click": "example:sounds/ui/soft_click.ogg",
            "toggle": { "id": "minecraft:block.lever.click", "volume": 0.25, "pitch": 1.1 },
            "step": "none",
            "menu": { "id": "minecraft:ui.button.click", "pitch": 0.95 },
            "confirm": { "id": "example:sounds/ui/confirm_chime.ogg", "volume": 0.4, "pitch": 1.0 },
            "cancel": { "id": "example:sounds/ui/cancel_tick.ogg", "volume": 0.3, "pitch": 0.85 }
          },
          "fallback": {
            "retryAttempts": 3,
            "timeoutMs": 5000,
            "cacheDir": "/var/cache/compixel/themes/presets/soft-ui-clicks/decoded-buffers",
            "hotReload": true
          }
        }
        """
            .trimIndent()

    val styledJson =
        remember(colors) {
            buildAnnotatedString {
                withStyle(SpanStyle(color = colors[OreColors.mutedText])) { append("{") }
                withStyle(SpanStyle(color = colors[OreColors.indicator])) { append("\"host\"") }
                withStyle(SpanStyle(color = colors[OreColors.mutedText])) { append(": ") }
                withStyle(SpanStyle(color = colors[OreColors.text])) { append("\"localhost\"") }
                withStyle(SpanStyle(color = colors[OreColors.mutedText])) { append(", ") }
                withStyle(SpanStyle(color = colors[OreColors.indicator])) { append("\"port\"") }
                withStyle(SpanStyle(color = colors[OreColors.mutedText])) { append(": ") }
                withStyle(SpanStyle(color = colors[OreColors.warning])) { append("8080") }
                withStyle(SpanStyle(color = colors[OreColors.mutedText])) { append("}") }
            }
        }

    ShowcaseScrollPage {
        ShowcasePageHeader(
            title = model.tr("Code snippet", "代码片段"),
            subtitle =
                model.tr(
                    "Copyable monospace snippets in Inline, SingleLine, and collapsible MultiLine variants supporting String and AnnotatedString.",
                    "提供行内、单行与可折叠多行三种等宽代码片段，支持纯文本与 AnnotatedString 富文本着色，一键复制纯净文本。",
                ),
            apiTag = "OreCodeSnippet",
        )
        ShowcaseGroup(
            title = model.tr("Inline & Single-line", "行内与单行代码片段"),
            description = model.tr("Click inline tokens or the trailing copy button.", "点击行内词条或右侧复制按钮即可写入剪贴板。"),
        ) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
            ) {
                OreText(model.tr("Reload packs with", "执行资源重载："), Modifier.align(Alignment.CenterVertically))
                OreCodeSnippet(
                    code = "F3 + T",
                    modifier = Modifier.demoBounds(model, "snippet-inline"),
                    style = OreCodeSnippetStyle.Inline,
                    copyLabel = copyText,
                    copiedLabel = copiedText,
                    onCopy = { model.codeSnippetLastCopied = it },
                )
                OreText(model.tr("or override", "或覆写路径"), Modifier.align(Alignment.CenterVertically))
                OreCodeSnippet(
                    code = "compixel:sounds/default.json",
                    style = OreCodeSnippetStyle.Inline,
                    copyLabel = copyText,
                    copiedLabel = copiedText,
                )
            }
            OreCodeSnippet(
                code =
                    "./gradlew :desktop:run --console=plain -PcompixelTargets=none --args=\"--theme=default --locale=zh_cn --scale=1.5\"",
                style = OreCodeSnippetStyle.SingleLine,
                copyLabel = copyText,
                copiedLabel = copiedText,
            )
            OreCodeSnippet(
                code = styledJson,
                style = OreCodeSnippetStyle.SingleLine,
                copyLabel = copyText,
                copiedLabel = copiedText,
            )
        }
        OreDivider()
        ShowcaseGroup(
            title = model.tr("Multi-line with fade & dual-axis scroll", "多行代码块（渐变展开与双向滚动）"),
            description =
                model.tr(
                    "Smooth bottom fade when collapsed, horizontal scrollbar for long lines, and bounded vertical scrolling when expanded.",
                    "折叠态底部柔和渐变过渡；未开启自动换行时支持横向滚动，展开超长代码后支持纵向滚动。",
                ),
            trailing = {
                OreCheckbox(
                    model.codeSnippetWrap,
                    { model.codeSnippetWrap = it },
                    modifier = Modifier.demoBounds(model, "snippet-wrap"),
                    label = model.tr("Word wrap", "自动换行"),
                )
            },
        ) {
            OreCodeSnippet(
                code = jsonSample,
                modifier = Modifier.demoBounds(model, "snippet-multiline"),
                style = OreCodeSnippetStyle.MultiLine,
                collapsedMaxLines = 5,
                expandedMaxHeight = 132.dp,
                softWrap = model.codeSnippetWrap,
                copyLabel = copyText,
                copiedLabel = copiedText,
                expandLabel = expandText,
                collapseLabel = collapseText,
            )
        }
    }
}
