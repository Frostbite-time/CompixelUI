package dev.compixel.ui.ore.display

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.dp
import dev.compixel.ui.ore.theme.LocalOreContentColor
import dev.compixel.ui.ore.theme.LocalOreIconSize
import dev.compixel.ui.ore.theme.OreTheme
import kotlin.math.roundToInt

/**
 * Inline OreUI v2 semantic callout banner: soft tinted container with a 2dp leading status bar and zero nested outer
 * border. Pass `icon = null` to hide the leading icon or supply a custom icon composable such as `{
 * OreIcon("mymod:icons/16/custom.svg") }`.
 */
@Composable
fun OreCallout(
    text: String,
    modifier: Modifier = Modifier,
    tone: OreTone = OreTone.Info,
    icon: (@Composable () -> Unit)? = { OreIcon(defaultCalloutGlyph(tone)) },
    action: (@Composable RowScope.() -> Unit)? = null,
) {
    OreCallout(modifier, tone, icon, action) {
        OreText(text, Modifier.weight(1f), style = OreTheme.typography.label)
    }
}

@Composable
fun OreCallout(
    modifier: Modifier = Modifier,
    tone: OreTone = OreTone.Info,
    icon: (@Composable () -> Unit)? = { OreIcon(defaultCalloutGlyph(tone)) },
    action: (@Composable RowScope.() -> Unit)? = null,
    content: @Composable RowScope.() -> Unit,
) {
    val palette = oreToneColors(OreTheme.colors, tone)
    CompositionLocalProvider(LocalOreContentColor provides palette.content) {
        Row(
            modifier
                .fillMaxWidth()
                .background(palette.container)
                .drawBehind {
                    val bar = 2.dp.toPx().roundToInt().coerceAtLeast(1).toFloat()
                    drawRect(palette.border, Offset.Zero, Size(bar, size.height))
                }
                .padding(start = 7.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (icon != null) {
                CompositionLocalProvider(LocalOreIconSize provides 10.dp) {
                    icon()
                }
            }
            content()
            if (action != null) action()
        }
    }
}

private fun defaultCalloutGlyph(tone: OreTone): OreGlyph =
    when (tone) {
        OreTone.Neutral,
        OreTone.Primary,
        OreTone.Info -> OreGlyph.InformationCircle
        OreTone.Success -> OreGlyph.CheckmarkCircle
        OreTone.Warning -> OreGlyph.ExclamationTriangle
        OreTone.Danger -> OreGlyph.ExclamationCircle
    }
