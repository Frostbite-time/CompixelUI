# Getting started

[简体中文](../zh-CN/getting-started.md) · [All guides](../README.md)

This guide walks through adding CompixelUI to a **NeoForge 1.21.1** mod, opening your first screen, and interacting safely with the game thread. For differences on other Minecraft versions, see [Compatibility](compatibility.md).

## 1. Add dependencies

Configure the Kotlin and Compose plugins, repositories and dependencies in your mod's `build.gradle`:

```groovy
plugins {
    id 'org.jetbrains.kotlin.jvm' version '2.4.10'
    id 'org.jetbrains.kotlin.plugin.compose' version '2.4.10'
}

repositories {
    google()
    maven {
        url = 'https://maven.wintercogs.com/releases'
        content { includeGroup 'dev.compixel' }
    }
}

configurations {
    runtimeClasspath.extendsFrom localRuntime
}

dependencies {
    compileOnly "dev.compixel:compixel-neoforge-1.21.1:${compixel_version}"
    localRuntime "dev.compixel:compixel-neoforge-1.21.1:${compixel_version}"

    // Supply Kotlin for compilation even when a mod provides it at runtime.
    compileOnly "org.jetbrains.kotlin:kotlin-stdlib:2.4.10"
    compileOnly "org.jetbrains.kotlinx:kotlinx-coroutines-core-jvm:1.10.2"
    compileOnly "org.jetbrains.kotlinx:kotlinx-serialization-core-jvm:1.7.3"

    // CompixelUI does not bundle Kotlin: supply standard Kotlin libraries for runClient
    // (omit these three lines if you already load a Kotlin runtime mod on localRuntime)
    additionalRuntimeClasspath "org.jetbrains.kotlin:kotlin-stdlib:2.4.10"
    additionalRuntimeClasspath "org.jetbrains.kotlinx:kotlinx-coroutines-core-jvm:1.10.2"
    additionalRuntimeClasspath "org.jetbrains.kotlinx:kotlinx-serialization-core-jvm:1.7.3"
}

kotlin { jvmToolchain(21) }
```

In `gradle.properties`, set the latest release version from [Releases](https://github.com/Frostbite-time/CompixelUI/releases):

```properties
compixel_version=<version>
kotlin.stdlib.default.dependency=false
```

- `compileOnly` automatically pulls Compose, Skiko and AndroidX compile dependencies via Maven (using `google()`).
- **CompixelUI does not bundle Kotlin.** Do not Jar-in-Jar CompixelUI or Kotlin into your own mod JAR.
- **Optional (F8 component gallery)**: to browse every built-in control in-game by pressing `F8`, also add `localRuntime "dev.compixel:compixel-neoforge-1.21.1:${compixel_version}:development"`.

## 2. Declare the mod dependency

Add a dependency on `compixel` in `src/main/resources/META-INF/neoforge.mods.toml` (replacing `examplemod` with your mod ID):

```toml
[[dependencies.examplemod]]
modId = "compixel"
type = "required"
versionRange = "[0.3.0,)"
ordering = "AFTER"
side = "CLIENT"
```

If your mod also uses [Menu synchronization](menu-sync.md) or [declarative shift-click transfer routes](inventory.md), change `side = "CLIENT"` to `side = "BOTH"`.

## 3. Open your first screen

Subclass `ComposeScreen` and implement `@Composable fun Content()`. CompixelUI applies `OreDesign` automatically when the screen opens — no manual `OreTheme` wrapper needed:

```kotlin
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.unit.dp
import dev.compixel.forge.ComposeScreen
import dev.compixel.host.gameState
import dev.compixel.ui.ore.button.OreButton
import dev.compixel.ui.ore.button.OreButtonStyle
import dev.compixel.ui.ore.display.OreText
import dev.compixel.ui.ore.layout.OreScreen
import net.minecraft.network.chat.Component

class CounterScreen : ComposeScreen(Component.literal("Counter")) {
    private var count = 0

    @Composable
    override fun Content() {
        val clicks by gameState { count }
        OreScreen(
            title = "Counter",
            maxWidth = 224.dp,
            maxHeight = 88.dp,
            onClose = ::requestClose,
        ) {
            OreText("Clicked $clicks times")
            OreButton(
                text = "Click me",
                onClick = { gameThread.post { count++ } },
                style = OreButtonStyle.Primary,
            )
        }
    }
}
```

![Counter screen after three clicks](../assets/counter-en.png)

Open it from client code just like any vanilla `Screen` (for example, from a keybind handler):

```kotlin
Minecraft.getInstance().setScreen(CounterScreen())
```

Use `requestClose()` in button callbacks to close the screen cleanly, return to `parent`, and play any [screen transitions](transitions.md). Keep screen classes in client-only code so dedicated servers never load them.

## 4. Show game data

Compose recomposes only when the state it reads changes. Rather than touching `Player`, entities, block entities or mutable `ItemStack` instances directly inside `@Composable`, pair `gameState` with `gameThread.post`:

```kotlin
data class HeldItem(val name: String, val count: Int)

class HandScreen : ComposeScreen(Component.literal("Held item")) {
    @Composable
    override fun Content() {
        val held by gameState {
            val stack = Minecraft.getInstance().player?.mainHandItem ?: ItemStack.EMPTY
            HeldItem(stack.hoverName.string, stack.count)
        }
        OreScreen("Held item", maxWidth = 196.dp, maxHeight = 90.dp, onClose = ::requestClose) {
            OreText("${held.name} × ${held.count}")
            OreButton("Drop one", onClick = {
                gameThread.post { Minecraft.getInstance().player?.drop(false) }
            })
        }
    }
}
```

| API | Usage and behavior |
| --- | --- |
| `val x by gameState(intervalTicks, keys) { ... }` | Samples game data on the game thread as a Compose `State`. Updates every `1` tick by default and right after `gameThread.post` runs; resamples immediately when `keys` change. |
| `gameThread.post { ... }` | Schedules work back onto the game thread (use `LocalGameThread.current.post` inside nested composables). Work posted during a click or key event runs before that event returns and immediately refreshes UI state; work posted elsewhere runs on the next tick. |

Three rules to keep in mind:

1. Keep `gameState` blocks read-only and return primitives, `String`, or immutable `data class` values (never return `Player`, menus, or `ItemStack`).
2. Read values that must stay consistent together inside a single `gameState` block; unchanged values skip recomposition.
3. For server-authoritative changes, send a request inside `gameThread.post` using [Menu synchronization](menu-sync.md) or your own network packet.

`ComposeMenuScreen`, `ComposeInventoryScreen` and `ComposeHudLayer` all share the same `gameState` / `gameThread.post` API (paired with `androidx.compose.runtime.getValue`).

## 5. Optional: customize UI scaling

By default, `1 dp` equals `1` Minecraft GUI unit, so screens follow the player's GUI scale setting automatically. If a dense screen needs to scale slightly tighter at high GUI scales, override `guiUnitsPerDp`:

```kotlin
override fun guiUnitsPerDp(framebufferWidth: Int, framebufferHeight: Int, guiScale: Int): Float =
    if (guiScale > 1) (guiScale - 1f) / guiScale else 1f
```

## 6. Distribution

Players installing your mod also need the **CompixelUI** release matching their Minecraft version (from [Releases](https://github.com/Frostbite-time/CompixelUI/releases)) plus a compatible **Kotlin runtime mod** (such as Kotlin for Forge).

## Next steps

- [Ore UI](ore-ui.md): full component library and F8 showcase
- [Color schemes](themes/colors.md) · [Sound schemes](themes/sounds.md): theme system and resource-pack customization
- [Items and native drawing](items.md) · [Images, icons and fonts](resources.md): item icons, 3D native drawing, SVGs and fonts
- [Container screens](inventory.md) · [Custom overlays](overlays.md) · [Screen transitions](transitions.md) · [HUD layers](hud.md) · [Menu synchronization](menu-sync.md)
