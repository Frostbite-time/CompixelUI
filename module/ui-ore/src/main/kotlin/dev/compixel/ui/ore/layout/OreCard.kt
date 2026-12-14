package dev.compixel.ui.ore.layout

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected as semanticsSelected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.compixel.platform.SoundSpec
import dev.compixel.ui.ore.internal.oreDisabled
import dev.compixel.ui.ore.internal.oreDisabledCasing
import dev.compixel.ui.ore.internal.oreOutline
import dev.compixel.ui.ore.internal.orePointerCursor
import dev.compixel.ui.ore.theme.LocalOreContentColor
import dev.compixel.ui.ore.theme.OreColors
import dev.compixel.ui.ore.theme.OreSounds
import dev.compixel.ui.ore.theme.OreTheme
import dev.compixel.ui.theme.LocalSoundPlayer

enum class OreCardStyle {
    /** Flat etched info card with subtle 1dp seam border and 0dp ledge — ideal for internal panel groupings. */
    Filled,
    /**
     * Tactile elevated card with 1dp outer casing, uniform inner rim, and 2dp bottom ledge — ideal for standalone
     * tiles.
     */
    Elevated,
    /** Transparent/subtle outlined card with 1dp hairline border and 0dp ledge. */
    Outlined,
}

/**
 * OreUI card container with optional [header], [footer], [selected], and [onClick] support.
 *
 * Non-interactive cards (`onClick == null`) NEVER highlight on hover; hover & pointer affordance are strictly reserved
 * for cards that are themselves clickable targets (`onClick != null`).
 */
@Composable
fun OreCard(
    modifier: Modifier = Modifier,
    style: OreCardStyle = OreCardStyle.Filled,
    selected: Boolean = false,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(6.dp),
    header: (@Composable RowScope.() -> Unit)? = null,
    footer: (@Composable RowScope.() -> Unit)? = null,
    sound: SoundSpec = OreTheme.sounds[OreSounds.item],
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = OreTheme.colors
    val metrics = OreTheme.metrics
    val soundPlayer = LocalSoundPlayer.current
    val clickable = onClick != null && enabled
    val interactions = remember { MutableInteractionSource() }
    val hovered by interactions.collectIsHoveredAsState()
    val focused by interactions.collectIsFocusedAsState()

    val surfaceStyle =
        when (style) {
            OreCardStyle.Filled -> OreSurfaceStyle.Flat
            OreCardStyle.Elevated -> OreSurfaceStyle.Raised
            OreCardStyle.Outlined -> OreSurfaceStyle.Outlined
        }
    val panel = colors[OreColors.panel]
    val disabledVisual = onClick != null && !enabled
    val fill =
        when {
            style == OreCardStyle.Outlined -> Color.Transparent
            disabledVisual -> colors[OreColors.raised].oreDisabled(panel, 0.55f)
            clickable && hovered -> colors[OreColors.hovered]
            else -> colors[OreColors.raised]
        }
    val border =
        when {
            disabledVisual && selected -> colors[OreColors.indicator].oreDisabled(panel, 0.68f)
            disabledVisual && style == OreCardStyle.Elevated -> oreDisabledCasing(colors)
            disabledVisual && style == OreCardStyle.Outlined -> colors[OreColors.border].oreDisabled(panel, 0.50f)
            disabledVisual -> colors[OreColors.shadow].oreDisabled(panel, 0.45f)
            selected -> colors[OreColors.indicator]
            style == OreCardStyle.Elevated -> colors[OreColors.frameEdge]
            style == OreCardStyle.Outlined -> colors[OreColors.border]
            else -> colors[OreColors.shadow]
        }
    val ledgeColor =
        if (disabledVisual) colors[OreColors.secondaryEdge].oreDisabled(panel, 0.50f)
        else colors[OreColors.secondaryEdge]
    val interactiveModifier =
        if (onClick != null)
            Modifier.semantics { if (selected) semanticsSelected = true }
                .orePointerCursor(enabled)
                .clickable(interactions, indication = null, enabled = enabled, role = Role.Button) {
                    onClick()
                    soundPlayer.play(sound)
                }
                .oreOutline(if (focused && enabled) colors[OreColors.focus] else null)
        else if (selected) Modifier.semantics { semanticsSelected = true } else Modifier

    OreSurface(
        modifier = modifier.then(interactiveModifier),
        color = fill,
        borderColor = border,
        ledgeColor = ledgeColor,
        style = surfaceStyle,
    ) {
        val contentColor = if (disabledVisual) colors[OreColors.disabledText] else LocalOreContentColor.current
        CompositionLocalProvider(LocalOreContentColor provides contentColor) {
            Column(Modifier.fillMaxWidth()) {
                if (header != null) {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(metrics.spacingTight),
                        content = header,
                    )
                    OreDivider()
                }
                Column(
                    Modifier.fillMaxWidth().padding(contentPadding),
                    verticalArrangement = Arrangement.spacedBy(metrics.spacingTight),
                    content = content,
                )
                if (footer != null) {
                    OreDivider()
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(metrics.spacingTight),
                        content = footer,
                    )
                }
            }
        }
    }
}
