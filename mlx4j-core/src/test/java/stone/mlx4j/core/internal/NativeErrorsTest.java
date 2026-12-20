package stone.mlx4j.core.internal;

import stone.mlx4j.core.MlxNativeException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NativeErrorsTest {
    @AfterEach
    void clearErrorState() {
        NativeErrors.clear();
    }

    @Test
    void anUndecodableMessageStillMarksTheCallAsFailed() {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment notNullTerminated = arena.allocate(64 * 1024);
            notNullTerminated.fill((byte) 1);
            NativeErrors.handleNativeError(notNullTerminated, MemorySegment.NULL);

            MlxNativeException exception = assertThrows(MlxNativeException.class,
                    () -> NativeErrors.checkNoError("mlx_array_dtype"));
            assertNull(exception.nativeMessage());
            assertTrue(exception.getMessage().contains("no diagnostic message"));
            assertDoesNotThrow(() -> NativeErrors.checkNoError("next_call"));
        }
    }

    @Test
    void copiesTheNativeMessageOnceAndClearsItAfterTheException() {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment message = arena.allocateFrom(ValueLayout.JAVA_BYTE,
                    "shape mismatch\0".getBytes(StandardCharsets.UTF_8));
            NativeErrors.handleNativeError(message, MemorySegment.NULL);
            MlxNativeException exception = assertThrows(MlxNativeException.class,
                    () -> NativeErrors.checkNoError("mlx_reshape"));
            assertEquals("shape mismatch", exception.nativeMessage());
            assertDoesNotThrow(() -> NativeErrors.checkNoError("next_call"));
        }
    }

    @Test
    void aNonZeroStatusFailsEvenWithoutACallbackMessage() {
        MlxNativeException exception = assertThrows(MlxNativeException.class,
                () -> NativeErrors.checkStatus("mlx_probe", 7));
        assertEquals(7, exception.status());
        assertNull(exception.nativeMessage());
    }
}
