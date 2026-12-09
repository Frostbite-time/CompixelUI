package dev.compixel.demo.preview.pages

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import dev.compixel.demo.preview.DemoExternalLink
import dev.compixel.demo.preview.DemoModel
import dev.compixel.demo.preview.ShowcaseGroup
import dev.compixel.demo.preview.ShowcasePageHeader
import dev.compixel.demo.preview.ShowcaseScrollPage
import dev.compixel.ui.ore.button.OreButton
import dev.compixel.ui.ore.button.OreButtonStyle
import dev.compixel.ui.ore.display.OreGlyph
import dev.compixel.ui.ore.display.OreIcon
import dev.compixel.ui.ore.display.OreText
import dev.compixel.ui.ore.layout.OreDivider
import dev.compixel.ui.ore.navigation.OreLink
import dev.compixel.ui.ore.overlay.OreConfirmLinkText
import dev.compixel.ui.ore.overlay.ProvideConfirmUriHandler
import dev.compixel.ui.ore.theme.OreColors
import dev.compixel.ui.ore.theme.OreTheme

@Composable
internal fun LinkPage(model: DemoModel) {
    val colors = OreTheme.colors
    var clicks by remember { mutableIntStateOf(0) }
    val confirmText =
        OreConfirmLinkText(
            title = model.tr("Open external link?", "打开外部链接？"),
            description =
                model.tr(
                    "You are about to open an external page in your default browser:",
                    "即将在系统默认浏览器中打开以下外部页面：",
                ),
            cancel = model.tr("Cancel", "取消"),
            copy = model.tr("Copy link", "复制链接"),
            copied = model.tr("Copied", "已复制"),
            open = model.tr("Open", "打开浏览器"),
            close = model.tr("Close", "关闭"),
        )

    ProvideConfirmUriHandler(text = confirmText) {
        val uriHandler = androidx.compose.ui.platform.LocalUriHandler.current
        ShowcaseScrollPage {
            ShowcasePageHeader(
                title = model.tr("Link & Link Confirmation", "文本链接与外链确认"),
                subtitle =
                    model.tr(
                        "Zero-chrome text links (OreLink) plus OreConfirmLinkDialog / ProvideConfirmUriHandler for unified external URL confirmation.",
                        "纯文本链接（OreLink）与配套外链确认框（ProvideConfirmUriHandler），统一接管按钮和链接的外链跳转。",
                    ),
                apiTag = "OreLink · ProvideConfirmUriHandler",
            )
            ShowcaseGroup(
                title = model.tr("Standalone & inline text links", "独立与行内文本链接"),
                description =
                    model.tr(
                        "Hover underlines standalone links; inline prose links stay underlined for clear affordance.",
                        "独立链接悬停显示下划线，行内正文链接保持下划线以区分普通文字。",
                    ),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OreLink(model.tr("Action link", "站内动作链接"), onClick = { clicks++ })
                    OreLink(
                        model.tr("CompixelUI GitHub", "CompixelUI 仓库"),
                        url = DemoExternalLink.GitHub.url,
                    )
                    OreLink(model.tr("Disabled link", "禁用链接"), onClick = {}, enabled = false)
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    OreText(model.tr("Read the", "完整说明请查看"), color = colors[OreColors.mutedText])
                    OreLink(
                        model.tr("theme documentation", "主题与音效文档"),
                        url = "https://github.com/Frostbite-time/CompixelUI/blob/0.3.0/docs/zh-CN/themes.md",
                        inline = true,
                    )
                    OreText(model.tr("for JSON formats.", "了解 JSON 配置格式。"), color = colors[OreColors.mutedText])
                }
                OreText(
                    model.tr("Internal link clicks: ", "动作链接点击次数：") + clicks,
                    style = OreTheme.typography.mono,
                    color = colors[OreColors.mutedText],
                )
            }
            OreDivider()
            ShowcaseGroup(
                title =
                    model.tr(
                        "Unified confirmation via ProvideConfirmUriHandler",
                        "通过 ProvideConfirmUriHandler 统一接管确认框",
                    ),
                description =
                    model.tr(
                        "Any OreButton or OreLink inside ProvideConfirmUriHandler gets an OreUI confirmation modal automatically — no dedicated LinkButton needed.",
                        "包裹在 ProvideConfirmUriHandler 内的任意 OreButton 或 OreLink 调用 LocalUriHandler 时都会自动弹出 OreUI 确认框。",
                    ),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OreButton(
                        model.tr("Open via Ghost button", "Ghost 按钮打开外链"),
                        onClick = { uriHandler.openUri(DemoExternalLink.GitHub.url) },
                        style = OreButtonStyle.Ghost,
                        trailingIcon = { OreIcon(OreGlyph.Link) },
                    )
                    OreButton(
                        model.tr("Open via Primary button", "主按钮打开外链"),
                        onClick = { uriHandler.openUri("https://carbondesignsystem.com/components/link/usage/") },
                        style = OreButtonStyle.Primary,
                        trailingIcon = { OreIcon(OreGlyph.Link) },
                    )
                }
            }
        }
    }
}
