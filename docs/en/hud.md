# HUD layers

[简体中文](../zh-CN/hud.md) · [All guides](../README.md)

`ComposeHudLayer` renders Compose content directly over the game view. Register it through the mod loader like any vanilla HUD layer so it stacks cleanly with health bars, hotbars and other overlays.

![Objectives tracker panel and coordinates pill HUD layer over the game view](../assets/hud-en.png)

## Register a HUD layer

This example counts diamonds in the player's inventory and renders an objective progress bar using `gameState`:

```kotlin
import androidx.compose.runtime.getValue
import dev.compixel.host.gameState

class QuestHud(private val diamond: ItemIcon) : ComposeHudLayer() {
    @Composable
    override fun Content() {
        val found by gameState { Minecraft.getInstance().player?.inventory?.countItem(Items.DIAMOND) ?: 0 }
        QuestPanel(diamond, found)
    }
}

fun registerQuestHud(modBus: IEventBus) {
    modBus.addListener { event: RegisterGuiLayersEvent ->
        event.registerAbove(
            VanillaGuiLayers.HOTBAR,
            ResourceLocation.fromNamespaceAndPath("examplemod", "quest"),
            QuestHud(ItemIcon.snapshot(ItemStack(Items.DIAMOND))),
        )
    }
}

@Composable
fun QuestPanel(diamond: ItemIcon, found: Int) {
    OreSurface(Modifier.padding(8.dp).width(148.dp), style = OreSurfaceStyle.Shell) {
        Column(Modifier.padding(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                MinecraftItemIcon(diamond, Modifier.size(14.dp))
                OreText("Diamonds", Modifier.weight(1f))
                OreText("$found / 16", style = OreTheme.typography.mono)
            }
            OreProgressBar(found / 16f, Modifier.fillMaxWidth())
        }
    }
}
```

Call `registerQuestHud(modBus)` from your client mod constructor.

## Behavior & lifecycle

- Draws at its registered anchor position, underneath all open screens.
- Hides automatically when the player presses **F1**.
- Receives no input: clicks, keys and text pass straight to the game, and hover tooltips do not appear. Put interactive controls in a `ComposeScreen`.
- Starts automatically on joining a world and stops when leaving; calling `close()` stops it early and resets `remember` state on next start.
- `gameState` samples immediately on first composition and updates at the requested tick interval (even while screens are open), recomposing only when values change.

## Other versions

| Minecraft | Registration event | Layer type |
| --- | --- | --- |
| 1.20.1 (Forge) | `RegisterGuiOverlaysEvent` | `IGuiOverlay`, with string ID and `VanillaGuiOverlay` anchor |
| 1.21.1 | `RegisterGuiLayersEvent` | `LayeredDraw.Layer`, with `ResourceLocation` |
| 26.1.2 / 26.2 / 26.3 | `RegisterGuiLayersEvent` | `GuiLayer`, with `Identifier` |
| 26.4 | `RegisterHudLayersEvent` | `HudLayer`, with `Identifier` / `VanillaHudLayers.HOTBAR` |

`ComposeHudLayer` is constructed and used identically across all versions.

## Keep it lightweight

Combine all HUD elements for your mod into a single `ComposeHudLayer` and avoid perpetual idle animations to minimize per-frame compositing overhead.
