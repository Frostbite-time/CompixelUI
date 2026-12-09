package dev.compixel.ui.ore.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import dev.compixel.ui.theme.BuiltInColorScheme
import dev.compixel.ui.theme.ColorRole
import dev.compixel.ui.theme.ColorSchema

/**
 * OreUI v2 color system (HTML 2px ≡ Compixel 1dp): strict 90° top-down lighting, single outer casing, borderless zebra
 * striping, and pixel-sampled palettes.
 *
 * Built-in schemes:
 * - `default`: AE2 Dark — cool charcoal-indigo panel (`#2D2F3C`), deep carved wells (`#242631`), subdued slate
 *   secondary buttons (`#42434B`), and WCAG-AA Certus Blue primary CTA (`#3B76BA`).
 * - `light`: Vanilla Light — authentic Minecraft `#C6C6C6` panel, `#B0B0B0` recessed wells, `#8B8B8B` item slots,
 *   emerald primary CTA (`#3A8026`), and clean neutral selected rows (`#E2E2E2`).
 */
object OreColors : ColorSchema("ore") {
    // --- Surfaces ---
    val backdrop = color("backdrop", "surfaces", Color(0xD914151D))
    val scrim = color("scrim", "surfaces", Color(0x99000000))
    val canvas = color("canvas", "surfaces", Color(0xFF242631))
    val field = color("field", "surfaces", Color(0xFF242631))
    val panel = color("panel", "surfaces", Color(0xFF2D2F3C))
    val raised = color("raised", "surfaces", Color(0xFF42434B))
    val hovered = color("hovered", "surfaces", Color(0xFF4E505B))
    val pressed = color("pressed", "surfaces", Color(0xFF353743))

    // --- Borders, Seams & 90° Top-Down Lighting ---
    /** Etched light seam and tree guide line. */
    val border = color("border", "borders", Color(0xFF4C4F5D))
    /** Outermost window shell, tactile button, and elevated card casing. */
    val frameEdge = color("frameEdge", "borders", Color(0xFF0A090E))
    /**
     * Soft translucent inner rim inside the outermost shell (overlaps subtly at the bottom-left & bottom-right
     * corners).
     */
    val panelRim = color("panelRim", "borders", Color(0x1AFFFFFF))
    /** 2dp vertical bottom ledge under the outermost shell. */
    val panelLedge = color("panelLedge", "borders", Color(0xFF14151D))
    /** 1dp strict 90° top-down catch highlight along the top edge of shells and raised surfaces. */
    val highlight = color("highlight", "borders", Color(0xFF6D6D72))
    /** Recessed well top cast shadow and etched dark seam. */
    val shadow = color("shadow", "borders", Color(0xFF14151D))
    /** Subtle 0.5–1dp bottom catch-light rim beneath recessed wells. */
    val wellLight = color("wellLight", "borders", Color(0xFF525461))
    val disabledEdge = color("disabledEdge", "borders", Color(0xFF4C4F5D))
    val focus = color("focus", "borders", Color(0xFF6EA9EE))
    /** Outer focus ring for 3D tactile keycap buttons (keeps clean contrast around colored button casings). */
    val buttonFocus = color("buttonFocus", "borders", Color.White)

    // --- Borderless Zebra Rows ---
    val rowZebra = color("rowZebra", "rows", Color(0x09FFFFFF))
    val rowHover = color("rowHover", "rows", Color(0x18FFFFFF))
    val rowSelected = color("rowSelected", "rows", Color(0xFF383B4D))

    // --- Text & Links ---
    val text = color("text", "text", Color(0xFFECEEF5))
    val mutedText = color("mutedText", "text", Color(0xFFB0B4C6))
    val disabledText = color("disabledText", "text", Color(0xFF75798C))
    /** Text navigation links (`OreLink`) and breadcrumb overflow controls (`OreBreadcrumb`). */
    val link = color("link", "text", Color(0xFF6EA9EE))

    // --- Semantic Roles ---
    /** Primary call-to-action and active switch/slider/segment fill (Certus Blue in dark, MC Emerald in light). */
    val primary = color("primary", "primary", Color(0xFF3368A6))

    /** High-contrast active indicator bars, tabs, tree/list selection ticks, and active outlines. */
    val indicator = color("indicator", "primary", Color(0xFF6EA9EE))

    /** Subdued tactile secondary button keycap surface (dark slate in AE2 Dark, light stone in Vanilla Light). */
    val secondary = color("secondary", "secondary", Color(0xFF42434B))

    /** Informational banners, badges, and neutral-positive status cues. */
    val info = color("info", "status", Color(0xFF2E6BB8))

    /** Positive completion feedback (success callouts/badges, copy confirmation, finished inline loading). */
    val success = color("success", "status", Color(0xFF2D7D46))

    /** Dangerous actions and error states. */
    val danger = color("danger", "status", Color(0xFFB84248))

    /**
     * Warning / caution actions and advisory status (rich amber-gold supporting crisp white ink + deep ledge shadow).
     */
    val warning = color("warning", "status", Color(0xFFB47E14))

    // --- Inline Row Actions (Quiet Tonal Micro-Buttons) ---
    val inlineBg = color("inlineBg", "inline", Color(0xFF363846))
    val inlineHover = color("inlineHover", "inline", Color(0xFF454759))
    val inlineEdge = color("inlineEdge", "inline", Color(0xFF1D2029))
    val inlineBorder = color("inlineBorder", "inline", Color(0xFF14151D))
    val inlineRim = color("inlineRim", "inline", Color(0x24FFFFFF))

    // --- Inventory Slots (16dp recessed well + 2dp raised lattice = 18dp pitch, 1dp outer rim) ---
    val slot = color("slot", "slots", Color(0xFF20222D))
    val slotGrid = color("slotGrid", "slots", Color(0xFF323544))
    val slotEdge = color("slotEdge", "slots", Color(0xFF14161F))
    val slotRim = color("slotRim", "slots", Color(0xFF4F5262))
    val slotAmount = color("slotAmount", "slots", Color.White)
    val slotAmountShadow = color("slotAmountShadow", "slots", Color(0xFF413F54))

    // --- Controls ---
    val scrollTrack = color("scrollTrack", "controls", Color(0xFF1C1E28))
    val scrollThumb = color("scrollThumb", "controls", Color(0xFF4D5061))
    val switchTrack = color("switchTrack", "controls", Color(0xFF3D404F))
    val switchOffGlyph = color("switchOffGlyph", "controls", Color(0xFFA8ADBF))
    val thumbOn = color("thumbOn", "controls", Color(0xFF595C6B))

    // --- Derived Roles ---
    val selection = derived("selection", "text", primary) { it[primary].copy(alpha = .40f) }
    val linkHover =
        derived("linkHover", "text", link, default = Color(0xFF82B6F2)) {
            val c = it[link]
            if (c.luminance() > .24f) lerp(c, Color.White, .14f) else lerp(c, Color.Black, .14f)
        }
    val linkPressed = shade("linkPressed", "text", link, PRESSED, Color(0xFF5288C8))

    val primaryHover = liftOrShade("primaryHover", "primary", primary, Color(0xFF3C76BA))
    val primaryPressed = shade("primaryPressed", "primary", primary, PRESSED, Color(0xFF285385))
    val primaryEdge = shade("primaryEdge", "primary", primary, LEDGE, Color(0xFF1E4069))
    val primaryHighlight =
        derived("primaryHighlight", "primary", primary, default = Color(0xFF5D8AC1)) {
            lerp(it[primary], Color.White, .20f)
        }
    val onPrimary = derived("onPrimary", "primary", primary, default = Color.White) { foreground(it[primary]) }
    val primaryContainer = container("primaryContainer", "primary", panel, primary, Color(0xFF23334A))
    val onPrimaryContainer =
        derived("onPrimaryContainer", "primary", primaryContainer, indicator, text, default = Color(0xFF9CC7FA)) {
            onContainer(it[primaryContainer], it[indicator], it[text])
        }
    val onIndicator =
        derived("onIndicator", "primary", indicator, default = Color(0xFF141821)) { foreground(it[indicator]) }

    val secondaryHover =
        derived("secondaryHover", "secondary", secondary, default = Color(0xFF4E505B)) {
            if (it[secondary].luminance() > 0.45f) lerp(it[secondary], Color.White, .22f)
            else lerp(it[secondary], Color.White, .10f)
        }
    val secondaryPressed = shade("secondaryPressed", "secondary", secondary, .20f, Color(0xFF353743))
    val secondaryEdge =
        derived("secondaryEdge", "secondary", secondary, default = Color(0xFF1D2029)) {
            lerp(it[secondary], Color.Black, if (it[secondary].luminance() > 0.45f) .48f else .52f)
        }
    val secondaryHighlight =
        derived("secondaryHighlight", "secondary", secondary, default = Color(0xFF5A5C66)) {
            if (it[secondary].luminance() > 0.55f) lerp(it[secondary], Color.White, .55f)
            else lerp(it[secondary], Color.White, .16f)
        }
    val onSecondary =
        derived("onSecondary", "secondary", secondary, default = Color(0xFFECEEF5)) { foreground(it[secondary]) }

    val infoContainer = container("infoContainer", "status", panel, info, Color(0xFF2D3C57))
    val onInfo = derived("onInfo", "status", info, default = Color.White) { foreground(it[info]) }
    val onInfoContainer =
        derived("onInfoContainer", "status", infoContainer, info, text, default = Color(0xFFA8C1E1)) {
            onContainer(it[infoContainer], it[info], it[text])
        }

    val successContainer = container("successContainer", "status", panel, success, Color(0xFF2D403E))
    val onSuccess = derived("onSuccess", "status", success, default = Color.White) { foreground(it[success]) }
    val onSuccessContainer =
        derived("onSuccessContainer", "status", successContainer, success, text, default = Color(0xFFA7C9B2)) {
            onContainer(it[successContainer], it[success], it[text])
        }

    val dangerHover = liftOrShade("dangerHover", "status", danger, Color(0xFFC95056))
    val dangerPressed = shade("dangerPressed", "status", danger, PRESSED, Color(0xFF943036))
    val dangerEdge = shade("dangerEdge", "status", danger, LEDGE, Color(0xFF611E22))
    val dangerHighlight = lift("dangerHighlight", "status", danger, .18f, Color(0xFFC56469))
    val onDanger = derived("onDanger", "status", danger, default = Color.White) { foreground(it[danger]) }
    val dangerContainer = container("dangerContainer", "status", panel, danger, Color(0xFF3F2329))
    val onDangerContainer =
        derived("onDangerContainer", "status", dangerContainer, danger, text, default = Color(0xFFFF9EA4)) {
            onContainer(it[dangerContainer], it[danger], it[text])
        }

    val warningHover =
        derived("warningHover", "status", warning, default = Color(0xFFC48C1C)) {
            val c = it[warning]
            if (c.luminance() > .26f) lerp(c, Color.Black, .14f) else lerp(c, Color.White, .12f)
        }
    val warningPressed = shade("warningPressed", "status", warning, .18f, Color(0xFF94660F))
    val warningEdge = shade("warningEdge", "status", warning, LEDGE, Color(0xFF634308))
    val warningHighlight = lift("warningHighlight", "status", warning, .22f, Color(0xFFCFA146))
    val onWarning =
        derived("onWarning", "status", warning, default = Color.White) {
            if (it[warning].luminance() > 0.50f) Color(0xFF222222) else Color.White
        }
    val warningContainer = container("warningContainer", "status", panel, warning, Color(0xFF3C3422))
    val onWarningContainer =
        derived("onWarningContainer", "status", warningContainer, warning, text, default = Color(0xFFF4CE74)) {
            onContainer(it[warningContainer], it[warning], it[text])
        }

    val markedSlot =
        derived("markedSlot", "slots", slot, primary, default = Color(0xFF232D40)) { lerp(it[slot], it[primary], .16f) }
    val slotHover =
        derived("slotHover", "slots", slot, default = Color(0xFF353745)) {
            if (it[slot].luminance() < 0.25f) lerp(it[slot], Color.White, .10f) else lerp(it[slot], Color.White, .20f)
        }
    val slotHoverEdge = derived("slotHoverEdge", "slots", indicator, default = Color(0xFF6EA9EE)) { it[indicator] }

    val trackEmpty = derived("trackEmpty", "controls", switchTrack, default = Color(0xFF3D404F)) { it[switchTrack] }
    val trackEmptyLight =
        derived("trackEmptyLight", "controls", trackEmpty, default = Color(0xFF525568)) {
            lerp(it[trackEmpty], Color.White, .14f)
        }
    val trackFilled = derived("trackFilled", "controls", primary, default = Color(0xFF3368A6)) { it[primary] }
    val trackFilledLight =
        derived("trackFilledLight", "controls", trackFilled, default = Color(0xFF5D8AC1)) {
            lerp(it[trackFilled], Color.White, .20f)
        }
    val controlUnchecked = derived("controlUnchecked", "controls", canvas, default = Color(0xFF242631)) { it[canvas] }
    val thumbOnHover =
        derived("thumbOnHover", "controls", thumbOn, default = Color(0xFF696D7E)) {
            lerp(it[thumbOn], Color.White, .14f)
        }
    val thumbOnHighlight =
        derived("thumbOnHighlight", "controls", thumbOn, default = Color(0xFF7B7F91)) {
            lerp(it[thumbOn], Color.White, if (it[thumbOn].luminance() > 0.55f) .55f else .22f)
        }
    val thumbOnLedge =
        derived("thumbOnLedge", "controls", thumbOn, default = Color(0xFF262834)) {
            lerp(it[thumbOn], Color.Black, .52f)
        }

    override val builtIn =
        listOf(
            BuiltInColorScheme("default", "compixel.scheme.default"),
            BuiltInColorScheme(
                "light",
                "compixel.scheme.light",
                mapOf(
                    backdrop to Color(0xB8A4A4A4),
                    scrim to Color(0x7A000000),
                    canvas to Color(0xFFB0B0B0),
                    field to Color(0xFFB0B0B0),
                    panel to Color(0xFFC6C6C6),
                    raised to Color(0xFFD4D4D4),
                    hovered to Color(0xFFE0E0E0),
                    pressed to Color(0xFFB8B8B8),
                    border to Color(0xFF8B8B8B),
                    frameEdge to Color(0xFF2B2B2B),
                    panelRim to Color(0x66FFFFFF),
                    panelLedge to Color(0xFF555555),
                    highlight to Color(0xFFFFFFFF),
                    shadow to Color(0xFF6A6A6A),
                    wellLight to Color(0xFFEFEFEF),
                    disabledEdge to Color(0xFF8B8B8B),
                    focus to Color(0xFF3A8026),
                    buttonFocus to Color.White,
                    rowZebra to Color(0x0B000000),
                    rowHover to Color(0x5CFFFFFF),
                    rowSelected to Color(0xFFE2E2E2),
                    text to Color(0xFF222222),
                    mutedText to Color(0xFF404040),
                    disabledText to Color(0xFF5E5E5E),
                    link to Color(0xFF3A8026),
                    linkHover to Color(0xFF316F20),
                    linkPressed to Color(0xFF295E1A),
                    primary to Color(0xFF3A8026),
                    primaryHover to Color(0xFF316F20),
                    primaryPressed to Color(0xFF295E1A),
                    primaryEdge to Color(0xFF1E4713),
                    primaryHighlight to Color(0xFF699E59),
                    onPrimary to Color.White,
                    primaryContainer to Color(0xFFD5E2D2),
                    onPrimaryContainer to Color(0xFF1F4D14),
                    indicator to Color(0xFF3A8026),
                    onIndicator to Color.White,
                    secondary to Color(0xFFD8D8D8),
                    secondaryHover to Color(0xFFE6E6E6),
                    secondaryPressed to Color(0xFFBDBDBD),
                    secondaryEdge to Color(0xFF707070),
                    secondaryHighlight to Color(0xFFEFEFEF),
                    onSecondary to Color(0xFF222222),
                    inlineBg to Color(0xFFCECECE),
                    inlineHover to Color(0xFFDCDCDC),
                    inlineEdge to Color(0xFF858585),
                    inlineBorder to Color(0xFF6A6A6A),
                    inlineRim to Color(0xB8FFFFFF),
                    info to Color(0xFF245EA8),
                    onInfo to Color.White,
                    infoContainer to Color(0xFFD0DCE8),
                    onInfoContainer to Color(0xFF174178),
                    success to Color(0xFF2E7D32),
                    onSuccess to Color.White,
                    successContainer to Color(0xFFD2E3D4),
                    onSuccessContainer to Color(0xFF195220),
                    danger to Color(0xFFB33B40),
                    dangerHover to Color(0xFF9C3035),
                    dangerPressed to Color(0xFF85262B),
                    dangerEdge to Color(0xFF5E1A1E),
                    dangerHighlight to Color(0xFFC26266),
                    onDanger to Color.White,
                    dangerContainer to Color(0xFFE8CCCC),
                    onDangerContainer to Color(0xFF8F1F26),
                    warning to Color(0xFFB47E14),
                    warningHover to Color(0xFF9E6E10),
                    warningPressed to Color(0xFF8A5E0C),
                    warningEdge to Color(0xFF634308),
                    warningHighlight to Color(0xFFCFA146),
                    onWarning to Color.White,
                    warningContainer to Color(0xFFE6DAC0),
                    onWarningContainer to Color(0xFF5E4306),
                    slot to Color(0xFF9A9CA6),
                    slotGrid to Color(0xFFC2C4CC),
                    slotEdge to Color(0xFF7E808A),
                    slotRim to Color(0xFFEFEFEF),
                    slotAmountShadow to Color(0xFF3F3F3F),
                    markedSlot to Color(0xFF8C9791),
                    slotHover to Color(0xFFA2A2A2),
                    slotHoverEdge to Color(0xFF3A8026),
                    scrollTrack to Color(0xFF9E9E9E),
                    scrollThumb to Color(0xFF6E6E6E),
                    switchTrack to Color(0xFF8C8C8C),
                    switchOffGlyph to Color(0xFF2B2B2B),
                    trackEmpty to Color(0xFF8C8C8C),
                    trackEmptyLight to Color(0xFFA8A8A8),
                    trackFilled to Color(0xFF3A8026),
                    trackFilledLight to Color(0xFF699E59),
                    controlUnchecked to Color(0xFFB0B0B0),
                    thumbOn to Color(0xFFD8D8D8),
                    thumbOnHover to Color(0xFFE6E6E6),
                    thumbOnHighlight to Color(0xFFEFEFEF),
                    thumbOnLedge to Color(0xFF707070),
                ),
            ),
        )

    private fun shade(key: String, group: String, base: ColorRole, amount: Float, default: Color) =
        derived(key, group, base, default = default) { lerp(it[base], Color.Black, amount) }

    private fun lift(key: String, group: String, base: ColorRole, amount: Float, default: Color) =
        derived(key, group, base, default = default) { lerp(it[base], Color.White, amount) }

    private fun liftOrShade(key: String, group: String, base: ColorRole, default: Color) =
        derived(key, group, base, default = default) {
            val c = it[base]
            if (c.luminance() > .20f) lerp(c, Color.Black, .14f) else lerp(c, Color.White, .12f)
        }

    private fun container(key: String, group: String, surface: ColorRole, base: ColorRole, default: Color) =
        derived(key, group, surface, base, default = default) { lerp(it[surface], it[base], .22f) }
}

private const val PRESSED = .20f
private const val LEDGE = .46f

/** Dark text on light colors, crisp light text on dark ones. */
private fun foreground(color: Color): Color = if (color.luminance() > .24f) Color(0xFF222222) else Color.White

private fun onContainer(container: Color, tint: Color, text: Color): Color =
    if (container.luminance() < 0.25f) lerp(tint, Color.White, .58f) else lerp(tint, text, .42f)
