package stone.mlx4j.core.internal;

import stone.mlx4j.core.DType;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class NativeShapesTest {
    @Test
    void countsElementsAndBytes() {
        assertEquals(1, NativeShapes.elementCount(new int[0]));
        assertEquals(6, NativeShapes.elementCount(new int[] {2, 3}));
        assertEquals(24, NativeShapes.byteCount(new int[] {2, 3}, DType.FLOAT32));
        assertEquals(48, NativeShapes.byteCount(new int[] {2, 3}, DType.FLOAT64));
    }

    @Test
    void rejectsNegativeDimensionsBeforeLoadingNativeCode() {
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> NativeShapes.elementCount(new int[] {2, -1}));
        assertEquals("shape dimensions must be non-negative: -1", exception.getMessage());
    }

    @Test
    void rejectsByteCountMismatchBeforeLoadingNativeCode() {
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> NativeShapes.requireDataSize(new int[] {2, 2}, DType.FLOAT32, 8));
        assertEquals("data has 8 bytes, but shape and dtype require 16", exception.getMessage());
    }

    @Test
    void rejectsElementCountOverflowBeforeLoadingNativeCode() {
        assertThrows(IllegalArgumentException.class,
                () -> NativeShapes.elementCount(
                        new int[] {Integer.MAX_VALUE, Integer.MAX_VALUE, Integer.MAX_VALUE}));
    }

    @Test
    void rejectsByteCountOverflowBeforeLoadingNativeCode() {
        assertThrows(IllegalArgumentException.class,
                () -> NativeShapes.byteCount(
                        new int[] {Integer.MAX_VALUE, Integer.MAX_VALUE}, DType.FLOAT64));
    }
}
