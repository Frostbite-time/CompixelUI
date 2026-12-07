package dev.compixel.hotswap;

import java.lang.instrument.ClassFileTransformer;
import java.lang.instrument.Instrumentation;
import java.security.ProtectionDomain;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Lightweight development-only JVM agent that connects IDE HotSwap (JDWP / JBR DCEVM {@code RedefineClasses}) to
 * CompixelUI's Compose {@code SceneBridge}. Never packaged into release or development mod archives.
 *
 * <p>Communication crosses isolated mod classloaders solely through a pure String system property ({@value
 * #GENERATION_PROPERTY}), avoiding any classloader coupling or non-String property entries.
 *
 * <p>Also bridges a known IntelliJ IDEA Kotlin Coroutines Debugger incompatibility on modular mod loaders (such as
 * NeoForge's {@code MC-BOOTSTRAP} layer): IDEA's debug agent rewrites {@code DebugProbesKt} inside named module
 * {@code kotlin.stdlib} to call {@code kotlinx.coroutines.debug.internal.DebugProbesImpl} without adding the JPMS
 * read edge to {@code kotlinx.coroutines.core}, which otherwise crashes with {@code IllegalAccessError} as soon as
 * any coroutine launches.
 */
public final class HotSwapAgent {
    public static final String GENERATION_PROPERTY = "compixel.hotswap.generation";
    private static final String DEBUG_PROBES_CLASS = "kotlin/coroutines/jvm/internal/DebugProbesKt";
    private static final String COROUTINES_MODULE_NAME = "kotlinx.coroutines.core";
    private static final String COROUTINES_DEBUG_PACKAGE = "kotlinx.coroutines.debug.internal";
    private static final long DEBOUNCE_MILLIS = 60L;

    private static final AtomicLong GENERATION = new AtomicLong(0L);
    private static final Object LOCK = new Object();
    private static final Set<String> PENDING_CLASSES = new LinkedHashSet<>();
    private static ScheduledFuture<?> pendingFlush;
    private static final ScheduledExecutorService SCHEDULER = Executors.newSingleThreadScheduledExecutor(runnable -> {
        Thread thread = new Thread(runnable, "compixel-hotswap-notifier");
        thread.setDaemon(true);
        return thread;
    });

    private HotSwapAgent() {}

    public static void premain(String args, Instrumentation instrumentation) {
        System.setProperty(GENERATION_PROPERTY, "0");
        instrumentation.addTransformer(
                new ClassFileTransformer() {
                    @Override
                    public byte[] transform(
                            Module module,
                            ClassLoader loader,
                            String className,
                            Class<?> classBeingRedefined,
                            ProtectionDomain protectionDomain,
                            byte[] classfileBuffer) {
                        if (DEBUG_PROBES_CLASS.equals(className) && module != null && module.isNamed()) {
                            allowCoroutineDebugProbes(instrumentation, module, loader);
                        }
                        if (classBeingRedefined != null) {
                            String name = className != null
                                    ? className
                                    : classBeingRedefined.getName().replace('.', '/');
                            if (!isIgnoredRuntimeClass(name)) {
                                onClassRedefined(name);
                            }
                        }
                        return null;
                    }
                },
                true);
        System.out.println(
                "[CompixelUI HotReload] JVM HotSwap agent attached (use IDE Debug + Reload Changed Classes).");
    }

    private static void allowCoroutineDebugProbes(
            Instrumentation instrumentation, Module kotlinStdlib, ClassLoader loader) {
        try {
            if (!instrumentation.isModifiableModule(kotlinStdlib)) {
                return;
            }
            ModuleLayer layer = kotlinStdlib.getLayer();
            Optional<Module> coroutines = layer != null ? layer.findModule(COROUTINES_MODULE_NAME) : Optional.empty();
            if (coroutines.isPresent()) {
                Module target = coroutines.get();
                if (!kotlinStdlib.canRead(target)) {
                    instrumentation.redefineModule(
                            kotlinStdlib, Set.of(target), Map.of(), Map.of(), Set.of(), Map.of());
                }
                if (!target.isExported(COROUTINES_DEBUG_PACKAGE, kotlinStdlib)
                        && instrumentation.isModifiableModule(target)) {
                    instrumentation.redefineModule(
                            target,
                            Set.of(),
                            Map.of(COROUTINES_DEBUG_PACKAGE, Set.of(kotlinStdlib)),
                            Map.of(),
                            Set.of(),
                            Map.of());
                }
                return;
            }
            if (loader != null && loader.getResource("DebugProbesKt.bin") != null) {
                Module unnamed = loader.getUnnamedModule();
                if (unnamed != null && !kotlinStdlib.canRead(unnamed)) {
                    instrumentation.redefineModule(
                            kotlinStdlib, Set.of(unnamed), Map.of(), Map.of(), Set.of(), Map.of());
                }
            }
        } catch (Throwable failure) {
            System.err.println(
                    "[CompixelUI HotReload] Failed to add JPMS read edge for coroutine debug probes: " + failure);
        }
    }

    private static boolean isIgnoredRuntimeClass(String internalName) {
        return internalName.startsWith("java/")
                || internalName.startsWith("javax/")
                || internalName.startsWith("jdk/")
                || internalName.startsWith("sun/")
                || internalName.startsWith("com/sun/")
                || internalName.startsWith("org/lwjgl/")
                || internalName.startsWith("org/jetbrains/skia/")
                || internalName.startsWith("org/jetbrains/skiko/");
    }

    private static void onClassRedefined(String internalName) {
        String readable = internalName.replace('/', '.');
        synchronized (LOCK) {
            PENDING_CLASSES.add(readable);
            if (pendingFlush != null) {
                pendingFlush.cancel(false);
            }
            pendingFlush = SCHEDULER.schedule(HotSwapAgent::flush, DEBOUNCE_MILLIS, TimeUnit.MILLISECONDS);
        }
    }

    private static void flush() {
        int count;
        String summary;
        synchronized (LOCK) {
            count = PENDING_CLASSES.size();
            if (count == 0) {
                return;
            }
            StringBuilder builder = new StringBuilder();
            int shown = 0;
            for (String name : PENDING_CLASSES) {
                if (shown == 3) {
                    builder.append(", +").append(count - shown).append(" more");
                    break;
                }
                if (shown > 0) {
                    builder.append(", ");
                }
                int dot = name.lastIndexOf('.');
                builder.append(dot >= 0 ? name.substring(dot + 1) : name);
                shown++;
            }
            summary = builder.toString();
            PENDING_CLASSES.clear();
            pendingFlush = null;
        }
        long next = GENERATION.incrementAndGet();
        System.setProperty(GENERATION_PROPERTY, Long.toString(next));
        System.out.println("[CompixelUI HotReload] Reload #" + next + " (" + count + " class" + (count == 1 ? "" : "es")
                + ": " + summary + ")");
    }
}
