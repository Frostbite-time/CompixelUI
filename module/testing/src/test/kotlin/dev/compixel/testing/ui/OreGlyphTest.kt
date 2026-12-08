package dev.compixel.testing.ui

import dev.compixel.ui.ore.display.OreGlyph
import dev.compixel.ui.ore.display.OrePixelArt
import dev.compixel.ui.ore.internal.CompixelIcons
import dev.compixel.ui.resources.VectorIcon
import java.nio.file.Files
import kotlin.test.*
import org.junit.jupiter.api.Test

class OreGlyphTest {
    private fun loadBundled(glyph: OreGlyph): VectorIcon =
        VectorIcon.parseSvg(glyph.resourcePath, CompixelIcons.open(glyph.iconId).use { it.readBytes() })

    private fun toGrid(icon: VectorIcon): List<String> =
        (0 until icon.pixelGridHeight).map { y ->
            String(CharArray(icon.pixelGridWidth) { x -> if (icon.isPixelFilled(x, y)) '#' else '.' })
        }

    private fun rotateCw(grid: List<String>): List<String> {
        val h = grid.size
        val w = grid[0].length
        return (0 until w).map { y -> String(CharArray(h) { x -> grid[h - 1 - x][y] }) }
    }

    @Test
    fun `directional families are one SVG drawing turned every way`() {
        for ((right, down, left, up) in
            listOf(
                listOf(OreGlyph.ArrowRight, OreGlyph.ArrowDown, OreGlyph.ArrowLeft, OreGlyph.ArrowUp),
                listOf(OreGlyph.ChevronRight, OreGlyph.ChevronDown, OreGlyph.ChevronLeft, OreGlyph.ChevronUp),
            )) {
            val gR = toGrid(loadBundled(right))
            val gD = toGrid(loadBundled(down))
            val gL = toGrid(loadBundled(left))
            val gU = toGrid(loadBundled(up))
            assertEquals(rotateCw(gR), gD, down.name)
            assertEquals(rotateCw(gD), gL, left.name)
            assertEquals(rotateCw(gL), gU, up.name)
        }
        assertEquals(
            rotateCw(toGrid(loadBundled(OreGlyph.EllipsisHorizontal))),
            toGrid(loadBundled(OreGlyph.EllipsisVertical)),
        )
    }

    @Test
    fun `all 50 bundled SVG glyphs decode as distinct 24x24 pixel vectors with clean AE2 shadows`() {
        assertEquals(50, OreGlyph.entries.size)
        val ids = OreGlyph.entries.map { it.iconId }
        assertEquals(ids.size, ids.toSet().size, "Duplicate iconId")

        val grids = mutableSetOf<List<String>>()
        for (glyph in OreGlyph.entries) {
            val icon = loadBundled(glyph)
            assertTrue(icon.isPixelGrid, "${glyph.name} should decode on the rectilinear pixel grid")
            assertEquals(24, icon.pixelGridWidth, glyph.name)
            assertEquals(24, icon.pixelGridHeight, glyph.name)
            assertEquals(2, icon.shadowDepth, glyph.name)
            assertFalse(icon.foregroundPath.isEmpty, glyph.name)
            assertFalse(icon.shadowPath.isEmpty, glyph.name)

            var filledCount = 0
            var shadowCount = 0
            for (y in 0 until 24) {
                for (x in 0 until 24) {
                    val fg = icon.isPixelFilled(x, y)
                    val sh = icon.isShadowFilled(x, y)
                    if (fg) filledCount++
                    if (sh) shadowCount++
                    assertFalse(fg && sh, "${glyph.name} exposed shadow overlaps foreground at ($x, $y)")
                }
            }
            for (y in 24 until 26) {
                for (x in 0 until 24) {
                    if (icon.isShadowFilled(x, y)) shadowCount++
                }
            }
            assertTrue(filledCount > 0, "${glyph.name} is empty")
            assertTrue(shadowCount > 0, "${glyph.name} produced no drop shadow")
            assertTrue(grids.add(toGrid(icon)), "Duplicate rendered geometry for ${glyph.name}")
        }
    }

    @Test
    fun `pin glyph is vertically centered at y 3 to 20`() {
        val pin = loadBundled(OreGlyph.Pin)
        val ys = (0 until 24).filter { y -> (0 until 24).any { x -> pin.isPixelFilled(x, y) } }
        assertEquals(3, ys.first(), "Pin top padding should be 3px")
        assertEquals(20, ys.last(), "Pin bottom padding should be 3px (max y = 20)")
    }

    @Test
    fun `unpackTo exports every bundled SVG to the Minecraft resource pack tree`() {
        val packRoot = Files.createTempDirectory("compixel-icons-test")
        try {
            val iconsDir = CompixelIcons.unpackTo(packRoot)
            assertTrue(Files.isDirectory(iconsDir))
            for (glyph in OreGlyph.entries) {
                val file = packRoot.resolve("assets/compixel/icons/16/${glyph.iconId}.svg")
                assertTrue(Files.isRegularFile(file), "Missing unpacked icon ${glyph.iconId}.svg")
                val expected = CompixelIcons.open(glyph.iconId).use { it.readBytes() }
                assertContentEquals(expected, Files.readAllBytes(file), glyph.iconId)
            }
            assertTrue(Files.isRegularFile(packRoot.resolve("assets/compixel/icons/PIXELARTICONS-MIT.txt")))
            // Second unpack should stay idempotent.
            CompixelIcons.unpackTo(packRoot)
        } finally {
            packRoot.toFile().deleteRecursively()
        }
    }

    @Test
    fun `pixel art validates its grid and round-trips`() {
        assertFailsWith<IllegalArgumentException> { OrePixelArt("#") }
        assertFailsWith<IllegalArgumentException> { OrePixelArt(*Array(16) { "x".repeat(16) }) }
        val art = OrePixelArt(*Array(16) { y -> if (y == 3) "..##............" else "................" })
        assertTrue(art.isFilled(2, 3))
        assertFalse(art.isFilled(1, 3))
        assertTrue(art.rotated(1).isFilled(12, 2))
        assertEquals(art, art.rotated(4))
        assertEquals(art, art.mirrored().mirrored())
        assertEquals(art, OrePixelArt(*art.toString().lines().toTypedArray()))
    }
}
