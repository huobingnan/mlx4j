package stone.mlx4j.core.internal;

import stone.mlx4j.core.MlxNativeException;

import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;
import java.nio.charset.StandardCharsets;

/**
 * Copies Java strings into the NUL-terminated UTF-8 representation expected by
 * the C API. Native strings are always consumed or copied within the call.
 */
@SuppressWarnings("restricted")
public final class NativeStrings {
    private static final long MAX_C_STRING_BYTES = 1L << 20;

    private NativeStrings() {
    }

    public static MemorySegment cString(Arena arena, String value) {
        if (value.indexOf('\0') >= 0) {
            throw new IllegalArgumentException("MLX C string arguments cannot contain NUL");
        }
        byte[] bytes = value.getBytes(StandardCharsets.UTF_8);
        MemorySegment result = arena.allocate(bytes.length + 1L);
        for (int index = 0; index < bytes.length; index++) {
            result.set(ValueLayout.JAVA_BYTE, index, bytes[index]);
        }
        result.set(ValueLayout.JAVA_BYTE, bytes.length, (byte) 0);
        return result;
    }

    public static String readCString(MemorySegment pointer, String operation) {
        if (pointer == null || pointer.address() == 0) {
            throw new MlxNativeException(operation, "MLX returned a null C string pointer", 0);
        }
        return pointer.reinterpret(MAX_C_STRING_BYTES).getString(0, StandardCharsets.UTF_8);
    }
}
