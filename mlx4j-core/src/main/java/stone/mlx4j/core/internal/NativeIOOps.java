package stone.mlx4j.core.internal;

import stone.mlx4j.core.MlxNativeException;

import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.lang.invoke.MethodHandle;
import java.nio.file.Path;
import java.util.Map;
import java.util.Objects;

/**
 * NPY and safetensors IO downcalls for the M2 file-backed IO slice.
 */
public final class NativeIOOps {
    private NativeIOOps() {
    }

    public static NativeHandle loadArray(Path file, NativeHandle stream) {
        Objects.requireNonNull(file, "file");
        NativeSymbols symbols = NativeRuntime.symbols();
        try (Arena temporary = Arena.ofConfined()) {
            MemorySegment cFile = NativeStrings.cString(temporary, file.toString());
            return NativeArrayOps.outCall("mlx_load", NativeArrayOps::release, out ->
                    stream.use(streamCell -> {
                        NativeErrors.clear();
                        int status = (int) NativeSymbols.invoke(
                                symbols.LOAD, out, cFile, streamCell);
                        NativeErrors.checkStatus("mlx_load", status);
                        return null;
                    }));
        }
    }

    public static void saveArray(Path file, NativeHandle array) {
        Objects.requireNonNull(file, "file");
        Objects.requireNonNull(array, "array");
        NativeSymbols symbols = NativeRuntime.symbols();
        try (Arena temporary = Arena.ofConfined()) {
            MemorySegment cFile = NativeStrings.cString(temporary, file.toString());
            array.use(arrayCell -> {
                NativeErrors.clear();
                int status = (int) NativeSymbols.invoke(symbols.SAVE, cFile, arrayCell);
                NativeErrors.checkStatus("mlx_save", status);
                return null;
            });
        }
    }

    public static LoadedSafetensors loadSafetensors(Path file, NativeHandle stream) {
        Objects.requireNonNull(file, "file");
        Objects.requireNonNull(stream, "stream");
        return NativeHandle.callLocked(() -> loadSafetensorsLocked(file, stream));
    }

    private static LoadedSafetensors loadSafetensorsLocked(Path file, NativeHandle stream) {
        NativeSymbols symbols = NativeRuntime.symbols();
        try (Arena temporary = Arena.ofConfined()) {
            MemorySegment arraysMap = temporary.allocate(FfmLayouts.HANDLE);
            MemorySegment metadataMap = temporary.allocate(FfmLayouts.HANDLE);
            Map<String, NativeHandle> arrays = null;
            try {
                MemorySegment cFile = NativeStrings.cString(temporary, file.toString());
                stream.use(streamCell -> {
                    NativeErrors.clear();
                    int status = (int) NativeSymbols.invoke(
                            symbols.LOAD_SAFETENSORS,
                            arraysMap, metadataMap, cFile, streamCell);
                    NativeErrors.checkStatus("mlx_load_safetensors", status);
                    return null;
                });
                if (NativeHandle.isEmpty(arraysMap)) {
                    throw new MlxNativeException(
                            "mlx_load_safetensors", "MLX returned an empty array map", 0);
                }
                if (NativeHandle.isEmpty(metadataMap)) {
                    throw new MlxNativeException(
                            "mlx_load_safetensors", "MLX returned an empty metadata map", 0);
                }
                arrays = NativeMapOps.readArrayMap(arraysMap);
                Map<String, String> metadata = NativeMapOps.readStringMap(metadataMap);
                return new LoadedSafetensors(arrays, metadata);
            } catch (RuntimeException | Error failure) {
                if (arrays != null) {
                    closeNativeValues(arrays);
                }
                throw failure;
            } finally {
                releaseMapQuietly(arraysMap, symbols.MAP_STRING_TO_ARRAY_FREE);
                releaseMapQuietly(metadataMap, symbols.MAP_STRING_TO_STRING_FREE);
            }
        }
    }

    public static void saveSafetensors(
            Path file, Map<String, NativeHandle> arrays, Map<String, String> metadata) {
        Objects.requireNonNull(file, "file");
        Objects.requireNonNull(arrays, "arrays");
        Objects.requireNonNull(metadata, "metadata");
        NativeHandle.callLocked(() -> {
            saveSafetensorsLocked(file, arrays, metadata);
            return null;
        });
    }

    private static void saveSafetensorsLocked(
            Path file, Map<String, NativeHandle> arrays, Map<String, String> metadata) {
        NativeSymbols symbols = NativeRuntime.symbols();
        try (Arena temporary = Arena.ofConfined()) {
            MemorySegment arraysMap = null;
            MemorySegment metadataMap = null;
            try {
                arraysMap = NativeMapOps.createArrayMap(temporary);
                metadataMap = NativeMapOps.createStringMap(temporary);
                for (Map.Entry<String, NativeHandle> entry : arrays.entrySet()) {
                    String key = Objects.requireNonNull(entry.getKey(), "array key");
                    NativeHandle value = Objects.requireNonNull(entry.getValue(), "array value for " + key);
                    NativeMapOps.insertArray(arraysMap, key, value);
                }
                for (Map.Entry<String, String> entry : metadata.entrySet()) {
                    String key = Objects.requireNonNull(entry.getKey(), "metadata key");
                    String value = Objects.requireNonNull(entry.getValue(), "metadata value for " + key);
                    NativeMapOps.insertString(metadataMap, key, value);
                }
                MemorySegment cFile = NativeStrings.cString(temporary, file.toString());
                NativeErrors.clear();
                int status = (int) NativeSymbols.invoke(
                        symbols.SAVE_SAFETENSORS, cFile, arraysMap, metadataMap);
                NativeErrors.checkStatus("mlx_save_safetensors", status);
            } finally {
                releaseMapQuietly(arraysMap, symbols.MAP_STRING_TO_ARRAY_FREE);
                releaseMapQuietly(metadataMap, symbols.MAP_STRING_TO_STRING_FREE);
            }
        }
    }

    private static void releaseMapQuietly(MemorySegment mapCell, MethodHandle freeFunction) {
        if (mapCell == null || mapCell.address() == 0 || NativeHandle.isEmpty(mapCell)) {
            return;
        }
        try {
            NativeErrors.clear();
            NativeSymbols.invoke(freeFunction, mapCell);
        } catch (RuntimeException | Error ignored) {
            // Do not mask the primary call failure during map cleanup.
        }
    }

    private static void closeNativeValues(Map<String, NativeHandle> values) {
        for (NativeHandle value : values.values()) {
            try {
                value.close();
            } catch (RuntimeException | Error ignored) {
                // Best-effort cleanup during a failed load.
            }
        }
    }

    public record LoadedSafetensors(
            Map<String, NativeHandle> arrays,
            Map<String, String> metadata) {
    }
}
