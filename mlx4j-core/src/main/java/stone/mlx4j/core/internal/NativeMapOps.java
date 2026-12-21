package stone.mlx4j.core.internal;

import stone.mlx4j.core.MlxNativeException;

import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;
import java.lang.invoke.MethodHandle;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Helpers for the string-to-array and string-to-string maps used by the
 * safetensors IO entry points.
 */
public final class NativeMapOps {
    private NativeMapOps() {
    }

    public static MemorySegment createArrayMap(Arena arena) {
        return createMap(
                arena,
                NativeRuntime.symbols().MAP_STRING_TO_ARRAY_NEW,
                "mlx_map_string_to_array_new");
    }

    public static MemorySegment createStringMap(Arena arena) {
        return createMap(
                arena,
                NativeRuntime.symbols().MAP_STRING_TO_STRING_NEW,
                "mlx_map_string_to_string_new");
    }

    private static MemorySegment createMap(Arena arena, MethodHandle function, String operation) {
        NativeErrors.clear();
        MemorySegment returned = (MemorySegment) NativeSymbols.invoke(function, arena);
        NativeErrors.checkNoError(operation);
        MemorySegment cell = arena.allocate(FfmLayouts.HANDLE);
        NativeHandle.copyHandle(returned, cell);
        if (NativeHandle.isEmpty(cell)) {
            throw new MlxNativeException(operation, "MLX returned an empty map handle", 0);
        }
        return cell;
    }

    public static void insertArray(MemorySegment mapCell, String key, NativeHandle value) {
        Objects.requireNonNull(value, "value");
        NativeSymbols symbols = NativeRuntime.symbols();
        try (Arena temporary = Arena.ofConfined()) {
            MemorySegment cKey = NativeStrings.cString(temporary, key);
            value.use(valueCell -> {
                NativeErrors.clear();
                int status = (int) NativeSymbols.invoke(
                        symbols.MAP_STRING_TO_ARRAY_INSERT, mapCell, cKey, valueCell);
                NativeErrors.checkStatus("mlx_map_string_to_array_insert", status);
                return null;
            });
        }
    }

    public static void insertString(MemorySegment mapCell, String key, String value) {
        NativeSymbols symbols = NativeRuntime.symbols();
        try (Arena temporary = Arena.ofConfined()) {
            MemorySegment cKey = NativeStrings.cString(temporary, key);
            MemorySegment cValue = NativeStrings.cString(temporary, value);
            NativeErrors.clear();
            int status = (int) NativeSymbols.invoke(
                    symbols.MAP_STRING_TO_STRING_INSERT, mapCell, cKey, cValue);
            NativeErrors.checkStatus("mlx_map_string_to_string_insert", status);
        }
    }

    public static Map<String, NativeHandle> readArrayMap(MemorySegment mapCell) {
        NativeSymbols symbols = NativeRuntime.symbols();
        Map<String, NativeHandle> result = new LinkedHashMap<>();
        try (Arena temporary = Arena.ofConfined()) {
            MemorySegment iterator = newIterator(
                    temporary,
                    mapCell,
                    symbols.MAP_STRING_TO_ARRAY_ITERATOR_NEW,
                    "mlx_map_string_to_array_iterator_new");
            try {
                MemorySegment keyOut = temporary.allocate(ValueLayout.ADDRESS);
                MemorySegment valueOut = temporary.allocate(FfmLayouts.HANDLE);
                while (true) {
                    keyOut.fill((byte) 0);
                    valueOut.fill((byte) 0);
                    NativeErrors.clear();
                    int status = (int) NativeSymbols.invoke(
                            symbols.MAP_STRING_TO_ARRAY_ITERATOR_NEXT, keyOut, valueOut, iterator);
                    if (status == 2) {
                        NativeErrors.checkNoError("mlx_map_string_to_array_iterator_next");
                        break;
                    }
                    NativeErrors.checkStatus("mlx_map_string_to_array_iterator_next", status);
                    String key = NativeStrings.readCString(
                            keyOut.get(ValueLayout.ADDRESS, 0),
                            "mlx_map_string_to_array_iterator_next");
                    if (NativeHandle.isEmpty(valueOut)) {
                        throw new MlxNativeException(
                                "mlx_map_string_to_array_iterator_next",
                                "MLX returned an empty array value for map key " + key,
                                0);
                    }
                    NativeHandle value = adoptValue(valueOut);
                    try {
                        if (result.put(key, value) != null) {
                            throw new MlxNativeException(
                                    "mlx_map_string_to_array_iterator_next",
                                    "MLX returned duplicate map key " + key,
                                    0);
                        }
                    } catch (RuntimeException | Error failure) {
                        value.close();
                        throw failure;
                    }
                }
            } finally {
                freeIteratorQuietly(symbols.MAP_STRING_TO_ARRAY_ITERATOR_FREE, iterator);
            }
        } catch (RuntimeException | Error failure) {
            closeArrayValues(result);
            throw failure;
        }
        return result;
    }

    public static Map<String, String> readStringMap(MemorySegment mapCell) {
        NativeSymbols symbols = NativeRuntime.symbols();
        Map<String, String> result = new LinkedHashMap<>();
        try (Arena temporary = Arena.ofConfined()) {
            MemorySegment iterator = newIterator(
                    temporary,
                    mapCell,
                    symbols.MAP_STRING_TO_STRING_ITERATOR_NEW,
                    "mlx_map_string_to_string_iterator_new");
            try {
                MemorySegment keyOut = temporary.allocate(ValueLayout.ADDRESS);
                MemorySegment valueOut = temporary.allocate(ValueLayout.ADDRESS);
                while (true) {
                    NativeErrors.clear();
                    int status = (int) NativeSymbols.invoke(
                            symbols.MAP_STRING_TO_STRING_ITERATOR_NEXT, keyOut, valueOut, iterator);
                    if (status == 2) {
                        NativeErrors.checkNoError("mlx_map_string_to_string_iterator_next");
                        break;
                    }
                    NativeErrors.checkStatus("mlx_map_string_to_string_iterator_next", status);
                    String key = NativeStrings.readCString(
                            keyOut.get(ValueLayout.ADDRESS, 0),
                            "mlx_map_string_to_string_iterator_next");
                    String value = NativeStrings.readCString(
                            valueOut.get(ValueLayout.ADDRESS, 0),
                            "mlx_map_string_to_string_iterator_next");
                    result.put(key, value);
                }
            } finally {
                freeIteratorQuietly(symbols.MAP_STRING_TO_STRING_ITERATOR_FREE, iterator);
            }
        }
        return result;
    }

    public static NativeHandle newArrayMapHandle() {
        return NativeArrayOps.valueCall(
                "mlx_map_string_to_array_new",
                NativeMapOps::releaseArrayMap,
                allocator -> (MemorySegment) NativeSymbols.invoke(
                        NativeRuntime.symbols().MAP_STRING_TO_ARRAY_NEW, allocator));
    }

    public static NativeHandle newStringMapHandle() {
        return NativeArrayOps.valueCall(
                "mlx_map_string_to_string_new",
                NativeMapOps::releaseStringMap,
                allocator -> (MemorySegment) NativeSymbols.invoke(
                        NativeRuntime.symbols().MAP_STRING_TO_STRING_NEW, allocator));
    }

    /**
     * Returns an owning copy of the array stored at {@code key}, or
     * {@code null} when the key is absent.
     */
    public static NativeHandle findArray(MemorySegment mapCell, String key) {
        NativeSymbols symbols = NativeRuntime.symbols();
        try (Arena temporary = Arena.ofConfined()) {
            MemorySegment cKey = NativeStrings.cString(temporary, key);
            MemorySegment valueCell = temporary.allocate(FfmLayouts.HANDLE);
            NativeErrors.clear();
            int status = (int) NativeSymbols.invoke(
                    symbols.MAP_STRING_TO_ARRAY_GET, valueCell, mapCell, cKey);
            if (status == 2) {
                NativeErrors.checkNoError("mlx_map_string_to_array_get");
                return null;
            }
            NativeErrors.checkStatus("mlx_map_string_to_array_get", status);
            if (NativeHandle.isEmpty(valueCell)) {
                throw new MlxNativeException(
                        "mlx_map_string_to_array_get",
                        "MLX returned an empty array value for map key " + key,
                        0);
            }
            return adoptValue(valueCell);
        }
    }

    /**
     * Returns the string stored at {@code key}, or {@code null} when the key
     * is absent.
     */
    public static String findString(MemorySegment mapCell, String key) {
        NativeSymbols symbols = NativeRuntime.symbols();
        try (Arena temporary = Arena.ofConfined()) {
            MemorySegment cKey = NativeStrings.cString(temporary, key);
            MemorySegment valueOut = temporary.allocate(ValueLayout.ADDRESS);
            NativeErrors.clear();
            int status = (int) NativeSymbols.invoke(
                    symbols.MAP_STRING_TO_STRING_GET, valueOut, mapCell, cKey);
            if (status == 2) {
                NativeErrors.checkNoError("mlx_map_string_to_string_get");
                return null;
            }
            NativeErrors.checkStatus("mlx_map_string_to_string_get", status);
            return NativeStrings.readCString(
                    valueOut.get(ValueLayout.ADDRESS, 0), "mlx_map_string_to_string_get");
        }
    }

    public static void setArrayMap(MemorySegment destinationCell, MemorySegment sourceCell) {
        NativeErrors.clear();
        int status = (int) NativeSymbols.invoke(
                NativeRuntime.symbols().MAP_STRING_TO_ARRAY_SET, destinationCell, sourceCell);
        NativeErrors.checkStatus("mlx_map_string_to_array_set", status);
    }

    public static void setStringMap(MemorySegment destinationCell, MemorySegment sourceCell) {
        NativeErrors.clear();
        int status = (int) NativeSymbols.invoke(
                NativeRuntime.symbols().MAP_STRING_TO_STRING_SET, destinationCell, sourceCell);
        NativeErrors.checkStatus("mlx_map_string_to_string_set", status);
    }

    public static int releaseArrayMap(MemorySegment map) {
        NativeErrors.clear();
        int status = (int) NativeSymbols.invoke(
                NativeRuntime.symbols().MAP_STRING_TO_ARRAY_FREE, map);
        NativeErrors.checkStatus("mlx_map_string_to_array_free", status);
        return status;
    }

    public static int releaseStringMap(MemorySegment map) {
        NativeErrors.clear();
        int status = (int) NativeSymbols.invoke(
                NativeRuntime.symbols().MAP_STRING_TO_STRING_FREE, map);
        NativeErrors.checkStatus("mlx_map_string_to_string_free", status);
        return status;
    }

    private static NativeHandle adoptValue(MemorySegment valueCell) {
        Arena owned = Arena.ofShared();
        try {
            MemorySegment ownedCell = owned.allocate(FfmLayouts.HANDLE);
            NativeHandle.copyHandle(valueCell, ownedCell);
            return new NativeHandle(owned, ownedCell, NativeArrayOps::release);
        } catch (RuntimeException | Error failure) {
            owned.close();
            throw failure;
        }
    }

    private static MemorySegment newIterator(
            Arena arena, MemorySegment mapCell, MethodHandle creator, String operation) {
        NativeErrors.clear();
        MemorySegment iterator = (MemorySegment) NativeSymbols.invoke(creator, arena, mapCell);
        NativeErrors.checkNoError(operation);
        if (iterator.address() == 0 || iterator.get(ValueLayout.ADDRESS, 0).address() == 0) {
            throw new MlxNativeException(operation, "MLX returned an empty map iterator", 0);
        }
        return iterator;
    }

    private static void freeIteratorQuietly(MethodHandle function, MemorySegment iterator) {
        try {
            NativeErrors.clear();
            NativeSymbols.invoke(function, iterator);
        } catch (RuntimeException | Error ignored) {
            // The iterator is being released on an exit path. Preserve the
            // primary exception/result rather than masking it.
        }
    }

    private static void closeArrayValues(Map<String, NativeHandle> values) {
        for (NativeHandle value : values.values()) {
            try {
                value.close();
            } catch (RuntimeException | Error ignored) {
                // Best-effort cleanup during a failed load.
            }
        }
    }
}
