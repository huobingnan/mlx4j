package stone.mlx4j.core;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * The arrays and string metadata loaded from a safetensors file.
 *
 * <p>The archive owns the arrays returned by {@link #arrays()}. Close the
 * archive with try-with-resources to release all of them. Individual arrays
 * may also be closed directly; closing them again when the archive is closed
 * is idempotent.</p>
 */
public final class MlxSafetensors implements AutoCloseable {
    private final Map<String, MlxArray> arrays;
    private final Map<String, String> metadata;

    MlxSafetensors(Map<String, MlxArray> arrays, Map<String, String> metadata) {
        this.arrays = Collections.unmodifiableMap(new LinkedHashMap<>(arrays));
        this.metadata = Collections.unmodifiableMap(new LinkedHashMap<>(metadata));
    }

    /**
     * Returns the tensor-name-to-array map. The returned map is unmodifiable,
     * but its arrays are owned by this archive and must not outlive it.
     *
     * @return an unmodifiable map of loaded arrays
     */
    public Map<String, MlxArray> arrays() {
        return arrays;
    }

    /**
     * Returns the safetensors metadata map. The returned map is unmodifiable.
     *
     * @return an unmodifiable map of string metadata
     */
    public Map<String, String> metadata() {
        return metadata;
    }

    /**
     * Returns one loaded array by name.
     *
     * @param name the safetensors tensor name
     * @return the array owned by this archive
     * @throws IllegalArgumentException if no such tensor exists
     */
    public MlxArray array(String name) {
        Objects.requireNonNull(name, "name");
        MlxArray array = arrays.get(name);
        if (array == null) {
            throw new IllegalArgumentException("No tensor named " + name);
        }
        return array;
    }

    /**
     * Closes every array owned by this archive. Closing is idempotent.
     */
    @Override
    public void close() {
        RuntimeException failure = null;
        for (MlxArray array : arrays.values()) {
            try {
                array.close();
            } catch (RuntimeException exception) {
                if (failure == null) {
                    failure = exception;
                } else {
                    failure.addSuppressed(exception);
                }
            }
        }
        if (failure != null) {
            throw failure;
        }
    }
}
