# 架构

[English](../en/architecture.md) · [全部指南](../README.md)

CompixelUI 将“与 Minecraft 无关的 UI 引擎”与“各版本 Minecraft 适配层”彻底解耦。同一套共享核心支持从 Java 17 到 Java 25、从 OpenGL 到 Vulkan 的 6 个目标版本，每个版本适配器只负责薄薄的胶水层。

## 模块分层与依赖

```mermaid
flowchart TB
    adapter["Minecraft 适配器<br/>forge-1.20.1 · neoforge-1.21.1 · 26.1.2 · 26.2 · 26.3 · 26.4"]
    subgraph shared["共享模块（零 Minecraft / 加载器依赖）"]
        host --> bridge[compose-bridge]
        bridge --> platform
        bridge --> render
        gl[render-gl] --> render
        vk[render-vulkan] --> render
        core[ui-core] --> platform
        host --> core
        ore[ui-ore] --> core
        sync["menu-sync · slot-core（纯 Java）"]
    end
    adapter --> host
    adapter --> ore
    adapter --> gl
    adapter -.->|26.2、26.3、26.4| vk
    adapter --> sync
```

| 模块 | 职责 |
| --- | --- |
| `platform` | 宿主无关契约（视口、输入、剪贴板、音效、资源源）以及纯 Java 的 Kotlin/Compose 运行时启动预检 |
| `render` | 渲染器契约 `FrameRenderer`、录制帧 `RecordedFrame`、GPU 图像生命周期回收与性能剖析 |
| `render-gl`、`render-vulkan` | OpenGL 与 Vulkan + Skia GPU 渲染后端（仅这两模块允许依赖 LWJGL） |
| `compose-bridge` | 在宿主 UI 线程驱动 Compose 场景、调度原生图像图集（`NativeImageAtlas`）与原生绘制 |
| `ui-core` | `UiDesign`、配色/音效 Schema 与资源包叠加、通用资源加载与引用计数缓存（`UiResources`）、`LocalOverlayVisibility` 与 `CtrlOrCmd` |
| `ui-ore` | Ore UI 组件库、内置深/浅配色与音效方案、50 枚 SVG 矢量图标、经 XZ 压缩的 Compixel 像素字体、度量与游戏内配色编辑器 |
| `host` | `UiLayer`、`UiSession`、`gameState` / `gameThread` 桥接、`ScreenTransition`、输入法状态与本地配色持久化 |
| `menu-sync` | 纯 Java 服务端权威菜单同步协议（`SyncSchema`、`SyncMap`、`MenuAction`、限流与分片重组） |
| `slot-core` | 纯 Java 槽位手势策略（`SlotBehavior`）、声明式快捷转移路由（`SlotTransferRoutes`）和数量格式化器（`SlotAmountFormatter`） |
| `module/minecraft/<加载器>-<版本>` | 目标版本的界面/容器/HUD 宿主、原生物品与提示采集、资源包加载与网络包桥接 |
| `module/runtime` | 独立运行时包 `compixel-runtime`（Compose、Skiko 六平台原生库与可协商嵌套依赖） |
| `module/demo`、`desktop`、`testing` | 30 页组件展厅、Swing 独立桌面宿主、共享测试与性能基准夹具 |

### 架构边界校验

`verifyCoreBoundary` 在每次 `check` 时扫描源码与依赖树，强行守住三条红线：

1. 所有共享模块严禁引用 Minecraft、Forge、NeoForge、Fabric、Mojang 或 Mixin 类。
2. `org.lwjgl` 仅允许出现在 `render-gl` 与 `render-vulkan` 中。
3. 纯 Java 模块 `menu-sync` 与 `slot-core` 不依赖 Compose、Skiko、AWT 或 Swing，确保独立服务端零图形负担。

## 单线程模型与帧管线

```mermaid
flowchart LR
    game["游戏线程<br/>世界与容器状态"] -- gameState --> compose["Compose<br/>组合、布局与录制"]
    compose -- gameThread.post --> game
    compose -- RecordedFrame --> gpu["渲染器<br/>GPU 合成与离屏原生图像"]
    gpu --> frame["Minecraft 画面"]
```

全部逻辑（游戏、输入处理、Compose 组合布局、Skia 渲染与 GPU 纹理回收）均顺序运行在 Minecraft 客户端渲染线程，彻底规避多线程操作 OpenGL/Vulkan 上下文的竞态问题：

1. **宿主同步**：检查窗口尺寸/DPI、焦点、配色/音效方案与资源包重载纪元。
2. **组合与布局**：推进 `FrameClock`（首帧真正上屏前保持静止，避免构图开销吃掉入场动画），驱动 `UiSession` 组合布局并同步容器槽位状态。
3. **原生图像准备**：按每帧预算在游戏线程离屏绘制可见的物品图集页、原生提示与 `NativeDrawing`；GPU 后端直接共享纹理，静止帧直接复用缓存。
4. **录制与合成**：仅在画面变化时重新录制 `RecordedFrame` 并光栅化；呈现阶段在 Minecraft 自身图形上下文中合成（OpenGL 恢复原版状态，Vulkan 复用游戏设备与队列）。容器界面在原生背景与槽位钩子运行前同步槽位坐标。
5. **事件收尾**：同步输入法选区（26.x）、去重播放音效、执行 `gameThread.post` 队列与延迟的关闭/外链请求。

`ComposeScreen`、`ComposeMenuScreen` 和 `ComposeInventoryScreen` 在 `ScreenEvent.Render.Pre` 中准备当前帧，避免界面动画影响原生图像缓存。主界面按正常顺序绘制。标准 Compose `Popup` 和 `Dialog` 的内容共用一张按需分配的浮层纹理，在 `ScreenEvent.Render.Post` 的 `LOWEST` 优先级提交。直接调用屏幕绘制方法时会按需准备主界面，浮层呈现依赖后置事件。

所有宿主都通过 `PlatformLayersComposeScene` 管理主界面和浮层，各场景共享帧时钟。屏幕分别缓存主界面和浮层，按浮层边界的并集加上阴影留白分档分配纹理。弹窗遮罩只压暗下方已有的 UI 像素。HUD 和桌面预览将所有场景一起录制，在自己的绘制回调中呈现。

Compose 录制的帧持有对离屏 GPU 图像的引用，渲染器会等待所有引用释放后再销毁底层纹理。

## 打包与内置资源

- **适配器 Mod JAR**：仅包含 CompixelUI 自身代码；玩家发布版通过 Jar-in-Jar 以未压缩模式内嵌 `compixel-runtime`（便于外层统一压缩），Maven 消费端则通过依赖自动拉取。
- **`compixel-runtime`**：
  - 不包含 Kotlin（交由外部运行时模组提供）与 LWJGL（复用 Minecraft 自带版本）。
  - Skiko 的 Windows/Linux/macOS（x64 + arm64）原生库经 ICU 数据去重并按架构 XZ 压缩存储；启动前由 `SkikoNatives` 解压当前平台所需的一份并校验哈希。
  - 包边界独立的辅助库按 [runtime-library-ranges.properties](../../gradle/runtime-library-ranges.properties) 声明的范围独立 Jar-in-Jar 嵌套以便与整合包其他模组协商版本；内部专用库（如 `xz`）重定位至 `dev.compixel.runtime.relocate.*`。
  - 通过 `module/runtime/bundle.lock` 锁定内容，并在启动时校验运行时版本号一致。
- **内置字体与 SVG 图标**：启动时，适配器将像素字体（`compixel.ttf`）从 XZ 文件解压到隐藏的必需资源包中，并写入 50 枚 SVG 图标。该资源包位于资源包栈底部，其他资源包可覆盖这些文件。按 **F3+T** 即可原地重载。

## Access Transformer 与 Mixin 约束

构建校验 `verifyMinecraftArtifacts` 严格锁定每个适配器允许携带的 AT 与 Mixin 白名单：

- **Forge 1.20.1 / NeoForge 1.21.1**：**零 Mixin**，AT 仅开放槽位坐标（及 1.20.1 槽位渲染保护方法）。
- **NeoForge 26.1.2 / 26.2 / 26.3**：仅含 1 个极简客户端 Mixin（`GuiRendererMixin`），在离屏截取原生画面时将 `GuiRenderer` 定向至离屏 `RenderTarget`；AT 仅开放槽位坐标、容器尺寸、槽位高亮、画中画注册表与 Vulkan 后端探测字段。
- **NeoForge 26.4** 沿用同一离屏 Mixin。槽位代理接管原版高亮，移除旧的两个高亮 AT。新增的 AT 开放拖拽分配状态，用于同步拖拽预览。OpenGL 纹理 ID 通过公开的 `FrameBufferAttachment` 接口取得。

## 添加新的 Minecraft 版本

1. 在 `module/minecraft/` 下基于最接近的版本新建适配器目录，配置 `build.gradle` 与 `gradle.properties`，并登记到 `gradle/minecraft-targets.properties`。
2. 适配该版本的加载器与渲染胶水代码，保持 AT/Mixin 白名单最小化，复制客户端测试驱动并实现 `SuitePlatform.kt`。
3. 运行 `checkCore`、`verifySuiteParity`、目标构建以及各图形后端的 `runAcceptance` 与 `runBenchmark`。
4. 更新文档中的支持版本矩阵。
