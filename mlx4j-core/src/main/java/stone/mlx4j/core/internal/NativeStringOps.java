package stone.mlx4j.core.internal;

import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;

/**
 * Operations on the {@code mlx_string} object.
 */
public final class NativeStringOps {
    private NativeStringOps() {
    }

    public static NativeHandle of(String value) {
        NativeSymbols symbols = NativeRuntime.symbols();
        return NativeArrayOps.valueCall(
                "mlx_string_new_data",
                NativeStringOps::release,
                allocator -> {
                    try (Arena temporary = Arena.ofConfined()) {
                        MemorySegment cValue = NativeStrings.cString(temporary, value);
                        return (MemorySegment) NativeSymbols.invoke(
                                symbols.STRING_NEW_DATA, allocator, cValue);
                    }
                });
    }

    public static void set(NativeHandle destination, NativeHandle source) {
        NativeHandle.callLocked(() -> destination.use(destinationCell -> source.use(sourceCell -> {
            NativeErrors.clear();
            int status = (int) NativeSymbols.invoke(
                    NativeRuntime.symbols().STRING_SET, destinationCell, sourceCell);
            NativeErrors.checkStatus("mlx_string_set", status);
            return null;
        })));
    }

    public static String value(NativeHandle string) {
        return string.use(cell -> {
            NativeErrors.clear();
            MemorySegment data = (MemorySegment) NativeSymbols.invoke(
                    NativeRuntime.symbols().STRING_DATA, cell);
            NativeErrors.checkNoError("mlx_string_data");
            return NativeStrings.readCString(data, "mlx_string_data");
        });
    }

    public static int release(MemorySegment string) {
        NativeErrors.clear();
        int status = (int) NativeSymbols.invoke(
                NativeRuntime.symbols().STRING_FREE, string);
        NativeErrors.checkStatus("mlx_string_free", status);
        return status;
    }
}
