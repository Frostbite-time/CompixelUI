package dev.compixel.ui.ore.internal

import dev.compixel.ui.ore.display.OreGlyph
import dev.compixel.ui.resources.VectorIcon
import java.io.InputStream
import java.nio.file.Files
import java.nio.file.Path
import java.util.concurrent.ConcurrentHashMap

/**
 * Bundled OreUI monochrome SVG vector icons under `assets/compixel/icons/<tier>/<id>.svg`.
 *
 * Minecraft adapters call [unpackTo] to expose these SVGs inside the built-in `compixel:defaults` resource pack so
 * resource packs and mods can override any icon by path (`assets/compixel/icons/16/<id>.svg`) and reload live via
 * Minecraft's resource reload (`F3+T`). Classpath decoding via [bundled] serves as a fallback for headless/Desktop
 * hosts without a Minecraft resource manager.
 */
object CompixelIcons {
    const val TIER_16 = 16

    private const val LICENSE_CLASSPATH = "/assets/compixel/icons/PIXELARTICONS-MIT.txt"
    private const val TIER_16_README_CLASSPATH = "/assets/compixel/icons/$TIER_16/README.md"
    private val bundledCache = ConcurrentHashMap<String, VectorIcon>()

    /** All 50 bundled 16×-tier icon IDs matching `assets/compixel/icons/16/<id>.svg`. */
    @JvmStatic
    val bundledIds: List<String>
        get() = OreGlyph.entries.map { it.iconId }

    /** The canonical Minecraft resource path (`compixel:icons/<tier>/<id>.svg`) for a bundled icon. */
    @JvmStatic fun resourcePath(id: String, tier: Int = TIER_16): String = "compixel:icons/$tier/$id.svg"

    /** Opens a read-only stream to the bundled SVG asset on the classpath, independent of resource-pack overrides. */
    @JvmStatic
    fun open(id: String, tier: Int = TIER_16): InputStream {
        val location = "/assets/compixel/icons/$tier/$id.svg"
        return checkNotNull(CompixelIcons::class.java.getResourceAsStream(location)) {
            "Bundled icon SVG ($location) is missing"
        }
    }

    /** Decodes and caches the bundled SVG fallback for [id] from classpath resources. */
    internal fun bundled(id: String, tier: Int = TIER_16): VectorIcon =
        bundledCache.computeIfAbsent("$tier/$id") {
            val bytes = open(id, tier).use { it.readBytes() }
            VectorIcon.parseSvg(resourcePath(id, tier), bytes)
        }

    /**
     * Writes all bundled SVG icon files into a host's built-in resource pack root (`<packRoot>/assets/compixel/icons/`)
     * so resource packs above `compixel:defaults` can replace individual icons cleanly.
     */
    @JvmStatic
    fun unpackTo(packRoot: Path): Path {
        val iconsDir = packRoot.resolve("assets/compixel/icons/$TIER_16")
        Files.createDirectories(iconsDir)
        for (id in bundledIds) {
            val bytes = open(id, TIER_16).use { it.readBytes() }
            val target = iconsDir.resolve("$id.svg")
            if (!Files.exists(target) || !Files.readAllBytes(target).contentEquals(bytes)) {
                Files.write(target, bytes)
            }
        }
        CompixelIcons::class.java.getResourceAsStream(LICENSE_CLASSPATH)?.use { stream ->
            val bytes = stream.readBytes()
            val notice = packRoot.resolve("assets/compixel/icons/PIXELARTICONS-MIT.txt")
            if (!Files.exists(notice) || !Files.readAllBytes(notice).contentEquals(bytes)) {
                Files.write(notice, bytes)
            }
        }
        CompixelIcons::class.java.getResourceAsStream(TIER_16_README_CLASSPATH)?.use { stream ->
            val bytes = stream.readBytes()
            val readme = iconsDir.resolve("README.md")
            if (!Files.exists(readme) || !Files.readAllBytes(readme).contentEquals(bytes)) {
                Files.write(readme, bytes)
            }
        }
        return iconsDir
    }
}
