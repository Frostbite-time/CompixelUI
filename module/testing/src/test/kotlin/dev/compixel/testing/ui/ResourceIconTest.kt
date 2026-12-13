package dev.compixel.testing.ui

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import dev.compixel.host.UiSession
import dev.compixel.platform.ResourceSource
import dev.compixel.platform.Viewport
import dev.compixel.ui.ore.display.OreGlyph
import dev.compixel.ui.ore.display.OreIcon
import dev.compixel.ui.ore.internal.CompixelIcons
import dev.compixel.ui.ore.theme.OreTheme
import dev.compixel.ui.resources.LocalResources
import dev.compixel.ui.resources.UiResources
import dev.compixel.ui.resources.VectorIcon
import dev.compixel.ui.resources.vectorIconResource
import kotlin.test.*
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Test

class ResourceIconTest {
    companion object {
        @JvmStatic
        @BeforeAll
        fun registerComposeGraphics() {
            UiSession(Viewport(1, 1)) {}.close()
        }
    }

    private val leftBlockSvg =
        """<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 24"><path d="M2 2h8v18H2z"/></svg>""".toByteArray()

    private val rightBlockSvg =
        """<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 24"><path d="M14 2h8v18h-8z"/></svg>""".toByteArray()

    @Test
    fun reloadingIconResourcesUpdatesOreIconAndPopupsWithoutLosingState() {
        var bytes = leftBlockSvg
        var reads = 0
        val resources =
            UiResources(
                ResourceSource { path ->
                    if (path == OreGlyph.Save.resourcePath) {
                        reads++
                        bytes
                    } else {
                        null
                    }
                }
            )
        var loaded: VectorIcon? = null
        var popupIcon: VectorIcon? = null
        var creations = 0
        var counter = 0
        var increment: () -> Unit = {}

        UiSession(Viewport(64, 64)) {
                CompositionLocalProvider(LocalResources provides resources) {
                    OreTheme {
                        var state by remember {
                            creations++
                            mutableIntStateOf(0)
                        }
                        val explicit = vectorIconResource(OreGlyph.Save.resourcePath)
                        SideEffect {
                            loaded = explicit
                            counter = state
                            increment = { state++ }
                        }
                        OreIcon(OreGlyph.Save, Modifier.size(24.dp), color = Color.White)
                        Popup {
                            val popup = vectorIconResource(OreGlyph.Save.resourcePath)
                            SideEffect { popupIcon = popup }
                        }
                    }
                }
            }
            .use { session ->
                session.frame(1)!!.use { firstFrame ->
                    val firstPng = firstFrame.encodePng()
                    val firstIcon = checkNotNull(loaded)
                    assertSame(firstIcon, popupIcon)
                    assertTrue(firstIcon.isPixelFilled(4, 10))
                    assertFalse(firstIcon.isPixelFilled(18, 10))
                    assertEquals(1, reads)

                    increment()
                    session.frame(2)?.close()

                    bytes = rightBlockSvg
                    resources.reload()
                    session.frame(3)!!.use { reloadedFrame ->
                        val reloadedPng = reloadedFrame.encodePng()
                        val secondIcon = checkNotNull(loaded)
                        assertNotSame(firstIcon, secondIcon)
                        assertSame(secondIcon, popupIcon)
                        assertFalse(secondIcon.isPixelFilled(4, 10))
                        assertTrue(secondIcon.isPixelFilled(18, 10))
                        assertFalse(firstPng.contentEquals(reloadedPng), "Reloaded SVG should redraw with new pixels")
                        assertEquals(1, counter)
                        assertEquals(1, creations)
                        assertEquals(2, reads)
                        assertEquals(1, resources.cachedResources)
                        assertContentEquals(firstPng, firstFrame.encodePng(), "Reload mutated a retained frame")
                    }
                }
            }
        assertEquals(0, resources.cachedResources)
    }

    @Test
    fun missingAndInvalidSvgsFallBackToBundledIconAndRecoverAfterReload() {
        var bytes: ByteArray? = null
        var reads = 0
        val errors = mutableListOf<Exception>()
        val resources =
            UiResources(
                ResourceSource {
                    reads++
                    bytes
                },
                onError = { _, error -> errors += error },
            )
        val fallback =
            VectorIcon.parseSvg(OreGlyph.Save.resourcePath, CompixelIcons.open("save").use { it.readBytes() })
        var active: VectorIcon? = null

        UiSession(Viewport(48, 48)) {
                CompositionLocalProvider(LocalResources provides resources) {
                    val first = vectorIconResource(OreGlyph.Save.resourcePath, fallback)
                    val shared = vectorIconResource(OreGlyph.Save.resourcePath, fallback)
                    SideEffect {
                        assertSame(first, shared)
                        active = first
                    }
                    OreIcon(OreGlyph.Save, Modifier.size(16.dp))
                }
            }
            .use { session ->
                // 1. Missing resource -> fallback
                session.frame(1)?.close()
                assertSame(fallback, active)
                assertEquals(1, reads)
                assertEquals(1, errors.size)

                // 2. Valid override -> resource pack SVG
                bytes = leftBlockSvg
                resources.reload()
                session.frame(2)?.close()
                assertNotSame(fallback, active)
                assertTrue(checkNotNull(active).isPixelFilled(4, 10))

                // 3. Broken XML -> fallback + error recorded
                bytes = "<svg><path".toByteArray()
                resources.reload()
                session.frame(3)?.close()
                assertSame(fallback, active)
                assertEquals(2, errors.size)

                // 4. Non-SVG XML -> fallback + error recorded
                bytes = "<div>not an svg</div>".toByteArray()
                resources.reload()
                session.frame(4)?.close()
                assertSame(fallback, active)
                assertEquals(3, errors.size)

                // 5. Recovery -> valid override again
                bytes = rightBlockSvg
                resources.reload()
                session.frame(5)?.close()
                assertNotSame(fallback, active)
                assertTrue(checkNotNull(active).isPixelFilled(18, 10))
                assertEquals(5, reads)
            }
        assertEquals(0, resources.cachedResources)
    }

    @Test
    fun multiPathUnionAvoidsCavitiesAndCurvedResourcePackSvgsDecodeCleanly() {
        // Two overlapping sibling <path> elements with opposite winding (raw Pixelarticons multi-path pattern)
        val multiPathSvg =
            """
            <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 24">
              <g fill="currentColor">
                <path fill="none" d="M0 0h24v24H0z"/>
                <path d="M6 6h12v12H6z"/>
                <path d="M16 8H8v8h8z"/>
              </g>
            </svg>
            """
                .trimIndent()
                .toByteArray()
        val unioned = VectorIcon.parseSvg("test:icons/16/multi.svg", multiPathSvg)
        assertTrue(unioned.isPixelGrid)
        // Center (12, 12) must remain solidly filled (no hollow cavity from opposite-winding sibling path)
        assertTrue(unioned.isPixelFilled(12, 12))
        // Transparent background <path fill="none"> must be ignored
        assertFalse(unioned.isPixelFilled(0, 0))

        // Curved custom resource-pack SVG falls back seamlessly to general vector PathParser
        val curvedSvg =
            """<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 24"><circle cx="12" cy="12" r="8"/></svg>"""
                .toByteArray()
        val curved = VectorIcon.parseSvg("example:icons/16/circle.svg", curvedSvg)
        assertFalse(curved.isPixelGrid)
        assertFalse(curved.foregroundPath.isEmpty)
        assertFalse(curved.shadowPath.isEmpty)

        val resources =
            UiResources(ResourceSource { path -> if (path == "example:icons/16/circle.svg") curvedSvg else null })
        UiSession(Viewport(48, 48)) {
                CompositionLocalProvider(LocalResources provides resources) {
                    OreTheme { OreIcon("example:icons/16/circle.svg", Modifier.size(16.dp), color = Color.White) }
                }
            }
            .use { session ->
                session.frame(1)!!.use { frame -> assertTrue(frame.encodePng().isNotEmpty()) }
            }
    }
}
