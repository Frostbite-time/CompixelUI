package dev.compixel.ui.ore.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.sp

/**
 * Selects which bundled OreUI font family drives [OreTheme.typography] when a [TextStyle.fontFamily] is unspecified.
 */
enum class OreFontStyle {
    /** Bundled Compixel pixel font (Monocraft + GNU Unifont) — default across Java Edition in-game UI. */
    Pixel,
    /**
     * Bundled CompixelModern squared-geometric font (Chakra Petch + IBM Plex Sans SC) — opt-in modern display/panels.
     */
    Modern,
}

/** Exposes both bundled reloadable OreUI font families inside [OreTheme.fonts]. */
@Immutable
data class OreFonts(
    val pixel: FontFamily,
    val modern: FontFamily,
)

/**
 * OreUI's semantic integer-sp typography scale. A null [TextStyle.fontFamily] inherits the active [OreTheme] font
 * ([OreFontStyle.Pixel] by default; switch locally via `OreTheme(fontStyle = OreFontStyle.Modern)` or pass `fontFamily
 * = OreTheme.fonts.modern` on specific text/display blocks).
 */
@Immutable
data class OreTypography(
    val body: TextStyle =
        TextStyle(
            fontSize = 9.sp,
            lineHeight = 12.sp,
            fontFeatureSettings = "liga=0,calt=0",
        ),
    val display: TextStyle = body.copy(fontSize = 14.sp, lineHeight = 17.sp),
    val headline: TextStyle = body.copy(fontSize = 11.sp, lineHeight = 15.sp),
    val title: TextStyle = body.copy(fontSize = 10.sp, lineHeight = 14.sp),
    val label: TextStyle = body.copy(fontSize = 8.sp, lineHeight = 11.sp),
    val caption: TextStyle = body.copy(fontSize = 7.sp, lineHeight = 10.sp),
    val mono: TextStyle = body.copy(fontSize = 8.sp, lineHeight = 11.sp, fontFeatureSettings = "tnum,liga=0,calt=0"),
)
