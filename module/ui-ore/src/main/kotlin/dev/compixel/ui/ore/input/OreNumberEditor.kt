@file:OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)

package dev.compixel.ui.ore.input

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldDecorator
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerKeyboardModifiers
import androidx.compose.ui.input.pointer.isShiftPressed
import androidx.compose.ui.input.pointer.onPointerEvent
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.compixel.platform.SoundSpec
import dev.compixel.ui.UiCursors
import dev.compixel.ui.isCtrlOrCmdPressed
import dev.compixel.ui.ore.display.OreGlyph
import dev.compixel.ui.ore.display.OreIcon
import dev.compixel.ui.ore.display.OreText
import dev.compixel.ui.ore.internal.oreDisabled
import dev.compixel.ui.ore.internal.orePointerCursor
import dev.compixel.ui.ore.internal.oreWellFrame
import dev.compixel.ui.ore.theme.OreColors
import dev.compixel.ui.ore.theme.OreSounds
import dev.compixel.ui.ore.theme.OreTheme
import dev.compixel.ui.theme.LocalSoundPlayer
import kotlin.math.roundToInt

/**
 * Unified recessed stepper `[ − | 64 | + ]`:
 * - Single borderless carved well with subtle internal 1px vertical seams (zero seam detachment when buttons press).
 * - Never draws an outer focus ring on the stepper container; only invalid drafts show a crisp error border.
 */
@Composable
internal fun <T : Any> OreNumberEditor(
    value: T,
    onValueChange: (T) -> Unit,
    modifier: Modifier,
    label: String?,
    enabled: Boolean,
    rangeKey: Any,
    parse: (String) -> T?,
    clampDraft: (String) -> T?,
    accepts: (String) -> Boolean,
    adjust: (T, Int, Int) -> T,
    canDecrease: (T) -> Boolean,
    canIncrease: (T) -> Boolean,
    keyboardType: KeyboardType,
    decreaseLabel: String,
    increaseLabel: String,
    sound: SoundSpec = OreTheme.sounds[OreSounds.step],
) {
    val colors = OreTheme.colors
    val metrics = OreTheme.metrics
    var draft by remember { mutableStateOf(value.toString()) }
    var focused by remember { mutableStateOf(false) }
    var dirty by remember { mutableStateOf(false) }
    val state = rememberTextFieldState(draft)
    val focus = LocalFocusManager.current

    LaunchedEffect(value, rangeKey, enabled) {
        if (!focused || !dirty || !enabled) {
            draft = value.toString()
            dirty = false
        }
    }
    SideEffect {
        if (state.text.toString() != draft) {
            state.setTextAndPlaceCursorAtEnd(draft)
        }
    }

    val latestAccepts by rememberUpdatedState(accepts)
    val parsed = parse(draft)
    val isError = focused && dirty && parsed == null

    fun reset() {
        draft = value.toString()
        dirty = false
    }

    fun commit(resetInvalid: Boolean = false) {
        if (enabled && dirty) {
            val next = parsed ?: clampDraft(draft)
            if (next != null) {
                draft = next.toString()
                dirty = false
                if (next != value) onValueChange(next)
            } else if (resetInvalid) reset()
        }
    }

    fun step(direction: Int, scale: Int) {
        if (!enabled) return
        val next = adjust(parsed ?: value, direction, scale)
        draft = next.toString()
        dirty = false
        if (next != value) onValueChange(next)
    }

    val syncTransformation = remember {
        InputTransformation {
            val proposed = asCharSequence().toString()
            if (proposed != originalText.toString()) {
                if (latestAccepts(proposed)) {
                    draft = proposed
                    dirty = true
                } else {
                    revertAllChanges()
                }
            }
        }
    }

    val panel = colors[OreColors.panel]
    Column(modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        if (label != null)
            OreText(
                label,
                style = OreTheme.typography.label,
                color = if (enabled) colors[OreColors.mutedText] else colors[OreColors.disabledText],
            )
        Row(
            Modifier.fillMaxWidth()
                .height(IntrinsicSize.Min)
                .heightIn(min = metrics.fieldMinHeight)
                .oreWellFrame(
                    fill = if (enabled) colors[OreColors.field] else colors[OreColors.field].oreDisabled(panel, 0.45f),
                    shadow =
                        if (enabled) colors[OreColors.shadow] else colors[OreColors.shadow].oreDisabled(panel, 0.45f),
                    bottomLip =
                        if (enabled) colors[OreColors.wellLight]
                        else colors[OreColors.wellLight].oreDisabled(panel, 0.55f),
                    topShadowDepth = 1.dp,
                    ringColor = if (isError) colors[OreColors.danger] else null,
                )
                .padding(top = 1.dp, bottom = 0.5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            WellStepperButton(
                glyph = OreGlyph.Minus,
                contentDescription = decreaseLabel,
                enabled = enabled && canDecrease(parsed ?: value),
                seamOnRight = true,
                sound = sound,
                onClick = { scale -> step(-1, scale) },
            )
            BasicTextField(
                state = state,
                modifier =
                    Modifier.weight(1f)
                        .fillMaxHeight()
                        .pointerHoverIcon(
                            if (enabled) UiCursors.Text else UiCursors.Default,
                            overrideDescendants = !enabled,
                        )
                        .onFocusChanged {
                            if (focused && !it.isFocused) commit(resetInvalid = true)
                            focused = it.isFocused
                        }
                        .onPreviewKeyEvent { event ->
                            if (!enabled || event.type != KeyEventType.KeyDown) false
                            else
                                when (event.key) {
                                    Key.Enter,
                                    Key.NumPadEnter -> {
                                        commit()
                                        true
                                    }
                                    Key.Escape -> {
                                        reset()
                                        focus.clearFocus()
                                        true
                                    }
                                    Key.DirectionUp,
                                    Key.DirectionDown -> {
                                        step(
                                            if (event.key == Key.DirectionUp) 1 else -1,
                                            if (event.isCtrlOrCmdPressed) 2 else if (event.isShiftPressed) 1 else 0,
                                        )
                                        true
                                    }
                                    else -> false
                                }
                        }
                        .onPointerEvent(PointerEventType.Scroll) { event ->
                            val delta =
                                event.changes.sumOf { change ->
                                    if (change.scrollDelta.y != 0f) change.scrollDelta.y.toDouble()
                                    else if (event.keyboardModifiers.isShiftPressed) change.scrollDelta.x.toDouble()
                                    else 0.0
                                }
                            if (enabled && delta != 0.0 && event.changes.none { it.isConsumed }) {
                                step(if (delta < 0) 1 else -1, stepScale(event.keyboardModifiers))
                                event.changes.forEach { it.consume() }
                            }
                        },
                enabled = enabled,
                inputTransformation = syncTransformation,
                textStyle =
                    OreTheme.typography.mono.copy(
                        color = if (enabled) colors[OreColors.text] else colors[OreColors.disabledText],
                        textAlign = TextAlign.Center,
                    ),
                keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
                lineLimits = TextFieldLineLimits.SingleLine,
                cursorBrush = SolidColor(colors[OreColors.text]),
                decorator =
                    TextFieldDecorator { inner ->
                        Box(
                            Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            inner()
                        }
                    },
            )
            WellStepperButton(
                glyph = OreGlyph.Plus,
                contentDescription = increaseLabel,
                enabled = enabled && canIncrease(parsed ?: value),
                seamOnRight = false,
                sound = sound,
                onClick = { scale -> step(1, scale) },
            )
        }
    }
}

private fun stepScale(modifiers: PointerKeyboardModifiers): Int =
    if (modifiers.isCtrlOrCmdPressed) 2 else if (modifiers.isShiftPressed) 1 else 0

@Composable
private fun WellStepperButton(
    glyph: OreGlyph,
    contentDescription: String,
    enabled: Boolean,
    seamOnRight: Boolean,
    sound: SoundSpec,
    onClick: (Int) -> Unit,
) {
    val colors = OreTheme.colors
    val soundPlayer = LocalSoundPlayer.current
    val interactions = remember { MutableInteractionSource() }
    val pointerScale = remember { IntArray(1) }
    val hovered by interactions.collectIsHoveredAsState()
    val pressed by interactions.collectIsPressedAsState()
    val bg =
        when {
            !enabled -> Color.Transparent
            pressed -> colors[OreColors.rowSelected]
            hovered -> colors[OreColors.rowHover]
            else -> Color.Transparent
        }
    val ink =
        when {
            !enabled -> colors[OreColors.disabledText]
            pressed -> colors[OreColors.indicator]
            hovered -> colors[OreColors.text]
            else -> colors[OreColors.mutedText]
        }
    val seam = colors[OreColors.shadow]

    Box(
        Modifier.width(14.dp)
            .fillMaxHeight()
            .background(bg)
            .drawBehind {
                val px = (0.5.dp.toPx()).roundToInt().coerceAtLeast(1).toFloat()
                val x = if (seamOnRight) size.width - px else 0f
                drawRect(seam, Offset(x, 0f), Size(px, size.height))
            }
            .semantics { this.contentDescription = contentDescription }
            .orePointerCursor(enabled)
            .onPointerEvent(PointerEventType.Release, PointerEventPass.Initial) { event ->
                pointerScale[0] = stepScale(event.keyboardModifiers)
            }
            .onPointerEvent(PointerEventType.Release, PointerEventPass.Final) {
                pointerScale[0] = 0
            }
            .clickable(interactions, indication = null, enabled = enabled, role = Role.Button) {
                val scale = pointerScale[0]
                pointerScale[0] = 0
                onClick(scale)
                soundPlayer.play(sound)
            },
        contentAlignment = Alignment.Center,
    ) {
        OreIcon(glyph, Modifier.size(8.dp), color = ink)
    }
}
