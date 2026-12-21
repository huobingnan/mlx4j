package stone.mlx4j.core;

import stone.mlx4j.core.internal.NativeMemoryOps;

/**
 * Process-wide MLX memory statistics and limits.
 *
 * <p>The C API contract is the {@code memory.h} group of the <a
 * href="https://ml-explore.github.io/mlx-c/build/html/index.html">MLX C 0.4.1
 * documentation</a>. All values are byte counts.</p>
 *
 * <p><strong>These functions read and change process-global allocator
 * state.</strong> They affect every MLX user in the same JVM, not just the
 * caller, and this class owns no handle: nothing needs to be closed. Every
 * setter returns the previous value so a caller can restore the state it
 * changed, which is the recommended pattern:</p>
 *
 * <pre>{@code
 * long previous = MlxMemory.setMemoryLimit(newLimit);
 * try {
 *     // ... work under the temporary limit ...
 * } finally {
 *     MlxMemory.setMemoryLimit(previous);
 * }
 * }</pre>
 *
 * <p>The first call initializes the native runtime, exactly like the rest of
 * the API. A failing native call throws {@link MlxNativeException}; a negative
 * limit is rejected with {@link IllegalArgumentException} before any native
 * call is made.</p>
 */
public final class MlxMemory {
    private MlxMemory() {
    }

    /**
     * Returns the bytes currently used by live MLX buffers with
     * {@code mlx_get_active_memory}.
     *
     * <p>This does not include buffers sitting in the allocator cache, so it
     * can be lower than the memory the system reports for the process.</p>
     *
     * @return the active memory in bytes
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/index.html">MLX C 0.4.1 documentation</a>
     */
    public static long activeMemory() {
        return NativeMemoryOps.activeMemory();
    }

    /**
     * Returns the bytes held in MLX's allocator cache with
     * {@code mlx_get_cache_memory}.
     *
     * <p>The cache contains memory that is no longer used but has not been
     * returned to the system allocator. {@link #clearCache()} releases it.</p>
     *
     * @return the cached memory in bytes
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/index.html">MLX C 0.4.1 documentation</a>
     */
    public static long cacheMemory() {
        return NativeMemoryOps.cacheMemory();
    }

    /**
     * Returns the highest active memory recorded since process start or since
     * the last {@link #resetPeakMemory()} with {@code mlx_get_peak_memory}.
     *
     * @return the peak active memory in bytes
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/index.html">MLX C 0.4.1 documentation</a>
     */
    public static long peakMemory() {
        return NativeMemoryOps.peakMemory();
    }

    /**
     * Returns the current memory limit with {@code mlx_get_memory_limit}.
     *
     * <p>The limit is a guideline for the maximum memory used while evaluating
     * a graph; with Metal available it defaults to 1.5 times the maximum
     * recommended working set size of the device.</p>
     *
     * @return the memory limit in bytes
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/index.html">MLX C 0.4.1 documentation</a>
     */
    public static long memoryLimit() {
        return NativeMemoryOps.memoryLimit();
    }

    /**
     * Releases MLX's allocator cache with {@code mlx_clear_cache}.
     *
     * <p>This changes process-global state: cached buffers of every MLX user in
     * this JVM are returned to the system allocator.</p>
     *
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/index.html">MLX C 0.4.1 documentation</a>
     */
    public static void clearCache() {
        NativeMemoryOps.clearCache();
    }

    /**
     * Resets the recorded peak memory to zero with
     * {@code mlx_reset_peak_memory}.
     *
     * <p>This changes process-global state. The next allocation starts a new
     * peak for {@link #peakMemory()}.</p>
     *
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/index.html">MLX C 0.4.1 documentation</a>
     */
    public static void resetPeakMemory() {
        NativeMemoryOps.resetPeakMemory();
    }

    /**
     * Sets the cache limit with {@code mlx_set_cache_limit} and returns the
     * previous limit.
     *
     * <p>A limit of {@code 0} disables the cache. Memory above the limit is
     * reclaimed from the cache on the next allocation. This changes
     * process-global state; restore the returned value when the temporary
     * limit is no longer needed.</p>
     *
     * @param limitBytes the new cache limit in bytes
     * @return the previous cache limit in bytes
     * @throws IllegalArgumentException if {@code limitBytes} is negative
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/index.html">MLX C 0.4.1 documentation</a>
     */
    public static long setCacheLimit(long limitBytes) {
        requireNonNegative(limitBytes, "cache limit");
        return NativeMemoryOps.setCacheLimit(limitBytes);
    }

    /**
     * Sets the memory limit with {@code mlx_set_memory_limit} and returns the
     * previous limit.
     *
     * <p>The limit is a guideline for graph evaluation: exceeding it while no
     * more RAM (including swap) is available makes allocations fail. This
     * changes process-global state; restore the returned value when the
     * temporary limit is no longer needed.</p>
     *
     * @param limitBytes the new memory limit in bytes
     * @return the previous memory limit in bytes
     * @throws IllegalArgumentException if {@code limitBytes} is negative
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/index.html">MLX C 0.4.1 documentation</a>
     */
    public static long setMemoryLimit(long limitBytes) {
        requireNonNegative(limitBytes, "memory limit");
        return NativeMemoryOps.setMemoryLimit(limitBytes);
    }

    /**
     * Sets the wired memory limit with {@code mlx_set_wired_limit} and returns
     * the previous limit.
     *
     * <p>The wired limit is the total number of bytes kept resident. It is only
     * useful with the Metal backend on macOS 15.0 or later, defaults to
     * {@code 0}, and a limit larger than the system wired limit is an error.
     * This changes process-global state; restore the returned value when the
     * temporary limit is no longer needed.</p>
     *
     * @param limitBytes the new wired limit in bytes
     * @return the previous wired limit in bytes
     * @throws IllegalArgumentException if {@code limitBytes} is negative
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/index.html">MLX C 0.4.1 documentation</a>
     */
    public static long setWiredLimit(long limitBytes) {
        requireNonNegative(limitBytes, "wired limit");
        return NativeMemoryOps.setWiredLimit(limitBytes);
    }

    private static void requireNonNegative(long limitBytes, String name) {
        if (limitBytes < 0) {
            throw new IllegalArgumentException(name + " must be non-negative: " + limitBytes);
        }
    }
}
