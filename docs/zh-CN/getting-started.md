# 快速开始

[English](../en/getting-started.md) · [全部指南](../README.md)

本指南以 **NeoForge 1.21.1** 为例，带你接入 CompixelUI、打开第一个界面，并掌握与游戏线程交互的基本方式。其他 Minecraft 版本的差异见[兼容性](compatibility.md)。

## 1. 添加依赖

在模组的 `build.gradle` 中配置 Kotlin 与 Compose 插件、仓库和依赖：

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

    // 即使运行时由模组提供 Kotlin，编译期仍需由项目声明依赖。
    compileOnly "org.jetbrains.kotlin:kotlin-stdlib:2.4.10"
    compileOnly "org.jetbrains.kotlinx:kotlinx-coroutines-core-jvm:1.10.2"
    compileOnly "org.jetbrains.kotlinx:kotlinx-serialization-core-jvm:1.7.3"

    // CompixelUI 不打包 Kotlin：开发期运行客户端需提供 Kotlin 运行库
    // （若已在 localRuntime 中加载 Kotlin 运行时模组，可省去下面三行）
    additionalRuntimeClasspath "org.jetbrains.kotlin:kotlin-stdlib:2.4.10"
    additionalRuntimeClasspath "org.jetbrains.kotlinx:kotlinx-coroutines-core-jvm:1.10.2"
    additionalRuntimeClasspath "org.jetbrains.kotlinx:kotlinx-serialization-core-jvm:1.7.3"
}

kotlin { jvmToolchain(21) }
```

在 `gradle.properties` 中填入 [Releases](https://github.com/Frostbite-time/CompixelUI/releases) 上的最新版本：

```properties
compixel_version=<version>
kotlin.stdlib.default.dependency=false
```

- `compileOnly` 会通过 Maven 自动引入 Compose、Skiko 与 AndroidX 编译依赖（来自 `google()`）。
- **CompixelUI 不内置 Kotlin 运行库**，请勿使用 Jar-in-Jar 把 CompixelUI 或 Kotlin 打进你的模组 JAR。
- **可选（F8 组件展厅）**：希望在开发客户端按 `F8` 预览全部内置控件时，再加一行 `localRuntime "dev.compixel:compixel-neoforge-1.21.1:${compixel_version}:development"`。

## 2. 声明模组依赖

在 `src/main/resources/META-INF/neoforge.mods.toml` 中声明对 `compixel` 的依赖（将 `examplemod` 替换为你的模组 ID）：

```toml
[[dependencies.examplemod]]
modId = "compixel"
type = "required"
versionRange = "[0.3.0,)"
ordering = "AFTER"
side = "CLIENT"
```

如果模组还使用了[菜单同步](menu-sync.md)或[容器快捷转移路由](inventory.md)，请改为 `side = "BOTH"`。

## 3. 打开第一个界面

继承 `ComposeScreen` 并实现 `@Composable fun Content()`。打开屏幕时，CompixelUI 会自动应用 `OreDesign` 主题，无需手动包裹 `OreTheme`：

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

class CounterScreen : ComposeScreen(Component.literal("计数器")) {
    private var count = 0

    @Composable
    override fun Content() {
        val clicks by gameState { count }
        OreScreen(
            title = "计数器",
            maxWidth = 176.dp,
            maxHeight = 88.dp,
            onClose = ::requestClose,
        ) {
            OreText("已点击 $clicks 次")
            OreButton(
                text = "点我",
                onClick = { gameThread.post { count++ } },
                style = OreButtonStyle.Primary,
            )
        }
    }
}
```

![点击三次后的计数器界面](../assets/counter-zh-CN.png)

在客户端代码中像原版 `Screen` 一样打开它（如按键回调中）：

```kotlin
Minecraft.getInstance().setScreen(CounterScreen())
```

在界面按钮回调里请通过 `requestClose()` 关闭界面，它会正确返回上一级 `parent` 并触发[进出场动画](transitions.md)。界面类放在仅客户端加载的代码中，专用服务器就不会触碰它。

## 4. 安全读写游戏状态

Compose 仅在所读取的状态变化时重组。不要在 `@Composable` 中直接访问 `Player`、实体、方块实体或可变 `ItemStack`，而是使用成对的 `gameState` 与 `gameThread.post`：

```kotlin
data class HeldItem(val name: String, val count: Int)

class HandScreen : ComposeScreen(Component.literal("手持物品")) {
    @Composable
    override fun Content() {
        val held by gameState {
            val stack = Minecraft.getInstance().player?.mainHandItem ?: ItemStack.EMPTY
            HeldItem(stack.hoverName.string, stack.count)
        }
        OreScreen("手持物品", maxWidth = 196.dp, maxHeight = 90.dp, onClose = ::requestClose) {
            OreText("${held.name} × ${held.count}")
            OreButton("丢出一个", onClick = {
                gameThread.post { Minecraft.getInstance().player?.drop(false) }
            })
        }
    }
}
```

| API | 用法与行为 |
| --- | --- |
| `val x by gameState(intervalTicks, keys) { ... }` | 在游戏线程采样游戏数据并转成 Compose `State`。默认每 `1` 刻更新一次，也在 `gameThread.post` 执行后立即刷新；`keys` 变化时立刻重采。 |
| `gameThread.post { ... }` | 将回调切回游戏线程执行（深层子组件可用 `LocalGameThread.current.post`）。点击或按键期间提交的任务会在本次事件返回前执行并立刻刷新 UI；其他时机则在下一刻执行。 |

使用时的三条约定：

1. `gameState` 闭包只做读取，返回基本类型、`String` 或不可变 `data class`（不要返回 `Player`、菜单或 `ItemStack`）。
2. 彼此需要一致的值放在同一个 `gameState` 闭包中一次读完；值不变时不会触发重绘。
3. 涉及服务端数据的修改，在 `gameThread.post` 中通过[菜单同步](menu-sync.md)或你的网络包发给服务端处理。

`ComposeMenuScreen`、`ComposeInventoryScreen` 与 `ComposeHudLayer` 均使用同一套 `gameState` / `gameThread.post`（配合 `androidx.compose.runtime.getValue`）。

## 5. 可选：自定义缩放比例

默认 `1 dp` 对应 Minecraft 的 `1` 个 GUI 逻辑单位，界面大小自动跟随玩家视频设置中的 GUI 缩放。如果高密度界面希望在高缩放档位下更紧凑，可重写 `guiUnitsPerDp`：

```kotlin
override fun guiUnitsPerDp(framebufferWidth: Int, framebufferHeight: Int, guiScale: Int): Float =
    if (guiScale > 1) (guiScale - 1f) / guiScale else 1f
```

## 6. 发布说明

玩家安装你的模组时，需同时安装对应 Minecraft 版本的 **CompixelUI**（见 [Releases](https://github.com/Frostbite-time/CompixelUI/releases)）以及兼容的 **Kotlin 运行时模组**（例如 Kotlin for Forge）。

## 下一步

- [Ore UI](ore-ui.md)：全套内置控件与 F8 组件展厅
- [配色](themes/colors.md) · [音效方案](themes/sounds.md)：主题系统与资源包定制
- [物品与原生绘制](items.md) · [图片、图标与字体](resources.md)：物品图标、3D 原生绘制、SVG 与字体
- [容器界面](inventory.md) · [自定义浮层](overlays.md) · [进出场动画](transitions.md) · [HUD 层](hud.md) · [菜单同步](menu-sync.md)
