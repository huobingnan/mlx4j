package stone.mlx4j.core;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("native")
class MlxArrayOperationsNativeTest {
    @Test
    void handlesScalarsAndZeroLengthArrays() {
        try (MlxSession session = MlxSession.cpu()) {
            MlxArray scalar = session.floats(new int[0], new float[] {2.5f});
            MlxArray empty = session.floats(new int[] {0, 3}, new float[0]);
            assertArrayEquals(new int[0], scalar.shape());
            assertEquals(0, scalar.ndim());
            assertEquals(1, scalar.size());
            assertEquals(4, scalar.nbytes());
            assertArrayEquals(new float[] {2.5f}, scalar.toFloatArray());

            assertArrayEquals(new int[] {0, 3}, empty.shape());
            assertEquals(2, empty.ndim());
            assertEquals(0, empty.size());
            assertEquals(0, empty.nbytes());
            assertArrayEquals(new byte[0], empty.toByteArray());
            empty.eval();
        }
    }

    @Test
    void typedFactoriesAndRawBytesCoverAllElementTypes() {
        try (MlxSession session = MlxSession.cpu()) {
            MlxArray floats = session.floats(new int[] {2}, new float[] {1.5f, -2f});
            MlxArray doubles = session.doubles(new int[] {2}, new double[] {1.5, -2});
            MlxArray ints = session.ints(new int[] {2}, new int[] {7, -9});
            MlxArray longs = session.longs(new int[] {2}, new long[] {1L << 40, -9});
            MlxArray booleans = session.booleans(new int[] {2}, new boolean[] {true, false});
            MlxArray bytes = session.array(DType.UINT16, new int[] {2}, new byte[] {1, 0, 2, 0});
            assertArrayEquals(new float[] {1.5f, -2f}, floats.toFloatArray());
            assertEquals(DType.FLOAT64, doubles.dtype());
            assertEquals(16, doubles.nbytes());
            assertEquals(DType.INT32, ints.dtype());
            assertEquals(DType.INT64, longs.dtype());
            assertArrayEquals(new byte[] {1, 0}, booleans.toByteArray());
            assertEquals(DType.UINT16, bytes.dtype());
            assertEquals(4, bytes.nbytes());
        }
    }

    @Test
    void typedReadersCoverTheCommonElementTypes() {
        try (MlxSession session = MlxSession.cpu()) {
            MlxArray doubles = session.doubles(new int[] {2}, new double[] {1.5, -2});
            MlxArray ints = session.ints(new int[] {2}, new int[] {7, -9});
            MlxArray longs = session.longs(new int[] {2}, new long[] {1L << 40, -9});
            MlxArray booleans = session.booleans(new int[] {2}, new boolean[] {true, false});

            assertArrayEquals(new double[] {1.5, -2}, doubles.toDoubleArray());
            assertArrayEquals(new int[] {7, -9}, ints.toIntArray());
            assertArrayEquals(new long[] {1L << 40, -9}, longs.toLongArray());
            assertArrayEquals(new boolean[] {true, false}, booleans.toBooleanArray());

            assertThrows(IllegalArgumentException.class, () -> ints.toFloatArray());
            assertThrows(IllegalArgumentException.class, () -> doubles.toIntArray());
            assertThrows(IllegalArgumentException.class, () -> longs.toBooleanArray());
        }
    }

    @Test
    void resultGraphSurvivesClosingItsInputs() {
        try (MlxSession session = MlxSession.cpu()) {
            MlxArray result;
            try (MlxArray a = session.floats(new int[] {2}, new float[] {1, 2});
                 MlxArray b = session.floats(new int[] {2}, new float[] {10, 20})) {
                result = a.add(b);
            }
            try (result) {
                assertArrayEquals(new int[] {2}, result.shape());
                assertArrayEquals(new float[] {11, 22}, result.toFloatArray());
            }
        }
    }

    @Test
    void reshapeAndTransposeFollowMlxLayoutRules() {
        try (MlxSession session = MlxSession.cpu()) {
            MlxArray source = session.floats(new int[] {2, 3}, new float[] {0, 1, 2, 3, 4, 5});
            MlxArray reshaped = source.reshape(2, -1);
            MlxArray transposed = source.transpose();
            MlxArray flattened = source.reshape(-1);
            assertArrayEquals(new int[] {2, 3}, reshaped.shape());
            assertArrayEquals(new float[] {0, 1, 2, 3, 4, 5}, reshaped.toFloatArray());
            assertArrayEquals(new int[] {3, 2}, transposed.shape());
            assertArrayEquals(new float[] {0, 3, 1, 4, 2, 5}, transposed.toFloatArray());
            assertArrayEquals(new int[] {6}, flattened.shape());
            assertTrue(flattened.size() == 6);
            assertThrows(IllegalArgumentException.class, () -> source.reshape(-2));
            assertThrows(IllegalArgumentException.class, () -> source.reshape(-1, -1));
        }
    }

    @Test
    void sumSupportsAllAxesAndSingleAxisForms() {
        try (MlxSession session = MlxSession.cpu()) {
            MlxArray data = session.floats(new int[] {2, 2}, new float[] {1, 2, 3, 4});
            MlxArray total = data.sum();
            MlxArray kept = data.sum(true);
            MlxArray columns = data.sum(0, false);
            MlxArray rows = data.sum(1, true);
            assertArrayEquals(new int[0], total.shape());
            assertArrayEquals(new float[] {10}, total.toFloatArray());
            assertArrayEquals(new int[] {1, 1}, kept.shape());
            assertArrayEquals(new float[] {10}, kept.toFloatArray());
            assertArrayEquals(new int[] {2}, columns.shape());
            assertArrayEquals(new float[] {4, 6}, columns.toFloatArray());
            assertArrayEquals(new int[] {2, 1}, rows.shape());
            assertArrayEquals(new float[] {3, 7}, rows.toFloatArray());
        }
    }

    @Test
    void softmaxDistinguishesAllAxesFromOneAxis() {
        try (MlxSession session = MlxSession.cpu()) {
            MlxArray logits = session.floats(new int[] {2, 2}, new float[] {-0.25f, 5.5f, 1.25f, 10.75f});
            MlxArray all = logits.softmax();
            MlxArray rows = logits.softmax(-1);
            double normalizer = Math.exp(-0.25) + Math.exp(5.5) + Math.exp(1.25) + Math.exp(10.75);
            assertArrayEquals(new float[] {
                    (float) (Math.exp(-0.25) / normalizer),
                    (float) (Math.exp(5.5) / normalizer),
                    (float) (Math.exp(1.25) / normalizer),
                    (float) (Math.exp(10.75) / normalizer)
            }, all.toFloatArray(), 1e-6f);
            double firstRow = Math.exp(-0.25) + Math.exp(5.5);
            double secondRow = Math.exp(1.25) + Math.exp(10.75);
            assertArrayEquals(new float[] {
                    (float) (Math.exp(-0.25) / firstRow),
                    (float) (Math.exp(5.5) / firstRow),
                    (float) (Math.exp(1.25) / secondRow),
                    (float) (Math.exp(10.75) / secondRow)
            }, rows.toFloatArray(), 1e-6f);
        }
    }

    @Test
    @SuppressWarnings("try")
    void deviceAndStreamMetadataRemainValidAfterDeviceClose() {
        try (MlxDevice cpu = MlxDevice.cpu();
             MlxDevice gpu = MlxDevice.gpu();
             MlxDevice equivalentCpu = MlxDevice.of(DeviceType.CPU, 0)) {
            assertEquals(DeviceType.CPU, cpu.type());
            assertEquals(0, cpu.index());
            assertEquals(DeviceType.GPU, gpu.type());
            assertEquals(0, gpu.index());
            assertEquals(DeviceType.CPU, equivalentCpu.type());

            MlxStream stream = MlxStream.onDevice(cpu);
            cpu.close();
            try (stream) {
                stream.synchronize();
                assertEquals(DeviceType.CPU, stream.device().type());
            }
        }
        assertThrows(IllegalArgumentException.class, () -> MlxDevice.of(DeviceType.CPU, -1));
    }

    @Test
    void typedReadRejectsADifferentDtype() {
        try (MlxSession session = MlxSession.cpu()) {
            MlxArray ints = session.ints(new int[] {2}, new int[] {1, 2});
            assertThrows(IllegalArgumentException.class, () -> ints.toFloatArray());
            assertArrayEquals(new byte[] {1, 0, 0, 0, 2, 0, 0, 0}, ints.toByteArray());
        }
    }
}
