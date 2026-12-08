package dev.compixel.ui.ore.theme

import dev.compixel.platform.SoundSpec
import dev.compixel.ui.theme.BuiltInSoundScheme
import dev.compixel.ui.theme.SoundSchema

/**
 * Ore's UI sound schema, structured symmetrically with [OreColors]. Every role defaults to vanilla Minecraft's UI
 * button click (`minecraft:ui.button.click`, `volume = 0.25f`, `pitch = 1f`) by inheriting from [click].
 *
 * Resource packs can override individual roles or replace the base [click] (which cascades to all derived roles) via
 * `assets/<namespace>/compixel/sounds/<scheme>.json`. Subtrees can override sounds via `OreTheme(sounds = ...)` and
 * individual controls via their `sound` parameter.
 */
object OreSounds : SoundSchema("ore") {
    /** Base UI activation sound (`minecraft:ui.button.click`). Overriding this cascades to every derived role. */
    val click = sound("click", "general", SoundSpec.DefaultClick)

    /** Standard, inline, and icon buttons (`OreButton`, `OreIconButton`). */
    val button = derived("button", "actions", click)

    /** Selection toggles and chips (`OreCheckbox`, `OreSwitch`, `OreRadioButton`, `OreSegmentedButton`, `OreChip`). */
    val toggle = derived("toggle", "selection", click)

    /** Tabs and navigation rail items (`OreTab`, `OreNavigationRailItem`). */
    val tab = derived("tab", "navigation", click)

    /** Clickable list rows, tree nodes, and cards (`OreListItem`, `OreTreeView`, `OreCard`). */
    val item = derived("item", "navigation", click)

    /** Menu triggers and menu items (`OreMenu`, `OreMenuItem`, `OreSelect`). */
    val menu = derived("menu", "overlay", click)

    /** Collapsible accordion sections (`OreSection`). */
    val section = derived("section", "layout", click)

    /**
     * Discrete slider ticks and numeric stepper buttons (`OreSlider`, `OreIntField`, `OreLongField`, `OreDoubleField`).
     */
    val step = derived("step", "input", click)

    override val builtIn: List<BuiltInSoundScheme> =
        listOf(
            BuiltInSoundScheme("default", "sound.compixel.scheme.default"),
            BuiltInSoundScheme("silent", "sound.compixel.scheme.silent", mapOf(click to SoundSpec.None)),
        )
}
