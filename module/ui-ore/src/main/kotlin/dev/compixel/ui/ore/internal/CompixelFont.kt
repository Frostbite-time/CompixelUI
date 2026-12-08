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

/**
 * The xz-compressed fonts shipped by ui-ore:
 * - [RESOURCE_PATH] (`Compixel.ttf`): default pixel font (Monocraft + GNU Unifont) matching Minecraft Java Edition.
 * - [MODERN_RESOURCE_PATH] (`CompixelModern.ttf`): squared-geometric modern font (Chakra Petch + IBM Plex Sans SC)
 *   available on demand for modern display blocks and high-density panels.
 *
 * Minecraft adapters unpack both into a built-in resource pack before resource loading so resource packs can override
 * either font independently.
 */
object CompixelFont {
    const val RESOURCE_PATH = "compixel:font/compixel.ttf"
    const val MODERN_RESOURCE_PATH = "compixel:font/compixel_modern.ttf"

    private val bytes by lazy { readXz("/dev/compixel/ui/ore/Compixel.ttf.xz", "Compixel") }
    private val modernBytes by lazy { readXz("/dev/compixel/ui/ore/CompixelModern.ttf.xz", "CompixelModern") }

    internal val family by lazy { FontFamily(Font("compixel-bundled", ::data)) }
    internal val modernFamily by lazy { FontFamily(Font("compixel-modern-bundled", ::modernData)) }

    /** Unpacks the default pixel font now. Adapters call this while the game loads so no screen waits for it. */
    @JvmStatic
    fun preload() {
        data()
    }

    /** Unpacks the modern Chakra Petch + IBM Plex Sans SC font eagerly if a host wants zero first-frame delay. */
    @JvmStatic
    fun preloadModern() {
        modernData()
    }

    /** A read-only stream of the bundled pixel font, independent of any resource-pack replacement. */
    @JvmStatic fun open(): InputStream = ByteArrayInputStream(bytes)

    /** A read-only stream of the bundled modern font, independent of any resource-pack replacement. */
    @JvmStatic fun openModern(): InputStream = ByteArrayInputStream(modernBytes)

    /** Writes both standard font resources inside a host's built-in resource pack and returns the pixel font path. */
    @JvmStatic
    fun unpackTo(packRoot: Path): Path {
        val pixelFile = packRoot.resolve("assets/compixel/font/compixel.ttf")
        Files.createDirectories(pixelFile.parent)
        open().use { Files.copy(it, pixelFile, StandardCopyOption.REPLACE_EXISTING) }
        val modernFile = packRoot.resolve("assets/compixel/font/compixel_modern.ttf")
        openModern().use { Files.copy(it, modernFile, StandardCopyOption.REPLACE_EXISTING) }
        return pixelFile
    }

    internal fun data(): ByteArray = bytes

    internal fun modernData(): ByteArray = modernBytes

    private fun readXz(resource: String, name: String): ByteArray =
        checkNotNull(CompixelFont::class.java.getResourceAsStream(resource)) {
                "The $name font resource ($resource) is missing"
            }
            .let { XZInputStream(BufferedInputStream(it)) }
            .use { it.readBytes() }
}
