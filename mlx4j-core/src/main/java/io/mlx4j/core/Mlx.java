package io.mlx4j.core;

import io.mlx4j.core.internal.NativeRuntime;
import io.mlx4j.core.internal.NativeVersion;

/**
 * Runtime entry points for mlx4j-core.
 *
 * <p>The API contract is the <a
 * href="https://ml-explore.github.io/mlx-c/build/html/index.html">MLX C 0.4.1
 * documentation</a>. The native fixture is pinned to mlx-c v0.4.1 and MLX
 * v0.30.1.</p>
 *
 * <p>The binding searches for its native library in this order:
 * {@code -Dmlx4j.native.dir}, {@code MLX4J_NATIVE_DIR}, then
 * {@code java.library.path}. The directory (or its {@code lib} child) must
 * contain {@code libmlxc.dylib}, {@code libmlx.dylib}, and
 * {@code mlx.metallib}.</p>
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
}
