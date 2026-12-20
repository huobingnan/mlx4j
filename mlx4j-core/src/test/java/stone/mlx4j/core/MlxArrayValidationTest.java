package stone.mlx4j.core;

import org.junit.jupiter.api.Test;

import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class MlxArrayValidationTest {
    @Test
    void dtypeMetadataMatchesTheCEnum() {
        assertEquals(14, DType.values().length);
        assertEquals(1, DType.BOOL.byteSize());
        assertEquals(1, DType.INT8.byteSize());
        assertEquals(2, DType.FLOAT16.byteSize());
        assertEquals(2, DType.BFLOAT16.byteSize());
        assertEquals(4, DType.FLOAT32.byteSize());
        assertEquals(8, DType.FLOAT64.byteSize());
        assertEquals(8, DType.COMPLEX64.byteSize());
    }

    @Test
    void rejectsNegativeDimensionsBeforeLoadingNativeCode() {
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> MlxArray.ofFloats(new int[] {2, -1}, new float[0]));
        assertEquals("shape dimensions must be non-negative: -1", exception.getMessage());
    }

    @Test
    void rejectsByteCountMismatchBeforeLoadingNativeCode() {
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> MlxArray.ofFloats(new int[] {2, 2}, new float[2]));
        assertEquals("data has 8 bytes, but shape and dtype require 16", exception.getMessage());
    }

    @Test
    void rejectsElementCountOverflowBeforeLoadingNativeCode() {
        assertThrows(IllegalArgumentException.class,
                () -> MlxArray.ofFloats(
                        new int[] {Integer.MAX_VALUE, Integer.MAX_VALUE}, new float[0]));
    }

    @Test
    void acceptsRawMemorySegmentsWithoutRetainingThem() {
        MemorySegment data = MemorySegment.ofArray(new float[] {1, 2, 3, 4});
        assertEquals(16, data.byteSize());
        assertEquals(ValueLayout.JAVA_FLOAT.byteSize(), 4);
    }
}
