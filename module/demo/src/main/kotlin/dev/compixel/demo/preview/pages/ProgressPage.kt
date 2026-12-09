package dev.compixel.demo.preview.pages

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.compixel.demo.preview.DemoModel
import dev.compixel.demo.preview.ShowcaseGroup
import dev.compixel.demo.preview.ShowcasePageHeader
import dev.compixel.demo.preview.ShowcaseScrollPage
import dev.compixel.ui.ore.button.OreButton
import dev.compixel.ui.ore.button.OreButtonStyle
import dev.compixel.ui.ore.display.OreProgressBar
import dev.compixel.ui.ore.display.OreText
import dev.compixel.ui.ore.display.OreTone
import dev.compixel.ui.ore.layout.OreDivider
import dev.compixel.ui.ore.layout.OreSurface
import dev.compixel.ui.ore.layout.OreSurfaceStyle
import dev.compixel.ui.ore.theme.OreColors
import dev.compixel.ui.ore.theme.OreTheme

@Composable
internal fun ProgressPage(model: DemoModel) {
    val colors = OreTheme.colors
    ShowcaseScrollPage {
        ShowcasePageHeader(
            title = model.tr("Progress bar", "进度条"),
            subtitle =
                model.tr(
                    "Determinate and indeterminate progress bars (separated from Slider; visual redesign queued).",
                    "确定态与不定态进度指示器（已独立于滑块展示，视觉样式计划后续单独重设计）。",
                ),
            apiTag = "OreProgressBar",
        )
        ShowcaseGroup(
            title = model.tr("Determinate tones", "确定进度（全语义色）"),
            trailing = {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    for (preset in listOf(0f, 0.35f, 0.65f, 1f)) {
                        OreButton(
                            "${(preset * 100).toInt()}%",
                            { model.progressValue = preset },
                            style = OreButtonStyle.InlineTonal,
                        )
                    }
                    OreButton(
                        "-10%",
                        { model.progressValue = (model.progressValue - 0.1f).coerceIn(0f, 1f) },
                        style = OreButtonStyle.InlineTonal,
                    )
                    OreText("${(model.progressValue * 100).toInt()}%", style = OreTheme.typography.mono)
                    OreButton(
                        "+10%",
                        { model.progressValue = (model.progressValue + 0.1f).coerceIn(0f, 1f) },
                        style = OreButtonStyle.InlineTonal,
                    )
                }
            },
        ) {
            OreSurface(Modifier.fillMaxWidth(), style = OreSurfaceStyle.Flat) {
                Column(Modifier.padding(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (tone in OreTone.entries) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                OreText(
                                    tone.name,
                                    style = OreTheme.typography.caption,
                                    color = colors[OreColors.mutedText],
                                )
                                OreText(
                                    "${(model.progressValue * 100).toInt()}%",
                                    style = OreTheme.typography.mono,
                                    color = colors[OreColors.mutedText],
                                )
                            }
                            OreProgressBar(model.progressValue, tone = tone)
                        }
                    }
                }
            }
        }
        OreDivider()
        ShowcaseGroup(
            title = model.tr("Indeterminate activity", "不确定加载态"),
            description =
                model.tr(
                    "Continuous sweeping indicator when total duration is unknown.",
                    "无法预估总耗时时的持续循环进度条。",
                ),
        ) {
            OreProgressBar(tone = OreTone.Primary)
            OreProgressBar(tone = OreTone.Warning)
        }
    }
}
