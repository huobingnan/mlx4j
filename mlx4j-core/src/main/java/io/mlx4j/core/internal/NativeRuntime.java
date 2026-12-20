package io.mlx4j.core.internal;

import io.mlx4j.core.MlxLoadException;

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
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Process-wide owner of the loaded native library, FFM symbols, and MLX error
 * callback. Loading is lazy because Java callers may only invoke the API with
 * their chosen native directory already present in the environment.
 */
@SuppressWarnings("restricted")
public final class NativeRuntime {
    private static final Linker LINKER = Linker.nativeLinker();
    private static final MemorySegment ERROR_STUB = createErrorStub();
    private static final Object INIT_LOCK = new Object();

    private static volatile NativeSymbols symbols;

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

    private static NativeSymbols initialize() {
        if (ValueLayout.ADDRESS.byteSize() != 8) {
            throw new MlxLoadException("mlx4j requires a 64-bit Java runtime");
        }
        requireSupportedPlatform();
        Path libraryDirectory = resolveLibraryDirectory();
        Path mlxc = libraryDirectory.resolve("libmlxc.dylib");
        requireFile(libraryDirectory, "libmlx.dylib");
        requireFile(libraryDirectory, "mlx.metallib");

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

    private static Path resolveLibraryDirectory() {
        String property = trimToNull(System.getProperty("mlx4j.native.dir"));
        if (property != null) {
            return requireDirectory(property, "system property mlx4j.native.dir");
        }
        String environment = trimToNull(System.getenv("MLX4J_NATIVE_DIR"));
        if (environment != null) {
            return requireDirectory(environment, "environment variable MLX4J_NATIVE_DIR");
        }

        String libraryPath = System.getProperty("java.library.path", "");
        List<Path> lookedAt = new ArrayList<>();
        for (String entry : libraryPath.split(java.io.File.pathSeparator)) {
            if (entry.isBlank()) {
                continue;
            }
            Path candidate = libraryDirectoryFor(entry);
            if (candidate != null) {
                return candidate;
            }
            lookedAt.add(Path.of(entry));
        }
        throw new MlxLoadException("Cannot find libmlxc.dylib. Set -Dmlx4j.native.dir=/path/to/native/prefix "
                + "or MLX4J_NATIVE_DIR. The directory must contain libmlxc.dylib, libmlx.dylib, and "
                + "mlx.metallib. Checked java.library.path entries: " + lookedAt);
    }

    private static Path requireDirectory(String raw, String source) {
        Path candidate = libraryDirectoryFor(raw);
        if (candidate == null) {
            throw new MlxLoadException("Invalid " + source + "=" + raw
                    + ". Expected libmlxc.dylib in that directory or directly in its lib/ child.");
        }
        return candidate;
    }

    private static Path libraryDirectoryFor(String raw) {
        Path path = Path.of(raw).toAbsolutePath().normalize();
        if (Files.isRegularFile(path)) {
            path = path.getParent();
        }
        if (path == null) {
            return null;
        }
        Set<Path> candidates = new LinkedHashSet<>();
        candidates.add(path);
        candidates.add(path.resolve("lib"));
        for (Path candidate : candidates) {
            if (Files.isRegularFile(candidate.resolve("libmlxc.dylib"))) {
                return candidate;
            }
        }
        return null;
    }

    private static void requireFile(Path directory, String filename) {
        if (!Files.isRegularFile(directory.resolve(filename))) {
            throw new MlxLoadException("Native runtime is incomplete: " + directory.resolve(filename)
                    + " is missing. Build the pinned fixture with tools/build-native.sh.");
        }
    }

    private static String trimToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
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
