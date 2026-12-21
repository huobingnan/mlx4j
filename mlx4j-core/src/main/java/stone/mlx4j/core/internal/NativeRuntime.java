package stone.mlx4j.core.internal;

import stone.mlx4j.core.MlxLoadException;

import java.lang.foreign.Arena;
import java.lang.foreign.FunctionDescriptor;
import java.lang.foreign.Linker;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.SymbolLookup;
import java.lang.foreign.ValueLayout;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

/**
 * Process-wide owner of the loaded native library, FFM symbols, and MLX error
 * callback. Loading, including resolving and dlopen of the native runtime, is
 * lazy so that nothing native happens until the API is first used.
 */
@SuppressWarnings("restricted")
public final class NativeRuntime {
    private static final Linker LINKER = Linker.nativeLinker();
    private static final MemorySegment ERROR_STUB = createErrorStub();
    private static final Object INIT_LOCK = new Object();

    private static volatile NativeSymbols symbols;
    private static volatile Path nativeDirectory;
    private static volatile NativeLibrarySource nativeSource;

    private NativeRuntime() {
    }

    public static void ensureInitialized() {
        symbols();
    }

    static NativeSymbols symbols() {
        NativeSymbols current = symbols;
        if (current != null) {
            return current;
        }
        synchronized (INIT_LOCK) {
            current = symbols;
            if (current == null) {
                current = initialize();
                symbols = current;
            }
            return current;
        }
    }

    public static Path nativeLibraryDirectory() {
        symbols();
        return nativeDirectory;
    }

    /**
     * Returns the resolution step that produced the loaded native runtime.
     */
    public static String nativeLibrarySource() {
        symbols();
        return nativeSource.description();
    }

    private static NativeSymbols initialize() {
        if (ValueLayout.ADDRESS.byteSize() != 8) {
            throw new MlxLoadException("mlx4j requires a 64-bit Java runtime");
        }
        requireSupportedPlatform();
        NativeLibraryLocation location = NativeLibraryLoader.resolve();
        Path libraryDirectory = location.directory();
        Path mlxc = libraryDirectory.resolve(NativePlatform.bindingLibraryFileName());
        for (String filename : NativePlatform.requiredFileNames()) {
            requireFile(libraryDirectory, filename);
        }

        SymbolLookup lookup;
        try {
            lookup = SymbolLookup.libraryLookup(mlxc, Arena.global());
        } catch (RuntimeException exception) {
            throw new MlxLoadException(
                    "Could not load " + mlxc + ". Check the native directory and architecture."
                            + " MLX_C reported: " + exception.getMessage(), exception);
        }

        NativeSymbols loaded = new NativeSymbols(lookup);
        // Installing this callback before any operation is mandatory: the
        // default MLX handler prints the message and calls exit().
        loaded.setErrorHandler(ERROR_STUB);
        nativeDirectory = libraryDirectory;
        nativeSource = location.source();
        return loaded;
    }

    private static void requireSupportedPlatform() {
        String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        String arch = System.getProperty("os.arch", "").toLowerCase(Locale.ROOT);
        if (!os.contains("mac") || !(arch.equals("aarch64") || arch.equals("arm64"))) {
            throw new MlxLoadException(
                    "This mlx4j build supports macOS arm64 only; detected os=" + os + ", arch=" + arch);
        }
    }

    private static void requireFile(Path directory, String filename) {
        if (!Files.isRegularFile(directory.resolve(filename))) {
            throw new MlxLoadException("Native runtime is incomplete: " + directory.resolve(filename)
                    + " is missing. Build the pinned fixture with tools/build-native.sh.");
        }
    }

    private static MemorySegment createErrorStub() {
        try {
            MethodHandle target = MethodHandles.lookup().findStatic(
                    NativeErrors.class,
                    "handleNativeError",
                    MethodType.methodType(void.class, MemorySegment.class, MemorySegment.class));
            return LINKER.upcallStub(
                    target,
                    FunctionDescriptor.ofVoid(ValueLayout.ADDRESS, ValueLayout.ADDRESS),
                    Arena.global());
        } catch (NoSuchMethodException | IllegalAccessException exception) {
            throw new ExceptionInInitializerError(exception);
        }
    }
}
