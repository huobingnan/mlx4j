package stone.mlx4j.core.internal;

import stone.mlx4j.core.DType;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DTypeCodeTest {
    @Test
    void literalNativeEnumNumbersAreStable() {
        Map<DType, Integer> expected = new LinkedHashMap<>();
        expected.put(DType.BOOL, 0);
        expected.put(DType.UINT8, 1);
        expected.put(DType.UINT16, 2);
        expected.put(DType.UINT32, 3);
        expected.put(DType.UINT64, 4);
        expected.put(DType.INT8, 5);
        expected.put(DType.INT16, 6);
        expected.put(DType.INT32, 7);
        expected.put(DType.INT64, 8);
        expected.put(DType.FLOAT16, 9);
        expected.put(DType.FLOAT32, 10);
        expected.put(DType.FLOAT64, 11);
        expected.put(DType.BFLOAT16, 12);
        expected.put(DType.COMPLEX64, 13);

        expected.forEach((dtype, code) -> {
            assertEquals(code, DTypeCode.of(dtype));
            assertEquals(dtype, DTypeCode.fromC(code));
        });
    }
}
