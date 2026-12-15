package dev.compixel.ui.ore.overlay

import androidx.compose.runtime.Composable
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState

/** Called inside the floating content so the callback belongs to its own keyboard layer. */
@Composable
internal fun OreOverlayBack(onDismissRequest: () -> Unit) {
    val state = rememberNavigationEventState(NavigationEventInfo.None)
    NavigationBackHandler(state, onBackCompleted = onDismissRequest)
}
