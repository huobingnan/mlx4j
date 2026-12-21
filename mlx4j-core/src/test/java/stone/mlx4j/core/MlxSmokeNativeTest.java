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
        try (MlxSession session = MlxSession.cpu()) {
            MlxArray array = session.floats(new int[] {2, 2}, new float[] {1, 2, 3, 4});
            assertEquals(DType.FLOAT32, array.dtype());
            assertArrayEquals(new int[] {2, 2}, array.shape());
            assertEquals(2, array.ndim());
            assertEquals(4, array.size());
            assertEquals(16, array.nbytes());
            assertArrayEquals(new float[] {1, 2, 3, 4}, array.toFloatArray());
        }
    }

    @Test
    void performsABinaryOperationAndCopiesTheResult() {
        try (MlxSession session = MlxSession.cpu()) {
            MlxArray a = session.floats(new int[] {2, 2}, new float[] {1, 2, 3, 4});
            MlxArray b = session.floats(new int[] {2, 2}, new float[] {10, 20, 30, 40});
            MlxArray result = a.multiply(b);
            assertArrayEquals(new float[] {10, 40, 90, 160}, result.toFloatArray());
        }
    }

    @Test
    void nativeErrorsBecomeExceptionsInsteadOfExitingTheJvm() {
        try (MlxSession session = MlxSession.cpu()) {
            MlxArray array = session.floats(new int[] {2, 2}, new float[] {1, 2, 3, 4});
            MlxNativeException exception = assertThrows(MlxNativeException.class, () -> {
                try (MlxArray invalid = array.reshape(3)) {
                    invalid.eval();
                }
            });
            assertTrue(exception.nativeMessage() != null && !exception.nativeMessage().isBlank());
            try (MlxArray reshaped = array.reshape(2, 2)) {
                assertArrayEquals(new int[] {2, 2}, reshaped.shape());
            }
            try (MlxArray again = array.add(array)) {
                assertArrayEquals(new float[] {2, 4, 6, 8}, again.toFloatArray());
            }
        }
    }

    @Test
    void computesAnEndToEndGraphOnCpuAndGpu() {
        float[] x = {1, 2, 3, 4, 5, 6};
        float[] w = {0.5f, -0.5f, 1f, 0.25f, -1f, 2f};
        float[] b = {0.25f, -0.5f};
        for (MlxSession session : new MlxSession[] {MlxSession.cpu(), MlxSession.gpu()}) {
            try (session) {
                MlxArray xArray = session.floats(new int[] {2, 3}, x);
                MlxArray wArray = session.floats(new int[] {3, 2}, w);
                MlxArray bArray = session.floats(new int[] {2}, b);
                MlxArray product = xArray.matmul(wArray);
                MlxArray logits = product.add(bArray);
                MlxArray probabilities = logits.softmax(-1);
                float[] actual = probabilities.toFloatArray();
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
        try (MlxSession session = MlxSession.cpu()) {
            for (DType dtype : DType.values()) {
                byte[] data = new byte[2 * dtype.byteSize()];
                for (int i = 0; i < data.length; i++) {
                    data[i] = (byte) (i + 1);
                }
                if (dtype == DType.BOOL) {
                    data[0] = 0;
                    data[1] = 1;
                }
                MlxArray array = session.array(dtype, new int[] {2}, MemorySegment.ofArray(data));
                assertEquals(dtype, array.dtype());
                assertEquals(data.length, array.nbytes());
                assertArrayEquals(data, array.toByteArray(), dtype.name());
            }
        }
    }
}
