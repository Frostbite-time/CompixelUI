package dev.compixel.forge

import com.mojang.logging.LogUtils
import java.net.URI
import net.minecraft.util.Util

/**
 * Default Minecraft URI handler: validates `http`/`https` URLs and delegates to vanilla `Util.getPlatform().openUri`.
 */
internal object MinecraftUriHandler {
    private val logger = LogUtils.getLogger()

    fun openUri(uri: String) {
        val parsed = parseExternalUri(uri) ?: return
        Util.getPlatform().openUri(parsed)
    }

    internal fun parseExternalUri(uri: String): URI? {
        val parsed =
            try {
                URI(uri.trim())
            } catch (error: Exception) {
                logger.warn("Ignoring invalid URI '{}': {}", uri, error.message)
                return null
            }
        val scheme = parsed.scheme?.lowercase()
        if ((scheme != "http" && scheme != "https") || parsed.authority.isNullOrBlank()) {
            logger.warn("Ignoring unsupported external URI '{}': only http and https URLs are opened by default", uri)
            return null
        }
        return parsed
    }
}
