package dev.compixel.ui

import androidx.compose.runtime.Composable
import dev.compixel.ui.theme.ColorSchemeOwner
import dev.compixel.ui.theme.LocalColorSchemes
import dev.compixel.ui.theme.LocalSoundPlayer
import dev.compixel.ui.theme.LocalSoundSchemes
import dev.compixel.ui.theme.SoundSchemeOwner

/**
 * A design system's setup around everything a host shows. Hosts apply their design around their content, inside the
 * providers of [LocalSoundPlayer], [LocalSoundSchemes] and [LocalColorSchemes]. [Decorate] gives the content the colors
 * of the scheme [colorOwner]'s player chose (read with `colorOwner.colors()`) and the sounds of [soundOwner] (read with
 * `soundOwner.sounds()`). A design that uses another design system's controls gives them their colors and sounds from
 * its own, for example a mod's design giving Ore's slots the mod's slot colors.
 */
interface UiDesign {
    /** Whose color schemes the design shows, and so the schemes the color editor offers. */
    val colorOwner: ColorSchemeOwner

    /** Whose sound schemes the design loads from resource packs, or null when the design defines no sound owner. */
    val soundOwner: SoundSchemeOwner?
        get() = null

    @Composable fun Decorate(content: @Composable () -> Unit)

    /**
     * Content in this design that the color editor shows beside the colors, so that changes can be seen as they are
     * made. The host calls it when the editor opens, on its own thread, for example to snapshot game objects.
     */
    fun preview(): @Composable () -> Unit
}
