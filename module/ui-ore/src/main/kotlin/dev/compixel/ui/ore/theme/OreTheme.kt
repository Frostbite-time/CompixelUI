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

private val LocalOreColors = staticCompositionLocalOf { OreColors.defaults }
private val LocalOreSounds = staticCompositionLocalOf { OreSounds.defaults }
private val LocalOreTypography = staticCompositionLocalOf { OreTypography() }
private val LocalOreMetrics = staticCompositionLocalOf { OreMetrics.Standard }
private val LocalOreFontStyle = staticCompositionLocalOf { OreFontStyle.Pixel }
internal val LocalOreContentColor = compositionLocalOf { Color(0xFFECEEF5) }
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

    val fontStyle: OreFontStyle
        @Composable get() = LocalOreFontStyle.current

    /** Active foreground content color propagated into buttons, tabs, menus, callouts, and icon slots. */
    val contentColor: Color
        @Composable get() = LocalOreContentColor.current

    /**
     * Both built-in reloadable OreUI font families:
     * - `fonts.pixel`: default Compixel pixel font (`compixel:font/compixel.ttf`).
     * - `fonts.modern`: squared-geometric modern font (`compixel:font/compixel_modern.ttf`, Chakra Petch + IBM Plex
     *   Sans SC) for places that explicitly request modern typography.
     */
    val fonts: OreFonts
        @Composable
        get() {
            val pixel = fontResource(CompixelFont.RESOURCE_PATH, CompixelFont.family)
            val modern = fontResource(CompixelFont.MODERN_RESOURCE_PATH, CompixelFont.modernFamily)
            return remember(pixel, modern) { OreFonts(pixel = pixel, modern = modern) }
        }

    val typography: OreTypography
        @Composable
        get() {
            val styles = LocalOreTypography.current
            val activeFontStyle = LocalOreFontStyle.current
            val font =
                when (activeFontStyle) {
                    OreFontStyle.Pixel -> fontResource(CompixelFont.RESOURCE_PATH, CompixelFont.family)
                    OreFontStyle.Modern -> fontResource(CompixelFont.MODERN_RESOURCE_PATH, CompixelFont.modernFamily)
                }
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

/**
 * Gives [content] Ore's [colors], [sounds], [typography], [metrics], and [fontStyle]: its controls, text selection and
 * text-field menus. By default [fontStyle] is [OreFontStyle.Pixel] (Compixel); wrap specific modern sections with
 * `OreTheme(fontStyle = OreFontStyle.Modern)` or read `OreTheme.fonts.modern` directly.
 */
@Composable
fun OreTheme(
    colors: ColorValues = OreTheme.colors,
    sounds: SoundValues = OreTheme.sounds,
    typography: OreTypography = LocalOreTypography.current,
    metrics: OreMetrics = LocalOreMetrics.current,
    fontStyle: OreFontStyle = LocalOreFontStyle.current,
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
        LocalOreFontStyle provides fontStyle,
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
