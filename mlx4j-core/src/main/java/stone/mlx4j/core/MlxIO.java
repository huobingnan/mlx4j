package stone.mlx4j.core;

import stone.mlx4j.core.internal.NativeHandle;
import stone.mlx4j.core.internal.NativeIOOps;

import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * File-backed NPY and safetensors IO.
 *
 * <p>The C API contract is the <a
 * href="https://ml-explore.github.io/mlx-c/build/html/io.html">IO Operations
 * reference</a> of MLX C 0.4.1. This slice binds the path-based entry points;
 * custom reader/writer callback objects are not yet exposed.</p>
 */
public final class MlxIO {
    private MlxIO() {
    }

    /**
     * Loads a single NPY array with C {@code mlx_load}.
     *
     * @param file the .npy file path
     * @param stream the stream associated with the loaded array
     * @return a new array owned by the caller
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/io.html">MLX C 0.4.1: IO Operations</a>
     */
    public static MlxArray load(Path file, MlxStream stream) {
        Objects.requireNonNull(file, "file");
        Objects.requireNonNull(stream, "stream");
        return MlxArray.wrap(NativeIOOps.loadArray(file, stream.handle()));
    }

    /**
     * Saves an array in NPY format with C {@code mlx_save}. The array is not
     * closed by this call.
     *
     * @param file the destination .npy file path
     * @param array the array to save
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/io.html">MLX C 0.4.1: IO Operations</a>
     */
    public static void save(Path file, MlxArray array) {
        Objects.requireNonNull(file, "file");
        Objects.requireNonNull(array, "array");
        NativeIOOps.saveArray(file, array.handle());
    }

    /**
     * Loads all arrays and metadata from a safetensors file with C
     * {@code mlx_load_safetensors}.
     *
     * @param file the .safetensors file path
     * @param stream the stream associated with the loaded arrays
     * @return an archive that owns all loaded arrays
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/io.html">MLX C 0.4.1: IO Operations</a>
     */
    public static MlxSafetensors loadSafetensors(Path file, MlxStream stream) {
        Objects.requireNonNull(file, "file");
        Objects.requireNonNull(stream, "stream");
        NativeIOOps.LoadedSafetensors loaded =
                NativeIOOps.loadSafetensors(file, stream.handle());
        Map<String, MlxArray> arrays = new LinkedHashMap<>();
        try {
            for (Map.Entry<String, NativeHandle> entry : loaded.arrays().entrySet()) {
                arrays.put(entry.getKey(), MlxArray.wrap(entry.getValue()));
            }
        } catch (RuntimeException | Error failure) {
            for (NativeHandle handle : loaded.arrays().values()) {
                try {
                    handle.close();
                } catch (RuntimeException | Error ignored) {
                    // Best-effort cleanup after a failed wrapping step.
                }
            }
            throw failure;
        }
        return new MlxSafetensors(arrays, loaded.metadata());
    }

    /**
     * Saves arrays and metadata as safetensors with C
     * {@code mlx_save_safetensors}. The source arrays are not closed.
     *
     * @param file the destination .safetensors file path
     * @param arrays tensor names mapped to open arrays
     * @param metadata optional string metadata (must be non-null)
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/io.html">MLX C 0.4.1: IO Operations</a>
     */
    public static void saveSafetensors(
            Path file, Map<String, MlxArray> arrays, Map<String, String> metadata) {
        Objects.requireNonNull(file, "file");
        Objects.requireNonNull(arrays, "arrays");
        Objects.requireNonNull(metadata, "metadata");
        Map<String, NativeHandle> handles = new LinkedHashMap<>();
        for (Map.Entry<String, MlxArray> entry : arrays.entrySet()) {
            String name = Objects.requireNonNull(entry.getKey(), "array key");
            MlxArray array = Objects.requireNonNull(entry.getValue(), "array for " + name);
            handles.put(name, array.handle());
        }
        NativeIOOps.saveSafetensors(file, handles, metadata);
    }

    /**
     * Saves arrays as safetensors with empty metadata.
     *
     * @param file the destination .safetensors file path
     * @param arrays tensor names mapped to open arrays
     */
    public static void saveSafetensors(Path file, Map<String, MlxArray> arrays) {
        saveSafetensors(file, arrays, Map.of());
    }
}
