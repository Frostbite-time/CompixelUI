# CompixelUI documentation · 文档目录

[Project home](../README.md) · [项目首页](../README.zh-CN.md) · [Release notes / 更新日志](CHANGELOG.md)

New to CompixelUI? Start with **Getting started**, then pick the guides you need. Each release also ships an API reference as its `javadoc` JAR.

第一次使用请从**快速开始**读起，再按需查阅其他指南。每个版本同时发布 `javadoc` JAR 形式的完整 API 参考。

## Getting started & Ore UI · 入门与组件库

| Topic · 内容概览 | English | 简体中文 |
| --- | --- | --- |
| Add dependencies, open a screen, read/write game state · 接入依赖、打开第一个界面与读写游戏状态 | [Getting started](en/getting-started.md) | [快速开始](zh-CN/getting-started.md) |
| Full component gallery: shells, inputs, overlays, tables & F8 preview · 全套内置控件、浮层、表格与 F8 展厅 | [Ore UI](en/ore-ui.md) | [Ore UI](zh-CN/ore-ui.md) |

## Themes & Resources · 主题系统与资源

| Topic · 内容概览 | English | 简体中文 |
| --- | --- | --- |
| Dark/Light presets, in-game color editor, resource-pack JSON & color keys · 深浅预设、配色编辑器、资源包覆盖与色位参考 | [Color schemes](en/themes/colors.md) | [配色](zh-CN/themes/colors.md) |
| UI sound roles, built-in schemes, `.ogg`/`.wav` packs & custom schemas · 音效角色、内置方案、资源包替换与代码覆写 | [Sound schemes](en/themes/sounds.md) | [音效方案](zh-CN/themes/sounds.md) |
| Bitmaps, 50 SVG vector icons, the Compixel pixel font & custom resource types · 图片、50 枚 SVG 图标、Compixel 像素字体与自定义资源 | [Images, icons and fonts](en/resources.md) | [图片、图标与字体](zh-CN/resources.md) |

## Minecraft Integration · Minecraft 集成

| Topic · 内容概览 | English | 简体中文 |
| --- | --- | --- |
| `ItemIcon`, native tooltips, `NativeDrawing` (3D entities) & atlas tuning · 物品图标、原版提示、任意原生绘制与缓存调优 | [Items and native drawing](en/items.md) | [物品与原生绘制](zh-CN/items.md) |
| Container screens, `OreSlotGroup`, slotless menus, gestures & transfer routes · 容器界面、槽位组、无槽位菜单与快捷转移路由 | [Container screens](en/inventory.md) | [容器界面](zh-CN/inventory.md) |
| Render any component on the screen overlay layer via Compose `Popup` & `Dialog` · 用标准 `Popup` / `Dialog` 将任意组件渲染到屏幕浮层 | [Custom overlays](en/overlays.md) | [自定义浮层](zh-CN/overlays.md) |
| Enter/exit animations, nested transitions & suspended overlays · 进出场动画、子元素过渡与覆盖界面行为 | [Screen transitions](en/transitions.md) | [进出场动画](zh-CN/transitions.md) |
| Compose HUD layers over the game view · 游戏画面上的 Compose HUD 层 | [HUD layers](en/hud.md) | [HUD 层](zh-CN/hud.md) |
| Server-authoritative state sync, `SyncMap` deltas & typed client actions · 服务端状态同步、增量映射与客户端请求 | [Menu synchronization](en/menu-sync.md) | [菜单同步](zh-CN/menu-sync.md) |

## Compatibility & Engineering · 兼容性与工程

| Topic · 内容概览 | English | 简体中文 |
| --- | --- | --- |
| Exit animation flicker and Chinese input in search boxes · 退场动画闪烁与搜索框中文输入问题 | [FAQ](en/faq.md) | [常见问题](zh-CN/faq.md) |
| Supported MC versions, Kotlin runtime, OpenGL/Vulkan & loader differences · 版本矩阵、Kotlin 运行时、图形后端与加载器差异 | [Compatibility](en/compatibility.md) | [兼容性](zh-CN/compatibility.md) |
| Building, desktop preview, IDEA HotSwap, test suites & checklist · 源码构建、桌面预览、热重载、自动化测试与提交检查 | [Contributing](en/contributing.md) | [参与开发](zh-CN/contributing.md) |
| Module boundaries, single-thread frame pipeline, runtime packaging & AT/Mixin · 模块分层、帧管线、运行时打包与最小侵入边界 | [Architecture](en/architecture.md) | [架构](zh-CN/architecture.md) |
