package stone.mlx4j.core;

import stone.mlx4j.core.internal.NativeRuntime;
import stone.mlx4j.core.internal.NativeVersion;

import java.nio.file.Path;

/**
 * Runtime entry points for mlx4j-core.
 *
 * <p>The API contract is the <a
 * href="https://ml-explore.github.io/mlx-c/build/html/index.html">MLX C 0.4.1
 * documentation</a>. The native fixture is pinned to mlx-c v0.4.1 and MLX
 * v0.30.1.</p>
 *
 * <p>The native runtime is not shipped inside the jar. The binding looks for
 * it in this order:</p>
 *
 * <ol>
 *   <li>the system library path: {@code java.library.path} followed by the
 *       conventional install prefixes of the platform;</li>
 *   <li>the system property {@code mlx4j.native.dir};</li>
 *   <li>the environment variable {@code MLX4J_NATIVE_DIR};</li>
 *   <li>a download from the repository configured with
 *       {@code mlx4j.native.repo} or {@code MLX4J_NATIVE_REPO}, verified
 *       against the SHA-256 digest of the published artifact;</li>
 *   <li>an actionable failure that lists every step that was tried.</li>
 * </ol>
 *
 * <p>Each directory must contain {@code libmlxc.dylib}, {@code libmlx.dylib},
 * and {@code mlx.metallib}.</p>
 */
public final class Mlx {
    private Mlx() {
    }

    /**
     * Loads and initializes the native library eagerly.
     *
     * <p>Calls into the rest of the API initialize it lazily as needed.</p>
     *
     * @throws MlxLoadException if the native runtime is missing, incompatible,
     *                           or cannot be bound
     */
    public static void initialize() {
        NativeRuntime.ensureInitialized();
    }

    /**
     * Returns the version reported by the loaded MLX library.
     *
     * <p>This diagnostic call uses {@code mlx_version} from the pinned public
     * {@code version.h}; the published 0.4.1 pages do not have a separate
     * version-function page.</p>
     *
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/index.html">MLX C 0.4.1 documentation</a>
     * @return the loaded MLX version string
     */
    public static String runtimeVersion() {
        return NativeVersion.runtimeVersion();
    }

    /**
     * Returns the directory from which the native runtime was loaded.
     *
     * <p>For an explicit {@code -Dmlx4j.native.dir} or {@code MLX4J_NATIVE_DIR}
     * it is the resolved directory that contains the three native files
     * (possibly the {@code lib} child of an install prefix). For a downloaded
     * runtime it is the artifact directory inside the local download cache.</p>
     *
     * @return the absolute native library directory
     */
    public static Path nativeLibraryDirectory() {
        return NativeRuntime.nativeLibraryDirectory();
    }

    /**
     * Returns the step of the resolution chain that produced the loaded
     * native runtime.
     *
     * <p>One of the system library path, the {@code mlx4j.native.dir} system
     * property, the {@code MLX4J_NATIVE_DIR} environment variable, or a
     * downloaded artifact.</p>
     *
     * @return a human readable description of the resolution step
     */
    public static String nativeLibrarySource() {
        return NativeRuntime.nativeLibrarySource();
    }
}
