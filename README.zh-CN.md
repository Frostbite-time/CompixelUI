<div align="center">

<img src="docs/assets/logo/compixel-logo-transparent.svg" width="160" alt="CompixelUI 标志">

# CompixelUI

[![CurseForge 下载量](https://img.shields.io/curseforge/dt/1715758?style=flat-square&logo=curseforge&logoColor=white&label=CurseForge&color=F16436)](https://www.curseforge.com/minecraft/mc-mods/compixel)
[![GitHub 版本](https://img.shields.io/github/v/release/Frostbite-time/CompixelUI?style=flat-square&logo=github&label=Release&color=3368A6)](https://github.com/Frostbite-time/CompixelUI/releases)
[![Maven 版本](https://img.shields.io/maven-metadata/v?metadataUrl=https%3A%2F%2Fmaven.wintercogs.com%2Freleases%2Fdev%2Fcompixel%2Fcompixel-neoforge-1.21.1%2Fmaven-metadata.xml&style=flat-square&logo=apachemaven&logoColor=white&label=Maven&color=5C62A8)](https://maven.wintercogs.com/#/releases/dev/compixel)

**用 Jetpack Compose 构建 Minecraft 模组界面。**

[English](README.md) · 简体中文

</div>

![用 CompixelUI 在 Minecraft 中构建的路径点浏览界面：地点预览网格与详情面板](docs/assets/hero-zh-CN.png)

CompixelUI 把 Jetpack Compose 带进 Minecraft Java 版。用声明式 Kotlin 编写界面、容器界面和 HUD。

| Ore UI 工作区 | 物品与原生提示 |
| --- | --- |
| ![Ore UI 工作区界面：侧栏导航、卡片与列表](docs/assets/gallery-ore-zh-CN.png) | ![显示原版附魔钻石剑提示的物品目录网格](docs/assets/gallery-items-zh-CN.png) |
| **容器界面** | **HUD 层** |
| ![用 Compose 排布的储物箱容器界面](docs/assets/gallery-storage-zh-CN.png) | ![游戏画面上的探索目标与坐标 HUD 层](docs/assets/gallery-hud-zh-CN.png) |

## 功能

- **Ore UI 组件库**：受基岩版 Ore UI 启发的整套界面控件——涵盖外壳、按钮、输入与数值步进、滑块、页签、数据表格与分页、代码片段、菜单、气泡浮层、多层嵌套提示、浮动窗口与树形列表。
- **主题、音效与实时编辑器**：内置深色与浅色两套配色、带 4 页实时预览的游戏内颜色编辑器，以及支持 `F3+T` 原地重载的资源包配色与音效方案。
- **矢量图标与像素字体**：内置 50 枚像素对齐的 SVG 矢量图标（`OreGlyph` / `OreIcon`）与 **Compixel** 像素字体，均可通过资源包替换。
- **真实物品、原生绘制与容器**：任意 `ItemStack`（含动态纹理、附魔光效与原版提示）及自定义原生画面（如 3D 实体预览）均可直接嵌入 Compose；用 `OreSlotGroup` 排布真实菜单槽位，点击、拖动、Shift 转移及配方查看器钩子照常工作。
- **HUD 层与菜单同步**：在游戏画面上绘制 Compose 浮层，并提供分批分片的服务端菜单状态同步与类型化客户端请求。
- **OpenGL 与 Vulkan 支持**：跟随游戏图形后端（26.2、26.3 与 26.4 支持 Vulkan）。

## 第一个界面

```kotlin
import androidx.compose.runtime.getValue
import dev.compixel.host.gameState

class CounterScreen : ComposeScreen(Component.literal("计数器")) {
    private var count = 0

    @Composable
    override fun Content() {
        val clicks by gameState { count }
        OreScreen("计数器") {
            OreText("已点击 $clicks 次")
            OreButton("点我", onClick = { gameThread.post { count++ } })
        }
    }
}
```

[快速开始](docs/zh-CN/getting-started.md)会带你从空模组做到这个界面。

## 支持的版本

| Minecraft | 加载器 | 图形后端 |
| --- | --- | --- |
| 1.20.1 | Forge 47.2.18 及以上 | OpenGL |
| 1.21.1 | NeoForge 21.1.1 及以上 | OpenGL |
| 26.1.2 | NeoForge 26.1.2.0-beta 及以上 | OpenGL |
| 26.2 | NeoForge 26.2.0.6-beta 及以上 | OpenGL、Vulkan |
| 26.3 | NeoForge 26.3.0.0-beta 及以上 | OpenGL、Vulkan |
| 26.4 / 26.4.1 | NeoForge 26.4.0.16-beta 及以上 | OpenGL、Vulkan |

## 玩家须知

CompixelUI 是前置库，当你玩的模组需要它时再安装。在 [Releases](https://github.com/Frostbite-time/CompixelUI/releases) 下载对应 Minecraft 版本的文件，并一并安装兼容的 Kotlin 运行时模组（例如 [Kotlin for Forge](https://modrinth.com/mod/kotlin-for-forge)）。

## 文档

- [快速开始](docs/zh-CN/getting-started.md)：添加依赖并打开第一个界面
- [Ore UI](docs/zh-CN/ore-ui.md) · [配色](docs/zh-CN/themes/colors.md) · [音效方案](docs/zh-CN/themes/sounds.md)
- [物品与原生绘制](docs/zh-CN/items.md) · [图片、图标与字体](docs/zh-CN/resources.md) · [容器界面](docs/zh-CN/inventory.md) · [自定义浮层](docs/zh-CN/overlays.md) · [进出场动画](docs/zh-CN/transitions.md) · [HUD 层](docs/zh-CN/hud.md) · [菜单同步](docs/zh-CN/menu-sync.md)
- [常见问题](docs/zh-CN/faq.md) · [兼容性](docs/zh-CN/compatibility.md) · [参与开发](docs/zh-CN/contributing.md) · [架构](docs/zh-CN/architecture.md)

## 许可

CompixelUI 以 [MIT 许可证](LICENSE)发布。随附的库保留各自的许可，见[第三方声明](THIRD-PARTY-NOTICES.md)。文字默认使用内置的 **Compixel** 像素字体（[Monocraft](https://github.com/IdreesInc/Monocraft) + [GNU Unifont](https://unifoundry.com/unifoundry/)，[OFL 1.1](licenses/assets/compixel-font/LICENSE.txt)）。内置矢量图标包含衍生自 [Pixelarticons](https://github.com/halfmage/pixelarticons) 的图标，遵循 [MIT 许可证](licenses/assets/pixelarticons/LICENSE.txt)。

CompixelUI 不是 Minecraft 官方产品，与 Mojang 和 Microsoft 无关。
