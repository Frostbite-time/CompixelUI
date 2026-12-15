package dev.compixel.ui.ore.theme

import androidx.compose.foundation.LocalContextMenuRepresentation
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import dev.compixel.ui.UiDesign
import dev.compixel.ui.ore.internal.CompixelFont
import dev.compixel.ui.ore.overlay.OreTextContextMenu
import dev.compixel.ui.resources.fontResource
import dev.compixel.ui.theme.ColorSchemeOwner
import dev.compixel.ui.theme.ColorValues
import dev.compixel.ui.theme.SoundSchemeOwner
import dev.compixel.ui.theme.SoundValues
import dev.compixel.ui.theme.colors
import dev.compixel.ui.theme.sounds

internal val LocalOreColors = staticCompositionLocalOf { OreColors.defaults }
private val LocalOreSounds = staticCompositionLocalOf { OreSounds.defaults }
private val LocalOreTypography = staticCompositionLocalOf { OreTypography() }
private val LocalOreMetrics = staticCompositionLocalOf { OreMetrics.Standard }
internal val LocalOreContentColor = compositionLocalOf { OreColors.defaults[OreColors.text] }
internal val LocalOreIconShadowColor = compositionLocalOf<Color?> { null }
internal val LocalOreIconSize = compositionLocalOf { 12.dp }
internal val LocalOreTextStyle = compositionLocalOf<TextStyle?> { null }

object OreTheme {
    /** The Ore colors of the surrounding [OreTheme], read with `colors[OreColors.panel]`. */
    val colors: ColorValues
        @Composable get() = LocalOreColors.current

    /** The Ore sounds of the surrounding [OreTheme], read with `sounds[OreSounds.button]`. */
    val sounds: SoundValues
        @Composable get() = LocalOreSounds.current

    val metrics: OreMetrics
        @Composable get() = LocalOreMetrics.current

    /** Active foreground content color propagated into buttons, tabs, menus, callouts, and icon slots. */
    val contentColor: Color
        @Composable get() = LocalOreContentColor.current

    /** The Compixel pixel font, including any resource-pack override at `compixel:font/compixel.ttf`. */
    val fontFamily: FontFamily
        @Composable get() = fontResource(CompixelFont.RESOURCE_PATH, CompixelFont.family, retainUntilReload = true)

    val typography: OreTypography
        @Composable
        get() {
            val styles = LocalOreTypography.current
            val font = fontFamily
            return remember(styles, font) {
                styles.copy(
                    display = styles.display.copy(fontFamily = styles.display.fontFamily ?: font),
                    headline = styles.headline.copy(fontFamily = styles.headline.fontFamily ?: font),
                    title = styles.title.copy(fontFamily = styles.title.fontFamily ?: font),
                    body = styles.body.copy(fontFamily = styles.body.fontFamily ?: font),
                    label = styles.label.copy(fontFamily = styles.label.fontFamily ?: font),
                    caption = styles.caption.copy(fontFamily = styles.caption.fontFamily ?: font),
                    mono = styles.mono.copy(fontFamily = styles.mono.fontFamily ?: font),
                )
            }
        }
}

/** Applies Ore's [colors], [sounds], [typography] and [metrics] to [content], including text selection and menus. */
@Composable
fun OreTheme(
    colors: ColorValues = OreTheme.colors,
    sounds: SoundValues = OreTheme.sounds,
    typography: OreTypography = LocalOreTypography.current,
    metrics: OreMetrics = LocalOreMetrics.current,
    content: @Composable () -> Unit,
) {
    require(colors.schema === OreColors) { "OreTheme needs Ore colors, not ${colors.schema}" }
    require(sounds.schema === OreSounds) { "OreTheme needs Ore sounds, not ${sounds.schema}" }
    val selection = remember(colors) { TextSelectionColors(colors[OreColors.indicator], colors[OreColors.selection]) }
    CompositionLocalProvider(
        LocalOreColors provides colors,
        LocalOreSounds provides sounds,
        LocalOreTypography provides typography,
        LocalOreMetrics provides metrics,
        LocalOreContentColor provides colors[OreColors.text],
        LocalOreIconShadowColor provides null,
        LocalOreIconSize provides 12.dp,
        LocalTextSelectionColors provides selection,
        LocalContextMenuRepresentation provides OreTextContextMenu,
        content = content,
    )
}

/**
 * Ore as a host's design: its content gets the Ore color and sound schemes for [namespace]. Screens use CompixelUI's
 * own schemes by default; a mod that styles its screens with Ore can name itself, `OreDesign("examplemod")`, to offer
 * color and sound schemes of its own.
 */
class OreDesign(namespace: String = "compixel") : UiDesign {
    override val colorOwner = ColorSchemeOwner(namespace, OreColors)
    override val soundOwner = SoundSchemeOwner(namespace, OreSounds)

    @Composable
    override fun Decorate(content: @Composable () -> Unit) {
        OreTheme(colors = colorOwner.colors(), sounds = soundOwner.sounds(), content = content)
    }

    override fun preview(): @Composable () -> Unit = { OrePreview() }
}
