# CompixelUI 0.3.3

All six Minecraft adapters now assemble Skia's OpenGL interface directly through LWJGL's active function provider, fixing hardware-accelerated rendering on Linux native Wayland (EGL) sessions.

- **Unified OpenGL context assembly (Wayland / EGL fix)**: replaced Skiko's `DirectContext.makeGL()` call in `render-gl` with `GLAssembledInterface.createFromNativePointers(...)` and `DirectContext.makeGLWithInterface(...)` backed by LWJGL's `GL.getFunctionProvider()`. This binds Skia directly to Minecraft's active OpenGL context across Windows (WGL), macOS (CGL), Linux X11 (GLX), and Linux native Wayland (EGL) without failing when no GLX context is current, while supporting both LWJGL 3.3 (`1.20.1` / `1.21.1`) and LWJGL 3.4 / Java 25 (`26.x`).
- **Renderer probe coverage**: extended the real-context OpenGL acceptance probe to verify that Skia assembles its GL interface through the host `FunctionProvider`.
