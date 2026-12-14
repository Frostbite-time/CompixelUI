package dev.compixel.ui.ore.overlay

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.compixel.ui.ore.button.OreButton
import dev.compixel.ui.ore.button.OreButtonStyle
import dev.compixel.ui.ore.display.OreGlyph
import dev.compixel.ui.ore.display.OreIcon
import dev.compixel.ui.ore.display.OreText
import dev.compixel.ui.ore.layout.OreSurface
import dev.compixel.ui.ore.layout.OreSurfaceStyle
import dev.compixel.ui.ore.theme.OreColors
import dev.compixel.ui.ore.theme.OreTheme

/** Localized strings for [OreConfirmLinkDialog] and [ProvideConfirmUriHandler]. */
@Immutable
data class OreConfirmLinkText(
    val title: String = "Open external link?",
    val description: String = "You are about to open an external page in your default browser:",
    val cancel: String = "Cancel",
    val copy: String = "Copy link",
    val copied: String = "Copied",
    val open: String = "Open",
    val close: String = "Close",
)

/**
 * OreUI modal confirmation dialog for opening an external [url]. Shows the full destination URL in a recessed monospace
 * surface with Cancel, Copy link, and Open buttons. By default [onConfirm] delegates to [LocalUriHandler].
 */
@Composable
fun OreConfirmLinkDialog(
    url: String,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    text: OreConfirmLinkText = OreConfirmLinkText(),
    onConfirm: (() -> Unit)? = null,
) {
    @Suppress("DEPRECATION") val clipboard = LocalClipboardManager.current
    val uriHandler = LocalUriHandler.current
    var copied by remember(url) { mutableStateOf(false) }

    OreDialog(
        title = text.title,
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        closeLabel = text.close,
        buttons = {
            OreButton(text.cancel, onDismissRequest, style = OreButtonStyle.Secondary)
            OreButton(
                if (copied) text.copied else text.copy,
                {
                    clipboard.setText(AnnotatedString(url))
                    copied = true
                },
                style = OreButtonStyle.Outlined,
                leadingIcon = { OreIcon(if (copied) OreGlyph.Checkmark else OreGlyph.Copy) },
            )
            OreButton(
                text.open,
                {
                    if (onConfirm != null) onConfirm() else uriHandler.openUri(url)
                    onDismissRequest()
                },
                style = OreButtonStyle.Primary,
                leadingIcon = { OreIcon(OreGlyph.Link) },
            )
        },
    ) {
        OreText(text.description, color = OreTheme.colors[OreColors.mutedText])
        OreSurface(Modifier.fillMaxWidth(), style = OreSurfaceStyle.Recessed) {
            OreText(
                url,
                Modifier.padding(6.dp),
                style = OreTheme.typography.mono,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Intercepts [LocalUriHandler] calls inside [content] and shows an [OreConfirmLinkDialog] whenever [shouldConfirm]
 * returns true, delegating confirmed URIs to the enclosing [LocalUriHandler]. Any [OreButton],
 * [dev.compixel.ui.ore.navigation.OreLink], or custom control inside [content] automatically gets OreUI-styled link
 * confirmation without writing per-control dialog state.
 */
@Composable
fun ProvideConfirmUriHandler(
    text: OreConfirmLinkText = OreConfirmLinkText(),
    shouldConfirm: (String) -> Boolean = { true },
    content: @Composable () -> Unit,
) {
    val upstream = LocalUriHandler.current
    var pendingUrl by remember { mutableStateOf<String?>(null) }
    val confirmingHandler =
        remember(upstream, shouldConfirm) {
            object : UriHandler {
                override fun openUri(uri: String) {
                    if (shouldConfirm(uri)) pendingUrl = uri else upstream.openUri(uri)
                }
            }
        }

    CompositionLocalProvider(LocalUriHandler provides confirmingHandler, content = content)

    pendingUrl?.let { url ->
        OreConfirmLinkDialog(
            url = url,
            onDismissRequest = { pendingUrl = null },
            text = text,
            onConfirm = { upstream.openUri(url) },
        )
    }
}
