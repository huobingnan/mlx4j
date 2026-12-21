package stone.mlx4j.core.internal;

import stone.mlx4j.core.MlxNativeException;

import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;
import java.lang.invoke.MethodHandle;
import java.util.List;
import java.util.function.ToIntFunction;

/**
 * Downcalls for the four documented MLX vector container types.
 */
public final class NativeVectorOps {
    private NativeVectorOps() {
    }

    // ------------------------------------------------------------------
    // vector of array
    // ------------------------------------------------------------------

    public static NativeHandle newArrayVector() {
        return newVector("mlx_vector_array_new",
                NativeRuntime.symbols().VECTOR_ARRAY_NEW, NativeVectorOps::releaseArrayVector);
    }

    public static NativeHandle newArrayVector(List<NativeHandle> values) {
        return NativeHandle.callLocked(() -> NativeArrayOps.valueCall(
                "mlx_vector_array_new_data",
                NativeVectorOps::releaseArrayVector,
                allocator -> {
                    try (Arena temporary = Arena.ofConfined()) {
                        MemorySegment data = handleArray(temporary, values);
                        return (MemorySegment) NativeSymbols.invoke(
                                NativeRuntime.symbols().VECTOR_ARRAY_NEW_DATA,
                                allocator, data, (long) values.size());
                    }
                }));
    }

    public static NativeHandle newArrayVectorValue(NativeHandle value) {
        NativeSymbols symbols = NativeRuntime.symbols();
        return NativeArrayOps.valueCall("mlx_vector_array_new_value",
                NativeVectorOps::releaseArrayVector,
                allocator -> value.use(cell ->
                        (MemorySegment) NativeSymbols.invoke(
                                symbols.VECTOR_ARRAY_NEW_VALUE, allocator, cell)));
    }

    public static void setArrayVector(NativeHandle vector, NativeHandle source) {
        setFrom(vector, source, NativeRuntime.symbols().VECTOR_ARRAY_SET, "mlx_vector_array_set");
    }

    public static void setArrayVectorData(NativeHandle vector, List<NativeHandle> values) {
        updateArrayData(vector, values, true);
    }

    public static void setArrayVectorValue(NativeHandle vector, NativeHandle value) {
        updateArrayValue(vector, value, true);
    }

    public static void appendArrayVectorData(NativeHandle vector, List<NativeHandle> values) {
        updateArrayData(vector, values, false);
    }

    public static void appendArrayVectorValue(NativeHandle vector, NativeHandle value) {
        updateArrayValue(vector, value, false);
    }

    public static long arrayVectorSize(NativeHandle vector) {
        return size(vector, NativeRuntime.symbols().VECTOR_ARRAY_SIZE, "mlx_vector_array_size");
    }

    public static NativeHandle arrayVectorGet(NativeHandle vector, long index) {
        return NativeArrayOps.outCall("mlx_vector_array_get", NativeArrayOps::release, out ->
                vector.use(cell -> {
                    NativeErrors.clear();
                    int status = (int) NativeSymbols.invoke(
                            NativeRuntime.symbols().VECTOR_ARRAY_GET, out, cell, index);
                    NativeErrors.checkStatus("mlx_vector_array_get", status);
                    return null;
                }));
    }

    public static int releaseArrayVector(MemorySegment vector) {
        return release(vector, NativeRuntime.symbols().VECTOR_ARRAY_FREE, "mlx_vector_array_free");
    }

    // ------------------------------------------------------------------
    // vector of vector of array
    // ------------------------------------------------------------------

    public static NativeHandle newVectorVector() {
        return newVector("mlx_vector_vector_array_new",
                NativeRuntime.symbols().VECTOR_VECTOR_ARRAY_NEW, NativeVectorOps::releaseVectorVector);
    }

    public static NativeHandle newVectorVector(List<NativeHandle> values) {
        return NativeHandle.callLocked(() -> NativeArrayOps.valueCall(
                "mlx_vector_vector_array_new_data",
                NativeVectorOps::releaseVectorVector,
                allocator -> {
                    try (Arena temporary = Arena.ofConfined()) {
                        MemorySegment data = handleArray(temporary, values);
                        return (MemorySegment) NativeSymbols.invoke(
                                NativeRuntime.symbols().VECTOR_VECTOR_ARRAY_NEW_DATA,
                                allocator, data, (long) values.size());
                    }
                }));
    }

    public static NativeHandle newVectorVectorValue(NativeHandle value) {
        NativeSymbols symbols = NativeRuntime.symbols();
        return NativeArrayOps.valueCall("mlx_vector_vector_array_new_value",
                NativeVectorOps::releaseVectorVector,
                allocator -> value.use(cell ->
                        (MemorySegment) NativeSymbols.invoke(
                                symbols.VECTOR_VECTOR_ARRAY_NEW_VALUE, allocator, cell)));
    }

    public static void setVectorVector(NativeHandle vector, NativeHandle source) {
        setFrom(vector, source, NativeRuntime.symbols().VECTOR_VECTOR_ARRAY_SET,
                "mlx_vector_vector_array_set");
    }

    public static void setVectorVectorData(NativeHandle vector, List<NativeHandle> values) {
        updateVectorData(vector, values, true);
    }

    public static void setVectorVectorValue(NativeHandle vector, NativeHandle value) {
        updateVectorValue(vector, value, true);
    }

    public static void appendVectorVectorData(NativeHandle vector, List<NativeHandle> values) {
        updateVectorData(vector, values, false);
    }

    public static void appendVectorVectorValue(NativeHandle vector, NativeHandle value) {
        updateVectorValue(vector, value, false);
    }

    public static long vectorVectorSize(NativeHandle vector) {
        return size(vector, NativeRuntime.symbols().VECTOR_VECTOR_ARRAY_SIZE,
                "mlx_vector_vector_array_size");
    }

    public static NativeHandle vectorVectorGet(NativeHandle vector, long index) {
        return NativeArrayOps.outCall("mlx_vector_vector_array_get",
                // An element of a vector-of-vectors is itself a vector of
                // arrays, so it must be released with the array-vector free.
                NativeVectorOps::releaseArrayVector, out ->
                        vector.use(cell -> {
                            NativeErrors.clear();
                            int status = (int) NativeSymbols.invoke(
                                    NativeRuntime.symbols().VECTOR_VECTOR_ARRAY_GET, out, cell, index);
                            NativeErrors.checkStatus("mlx_vector_vector_array_get", status);
                            return null;
                        }));
    }

    public static int releaseVectorVector(MemorySegment vector) {
        return release(vector, NativeRuntime.symbols().VECTOR_VECTOR_ARRAY_FREE,
                "mlx_vector_vector_array_free");
    }

    // ------------------------------------------------------------------
    // vector of int
    // ------------------------------------------------------------------

    public static NativeHandle newIntVector() {
        return newVector("mlx_vector_int_new",
                NativeRuntime.symbols().VECTOR_INT_NEW, NativeVectorOps::releaseIntVector);
    }

    public static NativeHandle newIntVector(int[] values) {
        return NativeHandle.callLocked(() -> NativeArrayOps.valueCall(
                "mlx_vector_int_new_data",
                NativeVectorOps::releaseIntVector,
                allocator -> {
                    try (Arena temporary = Arena.ofConfined()) {
                        MemorySegment data = intArray(temporary, values);
                        return (MemorySegment) NativeSymbols.invoke(
                                NativeRuntime.symbols().VECTOR_INT_NEW_DATA,
                                allocator, data, (long) values.length);
                    }
                }));
    }

    public static NativeHandle newIntVectorValue(int value) {
        return NativeArrayOps.valueCall("mlx_vector_int_new_value",
                NativeVectorOps::releaseIntVector,
                allocator -> (MemorySegment) NativeSymbols.invoke(
                        NativeRuntime.symbols().VECTOR_INT_NEW_VALUE, allocator, value));
    }

    public static void setIntVector(NativeHandle vector, NativeHandle source) {
        setFrom(vector, source, NativeRuntime.symbols().VECTOR_INT_SET, "mlx_vector_int_set");
    }

    public static void setIntVectorData(NativeHandle vector, int[] values) {
        updateIntData(vector, values, true);
    }

    public static void setIntVectorValue(NativeHandle vector, int value) {
        updateIntValue(vector, value, true);
    }

    public static void appendIntVectorData(NativeHandle vector, int[] values) {
        updateIntData(vector, values, false);
    }

    public static void appendIntVectorValue(NativeHandle vector, int value) {
        updateIntValue(vector, value, false);
    }

    public static long intVectorSize(NativeHandle vector) {
        return size(vector, NativeRuntime.symbols().VECTOR_INT_SIZE, "mlx_vector_int_size");
    }

    public static int intVectorGet(NativeHandle vector, long index) {
        return vector.use(cell -> {
            try (Arena temporary = Arena.ofConfined()) {
                MemorySegment out = temporary.allocate(ValueLayout.JAVA_INT);
                NativeErrors.clear();
                int status = (int) NativeSymbols.invoke(
                        NativeRuntime.symbols().VECTOR_INT_GET, out, cell, index);
                NativeErrors.checkStatus("mlx_vector_int_get", status);
                return out.get(ValueLayout.JAVA_INT, 0);
            }
        });
    }

    public static int releaseIntVector(MemorySegment vector) {
        return release(vector, NativeRuntime.symbols().VECTOR_INT_FREE, "mlx_vector_int_free");
    }

    // ------------------------------------------------------------------
    // vector of string
    // ------------------------------------------------------------------

    public static NativeHandle newStringVector() {
        return newVector("mlx_vector_string_new",
                NativeRuntime.symbols().VECTOR_STRING_NEW, NativeVectorOps::releaseStringVector);
    }

    public static NativeHandle newStringVector(List<String> values) {
        return NativeHandle.callLocked(() -> NativeArrayOps.valueCall(
                "mlx_vector_string_new_data",
                NativeVectorOps::releaseStringVector,
                allocator -> {
                    try (Arena temporary = Arena.ofConfined()) {
                        MemorySegment data = stringArray(temporary, values);
                        return (MemorySegment) NativeSymbols.invoke(
                                NativeRuntime.symbols().VECTOR_STRING_NEW_DATA,
                                allocator, data, (long) values.size());
                    }
                }));
    }

    public static NativeHandle newStringVectorValue(String value) {
        NativeSymbols symbols = NativeRuntime.symbols();
        return NativeArrayOps.valueCall("mlx_vector_string_new_value",
                NativeVectorOps::releaseStringVector,
                allocator -> {
                    try (Arena temporary = Arena.ofConfined()) {
                        MemorySegment cValue = NativeStrings.cString(temporary, value);
                        return (MemorySegment) NativeSymbols.invoke(
                                symbols.VECTOR_STRING_NEW_VALUE, allocator, cValue);
                    }
                });
    }

    public static void setStringVector(NativeHandle vector, NativeHandle source) {
        setFrom(vector, source, NativeRuntime.symbols().VECTOR_STRING_SET, "mlx_vector_string_set");
    }

    public static void setStringVectorData(NativeHandle vector, List<String> values) {
        updateStringData(vector, values, true);
    }

    public static void setStringVectorValue(NativeHandle vector, String value) {
        updateStringValue(vector, value, true);
    }

    public static void appendStringVectorData(NativeHandle vector, List<String> values) {
        updateStringData(vector, values, false);
    }

    public static void appendStringVectorValue(NativeHandle vector, String value) {
        updateStringValue(vector, value, false);
    }

    public static long stringVectorSize(NativeHandle vector) {
        return size(vector, NativeRuntime.symbols().VECTOR_STRING_SIZE, "mlx_vector_string_size");
    }

    public static String stringVectorGet(NativeHandle vector, long index) {
        return vector.use(cell -> {
            try (Arena temporary = Arena.ofConfined()) {
                MemorySegment out = temporary.allocate(ValueLayout.ADDRESS);
                NativeErrors.clear();
                int status = (int) NativeSymbols.invoke(
                        NativeRuntime.symbols().VECTOR_STRING_GET, out, cell, index);
                NativeErrors.checkStatus("mlx_vector_string_get", status);
                return NativeStrings.readCString(
                        out.get(ValueLayout.ADDRESS, 0), "mlx_vector_string_get");
            }
        });
    }

    public static int releaseStringVector(MemorySegment vector) {
        return release(vector, NativeRuntime.symbols().VECTOR_STRING_FREE, "mlx_vector_string_free");
    }

    // ------------------------------------------------------------------
    // shared helpers
    // ------------------------------------------------------------------

    private static NativeHandle newVector(
            String operation, MethodHandle function, ToIntFunction<MemorySegment> release) {
        return NativeArrayOps.valueCall(operation, release,
                allocator -> (MemorySegment) NativeSymbols.invoke(function, allocator));
    }

    private static long size(NativeHandle vector, MethodHandle function, String operation) {
        return vector.use(cell -> {
            NativeErrors.clear();
            long value = (long) NativeSymbols.invoke(function, cell);
            NativeErrors.checkNoError(operation);
            return value;
        });
    }

    private static int release(MemorySegment vector, MethodHandle function, String operation) {
        NativeErrors.clear();
        int status = (int) NativeSymbols.invoke(function, vector);
        NativeErrors.checkStatus(operation, status);
        return status;
    }

    private static void setFrom(
            NativeHandle vector, NativeHandle source, MethodHandle function, String operation) {
        NativeHandle.callLocked(() -> vector.use(vectorCell -> source.use(sourceCell -> {
            NativeErrors.clear();
            int status = (int) NativeSymbols.invoke(function, vectorCell, sourceCell);
            NativeErrors.checkStatus(operation, status);
            return null;
        })));
    }

    private static void updateArrayValue(
            NativeHandle vector, NativeHandle value, boolean replace) {
        NativeSymbols symbols = NativeRuntime.symbols();
        MethodHandle function = replace ? symbols.VECTOR_ARRAY_SET_VALUE : symbols.VECTOR_ARRAY_APPEND_VALUE;
        String operation = replace ? "mlx_vector_array_set_value" : "mlx_vector_array_append_value";
        NativeHandle.callLocked(() -> vector.use(vectorCell -> value.use(valueCell -> {
            NativeErrors.clear();
            int status = (int) NativeSymbols.invoke(function, vectorCell, valueCell);
            NativeErrors.checkStatus(operation, status);
            return null;
        })));
    }

    private static void updateArrayData(
            NativeHandle vector, List<NativeHandle> values, boolean replace) {
        NativeSymbols symbols = NativeRuntime.symbols();
        MethodHandle function = replace ? symbols.VECTOR_ARRAY_SET_DATA : symbols.VECTOR_ARRAY_APPEND_DATA;
        String operation = replace ? "mlx_vector_array_set_data" : "mlx_vector_array_append_data";
        NativeHandle.callLocked(() -> vector.use(vectorCell -> {
            try (Arena temporary = Arena.ofConfined()) {
                MemorySegment data = handleArray(temporary, values);
                NativeErrors.clear();
                int status = (int) NativeSymbols.invoke(function, vectorCell, data, (long) values.size());
                NativeErrors.checkStatus(operation, status);
                return null;
            }
        }));
    }

    private static void updateVectorValue(
            NativeHandle vector, NativeHandle value, boolean replace) {
        NativeSymbols symbols = NativeRuntime.symbols();
        MethodHandle function = replace
                ? symbols.VECTOR_VECTOR_ARRAY_SET_VALUE : symbols.VECTOR_VECTOR_ARRAY_APPEND_VALUE;
        String operation = replace
                ? "mlx_vector_vector_array_set_value" : "mlx_vector_vector_array_append_value";
        NativeHandle.callLocked(() -> vector.use(vectorCell -> value.use(valueCell -> {
            NativeErrors.clear();
            int status = (int) NativeSymbols.invoke(function, vectorCell, valueCell);
            NativeErrors.checkStatus(operation, status);
            return null;
        })));
    }

    private static void updateVectorData(
            NativeHandle vector, List<NativeHandle> values, boolean replace) {
        NativeSymbols symbols = NativeRuntime.symbols();
        MethodHandle function = replace
                ? symbols.VECTOR_VECTOR_ARRAY_SET_DATA : symbols.VECTOR_VECTOR_ARRAY_APPEND_DATA;
        String operation = replace
                ? "mlx_vector_vector_array_set_data" : "mlx_vector_vector_array_append_data";
        NativeHandle.callLocked(() -> vector.use(vectorCell -> {
            try (Arena temporary = Arena.ofConfined()) {
                MemorySegment data = handleArray(temporary, values);
                NativeErrors.clear();
                int status = (int) NativeSymbols.invoke(function, vectorCell, data, (long) values.size());
                NativeErrors.checkStatus(operation, status);
                return null;
            }
        }));
    }

    private static void updateIntValue(NativeHandle vector, int value, boolean replace) {
        NativeSymbols symbols = NativeRuntime.symbols();
        MethodHandle function = replace ? symbols.VECTOR_INT_SET_VALUE : symbols.VECTOR_INT_APPEND_VALUE;
        String operation = replace ? "mlx_vector_int_set_value" : "mlx_vector_int_append_value";
        vector.use(vectorCell -> {
            NativeErrors.clear();
            int status = (int) NativeSymbols.invoke(function, vectorCell, value);
            NativeErrors.checkStatus(operation, status);
            return null;
        });
    }

    private static void updateIntData(NativeHandle vector, int[] values, boolean replace) {
        NativeSymbols symbols = NativeRuntime.symbols();
        MethodHandle function = replace ? symbols.VECTOR_INT_SET_DATA : symbols.VECTOR_INT_APPEND_DATA;
        String operation = replace ? "mlx_vector_int_set_data" : "mlx_vector_int_append_data";
        vector.use(vectorCell -> {
            try (Arena temporary = Arena.ofConfined()) {
                MemorySegment data = intArray(temporary, values);
                NativeErrors.clear();
                int status = (int) NativeSymbols.invoke(function, vectorCell, data, (long) values.length);
                NativeErrors.checkStatus(operation, status);
                return null;
            }
        });
    }

    private static void updateStringValue(NativeHandle vector, String value, boolean replace) {
        NativeSymbols symbols = NativeRuntime.symbols();
        MethodHandle function = replace ? symbols.VECTOR_STRING_SET_VALUE : symbols.VECTOR_STRING_APPEND_VALUE;
        String operation = replace ? "mlx_vector_string_set_value" : "mlx_vector_string_append_value";
        vector.use(vectorCell -> {
            try (Arena temporary = Arena.ofConfined()) {
                MemorySegment cValue = NativeStrings.cString(temporary, value);
                NativeErrors.clear();
                int status = (int) NativeSymbols.invoke(function, vectorCell, cValue);
                NativeErrors.checkStatus(operation, status);
                return null;
            }
        });
    }

    private static void updateStringData(
            NativeHandle vector, List<String> values, boolean replace) {
        NativeSymbols symbols = NativeRuntime.symbols();
        MethodHandle function = replace ? symbols.VECTOR_STRING_SET_DATA : symbols.VECTOR_STRING_APPEND_DATA;
        String operation = replace ? "mlx_vector_string_set_data" : "mlx_vector_string_append_data";
        vector.use(vectorCell -> {
            try (Arena temporary = Arena.ofConfined()) {
                MemorySegment data = stringArray(temporary, values);
                NativeErrors.clear();
                int status = (int) NativeSymbols.invoke(function, vectorCell, data, (long) values.size());
                NativeErrors.checkStatus(operation, status);
                return null;
            }
        });
    }

    private static MemorySegment handleArray(Arena arena, List<NativeHandle> values) {
        MemorySegment data = arena.allocate(Math.max(8L, values.size() * 8L), 8);
        for (int index = 0; index < values.size(); index++) {
            long offset = index * 8L;
            NativeHandle value = values.get(index);
            value.use(cell -> {
                MemorySegment.copy(cell, 0, data, offset, 8);
                return null;
            });
        }
        return data;
    }

    private static MemorySegment intArray(Arena arena, int[] values) {
        MemorySegment data = arena.allocate(Math.max(4L, values.length * 4L), 4);
        for (int index = 0; index < values.length; index++) {
            data.setAtIndex(ValueLayout.JAVA_INT, index, values[index]);
        }
        return data;
    }

    private static MemorySegment stringArray(Arena arena, List<String> values) {
        MemorySegment pointers = arena.allocate(Math.max(8L, values.size() * 8L), 8);
        for (int index = 0; index < values.size(); index++) {
            MemorySegment cString = NativeStrings.cString(arena, values.get(index));
            pointers.setAtIndex(ValueLayout.ADDRESS, index, cString);
        }
        return pointers;
    }
}
