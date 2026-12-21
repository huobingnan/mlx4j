package stone.mlx4j.core.internal;

import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;
import java.lang.invoke.MethodHandle;

/**
 * Downcalls for the documented MLX memory statistics and limits.
 *
 * <p>None of these functions takes or returns an MLX handle, so no
 * {@link NativeHandle} is involved. They still mutate or read process-wide
 * allocator state, so every call runs under the same reentrant lifecycle
 * guard as the handle-based operations and reports failures through
 * {@link NativeErrors}.</p>
 */
public final class NativeMemoryOps {
    private NativeMemoryOps() {
    }

    public static long activeMemory() {
        return read(NativeRuntime.symbols().GET_ACTIVE_MEMORY, "mlx_get_active_memory");
    }

    public static long cacheMemory() {
        return read(NativeRuntime.symbols().GET_CACHE_MEMORY, "mlx_get_cache_memory");
    }

    public static long memoryLimit() {
        return read(NativeRuntime.symbols().GET_MEMORY_LIMIT, "mlx_get_memory_limit");
    }

    public static long peakMemory() {
        return read(NativeRuntime.symbols().GET_PEAK_MEMORY, "mlx_get_peak_memory");
    }

    public static void clearCache() {
        statusOnly(NativeRuntime.symbols().CLEAR_CACHE, "mlx_clear_cache");
    }

    public static void resetPeakMemory() {
        statusOnly(NativeRuntime.symbols().RESET_PEAK_MEMORY, "mlx_reset_peak_memory");
    }

    public static long setCacheLimit(long limit) {
        return write(NativeRuntime.symbols().SET_CACHE_LIMIT, limit, "mlx_set_cache_limit");
    }

    public static long setMemoryLimit(long limit) {
        return write(NativeRuntime.symbols().SET_MEMORY_LIMIT, limit, "mlx_set_memory_limit");
    }

    public static long setWiredLimit(long limit) {
        return write(NativeRuntime.symbols().SET_WIRED_LIMIT, limit, "mlx_set_wired_limit");
    }

    private static long read(MethodHandle function, String operation) {
        return NativeHandle.callLocked(() -> {
            try (Arena temporary = Arena.ofConfined()) {
                MemorySegment out = temporary.allocate(ValueLayout.JAVA_LONG);
                NativeErrors.clear();
                int status = (int) NativeSymbols.invoke(function, out);
                NativeErrors.checkStatus(operation, status);
                return out.get(ValueLayout.JAVA_LONG, 0);
            }
        });
    }

    private static long write(MethodHandle function, long limit, String operation) {
        return NativeHandle.callLocked(() -> {
            try (Arena temporary = Arena.ofConfined()) {
                MemorySegment out = temporary.allocate(ValueLayout.JAVA_LONG);
                NativeErrors.clear();
                int status = (int) NativeSymbols.invoke(function, out, limit);
                NativeErrors.checkStatus(operation, status);
                return out.get(ValueLayout.JAVA_LONG, 0);
            }
        });
    }

    private static void statusOnly(MethodHandle function, String operation) {
        NativeHandle.callLocked(() -> {
            NativeErrors.clear();
            int status = (int) NativeSymbols.invoke(function);
            NativeErrors.checkStatus(operation, status);
            return null;
        });
    }
}
