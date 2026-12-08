@file:OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)

package dev.compixel.ui.ore.internal

import androidx.compose.foundation.interaction.FocusInteraction
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.onPointerEvent

/**
 * Tracks `:focus-visible` behavior for clickable OreUI controls: mouse presses suppress the keyboard focus ring while
 * `Tab`, arrow navigation, and programmatic `FocusRequester.requestFocus()` keep it visible.
 */
internal class OreFocusState {
    var focused by mutableStateOf(false)
    var pointerDriven by mutableStateOf(false)
    val visible: Boolean
        get() = focused && !pointerDriven
}

@Composable
internal fun rememberOreFocusState(interactions: InteractionSource): OreFocusState {
    val state = remember { OreFocusState() }
    LaunchedEffect(interactions) {
        interactions.interactions.collect { interaction ->
            when (interaction) {
                is FocusInteraction.Focus -> state.focused = true
                is FocusInteraction.Unfocus -> {
                    state.focused = false
                    state.pointerDriven = false
                }
            }
        }
    }
    return state
}

internal fun Modifier.oreTrackPointerFocus(state: OreFocusState): Modifier =
    this.onPointerEvent(PointerEventType.Press, pass = PointerEventPass.Initial) { state.pointerDriven = true }
        .onPreviewKeyEvent {
            if (it.type == KeyEventType.KeyDown) state.pointerDriven = false
            false
        }
