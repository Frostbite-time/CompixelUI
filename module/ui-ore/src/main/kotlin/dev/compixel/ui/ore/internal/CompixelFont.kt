package dev.compixel.ui.ore.internal

import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.platform.Font
import java.io.BufferedInputStream
import java.io.ByteArrayInputStream
import java.io.InputStream
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import org.tukaani.xz.XZInputStream

/** The XZ-compressed pixel font shared by Ore and Minecraft's built-in resource pack. */
object CompixelFont {
    const val RESOURCE_PATH = "compixel:font/compixel.ttf"
    private const val BUNDLED_FONT = "/dev/compixel/ui/ore/Compixel.ttf.xz"

    private val bytes by lazy {
        val stream =
            checkNotNull(CompixelFont::class.java.getResourceAsStream(BUNDLED_FONT)) {
                "The Compixel font resource ($BUNDLED_FONT) is missing"
            }
        XZInputStream(BufferedInputStream(stream)).use { it.readBytes() }
    }

    internal val family by lazy { FontFamily(Font("compixel-bundled", ::data)) }

    /** Adapters unpack the font while the game loads so no screen waits for it. */
    @JvmStatic
    fun preload() {
        data()
    }

    /** A read-only stream of the bundled pixel font, independent of any resource-pack replacement. */
    @JvmStatic fun open(): InputStream = ByteArrayInputStream(bytes)

    /** Writes the pixel font to the host's cached built-in resource pack. */
    @JvmStatic
    fun unpackTo(packRoot: Path): Path {
        val file = packRoot.resolve("assets/compixel/font/compixel.ttf")
        Files.createDirectories(file.parent)
        open().use { Files.copy(it, file, StandardCopyOption.REPLACE_EXISTING) }
        // The pack directory survives upgrades. Remove the font cached by earlier builds.
        Files.deleteIfExists(file.resolveSibling("compixel_modern.ttf"))
        return file
    }

    private fun data(): ByteArray = bytes
}
