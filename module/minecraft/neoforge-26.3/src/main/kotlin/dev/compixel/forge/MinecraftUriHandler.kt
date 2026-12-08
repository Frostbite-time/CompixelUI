package dev.compixel.forge

import com.mojang.blaze3d.Blaze3D
import com.mojang.logging.LogUtils
import java.net.URI

/** Default Minecraft URI handler: validates `http`/`https` URLs and delegates to vanilla `Blaze3D.openUri`. */
internal object MinecraftUriHandler {
    private val logger = LogUtils.getLogger()

    fun openUri(uri: String) {
        val parsed =
            try {
                URI(uri.trim())
            } catch (error: Exception) {
                logger.warn("Ignoring invalid URI '{}': {}", uri, error.message)
                return
            }
        val scheme = parsed.scheme?.lowercase()
        if ((scheme != "http" && scheme != "https") || parsed.authority.isNullOrBlank()) {
            logger.warn("Ignoring unsupported external URI '{}': only http and https URLs are opened by default", uri)
            return
        }
        Blaze3D.openUri(parsed)
    }
}
