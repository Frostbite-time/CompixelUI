package dev.compixel.forge.theme

import com.google.gson.JsonParser
import com.mojang.logging.LogUtils
import dev.compixel.ui.theme.SchemeFile
import dev.compixel.ui.theme.SchemeId
import dev.compixel.ui.theme.SoundSchemes
import net.minecraft.server.packs.resources.Resource
import net.minecraft.server.packs.resources.ResourceManager
import net.minecraft.server.packs.resources.SimplePreparableReloadListener
import net.minecraft.util.profiling.ProfilerFiller

/**
 * Reads every resource pack's sound scheme files, `assets/<namespace>/compixel/sounds/<path>.json`, and owner indexes,
 * `assets/<namespace>/compixel/sounds.json`. Client-only IO prepares a complete catalog; apply publishes it for the
 * next frame of every host.
 */
internal object SoundSchemeReloadListener : SimplePreparableReloadListener<SoundSchemes>() {
    @Volatile
    var schemes: SoundSchemes = SoundSchemes.Empty
        private set

    private val logger = LogUtils.getLogger()
    private const val DIRECTORY = "compixel/sounds"
    private const val INDEX = "$DIRECTORY.json"

    override fun prepare(manager: ResourceManager, profiler: ProfilerFiller): SoundSchemes {
        val schemes = linkedMapOf<SchemeId, MutableList<SchemeFile>>()
        val indexes = linkedMapOf<String, MutableList<SchemeFile>>()
        // Minecraft supplies each stack in increasing resource-pack priority.
        manager
            .listResourceStacks("compixel") {
                it.path == INDEX || it.path.startsWith("$DIRECTORY/") && it.path.endsWith(".json")
            }
            .forEach { (location, stack) ->
                val files = stack.mapNotNull { read(location.toString(), it) }
                if (location.path == INDEX) {
                    indexes.getOrPut(location.namespace) { mutableListOf() } += files
                    return@forEach
                }
                val path = location.path.removePrefix("$DIRECTORY/").removeSuffix(".json")
                val id = runCatching { SchemeId(location.namespace, path) }.getOrNull()
                if (id == null) logger.warn("Skipping sound scheme {}: invalid name", location)
                else schemes.getOrPut(id) { mutableListOf() } += files
            }
        return SoundSchemes.create(schemes, indexes) { logger.warn("{}", it) }
    }

    override fun apply(snapshot: SoundSchemes, manager: ResourceManager, profiler: ProfilerFiller) {
        MinecraftSoundPlayer.onReload()
        if (schemes != snapshot) schemes = snapshot
    }

    private fun read(location: String, resource: Resource): SchemeFile? =
        try {
            val root = resource.openAsReader().use { JsonParser.parseReader(it) }
            require(root.isJsonObject) { "root: expected an object" }
            @Suppress("UNCHECKED_CAST")
            SchemeFile("$location in pack ${resource.sourcePackId()}", neutral(root) as Map<String, Any?>)
        } catch (error: Exception) {
            logger.warn("Skipping {} from pack {}: {}", location, resource.sourcePackId(), error.message)
            null
        }
}
