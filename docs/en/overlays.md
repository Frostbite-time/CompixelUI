# Custom overlays

[简体中文](../zh-CN/overlays.md) · [All guides](../README.md)

CompixelUI does not introduce a separate overlay API. Instead, it handles Compose's standard **`Popup`** and **`Dialog`** directly. Whether or not you use `ui-ore`, placing any composable inside a `Popup` or `Dialog` renders it on the screen's dedicated overlay layer — composited above both the main UI and third-party overlays such as JEI.

Ordinary `Box` layouts and `Modifier.zIndex` only control stacking within the main UI plane and do not enter the overlay layer.

From 0.3.1, screens automatically route pointer input to the topmost matching layer, including its empty space. A press that dismisses a blocking popup also owns the release, even over a dialog scrim. Underlying slot actions and native tooltips are suppressed without moving recipe viewer entries. No popup registration or slot toggle is required. A focusable overlay also gets keyboard input before inventory shortcuts. See [Escape handling](#escape-and-keyboard-overlays) for the host fallback.

## Choosing between `Popup` and `Dialog`

In the public API, `Popup` and `Dialog` are peer entry points backed by the same overlay pipeline:

| API | Positioning | Modality & scrim | Best for |
| --- | --- | --- | --- |
| `Popup` | Relative to parent (`alignment` + `offset`) or a custom `PopupPositionProvider` | No scrim; configurable focus and outside-click dismissal | Any custom overlay: hover tooltips, menus, popovers, non-modal tool panels |
| `Dialog` | Centered in the window | Modal with a dimming scrim; blocks clicks and key input underneath | Confirmations, prompts, and dialogs that pause interaction with the screen below |

## General overlays: `Popup`

Wrap any composable in `Popup` to render it on the overlay layer. The example below builds a **non-modal floating panel**: clicks on the panel run its own handlers, outside clicks pass through to controls underneath without closing the panel, and keyboard focus stays where it was:

```kotlin
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties

@Composable
fun FloatingPanel(onRefresh: () -> Unit) {
    Popup(
        alignment = Alignment.TopEnd,
        properties = PopupProperties(
            focusable = false,
            dismissOnClickOutside = false,
        ),
    ) {
        BasicText(
            "Refresh",
            modifier = Modifier
                .background(Color(0xFF1E242E))
                .clickable(onClick = onRefresh)
                .padding(6.dp),
            style = TextStyle(color = Color.White),
        )
    }
}
```

Toggle visibility with ordinary state in your screen: `if (showPanel) FloatingPanel(onRefresh)`.

Common variations only change `Popup` parameters:

- **Menus, popovers, or text-entry popups**: pass `onDismissRequest = { open = false }` with `focusable = true` and `dismissOnClickOutside = true` so clicking outside closes the popup and its fields can accept text input. For Escape, use a handler inside the popup as shown below.
- **Custom positioning**: pass a `PopupPositionProvider` overload when you need cursor tracking, anchor-relative alignment, or viewport clamping.
- **Simple hover tooltips**: Compose's `TooltipArea` is also built on `Popup`, so it renders on the same overlay layer.

## Modal dialogs: `Dialog`

Use `Dialog` when you want centered content with a dimming scrim that blocks interaction underneath:

```kotlin
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

if (confirmOpen) {
    Dialog(
        onDismissRequest = { confirmOpen = false },
        properties = DialogProperties(
            dismissOnClickOutside = true,
            usePlatformDefaultWidth = false,
        ),
    ) {
        BasicText(
            "Confirm this action?",
            modifier = Modifier.background(Color(0xFF1E242E)).padding(12.dp),
            style = TextStyle(color = Color.White),
        )
    }
}
```

When the `Dialog` closes, focus returns to the screen beneath it automatically.

## Escape and keyboard overlays

CompixelUI 0.3.0 gives Escape to the top keyboard overlay's key and Back handlers only. Passive tooltips never take keyboard ownership. If that overlay does not consume Escape, the key goes back to the host's normal handling (in Minecraft, this may close the screen). The main Compose content's Back handlers are eligible only when there is no keyboard overlay.

Compose 1.13 registers the built-in `Popup`/`Dialog` Back action in the parent, so `dismissOnBackPress` alone does not close or block Escape in CompixelUI, even with only one overlay. Ore menus, popovers, and dialogs already bind their own close actions. In custom `Popup` and `Dialog` content, register a handler **inside** the overlay, or use `Popup`'s own `onKeyEvent`:

```kotlin
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState

// Inside the Popup or Dialog content:
NavigationBackHandler(rememberNavigationEventState(NavigationEventInfo.None)) {
    if (allowEscapeDismiss) open = false
}
```

With `allowEscapeDismiss = false`, the handler still consumes Escape, so neither the modal nor the screen closes. Leave out the handler instead if the host should handle Escape normally.

## Notes

- **Syncing with screen transitions**: `ScreenTransition` modifiers do not automatically apply to separate overlay layers. Read `LocalOverlayVisibility` inside your overlay to fade it with the screen — see [Screen transitions](transitions.md#sync-custom-popups--dialogs).
- **Built-in Ore controls**: if you use `ui-ore`, `OreTooltip`, `OreMenu`, `OrePopover`, `OreToggletip` and `OreDialog` are already built on top of this layer — see [Ore UI](ore-ui.md).
- **HUD layers**: inside a [HUD layer](hud.md), overlay content composites together with the HUD itself and receives no input.
