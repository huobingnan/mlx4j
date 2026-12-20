package stone.mlx4j.core.internal;

import stone.mlx4j.core.MlxLoadException;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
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
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Stream;
import java.util.zip.GZIPInputStream;

/**
 * Process-wide owner of the loaded native library, FFM symbols, and MLX error
 * callback. Loading, including bundled-resource extraction and dlopen, is
 * lazy so that nothing native happens until the API is first used.
 */
@SuppressWarnings("restricted")
public final class NativeRuntime {
    private static final String BUNDLED_NATIVE_ROOT =
            "/stone/mlx4j/core/native/mlx-c-0.4.1/macos-aarch64/";
    private static final List<String> NATIVE_FILES =
            List.of("libmlxc.dylib", "libmlx.dylib", "mlx.metallib.gz");

    private static final Linker LINKER = Linker.nativeLinker();
    private static final MemorySegment ERROR_STUB = createErrorStub();
    private static final Object INIT_LOCK = new Object();

    private static volatile NativeSymbols symbols;
    private static volatile Path nativeDirectory;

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

    private static NativeSymbols initialize() {
        if (ValueLayout.ADDRESS.byteSize() != 8) {
            throw new MlxLoadException("mlx4j requires a 64-bit Java runtime");
        }
        requireSupportedPlatform();
        Path libraryDirectory = resolveLibraryDirectory();
        if (libraryDirectory == null) {
            libraryDirectory = extractBundledRuntime();
        }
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
        nativeDirectory = libraryDirectory;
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
        for (String entry : libraryPath.split(java.io.File.pathSeparator)) {
            if (entry.isBlank()) {
                continue;
            }
            Path candidate = libraryDirectoryFor(entry);
            if (candidate != null) {
                return candidate;
            }
        }
        return null;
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

    private static Path extractBundledRuntime() {
        Path directory;
        try {
            directory = Files.createTempDirectory(
                    "mlx4j-native-", PosixFilePermissions.asFileAttribute(
                            PosixFilePermissions.fromString("rwx------")));
        } catch (IOException | UnsupportedOperationException exception) {
            throw new MlxLoadException(
                    "Could not create a temporary directory for the bundled MLX runtime", exception);
        }

        boolean complete = false;
        try {
            for (String filename : NATIVE_FILES) {
                extractResource(filename, directory);
            }
            Runtime.getRuntime().addShutdownHook(
                    new Thread(() -> deleteRecursively(directory), "mlx4j-native-cleanup"));
            complete = true;
            return directory;
        } catch (IOException exception) {
            throw new MlxLoadException(
                    "Could not extract the bundled MLX runtime into " + directory, exception);
        } finally {
            if (!complete) {
                deleteRecursively(directory);
            }
        }
    }

    private static void extractResource(String filename, Path directory) throws IOException {
        String resourceName = BUNDLED_NATIVE_ROOT + filename;
        InputStream input = NativeRuntime.class.getResourceAsStream(resourceName);
        if (input == null) {
            throw new MlxLoadException("Bundled MLX native resource is missing: " + resourceName
                    + ". Use -Dmlx4j.native.dir=/path/to/native/prefix or MLX4J_NATIVE_DIR to "
                    + "provide the runtime explicitly, or rebuild the native resource bundle "
                    + "with tools/build-native.sh.");
        }
        Path target = directory.resolve(filename.endsWith(".gz")
                ? filename.substring(0, filename.length() - 3)
                : filename);
        try (input;
             OutputStream output = Files.newOutputStream(
                     target, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE)) {
            if (filename.endsWith(".gz")) {
                try (GZIPInputStream compressed = new GZIPInputStream(input)) {
                    compressed.transferTo(output);
                }
            } else {
                input.transferTo(output);
            }
        }
        if (Files.size(target) == 0) {
            throw new MlxLoadException("Bundled MLX native resource is empty: " + resourceName);
        }
        try {
            Files.setPosixFilePermissions(target, PosixFilePermissions.fromString("rwx------"));
        } catch (UnsupportedOperationException ignored) {
            // Loading a shared library does not require the executable bit;
            // platform support is validated separately in requireSupportedPlatform.
        }
    }

    private static void deleteRecursively(Path directory) {
        try (Stream<Path> paths = Files.walk(directory)) {
            paths.sorted(Comparator.reverseOrder()).forEach(path -> {
                try {
                    Files.deleteIfExists(path);
                } catch (IOException ignored) {
                    // Best-effort shutdown cleanup. A leftover temp file is
                    // preferable to aborting shutdown.
                }
            });
        } catch (IOException ignored) {
            // Best-effort cleanup.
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
