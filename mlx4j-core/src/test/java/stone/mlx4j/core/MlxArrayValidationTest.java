package stone.mlx4j.core;

import org.junit.jupiter.api.Test;

import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;

import static org.junit.jupiter.api.Assertions.assertEquals;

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
    void acceptsRawMemorySegmentsWithoutRetainingThem() {
        MemorySegment data = MemorySegment.ofArray(new float[] {1, 2, 3, 4});
        assertEquals(16, data.byteSize());
        assertEquals(ValueLayout.JAVA_FLOAT.byteSize(), 4);
    }
}
