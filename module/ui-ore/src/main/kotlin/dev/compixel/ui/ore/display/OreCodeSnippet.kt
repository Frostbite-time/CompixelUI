package dev.compixel.ui.ore.display

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.isSpecified
import dev.compixel.platform.SoundSpec
import dev.compixel.ui.ore.button.OreButton
import dev.compixel.ui.ore.button.OreButtonStyle
import dev.compixel.ui.ore.button.OreIconButton
import dev.compixel.ui.ore.internal.oreFlatFrame
import dev.compixel.ui.ore.internal.oreOutline
import dev.compixel.ui.ore.internal.orePointerCursor
import dev.compixel.ui.ore.internal.oreTrackPointerFocus
import dev.compixel.ui.ore.internal.rememberOreFocusState
import dev.compixel.ui.ore.layout.OreSurface
import dev.compixel.ui.ore.layout.OreSurfaceStyle
import dev.compixel.ui.ore.overlay.OreTooltip
import dev.compixel.ui.ore.overlay.OreTooltipMode
import dev.compixel.ui.ore.scroll.OreHorizontalScrollbar
import dev.compixel.ui.ore.scroll.OreScrollbar
import dev.compixel.ui.ore.theme.OreColors
import dev.compixel.ui.ore.theme.OreSounds
import dev.compixel.ui.ore.theme.OreTheme
import dev.compixel.ui.theme.LocalSoundPlayer
import kotlinx.coroutines.delay

enum class OreCodeSnippetStyle {
    /** Compact inline code token that copies to the clipboard when clicked. */
    Inline,
    /** Single-line horizontally scrollable recessed code strip with a trailing copy action. */
    SingleLine,
    /** Multi-line recessed code block with soft bottom fade, dual-axis scroll, selection, and expand/collapse. */
    MultiLine,
}

/**
 * Copyable monospace code snippet supporting [OreCodeSnippetStyle.Inline], [OreCodeSnippetStyle.SingleLine], and
 * [OreCodeSnippetStyle.MultiLine]. Accepts plain [String] or styled [AnnotatedString] (without bundling a syntax
 * highlighter) and copies clean plain text via Compose's clipboard.
 *
 * In [OreCodeSnippetStyle.MultiLine], long lines scroll horizontally by default (`softWrap = false`) with an auto-shown
 * [OreHorizontalScrollbar], collapsed blocks transition smoothly via a bottom gradient fade (with no hard divider), and
 * expanded blocks cap at [expandedMaxHeight] with a vertical [OreScrollbar] when taller.
 */
@Composable
fun OreCodeSnippet(
    code: String,
    modifier: Modifier = Modifier,
    style: OreCodeSnippetStyle = OreCodeSnippetStyle.SingleLine,
    collapsedMaxLines: Int = 6,
    expandedMaxHeight: Dp = 148.dp,
    softWrap: Boolean = false,
    copyLabel: String = "Copy",
    copiedLabel: String = "Copied",
    expandLabel: String = "Show more",
    collapseLabel: String = "Show less",
    onCopy: ((String) -> Unit)? = null,
    sound: SoundSpec = OreTheme.sounds[OreSounds.button],
) =
    OreCodeSnippet(
        code = AnnotatedString(code),
        modifier = modifier,
        style = style,
        collapsedMaxLines = collapsedMaxLines,
        expandedMaxHeight = expandedMaxHeight,
        softWrap = softWrap,
        copyLabel = copyLabel,
        copiedLabel = copiedLabel,
        expandLabel = expandLabel,
        collapseLabel = collapseLabel,
        onCopy = onCopy,
        sound = sound,
    )

/** Styled [AnnotatedString] overload of [OreCodeSnippet]; copying always writes `code.text` to the clipboard. */
@Composable
fun OreCodeSnippet(
    code: AnnotatedString,
    modifier: Modifier = Modifier,
    style: OreCodeSnippetStyle = OreCodeSnippetStyle.SingleLine,
    collapsedMaxLines: Int = 6,
    expandedMaxHeight: Dp = 148.dp,
    softWrap: Boolean = false,
    copyLabel: String = "Copy",
    copiedLabel: String = "Copied",
    expandLabel: String = "Show more",
    collapseLabel: String = "Show less",
    onCopy: ((String) -> Unit)? = null,
    sound: SoundSpec = OreTheme.sounds[OreSounds.button],
) {
    require(collapsedMaxLines >= 1) { "collapsedMaxLines must be >= 1" }
    @Suppress("DEPRECATION") val clipboard = LocalClipboardManager.current
    val soundPlayer = LocalSoundPlayer.current
    val colors = OreTheme.colors
    val canvasColor = colors[OreColors.canvas]
    var copyGeneration by remember { mutableIntStateOf(0) }
    var copied by remember { mutableStateOf(false) }

    LaunchedEffect(copyGeneration) {
        if (copyGeneration > 0) {
            copied = true
            delay(1800)
            copied = false
        }
    }

    fun performCopy(playSound: Boolean = false) {
        clipboard.setText(AnnotatedString(code.text))
        onCopy?.invoke(code.text)
        copyGeneration++
        if (playSound) soundPlayer.play(sound)
    }

    when (style) {
        OreCodeSnippetStyle.Inline -> {
            val interactions = remember { MutableInteractionSource() }
            val hovered by interactions.collectIsHoveredAsState()
            val focusState = rememberOreFocusState(interactions)
            OreTooltip(if (copied) copiedLabel else copyLabel, mode = OreTooltipMode.Immediate) {
                Box(
                    modifier
                        .oreTrackPointerFocus(focusState)
                        .oreFlatFrame(
                            fill = if (hovered) colors[OreColors.rowHover] else canvasColor,
                            border = if (copied) colors[OreColors.success] else colors[OreColors.border],
                        )
                        .oreOutline(if (focusState.visible) colors[OreColors.focus] else null)
                        .orePointerCursor()
                        .clickable(interactions, indication = null, role = Role.Button) {
                            performCopy(playSound = true)
                        }
                        .padding(horizontal = 4.dp, vertical = 1.dp)
                ) {
                    OreText(code, style = OreTheme.typography.mono, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        OreCodeSnippetStyle.SingleLine -> {
            val hScroll = rememberScrollState()
            OreSurface(modifier.fillMaxWidth(), style = OreSurfaceStyle.Recessed) {
                Column(Modifier.fillMaxWidth()) {
                    Row(
                        Modifier.fillMaxWidth().padding(start = 6.dp, end = 2.dp, top = 2.dp, bottom = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                            Box(Modifier.fillMaxWidth().horizontalScroll(hScroll)) {
                                SelectionContainer {
                                    OreText(code, style = OreTheme.typography.mono, softWrap = false, maxLines = 1)
                                }
                            }
                            Box(Modifier.matchParentSize()) {
                                if (hScroll.maxValue > 0 && hScroll.value < hScroll.maxValue) {
                                    Box(
                                        Modifier.align(Alignment.CenterEnd)
                                            .width(16.dp)
                                            .fillMaxHeight()
                                            .background(
                                                Brush.horizontalGradient(listOf(Color.Transparent, canvasColor))
                                            )
                                    )
                                }
                            }
                        }
                        OreIconButton(
                            contentDescription = if (copied) copiedLabel else copyLabel,
                            onClick = { performCopy() },
                            style = OreButtonStyle.Ghost,
                            selected = copied,
                            sound = sound,
                        ) {
                            OreIcon(if (copied) OreGlyph.Checkmark else OreGlyph.Copy)
                        }
                    }
                    if (hScroll.maxValue > 0) {
                        OreHorizontalScrollbar(
                            hScroll,
                            Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, bottom = 3.dp),
                        )
                    }
                }
            }
        }
        OreCodeSnippetStyle.MultiLine -> {
            var expanded by remember(code) { mutableStateOf(false) }
            var overflowed by remember(code) { mutableStateOf(false) }
            val lineCount = remember(code.text) { code.text.count { it == '\n' } + 1 }
            val canToggle = expanded || overflowed || lineCount > collapsedMaxLines
            val hScroll = rememberScrollState()
            val vScroll = rememberScrollState()

            LaunchedEffect(expanded) {
                if (!expanded) vScroll.scrollTo(0)
            }

            OreSurface(modifier.fillMaxWidth(), style = OreSurfaceStyle.Recessed) {
                Column(Modifier.fillMaxWidth()) {
                    val codeHeightMod =
                        if (expanded && expandedMaxHeight.isSpecified) {
                            Modifier.heightIn(max = expandedMaxHeight)
                        } else {
                            Modifier
                        }
                    val showVerticalBar = expanded && vScroll.maxValue > 0
                    val trailingReserve = if (showVerticalBar) OreTheme.metrics.scrollbarWidth + 6.dp else 2.dp
                    Box(Modifier.fillMaxWidth().then(codeHeightMod)) {
                        val scrollMod =
                            Modifier.fillMaxWidth()
                                .padding(
                                    start = 6.dp,
                                    end = trailingReserve,
                                    top = 4.dp,
                                    bottom = if (canToggle) 0.dp else 4.dp,
                                )
                                .then(if (expanded) Modifier.verticalScroll(vScroll) else Modifier)
                                .then(if (!softWrap) Modifier.horizontalScroll(hScroll) else Modifier)
                        Box(scrollMod.padding(top = 2.dp, bottom = 4.dp, end = 22.dp)) {
                            SelectionContainer {
                                OreText(
                                    code,
                                    style = OreTheme.typography.mono,
                                    softWrap = softWrap,
                                    maxLines = if (expanded) Int.MAX_VALUE else collapsedMaxLines,
                                    overflow = TextOverflow.Clip,
                                    onTextLayout = { result ->
                                        if (!expanded) overflowed = result.hasVisualOverflow
                                    },
                                )
                            }
                        }
                        Box(Modifier.matchParentSize()) {
                            if (!softWrap && hScroll.maxValue > 0 && hScroll.value < hScroll.maxValue) {
                                Box(
                                    Modifier.align(Alignment.CenterEnd)
                                        .padding(end = trailingReserve)
                                        .width(20.dp)
                                        .fillMaxHeight()
                                        .background(Brush.horizontalGradient(listOf(Color.Transparent, canvasColor)))
                                )
                            }
                            if (!expanded && canToggle) {
                                Box(
                                    Modifier.align(Alignment.BottomCenter)
                                        .fillMaxWidth()
                                        .height(22.dp)
                                        .background(
                                            Brush.verticalGradient(
                                                0f to Color.Transparent,
                                                0.58f to canvasColor.copy(alpha = 0.80f),
                                                1f to canvasColor,
                                            )
                                        )
                                )
                            }
                            Box(
                                Modifier.align(Alignment.TopEnd)
                                    .padding(top = 3.dp, end = trailingReserve + 1.dp)
                                    .background(canvasColor.copy(alpha = 0.88f))
                            ) {
                                OreIconButton(
                                    contentDescription = if (copied) copiedLabel else copyLabel,
                                    onClick = { performCopy() },
                                    style = OreButtonStyle.Ghost,
                                    selected = copied,
                                    sound = sound,
                                ) {
                                    OreIcon(if (copied) OreGlyph.Checkmark else OreGlyph.Copy)
                                }
                            }
                            if (showVerticalBar) {
                                OreScrollbar(
                                    vScroll,
                                    Modifier.align(Alignment.CenterEnd)
                                        .fillMaxHeight()
                                        .padding(top = 4.dp, bottom = 3.dp, end = 3.dp),
                                )
                            }
                        }
                    }
                    val showHorizontalBar = !softWrap && hScroll.maxValue > 0
                    if (showHorizontalBar || canToggle) {
                        Row(
                            Modifier.fillMaxWidth().padding(start = 6.dp, end = 4.dp, top = 1.dp, bottom = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            if (showHorizontalBar) {
                                OreHorizontalScrollbar(hScroll, Modifier.weight(1f))
                            } else {
                                Spacer(Modifier.weight(1f))
                            }
                            if (canToggle) {
                                OreButton(
                                    text = if (expanded) collapseLabel else expandLabel,
                                    onClick = { expanded = !expanded },
                                    style = OreButtonStyle.Ghost,
                                    trailingIcon = {
                                        OreIcon(if (expanded) OreGlyph.ChevronUp else OreGlyph.ChevronDown)
                                    },
                                    sound = sound,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
