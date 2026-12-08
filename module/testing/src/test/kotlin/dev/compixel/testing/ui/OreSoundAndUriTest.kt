package dev.compixel.testing.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.unit.dp
import dev.compixel.host.UiSession
import dev.compixel.platform.MouseButton
import dev.compixel.platform.PointerAction
import dev.compixel.platform.PointerInput
import dev.compixel.platform.SoundSpec
import dev.compixel.platform.UriPort
import dev.compixel.platform.Viewport
import dev.compixel.ui.ore.button.OreButton
import dev.compixel.ui.ore.navigation.OreTab
import dev.compixel.ui.ore.selection.OreCheckbox
import dev.compixel.ui.ore.theme.OreDesign
import dev.compixel.ui.ore.theme.OreSounds
import dev.compixel.ui.ore.theme.OreTheme
import dev.compixel.ui.theme.LocalSoundPlayer
import dev.compixel.ui.theme.LocalSoundSchemes
import dev.compixel.ui.theme.SchemeFile
import dev.compixel.ui.theme.SchemeId
import dev.compixel.ui.theme.SoundSchemeOwner
import dev.compixel.ui.theme.SoundSchemes
import dev.compixel.ui.theme.UiSoundPlayer
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.junit.jupiter.api.Test

class OreSoundAndUriTest {
    @Test
    fun `OreSounds defaults to vanilla click and cascades overrides through derived roles`() {
        val defaults = OreSounds.defaults
        for (role in OreSounds.roles) {
            assertEquals(SoundSpec.DefaultClick, defaults[role], "Role $role must default to vanilla click")
        }
        assertTrue(defaults.follows(OreSounds.button))
        assertTrue(defaults.follows(OreSounds.toggle))

        val silent = OreSounds.scheme("silent")
        for (role in OreSounds.roles) {
            assertTrue(silent[role].isSilent, "Built-in silent scheme must mute $role")
        }

        val customClick = SoundSpec("example:sounds/ui/click.ogg", volume = 0.4f, pitch = 1.1f)
        val customToggle = SoundSpec("minecraft:block.lever.click", volume = 0.3f, pitch = 1.2f)
        val overridden = defaults.with(OreSounds.click to customClick).with(OreSounds.toggle to customToggle)
        assertEquals(customClick, overridden[OreSounds.click])
        assertEquals(customClick, overridden[OreSounds.button])
        assertEquals(customToggle, overridden[OreSounds.toggle])
        assertTrue(overridden.follows(OreSounds.button))
        assertFalse(overridden.follows(OreSounds.toggle))

        // Higher layer overriding click makes derived roles follow click again.
        val newerClick = SoundSpec("example:compixel/sounds/soft.wav", volume = 0.5f, pitch = 0.95f)
        val cascaded = overridden.with(OreSounds.click to newerClick)
        assertEquals(newerClick, cascaded[OreSounds.button])
        assertEquals(newerClick, cascaded[OreSounds.toggle])
        assertTrue(cascaded.follows(OreSounds.toggle))
        assertTrue(newerClick.isAudioResource)
        assertFalse(SoundSpec.DefaultClick.isAudioResource)
    }

    @Test
    fun `SoundSchemes resolves extends, priority layers, silence, and warns on malformed entries`() {
        val warnings = mutableListOf<String>()
        val catalog =
            SoundSchemes.create(
                schemes =
                    mapOf(
                        SchemeId("example", "base") to
                            listOf(
                                SchemeFile(
                                    "pack1:base",
                                    mapOf(
                                        "format" to 1,
                                        "name" to "Base",
                                        "sounds" to
                                            mapOf(
                                                "click" to "example:sounds/ui/base.ogg",
                                                "tab" to
                                                    mapOf("id" to "minecraft:ui.loom.select_pattern", "pitch" to 1.2),
                                                "step" to null,
                                            ),
                                    ),
                                )
                            ),
                        SchemeId("example", "custom") to
                            listOf(
                                SchemeFile(
                                    "pack2:custom",
                                    mapOf(
                                        "format" to 1,
                                        "extends" to "base",
                                        "extraField" to true,
                                        "sounds" to
                                            mapOf(
                                                "toggle" to
                                                    mapOf("id" to "minecraft:block.lever.click", "volume" to 0.35),
                                                "item" to "none",
                                                "unknownRole" to "minecraft:ui.button.click",
                                                "menu" to mapOf("id" to "minecraft:ui.button.click", "pitch" to -1),
                                            ),
                                    ),
                                )
                            ),
                        SchemeId("example", "bad_format") to listOf(SchemeFile("pack3:bad", mapOf("format" to 99))),
                    ),
                indexes =
                    mapOf(
                        "example" to
                            listOf(
                                SchemeFile(
                                    "pack2:index",
                                    mapOf("format" to 1, "default" to "custom", "order" to listOf("custom", "base")),
                                )
                            )
                    ),
                warn = warnings::add,
            )

        val owner = SoundSchemeOwner("example", OreSounds)
        assertEquals("custom", catalog.default(owner))
        assertEquals(listOf("custom", "base", "default", "silent"), catalog.paths(owner))

        val resolved = catalog.sounds(owner)
        assertEquals(SoundSpec("example:sounds/ui/base.ogg"), resolved[OreSounds.click])
        assertEquals(SoundSpec("example:sounds/ui/base.ogg"), resolved[OreSounds.button])
        assertEquals(SoundSpec("minecraft:ui.loom.select_pattern", pitch = 1.2f), resolved[OreSounds.tab])
        assertEquals(SoundSpec("minecraft:block.lever.click", volume = 0.35f, pitch = 1f), resolved[OreSounds.toggle])
        assertEquals(SoundSpec.None, resolved[OreSounds.step])
        assertEquals(SoundSpec.None, resolved[OreSounds.item])
        assertEquals(SoundSpec("example:sounds/ui/base.ogg"), resolved[OreSounds.menu])
        assertTrue(warnings.any { "format" in it })
        assertTrue(warnings.any { "extraField" in it })
        assertTrue(warnings.any { "unknownRole" in it })
        assertTrue(warnings.any { "pitch" in it })
    }

    @Test
    fun `Ore controls inherit scoped theme sounds, live reload from catalog, and allow per-control overrides`() {
        val played = mutableListOf<SoundSpec>()
        val soundSchemesState = mutableStateOf(SoundSchemes.Empty)
        val bounds = linkedMapOf<String, Rect>()
        val scopedClick = SoundSpec("example:sounds/ui/scoped.ogg", volume = 0.5f, pitch = 1.05f)
        val specialSound = SoundSpec("minecraft:block.anvil.use", volume = 0.4f, pitch = 1.25f)
        val design = OreDesign("example")
        var rememberedToken = -1

        UiSession(Viewport(400, 300)) {
                CompositionLocalProvider(
                    LocalSoundPlayer provides UiSoundPlayer { played += it },
                    LocalSoundSchemes provides soundSchemesState.value,
                ) {
                    design.Decorate {
                        rememberedToken = remember { 42 }
                        Column(Modifier.fillMaxSize()) {
                            OreButton(
                                "Default",
                                {},
                                Modifier.width(120.dp).onGloballyPositioned { bounds["default"] = it.boundsInRoot() },
                            )
                            OreButton(
                                "Custom",
                                {},
                                Modifier.width(120.dp).onGloballyPositioned { bounds["custom"] = it.boundsInRoot() },
                                sound = specialSound,
                            )
                            OreButton(
                                "Muted",
                                {},
                                Modifier.width(120.dp).onGloballyPositioned { bounds["muted"] = it.boundsInRoot() },
                                sound = SoundSpec.None,
                            )
                            OreTheme(sounds = OreTheme.sounds.with(OreSounds.click to scopedClick)) {
                                OreCheckbox(
                                    checked = false,
                                    onCheckedChange = {},
                                    modifier =
                                        Modifier.width(120.dp).onGloballyPositioned {
                                            bounds["scopedCheck"] = it.boundsInRoot()
                                        },
                                    label = "Scoped",
                                )
                                OreTab(
                                    text = "ScopedTab",
                                    selected = false,
                                    onClick = {},
                                    modifier =
                                        Modifier.width(120.dp).onGloballyPositioned {
                                            bounds["scopedTab"] = it.boundsInRoot()
                                        },
                                )
                            }
                        }
                    }
                }
            }
            .use { session ->
                fun click(id: String) {
                    session.frame()
                    val center = bounds.getValue(id).center
                    session.pointer(PointerInput(PointerAction.PRESS, center.x, center.y, MouseButton.LEFT))
                    session.pointer(PointerInput(PointerAction.RELEASE, center.x, center.y, MouseButton.LEFT))
                    session.frame()
                }

                click("default")
                click("custom")
                click("muted")
                click("scopedCheck")
                click("scopedTab")

                assertEquals(
                    listOf(SoundSpec.DefaultClick, specialSound, SoundSpec.None, scopedClick, scopedClick),
                    played,
                )

                // Hot-reload sound schemes: default button adopts pack sound in place while preserving state.
                played.clear()
                val packClick = SoundSpec("example:sounds/ui/pack_click.ogg", volume = 0.3f, pitch = 0.9f)
                soundSchemesState.value =
                    SoundSchemes.create(
                        schemes =
                            mapOf(
                                SchemeId("example", "default") to
                                    listOf(
                                        SchemeFile(
                                            "pack:default",
                                            mapOf(
                                                "format" to 1,
                                                "sounds" to
                                                    mapOf(
                                                        "click" to
                                                            mapOf(
                                                                "id" to packClick.id,
                                                                "volume" to packClick.volume,
                                                                "pitch" to packClick.pitch,
                                                            )
                                                    ),
                                            ),
                                        )
                                    )
                            ),
                        indexes = emptyMap(),
                    )
                click("default")
                assertEquals(42, rememberedToken)
                assertEquals(listOf(packClick), played)
            }
    }

    @Test
    fun `LocalUriHandler delegates to host UriPort and allows subtree handler customization`() {
        val hostOpened = mutableListOf<String>()
        val customOpened = mutableListOf<String>()
        val bounds = linkedMapOf<String, Rect>()

        UiSession(Viewport(300, 160), uri = UriPort { hostOpened += it }) {
                OreTheme {
                    Column(Modifier.fillMaxSize()) {
                        val hostUri = LocalUriHandler.current
                        OreButton(
                            "Host link",
                            { hostUri.openUri("https://github.com/Frostbite-time/CompixelUI") },
                            Modifier.width(120.dp).onGloballyPositioned { bounds["host"] = it.boundsInRoot() },
                        )
                        val customHandler =
                            object : UriHandler {
                                override fun openUri(uri: String) {
                                    customOpened += uri
                                }
                            }
                        CompositionLocalProvider(LocalUriHandler provides customHandler) {
                            val scopedUri = LocalUriHandler.current
                            OreButton(
                                "Custom link",
                                { scopedUri.openUri("compixel://docs/themes") },
                                Modifier.width(120.dp).onGloballyPositioned { bounds["custom"] = it.boundsInRoot() },
                            )
                        }
                    }
                }
            }
            .use { session ->
                fun click(id: String) {
                    session.frame()
                    val center = bounds.getValue(id).center
                    session.pointer(PointerInput(PointerAction.PRESS, center.x, center.y, MouseButton.LEFT))
                    session.pointer(PointerInput(PointerAction.RELEASE, center.x, center.y, MouseButton.LEFT))
                    session.frame()
                }

                click("host")
                click("custom")
                assertEquals(listOf("https://github.com/Frostbite-time/CompixelUI"), hostOpened)
                assertEquals(listOf("compixel://docs/themes"), customOpened)
            }
    }
}
