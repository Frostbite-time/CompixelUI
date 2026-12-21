# 兼容性

[English](../en/compatibility.md) · [全部指南](../README.md) · [常见问题](faq.md)

## Minecraft 版本与平台矩阵

| Minecraft | 加载器 | 最低加载器版本 | Java | 图形后端 | Maven 制品名（`dev.compixel`） |
| --- | --- | --- | :---: | --- | --- |
| 1.20.1 | Forge | `47.2.18` | 17 | OpenGL / CPU | `compixel-forge-1.20.1` |
| 1.21.1 | NeoForge | `21.1.1` | 21 | OpenGL / CPU | `compixel-neoforge-1.21.1` |
| 26.1.2 | NeoForge | `26.1.2.0-beta` | 25 | OpenGL / CPU | `compixel-neoforge-26.1.2` |
| 26.2 | NeoForge | `26.2.0.6-beta` | 25 | OpenGL / Vulkan / CPU | `compixel-neoforge-26.2` |
| 26.3 | NeoForge | `26.3.0.0-beta` | 25 | OpenGL / Vulkan / CPU | `compixel-neoforge-26.3` |
| 26.4 / 26.4.1 | NeoForge | `26.4.0.16-beta` | 25 | OpenGL / Vulkan / CPU | `compixel-neoforge-26.4` |

- 每个 Minecraft 版本都有对应的独立构建，但公开 API 的包名与类名保持一致（包括 `dev.compixel.forge`）。
- 每个版本同时发布 `sources`、`javadoc` 与 `development`（F8 组件展厅）分类器；请在 `repositories` 中保留 `google()` 以解析 AndroidX 编译依赖。
- 运行时内置 Windows、Linux 与 macOS 的 `x64` / `arm64` 原生库。

### Forge 1.20.1 开发期配置

Forge 1.20.1 的制品采用 SRG 名称。使用 ModDevGradle Legacy 时，`mod…` 配置不携带传递依赖，因此需同时通过普通配置引入同一坐标，以补全 Compose 运行时与编译期依赖：

```groovy
dependencies {
    modCompileOnly "dev.compixel:compixel-forge-1.20.1:${compixel_version}"
    modLocalRuntime "dev.compixel:compixel-forge-1.20.1:${compixel_version}"
    compileOnly "dev.compixel:compixel-forge-1.20.1:${compixel_version}"
    localRuntime "dev.compixel:compixel-forge-1.20.1:${compixel_version}"

    compileOnly "org.jetbrains.kotlin:kotlin-stdlib:2.4.10"
    compileOnly "org.jetbrains.kotlinx:kotlinx-coroutines-core-jvm:1.10.2"
    compileOnly "org.jetbrains.kotlinx:kotlinx-serialization-core-jvm:1.7.3"

    additionalRuntimeClasspath "org.jetbrains.kotlin:kotlin-stdlib:2.4.10"
    additionalRuntimeClasspath "org.jetbrains.kotlinx:kotlinx-coroutines-core-jvm:1.10.2"
    additionalRuntimeClasspath "org.jetbrains.kotlinx:kotlinx-serialization-core-jvm:1.7.3"
}
```

## 外部 Kotlin 运行时

CompixelUI **不打包** Kotlin 标准库，要求运行环境提供 **Kotlin `>= 2.2.21`** 以及兼容的 `kotlinx-coroutines-core` 与 `kotlinx-serialization-core`（CompixelUI 基于 Kotlin `2.4.10` 与 Compose `1.13.0` 构建）：

- **玩家**：安装适配目标 Minecraft 版本的 Kotlin 运行时模组（例如 26.4 可使用 **Kotlin for Forge 6.6.0**）。缺少或版本过低时，启动界面会给出清晰的中英文故障提示。
- **模组开发者**自行选择项目的 Kotlin 依赖。[快速开始](getting-started.md) 示例使用官方 Kotlin 库编译。开发期运行 `runClient` 时，1.20.1 和 1.21.1 使用 `additionalRuntimeClasspath`，26.x 使用 `localRuntime`。在 26.x 中，请确保应用类路径可以直接访问这些库。

## 图形后端

CompixelUI 默认跟随游戏当前的图形接口（OpenGL；Minecraft `26.2`、`26.3` 与 `26.4` 启用 Vulkan 时自动使用 Vulkan）。可通过 JVM 参数 `-Dcompixel.backend=<值>` 手动指定：

| 参数值 | 说明 |
| --- | --- |
| `auto`（默认） | 自动跟随游戏后端 |
| `opengl` | 强制使用 OpenGL GPU 后端 |
| `vulkan` | 强制使用 Vulkan GPU 后端（仅 `26.2`、`26.3`、`26.4`） |
| `cpu` | 软件光栅化参考后端，较慢，适合排查显卡驱动问题 |

## 加载器与版本 API 差异

| 差异项 | Forge 1.20.1 | NeoForge 1.21.1 | NeoForge 26.1.2 / 26.2 / 26.3 / 26.4 |
| --- | --- | --- | --- |
| 模组元数据 | `mods.toml`（`mandatory = true`） | `neoforge.mods.toml`（`type = "required"`） | `neoforge.mods.toml`（`type = "required"`） |
| 容器界面注册 | `FMLClientSetupEvent` + `MenuScreens.register` | `RegisterMenuScreensEvent` | ≤26.3 `RegisterMenuScreensEvent`<br>26.4 `DependentDeferredRegister.createMenuScreens` |
| HUD 层注册 | `RegisterGuiOverlaysEvent`（`IGuiOverlay`） | `RegisterGuiLayersEvent`（`LayeredDraw.Layer`） | ≤26.3 `RegisterGuiLayersEvent` (`GuiLayer`)<br>26.4 `RegisterHudLayersEvent` (`HudLayer`) |
| 原生绘图上下文 | `GuiGraphics` | `GuiGraphics` | `GuiGraphicsExtractor` |
| 菜单同步原版编解码器 | `MinecraftSyncCodecs.buffer` | `MinecraftSyncCodecs.registry` | `MinecraftSyncCodecs.registry` |

## 键盘、输入法与第三方模组

- **输入与 IME**：字母和标点跟随系统键盘布局，支持选区与剪贴板。在 `26.x` 上，输入框聚焦后直接对接原版输入法，拼音/假名组字过程实时内嵌在文本框内；在 `1.20.1` 和 `1.21.1` 上，组字显示在系统输入法窗口中。
- **鼠标光标**：在 `26.x` 上，Ore 控件与 `UiCursors` 会按交互语义切换原版系统光标（槽位、滚动条与禁用控件保持默认光标）；`1.20.1` 与 `1.21.1` 保持默认光标。
- **键盘焦点**　按钮、滑块、文本框或自定义控件获得焦点后，`Screen.getFocused()` 会返回该屏幕共用的 `GuiEventListener`。原生控件和配方查看器可以通过它接管焦点。只有编辑文本时才会启用输入法管理并拦截背包快捷键。交出焦点时会取消未提交的组字。
- **配方查看器与其他模组**仍可使用原生 `AbstractContainerScreen` 钩子。原生控件比主场景优先响应输入，[Compose 浮层](overlays.md) 优先于两者。第三方监听器需要遵守加载器输入和提示事件的取消状态。
- **物理服务端**：可安全安装在独立服务端，服务端不会触碰任何客户端图形或 Compose 代码。
