package stone.mlx4j.core;

import stone.mlx4j.core.internal.NativeHandle;
import stone.mlx4j.core.internal.NativeMapOps;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * An owning wrapper for MLX's string-to-array map.
 *
 * <p>Inserting an array copies its MLX value into the map, so the map and the
 * source {@link MlxArray} have independent lifetimes. Arrays returned by
 * {@link #find(String)} and {@link #entries()} are new owning copies owned by
 * the caller.</p>
 */
public final class MlxStringArrayMap implements AutoCloseable {
    private final NativeHandle handle;

    private MlxStringArrayMap(NativeHandle handle) {
        this.handle = handle;
    }

    /**
     * Creates an empty map with {@code mlx_map_string_to_array_new}.
     *
     * @return a new empty map
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/map.html">MLX C 0.4.1: Map</a>
     */
    public static MlxStringArrayMap empty() {
        return new MlxStringArrayMap(NativeMapOps.newArrayMapHandle());
    }

    /**
     * Inserts or replaces the array at {@code key} with
     * {@code mlx_map_string_to_array_insert}.
     */
    public void put(String key, MlxArray array) {
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(array, "array");
        handle.use(cell -> {
            NativeMapOps.insertArray(cell, key, array.handle());
            return null;
        });
    }

    /**
     * Returns an owning copy of the array at {@code key}, or an empty optional
     * when the key is absent.
     */
    public Optional<MlxArray> find(String key) {
        Objects.requireNonNull(key, "key");
        return handle.use(cell -> {
            NativeHandle value = NativeMapOps.findArray(cell, key);
            return value == null ? Optional.<MlxArray>empty() : Optional.of(MlxArray.wrap(value));
        });
    }

    /**
     * Replaces this map's contents with a copy of the other map using
     * {@code mlx_map_string_to_array_set}.
     */
    public void copyFrom(MlxStringArrayMap other) {
        Objects.requireNonNull(other, "other");
        NativeHandle.callLocked(() -> handle.use(destination -> other.handle.use(source -> {
            NativeMapOps.setArrayMap(destination, source);
            return null;
        })));
    }

    /**
     * Returns a snapshot of the map. The arrays in the returned map are new
 * owning copies; the caller must close them.
     */
    public Map<String, MlxArray> entries() {
        Map<String, NativeHandle> snapshot = handle.use(NativeMapOps::readArrayMap);
        Map<String, MlxArray> result = new LinkedHashMap<>();
        try {
            for (Map.Entry<String, NativeHandle> entry : snapshot.entrySet()) {
                result.put(entry.getKey(), MlxArray.wrap(entry.getValue()));
            }
        } catch (RuntimeException | Error failure) {
            for (NativeHandle value : snapshot.values()) {
                try {
                    value.close();
                } catch (RuntimeException | Error ignored) {
                    // Best-effort cleanup after a failed snapshot wrapping.
                }
            }
            throw failure;
        }
        return result;
    }

    /**
     * Returns whether this Java handle has been closed. No native call is made.
     *
     * @return {@code true} after {@link #close()}
     */
    public boolean isClosed() {
        return handle.isClosed();
    }

    /**
     * Frees the native map with {@code mlx_map_string_to_array_free}. Arrays
     * already obtained through {@link #find(String)} or {@link #entries()}
     * stay valid. Calling this method more than once has no further effect.
     *
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/map.html">MLX C 0.4.1: Map</a>
     */
    @Override
    public void close() {
        handle.close();
    }
}
