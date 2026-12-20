package stone.mlx4j.core.internal;

import stone.mlx4j.core.MlxNativeException;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("native")
class StatuslessErrorNativeTest {
    @Test
    void statuslessMetadataCallDoesNotReturnItsSentinelAfterAnMlxError() {
        NativeRuntime.ensureInitialized();
        Arena arena = Arena.ofShared();
        try (NativeHandle empty = new NativeHandle(
                arena, arena.allocate(FfmLayouts.HANDLE), NativeArrayOps::release)) {
            MlxNativeException exception = assertThrows(MlxNativeException.class,
                    () -> NativeArrayOps.dtype(empty));
            assertEquals("mlx_array_dtype", exception.operation());
            assertNotNull(exception.nativeMessage());
            assertTrue(exception.nativeMessage().contains("expected a non-empty mlx_array"));
        }
    }

}
