package stone.mlx4j.core.internal;

import stone.mlx4j.core.MlxNativeException;

import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;
import java.nio.charset.StandardCharsets;

/**
 * Reads the version of the actually loaded MLX library.
 */
@SuppressWarnings("restricted")
public final class NativeVersion {
    private NativeVersion() {
    }

    public static String runtimeVersion() {
        NativeSymbols symbols = NativeRuntime.symbols();
        try (NativeHandle string = NativeArrayOps.valueCall(
                "mlx_string_new_data",
                NativeVersion::releaseString,
                allocator -> {
                    MemorySegment empty = allocator.allocate(1);
                    empty.set(ValueLayout.JAVA_BYTE, 0, (byte) 0);
                    return (MemorySegment) NativeSymbols.invoke(symbols.STRING_NEW_DATA, allocator, empty);
                })) {
            return string.use(cell -> {
                NativeErrors.clear();
                int status = (int) NativeSymbols.invoke(symbols.VERSION, cell);
                NativeErrors.checkStatus("mlx_version", status);
                NativeErrors.clear();
                MemorySegment data = (MemorySegment) NativeSymbols.invoke(symbols.STRING_DATA, cell);
                NativeErrors.checkNoError("mlx_string_data");
                if (data.address() == 0) {
                    throw new MlxNativeException(
                            "mlx_string_data", "MLX returned a null version string", 0);
                }
                return data.reinterpret(4096).getString(0, StandardCharsets.UTF_8);
            });
        }
    }

    private static int releaseString(MemorySegment string) {
        NativeErrors.clear();
        int status = (int) NativeSymbols.invoke(NativeRuntime.symbols().STRING_FREE, string);
        NativeErrors.checkStatus("mlx_string_free", status);
        return status;
    }
}
