package dev.compixel.testing.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.*
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.*
import androidx.compose.ui.unit.dp
import dev.compixel.host.UiSession
import dev.compixel.platform.*
import dev.compixel.platform.KeyInput
import dev.compixel.platform.MouseButton
import dev.compixel.platform.SoundSpec
import dev.compixel.platform.UiKey
import dev.compixel.platform.Viewport
import dev.compixel.ui.ore.button.OreButton
import dev.compixel.ui.ore.button.OreButtonStyle
import dev.compixel.ui.ore.button.OreIconButton
import dev.compixel.ui.ore.button.OreMenuButton
import dev.compixel.ui.ore.button.OreSplitButton
import dev.compixel.ui.ore.overlay.OreContextMenuArea
import dev.compixel.ui.ore.overlay.OreMenu
import dev.compixel.ui.ore.overlay.OreMenuItem
import dev.compixel.ui.ore.theme.OreTheme
import dev.compixel.ui.theme.LocalSoundPlayer
import dev.compixel.ui.theme.UiSoundPlayer
import kotlin.test.*
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.junit.jupiter.api.Test

class OreButtonAndMenuTest {
    @Test
    fun `custom icon actions retain mouse keyboard feedback and disabled behavior in every style`() {
        for (style in OreButtonStyle.entries) {
            val enabled = mutableStateOf(true)
            var clicks = 0
            val played = mutableListOf<SoundSpec>()
            ColumnFixture { bound ->
                CompositionLocalProvider(LocalSoundPlayer provides UiSoundPlayer { played += it }) {
                    OreIconButton(
                        "Custom action",
                        { clicks++ },
                        bound("custom"),
                        enabled = enabled.value,
                        style = style,
                    ) {
                        val color = OreTheme.contentColor
                        Canvas(Modifier.size(8.dp)) { drawRect(color) }
                    }
                    OreIconButton(
                        "Disabled",
                        { fail("Disabled icon activated: $style") },
                        bound("disabled"),
                        enabled = false,
                        style = style,
                    ) {
                        val color = OreTheme.contentColor
                        Canvas(Modifier.size(8.dp)) { drawRect(color) }
                    }
                }
            }
                .use { fixture ->
                    fixture.click("custom")
                    fixture.key(UiKey.ENTER)
                    assertEquals(2, clicks, "Mouse and keyboard: $style")
                    assertEquals(
                        listOf(SoundSpec.DefaultClick, SoundSpec.DefaultClick),
                        played,
                        "Exactly one sound per activation: $style",
                    )
                    enabled.value = false
                    fixture.frame()
                    fixture.key(UiKey.ENTER)
                    fixture.click("custom")
                    fixture.click("disabled")
                    assertEquals(2, clicks, "Disabling a focused icon must block activation: $style")
                    assertEquals(2, played.size, "Disabled icons must stay silent: $style")
                }
        }
    }

    @Test
    fun `buttons activate by mouse and keyboard while disabled buttons stay inactive`() {
        var clicks = 0
        val played = mutableListOf<SoundSpec>()
        ColumnFixture { bound ->
            CompositionLocalProvider(LocalSoundPlayer provides UiSoundPlayer { played += it }) {
                OreButton("Enabled", { clicks++ }, bound("enabled").width(200.dp))
                OreButton("Disabled", { clicks += 100 }, bound("disabled").width(200.dp), enabled = false)
            }
        }
            .use { fixture ->
                fixture.click("enabled")
                assertEquals(1, clicks)
                fixture.key(UiKey.ENTER)
                assertEquals(2, clicks)
                fixture.click("disabled")
                assertEquals(2, clicks)
                assertEquals(listOf(SoundSpec.DefaultClick, SoundSpec.DefaultClick), played)
            }
    }

    @Test
    fun `context menu opens with zero pre-highlight consumes right click and navigates enabled commands`() {
        var command = ""
        var underlying = 0
        BoxFixture { b ->
            OreContextMenuArea(
                listOf(
                    OreMenuItem("disabled", "Disabled", false) { command = "bad" },
                    OreMenuItem("copy", "Copy") { command = "copy" },
                    OreMenuItem("delete", "Delete") { command = "delete" },
                ),
                b("area").size(100.dp, 30.dp),
            ) {
                OreButton("Target", { underlying++ }, Modifier.fillMaxSize())
            }
        }
            .use { f ->
                f.clickAt(f.point("area"), MouseButton.RIGHT)
                // Zero pre-highlight on open: Enter does not trigger any action until a row is highlighted.
                f.key(UiKey.ENTER)
                assertEquals("", command)
                f.key(UiKey.DOWN)
                f.key(UiKey.DOWN)
                f.key(UiKey.ENTER)
                assertEquals("delete", command)
                assertEquals(0, underlying)
            }
    }

    @Test
    fun `empty context menu area does not open a focusable popup or block subsequent clicks`() {
        var clicks = 0
        BoxFixture { b ->
            OreContextMenuArea(emptyList(), b("area").size(100.dp, 30.dp)) {
                OreButton("Target", { clicks++ }, Modifier.fillMaxSize())
            }
        }
            .use { f ->
                f.clickAt(f.point("area"), MouseButton.RIGHT)
                f.click("area")
                assertEquals(1, clicks)
            }
    }

    @Test
    fun `menu dismisses outside without activating its item`() {
        val open = mutableStateOf(true)
        var calls = 0
        BoxFixture { _ ->
            Box(Modifier.size(100.dp, 25.dp)) {
                OreMenu(open.value, { open.value = false }, listOf(OreMenuItem("act", "Action") { calls++ }))
            }
        }
            .use { f ->
                f.clickAt(Offset(470f, 390f))
                assertFalse(open.value)
                assertEquals(0, calls)
            }
    }

    @Test
    fun `menu has a compact width and stays inside a near-edge viewport`() {
        BoxFixture { b ->
            Box(Modifier.offset(440.dp, 350.dp).size(30.dp, 25.dp)) {
                OreMenu(true, {}, listOf(OreMenuItem("act", "Action") {}), b("menu"))
            }
        }
            .use { f ->
                val rect = f.rect("menu")
                assertTrue(rect.width in 68f..160f, "Menu expanded to ${rect.width}px")
                assertTrue(
                    rect.left >= 0 && rect.right <= 480 && rect.top >= 0 && rect.bottom <= 400,
                    "Menu out of bounds: $rect",
                )
            }
    }

    @Test
    fun `OreMenuButton and OreSplitButton separate primary action from attached menu actions`() {
        val bounds = mutableMapOf<String, Rect>()
        var primaryRuns = 0
        var menuRuns = 0

        UiSession(Viewport(420, 220)) {
                OreTheme {
                    Column(Modifier.fillMaxSize()) {
                        OreMenuButton(
                            text = "Actions",
                            items = listOf(OreMenuItem("a", "Run menu") { menuRuns++ }),
                            modifier = Modifier.onGloballyPositioned { bounds["menu-btn"] = it.boundsInRoot() },
                        )
                        OreSplitButton(
                            text = "Save",
                            onClick = { primaryRuns++ },
                            items = listOf(OreMenuItem("b", "Save As") { menuRuns += 10 }),
                            modifier = Modifier.onGloballyPositioned { bounds["split-btn"] = it.boundsInRoot() },
                        )
                    }
                }
            }
            .use { session ->
                session.frame()
                val split = bounds.getValue("split-btn")
                // Left side triggers primary action directly.
                clickAt(session, Rect(split.left + 8f, split.top, split.left + 28f, split.bottom))
                assertEquals(1, primaryRuns)
                assertEquals(0, menuRuns)

                // Right chevron opens menu; Down + Enter invokes the secondary menu action.
                clickAt(session, Rect(split.right - 14f, split.top, split.right - 2f, split.bottom))
                session.key(KeyInput(UiKey.DOWN, true))
                session.key(KeyInput(UiKey.DOWN, false))
                session.key(KeyInput(UiKey.ENTER, true))
                session.key(KeyInput(UiKey.ENTER, false))
                session.frame()
                assertEquals(10, menuRuns)

                // OreMenuButton opens menu and executes its item via keyboard.
                clickAt(session, bounds.getValue("menu-btn"))
                session.key(KeyInput(UiKey.DOWN, true))
                session.key(KeyInput(UiKey.DOWN, false))
                session.key(KeyInput(UiKey.ENTER, true))
                session.key(KeyInput(UiKey.ENTER, false))
                session.frame()
                assertEquals(11, menuRuns)
            }
    }
}
