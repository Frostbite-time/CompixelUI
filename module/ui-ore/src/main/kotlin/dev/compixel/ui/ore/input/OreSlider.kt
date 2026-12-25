package dev.compixel.ui.ore.input

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.unit.dp
import dev.compixel.platform.SoundSpec
import dev.compixel.ui.UiCursors
import dev.compixel.ui.ore.internal.drawKeycapBlock
import dev.compixel.ui.ore.internal.oreDisabled
import dev.compixel.ui.ore.internal.oreDisabledCasing
import dev.compixel.ui.ore.theme.OreColors
import dev.compixel.ui.ore.theme.OreSounds
import dev.compixel.ui.ore.theme.OreTheme
import dev.compixel.ui.theme.LocalSoundPlayer
import kotlin.math.roundToInt
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * OreUI slider with a complete 4-side framed track and a square tactile 3D keycap thumb (matching `OreSwitch`).
 *
 * When [steps] is `0`, the slider is continuous. When [steps] is positive, the track renders [steps] discrete segments
 * (`steps + 1` snap points, e.g. `steps = 10` on `0f..10f` yields integer stops `0..10`): dragging stays smooth and
 * continuous under the cursor, and releasing animates the thumb magnetically onto the nearest stop.
 */
@Composable
fun OreSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
    onValueChangeFinished: (() -> Unit)? = null,
    sound: SoundSpec = OreTheme.sounds[OreSounds.step],
) {
    require(
        valueRange.start.isFinite() &&
            valueRange.endInclusive.isFinite() &&
            (valueRange.endInclusive - valueRange.start).isFinite() &&
            valueRange.endInclusive > valueRange.start
    ) {
        "Slider range must be finite and nonempty"
    }
    require(steps >= 0) { "Slider steps must be non-negative" }

    val clampedValue = if (value.isNaN()) valueRange.start else value.coerceIn(valueRange)
    val colors = OreTheme.colors
    val metrics = OreTheme.metrics
    val soundPlayer = LocalSoundPlayer.current
    val currentSound by rememberUpdatedState(sound)
    val interactions = remember { MutableInteractionSource() }
    val hovered by interactions.collectIsHoveredAsState()
    var dragging by remember { mutableStateOf(false) }
    val update by rememberUpdatedState(onValueChange)
    val finished by rememberUpdatedState(onValueChangeFinished)
    val span = valueRange.endInclusive - valueRange.start

    val externalFraction = ((clampedValue - valueRange.start) / span).coerceIn(0f, 1f)
    val targetFraction = if (steps > 0) snapSliderFraction(externalFraction, steps) else externalFraction
    var visualFraction by remember { mutableFloatStateOf(targetFraction) }
    var snapJob by remember { mutableStateOf<Job?>(null) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(targetFraction, steps) {
        if (!dragging && snapJob?.isActive != true) {
            visualFraction = targetFraction
        }
    }

    val thumbWidth = metrics.sliderThumbWidth.coerceAtLeast(12.dp)
    val thumbHeight = metrics.sliderThumbHeight.coerceAtLeast(12.dp)
    val trackHeightDp = metrics.sliderTrackHeight.coerceAtLeast(5.dp)

    Box(
        modifier
            .fillMaxWidth()
            .height(thumbHeight)
            .semantics {
                progressBarRangeInfo =
                    ProgressBarRangeInfo(
                        clampedValue,
                        valueRange,
                        steps = if (steps > 1) steps - 1 else 0,
                    )
                if (!enabled) disabled()
                setProgress {
                    if (enabled) {
                        val safe = if (it.isNaN()) valueRange.start else it.coerceIn(valueRange)
                        val raw = ((safe - valueRange.start) / span).coerceIn(0f, 1f)
                        val snapped = if (steps > 0) snapSliderFraction(raw, steps) else raw
                        update((valueRange.start + snapped * span).coerceIn(valueRange))
                        true
                    } else false
                }
            }
            .hoverable(interactions, enabled)
            .pointerHoverIcon(
                when {
                    !enabled -> UiCursors.Default
                    dragging -> UiCursors.ResizeEW
                    else -> UiCursors.Hand
                }
            )
            .pointerInput(enabled, valueRange, steps, thumbWidth) {
                if (enabled)
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        fun fractionAt(x: Float): Float {
                            val tw = thumbWidth.toPx()
                            return ((x - tw / 2f) / (size.width - tw).coerceAtLeast(1f)).coerceIn(0f, 1f)
                        }
                        fun emit(rawFrac: Float) {
                            visualFraction = rawFrac
                            val logicalFrac = if (steps > 0) snapSliderFraction(rawFrac, steps) else rawFrac
                            update((valueRange.start + logicalFrac * span).coerceIn(valueRange))
                        }
                        snapJob?.cancel()
                        snapJob = null
                        dragging = true
                        var lastFrac = fractionAt(down.position.x)
                        try {
                            emit(lastFrac)
                            down.consume()
                            do {
                                val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                                lastFrac = fractionAt(change.position.x)
                                emit(lastFrac)
                                change.consume()
                            } while (change.pressed)
                        } finally {
                            if (steps > 0) {
                                val from = lastFrac
                                val to = snapSliderFraction(lastFrac, steps)
                                visualFraction = from
                                snapJob = scope.launch {
                                    animate(
                                        initialValue = from,
                                        targetValue = to,
                                        animationSpec =
                                            spring(dampingRatio = 0.68f, stiffness = Spring.StiffnessMedium),
                                    ) { current, _ ->
                                        visualFraction = current
                                    }
                                    visualFraction = to
                                }
                            }
                            dragging = false
                        }
                        if (steps > 0) {
                            val snapped = snapSliderFraction(lastFrac, steps)
                            update((valueRange.start + snapped * span).coerceIn(valueRange))
                        }
                        finished?.invoke()
                        soundPlayer.play(currentSound)
                    }
            }
            .drawBehind {
                val px = 1.dp.toPx().roundToInt().coerceAtLeast(1).toFloat()
                val ledge = (2.dp.toPx()).roundToInt().coerceAtLeast(1).toFloat()
                val tw = thumbWidth.toPx().roundToInt().toFloat()
                val th = size.height
                val trackH = trackHeightDp.toPx().roundToInt().coerceAtLeast((5 * px).roundToInt()).toFloat()
                val trackY = ((th - trackH) / 2f).roundToInt().toFloat()
                val displayFraction = if (steps <= 0) externalFraction else visualFraction
                val travel = (size.width - tw).coerceAtLeast(0f)
                val thumbX = (displayFraction * travel).roundToInt().toFloat()
                val splitX = (thumbX + tw / 2f).roundToInt().toFloat().coerceIn(0f, size.width)

                val panel = colors[OreColors.panel]
                val edge = if (enabled) colors[OreColors.frameEdge] else oreDisabledCasing(colors)
                val innerTop = trackY + px
                val innerH = (trackH - 2 * px).coerceAtLeast(0f)
                val innerLeft = px
                val innerRight = (size.width - px).coerceAtLeast(innerLeft)

                val filledBg =
                    if (enabled) colors[OreColors.trackFilled]
                    else colors[OreColors.trackFilled].oreDisabled(panel, 0.72f)
                val emptyBg =
                    if (enabled) colors[OreColors.trackEmpty]
                    else colors[OreColors.trackEmpty].oreDisabled(panel, 0.55f)

                // Complete 4-side framed OreUI track with clean solid interior (no extra top highlight stripe)
                drawRect(edge, Offset(0f, trackY), Size(size.width, trackH))
                if (innerH > 0f && innerRight > innerLeft) {
                    val clampedSplit = splitX.coerceIn(innerLeft, innerRight)
                    if (clampedSplit > innerLeft) {
                        drawRect(filledBg, Offset(innerLeft, innerTop), Size(clampedSplit - innerLeft, innerH))
                    }
                    if (innerRight > clampedSplit) {
                        drawRect(emptyBg, Offset(clampedSplit, innerTop), Size(innerRight - clampedSplit, innerH))
                    }
                }

                // Discrete segment dividers aligned to stop centers
                if (steps >= 2 && travel > 0f) {
                    for (i in 1 until steps) {
                        val tickX = (tw / 2f + (i.toFloat() / steps) * travel - px * 0.5f).roundToInt().toFloat()
                        if (tickX > px && tickX + px < size.width - px) {
                            drawRect(edge, Offset(tickX, trackY), Size(px, trackH))
                        }
                    }
                }

                // Square tactile keycap thumb (drops 1dp when actively dragged)
                val thumbFill =
                    when {
                        !enabled -> lerp(colors[OreColors.panel], colors[OreColors.thumbOn], 0.45f)
                        dragging -> lerp(colors[OreColors.thumbOn], Color.Black, 0.08f)
                        hovered -> colors[OreColors.thumbOnHover]
                        else -> colors[OreColors.thumbOn]
                    }
                val thumbRim =
                    when {
                        !enabled -> lerp(thumbFill, colors[OreColors.highlight], 0.25f)
                        hovered -> lerp(colors[OreColors.thumbOnHighlight], Color.White, 0.22f)
                        else -> colors[OreColors.thumbOnHighlight]
                    }
                val thumbLedge =
                    if (enabled) colors[OreColors.thumbOnLedge] else lerp(thumbFill, colors[OreColors.shadow], 0.50f)
                val pressDrop = if (dragging && enabled) px else 0f

                drawKeycapBlock(
                    x = thumbX,
                    y = pressDrop,
                    width = tw,
                    height = (th - pressDrop).coerceAtLeast(0f),
                    px = px,
                    ledge = (ledge - pressDrop).coerceAtLeast(px),
                    outerEdge = edge,
                    fill = thumbFill,
                    rim = thumbRim,
                    ledgeColor = thumbLedge,
                    depressed = false,
                )
            }
    )
}

private fun snapSliderFraction(raw: Float, steps: Int): Float =
    (raw.coerceIn(0f, 1f) * steps).roundToInt().toFloat() / steps
