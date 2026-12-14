# Screen transitions

[简体中文](../zh-CN/transitions.md) · [All guides](../README.md)

`ScreenTransition` animates content in when a screen opens and out when it closes. It works identically in `ComposeScreen`, `ComposeMenuScreen` and `ComposeInventoryScreen`.

## Animate a screen

Wrap your screen content in `ScreenTransition` with standard Compose enter and exit transitions:

```kotlin
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideOutVertically
import dev.compixel.host.ScreenTransition

@Composable
override fun Content() {
    ScreenTransition(
        enter = fadeIn() + scaleIn(initialScale = 0.9f),
        exit = fadeOut() + slideOutVertically { it / 8 },
    ) {
        OreScreen("Counter", maxWidth = 224.dp, maxHeight = 88.dp) {
            OreText("Clicked $clicks times")
            OreButton("Click me", onClick = { gameThread.post { count++ } })
        }
    }
}
```

Combine transitions with `+`. Enter and exit animations can differ and default to fade in/out. The screen accepts input from the very first frame while entering.

## Animate individual parts

Inside `ScreenTransition`, use `Modifier.animateEnterExit` to layer per-element transitions, or read `transition` from the scope to drive custom effects. For example, fading the backdrop while sliding the panel from below:

```kotlin
ScreenTransition(enter = fadeIn(), exit = fadeOut()) {
    Box(Modifier.fillMaxSize().background(Color(0x80000000)), contentAlignment = Alignment.Center) {
        OreSurface(
            Modifier.animateEnterExit(
                enter = slideInVertically { it / 2 },
                exit = slideOutVertically { it / 2 },
            )
        ) {
            OreText("Hello")
        }
    }
}
```

## Closing & covered behavior

Whether the player presses Esc, your UI calls `requestClose()`, or the server closes a menu, control returns immediately (the next screen opens or gameplay resumes right away) while the closing screen finishes its exit animation:

- Exit animations render above the game world and below any newly opened screen, and receive no input.
- Exit animations draw on the HUD layer `CompixelGuiLayers.SCREEN_EXITS`; register custom HUD layers below it if they should appear underneath closing screens.
- While exiting, the UI keeps its last rendered state and items, and `gameThread.post` returns `false`.
- Open `OreDialog` instances fade out together with their scrim; `OreMenu` and `OreTooltip` close immediately.
- Screens without `ScreenTransition` — and any screen closed outside a world (such as on the title screen) — close immediately.
- Inside a [HUD layer](hud.md), `ScreenTransition` plays only its enter animation and disappears immediately when stopped.
- When a recipe viewer or similar screen covers a container screen while the menu stays open, the container keeps its state and resumes directly without replaying the enter animation; if the menu closes while covered, it skips the exit animation and calls `menuClosed()`.

## Sync custom popups & dialogs

`Popup` and `Dialog` render on the separate [overlay layer](overlays.md) outside the transition modifier. Read `LocalOverlayVisibility` inside `ScreenTransition` to fade them smoothly along with the screen:

```kotlin
import androidx.compose.ui.graphics.graphicsLayer
import dev.compixel.ui.LocalOverlayVisibility

Popup(onDismissRequest = { menuOpen = false }) {
    val visibility = LocalOverlayVisibility.current?.animate()
    MyMenu(Modifier.graphicsLayer { alpha = visibility?.value ?: 1f })
}
```

For custom `Dialog`s, multiply your scrim alpha by the same visibility value.

## Ignore clicks during a long entrance

To wait for a longer entrance animation to finish before handling clicks, check `transition` in scope:

```kotlin
ScreenTransition(enter = fadeIn(tween(800))) {
    val entered = transition.currentState == EnterExitState.Visible
    OreButton("Start", onClick = { if (entered) gameThread.post { start() } })
}
```
