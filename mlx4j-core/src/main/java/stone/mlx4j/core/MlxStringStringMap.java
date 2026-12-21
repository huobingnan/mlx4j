package stone.mlx4j.core;

import stone.mlx4j.core.internal.NativeHandle;
import stone.mlx4j.core.internal.NativeMapOps;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * An owning wrapper for MLX's string-to-string map.
 *
 * <p>A map belongs to the {@link MlxSession} that created it and is released
 * when that session is closed.</p>
 */
public final class MlxStringStringMap implements AutoCloseable {
    private final MlxSession session;
    private final NativeHandle handle;

    MlxStringStringMap(MlxSession session, NativeHandle handle) {
        this.session = Objects.requireNonNull(session, "session");
        this.handle = handle;
    }

    /**
     * Creates an empty map with {@code mlx_map_string_to_string_new}.
     *
     * @param session the session that owns the map
     * @return a new empty map
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/map.html">MLX C 0.4.1: Map</a>
     */
    static MlxStringStringMap empty(MlxSession session) {
        return new MlxStringStringMap(session,
                session.registerHandle(NativeMapOps.newStringMapHandle()));
    }

    /**
     * Inserts or replaces the value at {@code key} with
     * {@code mlx_map_string_to_string_insert}.
     */
    public void put(String key, String value) {
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(value, "value");
        handle.use(cell -> {
            NativeMapOps.insertString(cell, key, value);
            return null;
        });
    }

    /**
     * Returns the value at {@code key}, or an empty optional when the key is
     * absent.
     */
    public Optional<String> find(String key) {
        Objects.requireNonNull(key, "key");
        return handle.use(cell -> Optional.ofNullable(NativeMapOps.findString(cell, key)));
    }

    /**
     * Replaces this map's contents with a copy of the other map using
     * {@code mlx_map_string_to_string_set}.
     */
    public void copyFrom(MlxStringStringMap other) {
        Objects.requireNonNull(other, "other");
        NativeHandle.callLocked(() -> handle.use(destination -> other.handle.use(source -> {
            NativeMapOps.setStringMap(destination, source);
            return null;
        })));
    }

    /**
     * Returns a snapshot of the map as plain Java strings.
     */
    public Map<String, String> entries() {
        return handle.use(NativeMapOps::readStringMap);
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
     * Frees the native map with {@code mlx_map_string_to_string_free}. Calling
     * this method more than once has no further effect.
     *
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/map.html">MLX C 0.4.1: Map</a>
     */
    @Override
    public void close() {
        try {
            handle.close();
        } finally {
            session.unregister(handle);
        }
    }
}
