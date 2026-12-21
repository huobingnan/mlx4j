package stone.mlx4j.core;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.lang.foreign.MemorySegment;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("native")
class MlxArrayMetadataNativeTest {
    @Test
    void reportsItemsizeStridesAndDims() {
        try (MlxArray array = MlxArray.ofFloats(
                     new int[] {2, 3}, new float[] {1, 2, 3, 4, 5, 6})) {
            assertEquals(4, array.itemsize());
            assertArrayEquals(new long[] {3, 1}, array.strides());
            assertEquals(2, array.dim(0));
            assertEquals(3, array.dim(1));
            assertTrue(array.describe().contains("dtype=float32"), array.describe());
            assertTrue(array.isAvailable());
            assertTrue(array.isContiguous());
            assertTrue(array.isRowContiguous());
            assertFalse(array.isColContiguous());
            assertThrows(MlxNativeException.class, () -> array.dim(7));
        }
    }

    @Test
    void lazyArraysBecomeAvailableAfterEvaluation() {
        try (MlxStream stream = MlxStream.cpu();
             MlxArray array = MlxArray.ofFloats(new int[] {2}, new float[] {1, 2});
             MlxArray lazy = array.add(array, stream)) {
            assertFalse(lazy.isAvailable());
            lazy.eval();
            assertTrue(lazy.isAvailable());
            lazy.waitForResult();
            assertTrue(lazy.isAvailable());
        }
    }

    @Test
    void evaluatedTransposeIsColumnContiguousWithSwappedStrides() {
        try (MlxStream stream = MlxStream.cpu();
             MlxArray array = MlxArray.ofFloats(
                     new int[] {2, 3}, new float[] {1, 2, 3, 4, 5, 6});
             MlxArray transposed = array.transpose(stream)) {
            transposed.eval();
            assertArrayEquals(new int[] {3, 2}, transposed.shape());
            assertArrayEquals(new long[] {1, 3}, transposed.strides());
            assertTrue(transposed.isContiguous());
            assertFalse(transposed.isRowContiguous());
            assertTrue(transposed.isColContiguous());
        }
    }

    @Test
    void readsScalarItemsForEveryDtype() {
        try (MlxArray bool = MlxArray.ofBooleans(new int[0], new boolean[] {true});
             MlxArray uint8 = MlxArray.of(
                     DType.UINT8, new int[0], MemorySegment.ofArray(new byte[] {(byte) 0xFF}));
             MlxArray uint16 = MlxArray.of(DType.UINT16, new int[0], shortBytes(0xFFFF));
             MlxArray uint32 = MlxArray.of(DType.UINT32, new int[0], intBytes(0xFFFFFFFF));
             MlxArray uint64 = MlxArray.of(DType.UINT64, new int[0], longBytes(1L << 40));
             MlxArray int8 = MlxArray.of(
                     DType.INT8, new int[0], MemorySegment.ofArray(new byte[] {(byte) -3}));
             MlxArray int16 = MlxArray.of(DType.INT16, new int[0], shortBytes(-300));
             MlxArray int32 = MlxArray.ofInts(new int[0], new int[] {-7});
             MlxArray int64 = MlxArray.ofLongs(new int[0], new long[] {1L << 40});
             MlxArray float16 = MlxArray.of(DType.FLOAT16, new int[0], shortBytes(0x3E00));
             MlxArray float32 = MlxArray.ofFloats(new int[0], new float[] {2.5f});
             MlxArray float64 = MlxArray.ofDoubles(new int[0], new double[] {-1.25});
             MlxArray bfloat16 = MlxArray.of(DType.BFLOAT16, new int[0], shortBytes(0x3FC0));
             MlxArray complex = MlxArray.of(
                     DType.COMPLEX64, new int[0], intBytes(0x3FC00000, 0x40000000))) {
            assertTrue(bool.itemBoolean());
            assertEquals(255, uint8.itemUInt8());
            assertEquals(65535, uint16.itemUInt16());
            assertEquals(4294967295L, uint32.itemUInt32());
            assertEquals(1L << 40, uint64.itemUInt64());
            assertEquals(-3, int8.itemInt8());
            assertEquals(-300, int16.itemInt16());
            assertEquals(-7, int32.itemInt32());
            assertEquals(1L << 40, int64.itemInt64());
            assertEquals(1.5f, float16.itemFloat16());
            assertEquals(2.5f, float32.itemFloat32());
            assertEquals(-1.25, float64.itemFloat64());
            assertEquals(1.5f, bfloat16.itemBfloat16());
            assertArrayEquals(new float[] {1.5f, 2f}, complex.itemComplex64());
        }
    }

    @Test
    void itemAccessorsRejectNonScalarArrays() {
        try (MlxArray array = MlxArray.ofFloats(new int[] {2}, new float[] {1, 2})) {
            assertThrows(MlxNativeException.class, array::itemFloat32);
        }
    }

    @Test
    void scalarConstructorsProduceZeroDimensionalArrays() {
        try (MlxArray bool = MlxArray.ofScalar(true);
             MlxArray int32 = MlxArray.ofScalar(-7);
             MlxArray float32 = MlxArray.ofScalar(2.5f);
             MlxArray float64 = MlxArray.ofScalar(-1.25);
             MlxArray complex = MlxArray.ofComplex(1.5f, -2f)) {
            assertEquals(DType.BOOL, bool.dtype());
            assertEquals(0, bool.ndim());
            assertTrue(bool.itemBoolean());
            assertEquals(DType.INT32, int32.dtype());
            assertEquals(-7, int32.itemInt32());
            assertEquals(DType.FLOAT32, float32.dtype());
            assertEquals(2.5f, float32.itemFloat32());
            assertEquals(DType.FLOAT64, float64.dtype());
            assertEquals(-1.25, float64.itemFloat64());
            assertEquals(DType.COMPLEX64, complex.dtype());
            assertArrayEquals(new float[] {1.5f, -2f}, complex.itemComplex64());
        }
    }

    @Test
    void metadataLayoutAndItemReadsMatchOnCpuAndGpu() {
        for (MlxStream stream : new MlxStream[] {MlxStream.cpu(), MlxStream.gpu()}) {
            try (stream;
                 MlxArray array = MlxArray.ofFloats(
                         new int[] {2, 3}, new float[] {1, 2, 3, 4, 5, 6});
                 MlxArray transposed = array.transpose(stream);
                 MlxArray lazy = array.add(array, stream);
                 MlxArray scalar = MlxArray.ofScalar(2.5f)) {
                assertEquals(4, array.itemsize());
                assertArrayEquals(new long[] {3, 1}, array.strides());
                assertEquals(2, array.dim(0));
                assertEquals(3, array.dim(1));
                assertTrue(array.isContiguous());
                assertTrue(array.isRowContiguous());
                assertFalse(array.isColContiguous());

                transposed.eval();
                assertArrayEquals(new int[] {3, 2}, transposed.shape());
                assertArrayEquals(new long[] {1, 3}, transposed.strides());
                assertTrue(transposed.isContiguous());
                assertFalse(transposed.isRowContiguous());
                assertTrue(transposed.isColContiguous());

                assertFalse(lazy.isAvailable());
                lazy.eval();
                assertTrue(lazy.isAvailable());
                lazy.waitForResult();
                assertArrayEquals(new float[] {2, 4, 6, 8, 10, 12}, lazy.toFloatArray(stream));

                assertEquals(2.5f, scalar.itemFloat32());
            }
        }
    }

    private static MemorySegment shortBytes(int value) {
        return MemorySegment.ofArray(
                ByteBuffer.allocate(2).order(ByteOrder.nativeOrder()).putShort((short) value).array());
    }

    private static MemorySegment intBytes(int value) {
        return MemorySegment.ofArray(
                ByteBuffer.allocate(4).order(ByteOrder.nativeOrder()).putInt(value).array());
    }

    private static MemorySegment intBytes(int first, int second) {
        return MemorySegment.ofArray(ByteBuffer.allocate(8)
                .order(ByteOrder.nativeOrder()).putInt(first).putInt(second).array());
    }

    private static MemorySegment longBytes(long value) {
        return MemorySegment.ofArray(
                ByteBuffer.allocate(8).order(ByteOrder.nativeOrder()).putLong(value).array());
    }
}
