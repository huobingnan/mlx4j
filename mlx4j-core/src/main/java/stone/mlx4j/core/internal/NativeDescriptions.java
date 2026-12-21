package stone.mlx4j.core.internal;

import stone.mlx4j.core.MlxNativeException;

import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.lang.invoke.MethodHandle;

/**
 * Reads the text produced by C tostring functions that write into an
 * {@code mlx_string*} output argument.
 */
public final class NativeDescriptions {
    private NativeDescriptions() {
    }

    public static String read(MethodHandle tostring, MemorySegment subject, String operation) {
        NativeSymbols symbols = NativeRuntime.symbols();
        try (Arena temporary = Arena.ofConfined()) {
            MemorySegment stringCell = temporary.allocate(FfmLayouts.HANDLE);
            NativeErrors.clear();
            int status = (int) NativeSymbols.invoke(tostring, stringCell, subject);
            NativeErrors.checkStatus(operation, status);
            if (NativeHandle.isEmpty(stringCell)) {
                throw new MlxNativeException(operation, "MLX returned an empty description string", 0);
            }
            NativeErrors.clear();
            MemorySegment data = (MemorySegment) NativeSymbols.invoke(symbols.STRING_DATA, stringCell);
            NativeErrors.checkNoError(operation);
            String result = NativeStrings.readCString(data, operation);
            NativeErrors.clear();
            int freeStatus = (int) NativeSymbols.invoke(symbols.STRING_FREE, stringCell);
            NativeErrors.checkStatus("mlx_string_free", freeStatus);
            return result;
        }
    }
}
