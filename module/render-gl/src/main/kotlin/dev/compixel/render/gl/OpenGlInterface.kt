package dev.compixel.render.gl

import java.lang.invoke.MethodHandles
import java.lang.reflect.InvocationHandler
import java.lang.reflect.Method
import java.lang.reflect.Proxy
import org.jetbrains.skia.DirectContext
import org.jetbrains.skia.GLAssembledInterface
import org.jetbrains.skia.makeGLWithInterface
import org.lwjgl.opengl.GL
import org.lwjgl.system.APIUtil
import org.lwjgl.system.Callback
import org.lwjgl.system.CallbackI
import org.lwjgl.system.FunctionProvider
import org.lwjgl.system.MemoryUtil
import org.lwjgl.system.Pointer
import org.lwjgl.system.libffi.FFICIF
import org.lwjgl.system.libffi.LibFFI

/**
 * Functional interface matching Skia's `GrGLGetProc`: `void* (*)(void* ctx, const char* name)`. Annotated explicitly
 * with `@java.lang.FunctionalInterface` because LWJGL 3.4's Java 25 FFM upcall binder requires that JVM runtime
 * annotation on upcall interfaces.
 */
@java.lang.FunctionalInterface
internal fun interface GlProcLookup {
    fun invoke(context: Long, name: Long): Long
}

private val glProcCif: FFICIF by lazy {
    APIUtil.apiCreateCIF(
        LibFFI.FFI_DEFAULT_ABI,
        LibFFI.ffi_type_pointer,
        LibFFI.ffi_type_pointer,
        LibFFI.ffi_type_pointer,
    )
}

private val useLegacyCallback: Boolean by lazy {
    runCatching { CallbackI::class.java.getMethod("getCallInterface") }.isSuccess
}

private val ffmUpcall: FfmGlProcUpcall? by lazy {
    if (useLegacyCallback) null else FfmGlProcUpcall.createOrNull()
}

/**
 * Builds a Skia OpenGL [DirectContext] from the host's active [FunctionProvider] instead of Skiko's default
 * `DirectContext.makeGL()`.
 *
 * Skiko's Linux native library only links GLX in `GrGLMakeNativeInterface()`, which rejects active EGL contexts on
 * native Wayland (`glXGetCurrentContext() == null`). Assembling the interface through LWJGL's [FunctionProvider] binds
 * to whichever OpenGL context Minecraft already made current (WGL, CGL, GLX, or Wayland/EGL) without platform-specific
 * forks.
 */
internal fun createDirectContext(
    provider: FunctionProvider =
        checkNotNull(GL.getFunctionProvider()) { "OpenGL function provider is not initialized" }
): DirectContext {
    // Skiko still checks this property on macOS inside BackendRenderTarget.makeGL().
    System.setProperty("skiko.macos.opengl.enabled", "true")
    var callbackFailure: Throwable? = null
    val lookup = GlProcLookup { _, namePtr ->
        if (namePtr == 0L) return@GlProcLookup 0L
        try {
            val name = MemoryUtil.memASCII(namePtr)
            // Only forward OpenGL (gl*) entrypoints to LWJGL's FunctionProvider.
            // On Linux libglvnd, glXGetProcAddress returns non-null dummy dispatch stubs for unknown
            // names such as "eglGetCurrentDisplay" and "eglQueryString", which Skia probes inside
            // GrGLMakeAssembledGLInterface and crashes on if invoked.
            if (!name.startsWith("gl") || name.startsWith("glX")) return@GlProcLookup 0L
            provider.getFunctionAddress(name)
        } catch (error: Throwable) {
            if (callbackFailure == null) callbackFailure = error
            0L
        }
    }
    return withNativeGlProc(lookup) { procAddress ->
        val assembled =
            try {
                GLAssembledInterface.createFromNativePointers(0L, procAddress)
            } catch (error: Throwable) {
                callbackFailure?.let(error::addSuppressed)
                throw error
            }
        callbackFailure?.let {
            assembled.close()
            throw IllegalStateException("OpenGL function lookup failed while assembling Skia interface", it)
        }
        assembled.use { DirectContext.makeGLWithInterface(it) }
    }
}

private fun <T> withNativeGlProc(lookup: GlProcLookup, block: (Long) -> T): T {
    if (useLegacyCallback) {
        val address = LegacyGlProcCallback(lookup).address()
        return try {
            block(address)
        } finally {
            Callback.free(address)
        }
    }
    ffmUpcall?.let { upcall ->
        return upcall.use(lookup, block)
    }
    return withDescriptorProxyCallback(lookup, block)
}

private fun invokeLibFfiCallback(lookup: GlProcLookup, ret: Long, args: Long) {
    val context = MemoryUtil.memGetAddress(MemoryUtil.memGetAddress(args))
    val name = MemoryUtil.memGetAddress(MemoryUtil.memGetAddress(args + Pointer.POINTER_SIZE))
    APIUtil.apiClosureRetP(ret, lookup.invoke(context, name))
}

/** LWJGL 3.3.x callback bridge (`CallbackI.getCallInterface()`). */
private class LegacyGlProcCallback(private val lookup: GlProcLookup) : CallbackI {
    override fun getCallInterface(): FFICIF = glProcCif

    override fun callback(ret: Long, args: Long) = invokeLibFfiCallback(lookup, ret, args)
}

/**
 * LWJGL 3.4.x + Java 25 FFM upcall bridge. Allocates the native stub inside LWJGL's own `UpcallBinder` so it inherits
 * LWJGL's native-access grant and releases deterministically when the confined arena closes.
 */
private class FfmGlProcUpcall(
    private val ofConfined: Method,
    private val binder: Any,
    private val allocate: Method,
    private val address: Method,
) {
    fun <T> use(lookup: GlProcLookup, block: (Long) -> T): T {
        val arena = ofConfined.invoke(null) as AutoCloseable
        return arena.use {
            val segment = allocate.invoke(binder, arena, lookup)
            block(address.invoke(segment) as Long)
        }
    }

    companion object {
        fun createOrNull(): FfmGlProcUpcall? {
            val ffmClass =
                try {
                    Class.forName("org.lwjgl.system.ffm.FFM")
                } catch (_: ClassNotFoundException) {
                    return null
                }
            val arenaClass = Class.forName("java.lang.foreign.Arena")
            val segmentClass = Class.forName("java.lang.foreign.MemorySegment")
            val builderClass = Class.forName("org.lwjgl.system.ffm.FFM\$FFMConfigBuilder")
            val configClass = Class.forName("org.lwjgl.system.ffm.FFMConfig")
            val binderClass = Class.forName("org.lwjgl.system.ffm.UpcallBinder")
            val builder =
                ffmClass
                    .getMethod("ffmConfigBuilder", MethodHandles.Lookup::class.java)
                    .invoke(null, MethodHandles.lookup())
            val config = builderClass.getMethod("build").invoke(builder)
            ffmClass
                .getMethod("ffmConfig", Class::class.java, configClass)
                .invoke(null, GlProcLookup::class.java, config)
            val binder =
                ffmClass
                    .getMethod("ffmUpcall", Class::class.java, FFICIF::class.java)
                    .invoke(null, GlProcLookup::class.java, glProcCif)
            return FfmGlProcUpcall(
                ofConfined = arenaClass.getMethod("ofConfined"),
                binder = binder,
                allocate = binderClass.getMethod("allocate", arenaClass, Any::class.java),
                address = segmentClass.getMethod("address"),
            )
        }
    }
}

/** LWJGL 3.4.x fallback when running on a JVM older than 25 (libffi `Upcalls`). */
private fun <T> withDescriptorProxyCallback(lookup: GlProcLookup, block: (Long) -> T): T {
    val descriptorClass = Class.forName("org.lwjgl.system.Callback\$Descriptor")
    val descriptor =
        try {
            descriptorClass
                .getConstructor(Class::class.java, MethodHandles.Lookup::class.java, FFICIF::class.java)
                .newInstance(CallbackI::class.java, MethodHandles.lookup(), glProcCif)
        } catch (_: NoSuchMethodException) {
            descriptorClass
                .getConstructor(MethodHandles.Lookup::class.java, FFICIF::class.java)
                .newInstance(MethodHandles.lookup(), glProcCif)
        }
    val handler = InvocationHandler { proxy, method, args ->
        when (method.name) {
            "getDescriptor" -> descriptor
            "callback" -> {
                invokeLibFfiCallback(lookup, args[0] as Long, args[1] as Long)
                null
            }
            "address" -> InvocationHandler.invokeDefault(proxy, method)
            "toString" -> "GlProcCallback"
            "hashCode" -> System.identityHashCode(proxy)
            "equals" -> proxy === args?.firstOrNull()
            else -> throw UnsupportedOperationException("Unsupported CallbackI method: ${method.name}")
        }
    }
    val proxy =
        Proxy.newProxyInstance(CallbackI::class.java.classLoader, arrayOf(CallbackI::class.java), handler) as CallbackI
    val address = proxy.address()
    return try {
        block(address)
    } finally {
        Callback.free(address)
    }
}
