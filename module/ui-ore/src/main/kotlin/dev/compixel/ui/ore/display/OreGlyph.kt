package dev.compixel.ui.ore.display

import dev.compixel.ui.ore.internal.CompixelIcons

/**
 * Ore's 50 built-in 16×-tier monochrome SVG vector glyphs, stored as Minecraft resource-pack assets under
 * `assets/compixel/icons/16/<iconId>.svg` (derived from Pixelarticons MIT plus custom OreUI icons).
 *
 * Resource packs and mods can override any glyph by placing a replacement SVG at its [resourcePath] and reloading
 * Minecraft resources (`F3+T`). Domain icons can be loaded by path via `OreIcon("mymod:icons/16/custom.svg")` or
 * defined inline as [OrePixelArt].
 */
enum class OreGlyph(val iconId: String) {
    // --- Navigation (12) ---
    ArrowUp("arrow-up"),
    ArrowRight("arrow-right"),
    ArrowDown("arrow-down"),
    ArrowLeft("arrow-left"),
    ChevronUp("chevron-up"),
    ChevronRight("chevron-right"),
    ChevronDown("chevron-down"),
    ChevronLeft("chevron-left"),
    Bars("menu"),
    EllipsisHorizontal("overflow-horizontal"),
    EllipsisVertical("overflow-vertical"),
    Home("home"),

    // --- Core Actions (11) ---
    Plus("add"),
    Minus("subtract"),
    Cross("close"),
    Checkmark("checkmark"),
    MagnifyingGlass("search"),
    Pencil("edit"),
    Trash("delete"),
    Copy("copy"),
    Undo("undo"),
    Redo("redo"),
    CycleArrows("renew"),

    // --- Controls & Window (9) ---
    Gear("settings"),
    Sliders("settings-adjust"),
    Funnel("filter"),
    Sort("sort"),
    Play("play"),
    Pause("pause"),
    Stop("stop"),
    Maximize("maximize"),
    Minimize("minimize"),

    // --- Status & Feedback (5) ---
    CheckmarkCircle("checkmark-outline"),
    InformationCircle("information"),
    ExclamationCircle("error"),
    ExclamationTriangle("warning"),
    Help("help"),

    // --- Toggle & Security (7) ---
    Lock("locked"),
    Unlock("unlocked"),
    Eye("view"),
    EyeOff("view-off"),
    Pin("pin"),
    Bookmark("bookmark"),
    Star("star"),

    // --- File & Data (6) ---
    Folder("folder"),
    Document("document"),
    Save("save"),
    Download("download"),
    Upload("upload"),
    Link("link");

    /** The canonical Minecraft resource path (`compixel:icons/16/<iconId>.svg`) loaded via `LocalResources`. */
    val resourcePath: String
        get() = CompixelIcons.resourcePath(iconId)
}
