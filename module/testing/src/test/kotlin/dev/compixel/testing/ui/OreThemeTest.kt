package dev.compixel.testing.ui

import androidx.compose.foundation.LocalContextMenuRepresentation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import dev.compixel.host.UiSession
import dev.compixel.platform.Viewport
import dev.compixel.ui.ore.overlay.OreDialog
import dev.compixel.ui.ore.overlay.OreTextContextMenu
import dev.compixel.ui.ore.theme.*
import dev.compixel.ui.theme.ColorSchemeCatalog
import dev.compixel.ui.theme.ColorSchemeSettings
import dev.compixel.ui.theme.ColorSchemes
import dev.compixel.ui.theme.ColorValues
import dev.compixel.ui.theme.LocalColorSchemes
import dev.compixel.ui.theme.SchemeFile
import dev.compixel.ui.theme.SchemeId
import kotlin.test.*
import org.junit.jupiter.api.Test

class OreThemeTest {
    private val owner = OreDesign().colorOwner

    private fun pack(path: String, vararg colors: Pair<String, String>) =
        ColorSchemeCatalog.create(
            mapOf(
                SchemeId("compixel", path) to
                    listOf(SchemeFile("pack", mapOf("format" to 1, "colors" to mapOf(*colors))))
            ),
            emptyMap(),
        ) {
            error(it)
        }

    @Test
    fun `CompixelUI offers the built-in schemes and a pack changes one while keeping the rest`() {
        val schemes = ColorSchemes(pack("light", "panel" to "#EEEEEE"), ColorSchemeSettings())
        assertEquals(listOf("default", "light"), schemes.paths(owner))
        assertEquals(OreColors.defaults, schemes.colors(owner))
        val light = schemes.colors(owner, "light")
        assertEquals(Color(0xFFEEEEEE), light[OreColors.panel])
        assertEquals(OreColors.scheme("light")[OreColors.text], light[OreColors.text])
        assertEquals(OreColors.scheme("light")[OreColors.primaryHover], light[OreColors.primaryHover])
        for (path in listOf("default", "light")) {
            assertReadable(OreColors.scheme(path), path)
        }
    }

    @Test
    fun `a pack that changes a base color recolors the shades that follow it`() {
        val light = ColorSchemes(pack("light", "primary" to "#3355AA"), ColorSchemeSettings()).colors(owner, "light")
        val primary = Color(0xFF3355AA)
        assertEquals(primary, light[OreColors.trackFilled])
        assertEquals(lerp(light[OreColors.slot], primary, .24f), light[OreColors.markedSlot])
        assertTrue(light.follows(OreColors.primaryHover))
        assertEquals(OreColors.scheme("light")[OreColors.dangerHover], light[OreColors.dangerHover])
    }

    @Test
    fun `the theme gives text fields Ore's selection and menu`() {
        var selection = Color.Unspecified
        var menu: Any? = null
        UiSession(Viewport(40, 40)) {
                OreTheme(OreColors.scheme("light")) {
                    val colors = LocalTextSelectionColors.current
                    val representation = LocalContextMenuRepresentation.current
                    SideEffect {
                        selection = colors.backgroundColor
                        menu = representation
                    }
                }
            }
            .use { session -> session.frame(1_000_000_000L)?.close() }
        assertEquals(OreColors.scheme("light")[OreColors.selection], selection)
        assertSame(OreTextContextMenu, menu)
    }

    @Test
    fun `OreTheme defaults to Compixel pixel font and exposes the bundled modern font on demand`() {
        var pixelFont: Any? = null
        var modernFont: Any? = null
        var modernThemeFont: Any? = null
        UiSession(Viewport(80, 40)) {
                OreTheme {
                    val defaultFamily = OreTheme.typography.body.fontFamily
                    val fonts = OreTheme.fonts
                    OreTheme(fontStyle = OreFontStyle.Modern) {
                        val m = OreTheme.typography.body.fontFamily
                        SideEffect {
                            pixelFont = defaultFamily
                            modernFont = fonts.modern
                            modernThemeFont = m
                        }
                    }
                }
            }
            .use { session -> session.frame(1_000_000_000L)?.close() }
        assertNotNull(pixelFont)
        assertNotNull(modernFont)
        assertNotEquals(pixelFont, modernFont)
        assertEquals(modernFont, modernThemeFont)
    }

    private fun assertReadable(colors: ColorValues, scheme: String) {
        fun contrast(a: Color, b: Color): Float =
            (maxOf(a.luminance(), b.luminance()) + .05f) / (minOf(a.luminance(), b.luminance()) + .05f)
        for ((foreground, background) in
            listOf(
                OreColors.text to OreColors.panel,
                OreColors.text to OreColors.field,
                OreColors.mutedText to OreColors.raised,
                OreColors.onPrimary to OreColors.primary,
                OreColors.onPrimary to OreColors.primaryHover,
                OreColors.onIndicator to OreColors.indicator,
                OreColors.onSecondary to OreColors.secondary,
                OreColors.onInfo to OreColors.info,
                OreColors.onSuccess to OreColors.success,
                OreColors.onDanger to OreColors.danger,
                OreColors.onPrimaryContainer to OreColors.primaryContainer,
                OreColors.onInfoContainer to OreColors.infoContainer,
                OreColors.onSuccessContainer to OreColors.successContainer,
                OreColors.onDangerContainer to OreColors.dangerContainer,
                OreColors.onWarningContainer to OreColors.warningContainer,
            )) {
            val ratio = contrast(colors[foreground], colors[background])
            assertTrue(ratio >= 4.5f, "$scheme: $foreground on $background contrast=$ratio (< 4.5)")
        }
        assertEquals(Color.White, colors[OreColors.onWarning], "$scheme: Warning button ink must remain white")
        assertTrue(
            contrast(colors[OreColors.onWarning], colors[OreColors.warning]) >= 3.0f,
            "$scheme: onWarning on warning must meet WCAG AA UI contrast (>= 3.0)",
        )
    }

    @Test
    fun `live scheme changes preserve remembered state and reach dialogs popups and nested themes`() {
        val state = mutableStateOf(ColorSchemes.Empty)
        var creations = 0
        var observed = emptyList<ColorValues>()
        var dialogColor = Color.Unspecified
        var popupColor = Color.Unspecified
        var draft = ""
        var edit: (String) -> Unit = {}
        val design = OreDesign()
        UiSession(Viewport(320, 240)) {
                CompositionLocalProvider(LocalColorSchemes provides state.value) {
                    design.Decorate {
                        var text by remember {
                            creations++
                            mutableStateOf("")
                        }
                        val own = OreTheme.colors
                        var other = own
                        OreTheme(OreColors.defaults) { other = OreTheme.colors }
                        SideEffect {
                            observed = listOf(own, other)
                            draft = text
                            edit = { text = it }
                        }
                        OreDialog("Theme", {}, buttons = {}) {
                            val color = OreTheme.colors[OreColors.panel]
                            SideEffect { dialogColor = color }
                            Box(Modifier.size(12.dp))
                        }
                        Popup {
                            val color = OreTheme.colors[OreColors.panel]
                            SideEffect { popupColor = color }
                            Box(Modifier.size(12.dp))
                        }
                    }
                }
            }
            .use { session ->
                var time = 1_000_000_000L
                fun settle() {
                    repeat(6) {
                        time += 20_000_000L
                        session.frame(time)?.close()
                    }
                }
                val light = ColorSchemeSettings().with(design.colorOwner, ColorSchemeSettings.Choice(scheme = "light"))
                settle()
                edit("unsaved draft")
                state.value = ColorSchemes(ColorSchemeCatalog.Empty, light)
                settle()
                val panel = OreColors.scheme("light")[OreColors.panel]
                assertEquals(1, creations)
                assertEquals("unsaved draft", draft)
                assertEquals(listOf(OreColors.scheme("light"), OreColors.defaults), observed)
                assertEquals(panel, dialogColor)
                assertEquals(panel, popupColor)
                state.value = ColorSchemes(ColorSchemeCatalog.Empty, light)
                assertNull(session.frame(time + 20_000_000L), "Equal schemes must retain the recorded frame")
            }
    }
}
