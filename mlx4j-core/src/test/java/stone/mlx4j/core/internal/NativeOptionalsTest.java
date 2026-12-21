package stone.mlx4j.core.internal;

import stone.mlx4j.core.DType;
import stone.mlx4j.core.MlxOptionalDType;
import stone.mlx4j.core.MlxOptionalFloat;
import stone.mlx4j.core.MlxOptionalInt;
import org.junit.jupiter.api.Test;

import java.lang.foreign.Arena;
import java.lang.foreign.MemoryLayout;
import java.lang.foreign.MemorySegment;
import java.util.NoSuchElementException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NativeOptionalsTest {
    @Test
    void layoutsMatchTheDocumentedCStructs() {
        assertEquals(8, FfmLayouts.OPTIONAL_INT.byteSize());
        assertEquals(8, FfmLayouts.OPTIONAL_FLOAT.byteSize());
        assertEquals(8, FfmLayouts.OPTIONAL_DTYPE.byteSize());
        assertEquals(0, FfmLayouts.OPTIONAL_INT.byteOffset(MemoryLayout.PathElement.groupElement("value")));
        assertEquals(4, FfmLayouts.OPTIONAL_INT.byteOffset(MemoryLayout.PathElement.groupElement("has_value")));
        assertEquals(4, FfmLayouts.OPTIONAL_FLOAT.byteOffset(MemoryLayout.PathElement.groupElement("has_value")));
        assertEquals(4, FfmLayouts.OPTIONAL_DTYPE.byteOffset(MemoryLayout.PathElement.groupElement("has_value")));
    }

    @Test
    void presentAndAbsentOptionalsRoundTrip() {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment intPresent = NativeOptionals.encode(arena, MlxOptionalInt.of(-7));
            assertEquals(MlxOptionalInt.of(-7), NativeOptionals.decodeInt(intPresent));

            MemorySegment intAbsent = NativeOptionals.encode(arena, MlxOptionalInt.empty());
            assertFalse(NativeOptionals.decodeInt(intAbsent).hasValue());

            MemorySegment floatPresent = NativeOptionals.encode(arena, MlxOptionalFloat.of(2.5f));
            assertEquals(MlxOptionalFloat.of(2.5f), NativeOptionals.decodeFloat(floatPresent));

            MemorySegment dtypePresent =
                    NativeOptionals.encode(arena, MlxOptionalDType.of(DType.BFLOAT16));
            assertEquals(MlxOptionalDType.of(DType.BFLOAT16),
                    NativeOptionals.decodeDType(dtypePresent));

            MemorySegment dtypeAbsent = NativeOptionals.encode(arena, MlxOptionalDType.empty());
            assertFalse(NativeOptionals.decodeDType(dtypeAbsent).hasValue());
        }
    }

    @Test
    void readingAnAbsentOptionalFails() {
        assertThrows(NoSuchElementException.class, () -> MlxOptionalInt.empty().value());
        assertThrows(NoSuchElementException.class, () -> MlxOptionalFloat.empty().value());
        assertThrows(NoSuchElementException.class, () -> MlxOptionalDType.empty().value());
    }

    @Test
    void equalityIgnoresTheUnusedValueOfAnAbsentOptional() {
        assertTrue(MlxOptionalInt.empty().equals(MlxOptionalInt.empty()));
        assertEquals(MlxOptionalInt.of(3).hashCode(), MlxOptionalInt.of(3).hashCode());
        assertFalse(MlxOptionalInt.of(3).equals(MlxOptionalInt.empty()));
    }
}
