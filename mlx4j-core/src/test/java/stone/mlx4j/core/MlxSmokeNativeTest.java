package stone.mlx4j.core;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.lang.foreign.MemorySegment;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("native")
class MlxSmokeNativeTest {
    @Test
    void loadsPinnedRuntimeAndReportsItsVersion() {
        Mlx.initialize();
        assertEquals("0.30.1", Mlx.runtimeVersion());
    }

    @Test
    void createsEvalsAndReadsAnArray() {
        try (MlxStream stream = MlxStream.cpu();
             MlxArray array = MlxArray.ofFloats(new int[] {2, 2}, new float[] {1, 2, 3, 4})) {
            assertEquals(DType.FLOAT32, array.dtype());
            assertArrayEquals(new int[] {2, 2}, array.shape());
            assertEquals(2, array.ndim());
            assertEquals(4, array.size());
            assertEquals(16, array.nbytes());
            assertArrayEquals(new float[] {1, 2, 3, 4}, array.toFloatArray(stream));
        }
    }

    @Test
    void performsABinaryOperationAndCopiesTheResult() {
        try (MlxStream stream = MlxStream.cpu();
             MlxArray a = MlxArray.ofFloats(new int[] {2, 2}, new float[] {1, 2, 3, 4});
             MlxArray b = MlxArray.ofFloats(new int[] {2, 2}, new float[] {10, 20, 30, 40});
             MlxArray result = a.multiply(b, stream)) {
            assertArrayEquals(new float[] {10, 40, 90, 160}, result.toFloatArray(stream));
        }
    }

    @Test
    void nativeErrorsBecomeExceptionsInsteadOfExitingTheJvm() {
        try (MlxStream stream = MlxStream.cpu();
             MlxArray array = MlxArray.ofFloats(new int[] {2, 2}, new float[] {1, 2, 3, 4})) {
            MlxNativeException exception = assertThrows(MlxNativeException.class, () -> {
                try (MlxArray invalid = array.reshape(stream, 3)) {
                    invalid.eval();
                }
            });
            assertTrue(exception.nativeMessage() != null && !exception.nativeMessage().isBlank());
            try (MlxArray reshaped = array.reshape(stream, 2, 2)) {
                assertArrayEquals(new int[] {2, 2}, reshaped.shape());
            }
            try (MlxArray again = array.add(array, stream)) {
                assertArrayEquals(new float[] {2, 4, 6, 8}, again.toFloatArray(stream));
            }
        }
    }

    @Test
    void computesAnEndToEndGraphOnCpuAndGpu() {
        float[] x = {1, 2, 3, 4, 5, 6};
        float[] w = {0.5f, -0.5f, 1f, 0.25f, -1f, 2f};
        float[] b = {0.25f, -0.5f};
        for (MlxStream stream : new MlxStream[] {MlxStream.cpu(), MlxStream.gpu()}) {
            try (stream;
                MlxArray xArray = MlxArray.ofFloats(new int[] {2, 3}, x);
                 MlxArray wArray = MlxArray.ofFloats(new int[] {3, 2}, w);
                 MlxArray bArray = MlxArray.ofFloats(new int[] {2}, b);
                 MlxArray product = xArray.matmul(wArray, stream);
                 MlxArray logits = product.add(bArray, stream);
                 MlxArray probabilities = logits.softmax(-1, stream)) {
                float[] actual = probabilities.toFloatArray(stream);
                float[] expectedLogits = {-0.25f, 5.5f, 1.25f, 10.75f};
                assertArrayEquals(new float[] {
                        (float) (Math.exp(expectedLogits[0])
                                / (Math.exp(expectedLogits[0]) + Math.exp(expectedLogits[1]))),
                        (float) (Math.exp(expectedLogits[1])
                                / (Math.exp(expectedLogits[0]) + Math.exp(expectedLogits[1]))),
                        (float) (Math.exp(expectedLogits[2])
                                / (Math.exp(expectedLogits[2]) + Math.exp(expectedLogits[3]))),
                        (float) (Math.exp(expectedLogits[3])
                                / (Math.exp(expectedLogits[2]) + Math.exp(expectedLogits[3])))
                }, actual, 1e-6f);
            }
        }
    }

    @Test
    void readsAllDtypesThroughRawBytes() {
        for (DType dtype : DType.values()) {
            byte[] data = new byte[2 * dtype.byteSize()];
            for (int i = 0; i < data.length; i++) {
                data[i] = (byte) (i + 1);
            }
            if (dtype == DType.BOOL) {
                data[0] = 0;
                data[1] = 1;
            }
            try (MlxStream stream = MlxStream.cpu();
                 MlxArray array = MlxArray.of(dtype, new int[] {2}, MemorySegment.ofArray(data))) {
                assertEquals(dtype, array.dtype());
                assertEquals(data.length, array.nbytes());
                assertArrayEquals(data, array.toByteArray(stream), dtype.name());
            }
        }
    }
}
