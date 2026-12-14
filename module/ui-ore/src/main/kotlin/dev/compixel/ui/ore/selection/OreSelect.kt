package dev.compixel.ui.ore.selection

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.compixel.platform.SoundSpec
import dev.compixel.ui.ore.button.OreButton
import dev.compixel.ui.ore.button.OreButtonStyle
import dev.compixel.ui.ore.display.OreGlyph
import dev.compixel.ui.ore.display.OreIcon
import dev.compixel.ui.ore.display.OreText
import dev.compixel.ui.ore.overlay.OreMenu
import dev.compixel.ui.ore.overlay.OreMenuItem
import dev.compixel.ui.ore.theme.OreColors
import dev.compixel.ui.ore.theme.OreSounds
import dev.compixel.ui.ore.theme.OreTheme

/** Controlled, select-only dropdown. Option values and labels are supplied without Minecraft types. */
@Composable
fun <T> OreSelect(
    options: List<T>,
    selected: T?,
    onSelectionChange: (T) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    placeholder: String = "Select…",
    optionLabel: (T) -> String = { it.toString() },
    optionEnabled: (T) -> Boolean = { true },
    sound: SoundSpec = OreTheme.sounds[OreSounds.menu],
) {
    var expanded by remember { mutableStateOf(false) }
    var anchorWidth by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current
    val colors = OreTheme.colors
    LaunchedEffect(enabled, options.isEmpty()) { if (!enabled || options.isEmpty()) expanded = false }

    Box(modifier.onSizeChanged { anchorWidth = it.width }) {
        OreButton(
            onClick = { expanded = !expanded },
            modifier =
                Modifier.fillMaxWidth()
                    .semantics { contentDescription = selected?.let(optionLabel) ?: placeholder }
                    .onPreviewKeyEvent { event ->
                        if (
                            enabled &&
                                options.isNotEmpty() &&
                                event.type == KeyEventType.KeyDown &&
                                (event.key == Key.DirectionDown || event.key == Key.DirectionUp)
                        ) {
                            expanded = true
                            true
                        } else false
                    },
            enabled = enabled && options.isNotEmpty(),
            style = OreButtonStyle.Secondary,
            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 3.dp),
            sound = sound,
        ) {
            val labelText = selected?.let(optionLabel) ?: placeholder
            val textColor =
                when {
                    !enabled -> colors[OreColors.disabledText]
                    selected == null -> colors[OreColors.onSecondary].copy(alpha = 0.65f)
                    else -> colors[OreColors.onSecondary]
                }
            OreText(
                labelText,
                Modifier.weight(1f),
                color = textColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            OreIcon(
                if (expanded) OreGlyph.ChevronUp else OreGlyph.ChevronDown,
                Modifier.size(9.dp),
                color = if (enabled) colors[OreColors.onSecondary] else colors[OreColors.disabledText],
            )
        }
        OreMenu(
            expanded = expanded && enabled && options.isNotEmpty(),
            onDismissRequest = { expanded = false },
            items =
                options.mapIndexed { index, option ->
                    OreMenuItem(
                        id = index.toString(),
                        label = optionLabel(option),
                        enabled = optionEnabled(option),
                        checked = option == selected,
                    ) {
                        onSelectionChange(option)
                    }
                },
            modifier = Modifier.width(with(density) { anchorWidth.toDp() }),
            initialIndex = -1,
            sound = sound,
        )
    }
}
