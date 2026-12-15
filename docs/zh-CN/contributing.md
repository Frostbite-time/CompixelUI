# 参与开发

[English](../en/contributing.md) · [全部指南](../README.md)

本页介绍如何从源码构建 CompixelUI、本地预览与热重载调试，以及提交前需要运行的验证。以下命令在仓库根目录执行，示例为 Windows PowerShell（Linux/macOS 请使用 `bash gradlew`）。

## 1. 环境准备

- Gradle 需 JDK 17+（推荐 JDK 25）；各 Minecraft 目标分别需要 **JDK 17、21 与 25**。Gradle 会自动查找或下载所需 JDK，安装路径非标准时可设置 `COMPIXEL_JDK17`、`COMPIXEL_JDK21`、`COMPIXEL_JDK25`。
- 校验文档和发布脚本需要 **Node.js**。
- 在 IntelliJ IDEA 中作为 Gradle 项目打开仓库。

## 2. 构建与目标筛选

通过 `-PcompixelTargets` 选择加载哪些 Minecraft 工程（`all`、`none` 或逗号分隔的版本号），可大幅加速日常编译：

```powershell
.\gradlew.bat '-PcompixelTargets=none' checkCore
.\gradlew.bat '-PcompixelTargets=1.21.1' :minecraft:neoforge-1.21.1:build
.\gradlew.bat '-PcompixelTargets=1.21.1,26.3' buildAllMods
.\gradlew.bat buildAllMods
```

> Windows PowerShell 5.1 中带 `=` 的 `-P` 参数需加引号。

各版本产物位于 `module/minecraft/<加载器>-<版本>/build/`：

| 产物 | 用途 |
| --- | --- |
| `release/compixel-….jar` | 玩家安装版 JAR（内嵌运行时） |
| `libs/compixel-….jar` | Maven 库制品 |
| `libs/…-development.jar` | F8 组件展厅开发包 |
| `libs/…-sources.jar`、`libs/…-javadoc.jar` | 源码与 API 参考 |

要在本地消费模组中测试改动，发布到 `build/consumer-maven` 后将该目录添加为本地 Maven 仓库：

```powershell
.\gradlew.bat '-PcompixelTargets=1.21.1' :minecraft:neoforge-1.21.1:publishAllPublicationsToConsumerRepository
```

## 3. 本地预览与热重载

### 独立桌面展厅（无需启动 Minecraft）

调试 `ui-core`、`ui-ore`、`demo` 中的组件样式和交互时，直接启动桌面宿主即可浏览全部 30 个组件展厅：

```powershell
.\gradlew.bat '-PcompixelTargets=none' :desktop:run
.\gradlew.bat '-PcompixelTargets=none' :desktop:smoke   # 无头冒烟截图输出至 module/desktop/build/screenshots
```

### 启动 Minecraft 客户端与 F8 展厅

```powershell
.\gradlew.bat '-PcompixelTargets=1.21.1' :minecraft:neoforge-1.21.1:runClient
# 26.2 / 26.3 / 26.4 可附加 '-PcompixelBackend=vulkan' 或 '-PcompixelBackend=opengl'
```

进入游戏后按 **F8** 打开内置组件展厅：

![游戏中的 F8 组件展厅预览](../assets/preview-zh-CN.png)

### IntelliJ IDEA 热重载（HotSwap）

交互式 `runClient` 与 `:desktop:run` 会自动挂载开发期轻量 HotSwap 代理（可通过 `-PcompixelHotReload=false` 关闭）：

1. 以 **Debug** 模式启动 IDEA 的 `runClient`（或 `:desktop:run`）配置，推荐使用 **JetBrains Runtime (JBR)** 以支持增删方法和 Lambda。
2. 修改 `@Composable`、布局或绘制代码后，点击 **Reload Changed Classes**（`Ctrl+F9`）。
3. 活跃中的 Compose 界面会在下一帧原地热重组并保留页面状态（如 F8 当前页签、主题与语言）。

## 4. 自动化测试

- **`checkCore`**：运行模块边界校验（`verifyCoreBoundary`）、测试套件一致性校验（`verifySuiteParity`）、Spotless 格式检查、共享模块单元测试与 `:desktop:smoke`。
- **实机验收与性能基准**：`runAcceptance` 在全新测试世界中自动验证渲染、输入、物品、容器、菜单同步、HUD、缩放与资源重载；`runBenchmark` 采集帧耗时。两者加载完整发布包，需通过 `-PcompixelKotlinProviderJar` 传入 Kotlin 运行时模组 JAR：

```powershell
.\gradlew.bat '-PcompixelTargets=1.21.1' :minecraft:neoforge-1.21.1:runAcceptance '-PcompixelKotlinProviderJar=<kotlin-runtime.jar>'
.\gradlew.bat '-PcompixelTargets=26.3' :minecraft:neoforge-26.3:runBenchmark '-PcompixelBackend=vulkan' '-PcompixelKotlinProviderJar=<kotlin-runtime.jar>'
```

- **Windows 独立隐藏桌面**：`tools\run_background_acceptance.ps1` 与 `tools\run_background_benchmark.ps1` 会在隐藏桌面上运行客户端套件，不抢占屏幕与焦点；`python tools/summarize_benchmarks.py` 可汇总对比性能报告。
- **Forge 1.20.1 生产验证**：使用 `tools\run_forge_production.ps1` 在真实 Forge 环境中验证 SRG 重映射后的玩家发布包。
- **Vulkan 校验层（26.2+）**：附加 `-PcompixelBackend=vulkan -PcompixelVulkanValidation=true` 开启 Vulkan Validation Layers 核验。

## 5. 提交前检查清单

1. 运行 `.\gradlew.bat '-PcompixelTargets=none' spotlessApply` 统一格式化 Kotlin、Java 与 Gradle 文件。
2. 运行 `.\gradlew.bat '-PcompixelTargets=none' checkCore` 确保边界检查、格式与全部核心测试通过。
3. 修复游戏适配问题时，同步应用到所有受影响的 Minecraft 版本并验证编译与实机运行。
4. 改动运行时包内容时，提升 `gradle.properties` 中的 `runtime_version`，运行 `:runtime:writeBundleLock`，并验证 `build-logic` 中的嵌套 Jar-in-Jar 版本协商测试。
5. 修改文档或发布脚本后，运行：
   ```powershell
   node tools/check_docs.mjs
   node --test tools/mod_publish.test.mjs tools/maven_publication.test.mjs
   ```
