package stone.mlx4j.core.internal;

import stone.mlx4j.core.MlxLoadException;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Resolves the directory that holds the native MLX runtime.
 *
 * <p>The lookup follows the order that the mature native bindings of the Java
 * ecosystem use:</p>
 *
 * <ol>
 *   <li>the <strong>system library path</strong>: {@code java.library.path}
 *       followed by the conventional install prefixes of the platform, so a
 *       runtime installed with a package manager is used without any
 *       configuration;</li>
 *   <li>the <strong>JVM parameter</strong> {@code -Dmlx4j.native.dir=...};</li>
 *   <li>the <strong>environment variable</strong> {@code MLX4J_NATIVE_DIR};</li>
 *   <li>a <strong>download</strong> from the configured artifact repository,
 *       verified against the SHA-256 digest of the published artifact;</li>
 *   <li>a <strong>failure</strong> that lists every step that was tried.</li>
 * </ol>
 *
 * <p>A directory that is named explicitly, by the system property or by the
 * environment variable, is never silently ignored: when it does not hold a
 * complete runtime the loader fails with the exact list of missing files. This
 * keeps a typo from turning into a confusing "library not found" much later.</p>
 *
 * <p>The native runtime is not shipped inside the jar. The jar only carries
 * the tiny artifact catalog that pins the published download.</p>
 */
final class NativeLibraryLoader {
    /** The system property that names the native runtime directory. */
    static final String NATIVE_DIR_PROPERTY = "mlx4j.native.dir";

    /** The environment variable that names the native runtime directory. */
    static final String NATIVE_DIR_ENVIRONMENT = "MLX4J_NATIVE_DIR";

    private NativeLibraryLoader() {
    }

    /**
     * Resolves the native runtime directory.
     *
     * @return the resolved directory and the step that produced it
     * @throws MlxLoadException if no runtime can be found, downloaded, or loaded
     */
    static NativeLibraryLocation resolve() {
        List<String> attempts = new ArrayList<>();

        NativeLibraryLocation systemPath = findInSystemLibraryPath();
        if (systemPath != null) {
            return systemPath;
        }
        attempts.add("the system library path (" + describeSystemLibraryPath() + ")");

        String property = trimToNull(System.getProperty(NATIVE_DIR_PROPERTY));
        if (property != null) {
            return requireDirectory(property, NativeLibrarySource.SYSTEM_PROPERTY);
        }
        attempts.add("the system property " + NATIVE_DIR_PROPERTY + " (not set)");

        String environment = trimToNull(System.getenv(NATIVE_DIR_ENVIRONMENT));
        if (environment != null) {
            return requireDirectory(environment, NativeLibrarySource.ENVIRONMENT);
        }
        attempts.add("the environment variable " + NATIVE_DIR_ENVIRONMENT + " (not set)");

        attempts.add("the artifact repository ("
                + NativeArtifactDownloader.describeRepository() + ")");
        try {
            return NativeArtifactDownloader.download();
        } catch (MlxLoadException exception) {
            throw new MlxLoadException(failureMessage(attempts, exception.getMessage()), exception);
        }
    }

    /**
     * Searches the system library path for a complete native runtime.
     *
     * @return the location, or {@code null} when the system path has none
     */
    private static NativeLibraryLocation findInSystemLibraryPath() {
        for (Path candidate : systemLibraryPathCandidates()) {
            Path directory = completeRuntimeDirectory(candidate);
            if (directory != null) {
                return new NativeLibraryLocation(directory, NativeLibrarySource.SYSTEM_PATH);
            }
        }
        return null;
    }

    private static Set<Path> systemLibraryPathCandidates() {
        Set<Path> candidates = new LinkedHashSet<>();
        String libraryPath = System.getProperty("java.library.path", "");
        for (String entry : libraryPath.split(File.pathSeparator)) {
            if (!entry.isBlank()) {
                candidates.add(Path.of(entry.trim()));
            }
        }
        for (String entry : NativePlatform.defaultLibraryDirectories()) {
            candidates.add(Path.of(entry));
        }
        return candidates;
    }

    private static String describeSystemLibraryPath() {
        return String.join(File.pathSeparator, systemLibraryPathCandidates().stream()
                .map(Path::toString)
                .toList());
    }

    /**
     * Resolves a directory that was named explicitly.
     *
     * <p>Unlike the system path search this never falls through: an invalid
     * explicit location is a configuration error and is reported as such.</p>
     */
    private static NativeLibraryLocation requireDirectory(String raw, NativeLibrarySource source) {
        Path base = Path.of(raw).toAbsolutePath().normalize();
        for (Path candidate : directoryCandidates(base)) {
            if (hasCompleteRuntime(candidate)) {
                return new NativeLibraryLocation(candidate, source);
            }
        }
        throw new MlxLoadException("Invalid " + source.description() + "=" + raw
                + ". Expected " + String.join(", ", NativePlatform.requiredFileNames())
                + " in that directory or directly in its lib/ child."
                + describeMissingFiles(base));
    }

    /**
     * Returns the candidate directories of a path: the path itself and its
     * {@code lib} child, so that an install prefix and the directory that
     * holds the libraries are both accepted.
     */
    private static List<Path> directoryCandidates(Path raw) {
        Path path = raw.toAbsolutePath().normalize();
        if (Files.isRegularFile(path)) {
            Path parent = path.getParent();
            if (parent == null) {
                return List.of();
            }
            path = parent;
        }
        return List.of(path, path.resolve("lib"));
    }

    /**
     * Returns the candidate directory that holds a complete runtime.
     */
    static Path completeRuntimeDirectory(Path raw) {
        for (Path candidate : directoryCandidates(raw)) {
            if (hasCompleteRuntime(candidate)) {
                return candidate;
            }
        }
        return null;
    }

    static boolean hasCompleteRuntime(Path directory) {
        for (String name : NativePlatform.requiredFileNames()) {
            if (!Files.isRegularFile(directory.resolve(name))) {
                return false;
            }
        }
        return true;
    }

    private static String describeMissingFiles(Path base) {
        List<String> missing = new ArrayList<>();
        for (Path candidate : directoryCandidates(base)) {
            for (String name : NativePlatform.requiredFileNames()) {
                if (!Files.isRegularFile(candidate.resolve(name))) {
                    missing.add(candidate.resolve(name).toString());
                }
            }
        }
        if (missing.isEmpty()) {
            return "";
        }
        return " Missing: " + String.join(", ", missing);
    }

    private static String failureMessage(List<String> attempts, String reason) {
        return "Could not find the MLX native runtime. Looked in "
                + String.join("; ", attempts) + ". Reason: " + reason;
    }

    private static String trimToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
