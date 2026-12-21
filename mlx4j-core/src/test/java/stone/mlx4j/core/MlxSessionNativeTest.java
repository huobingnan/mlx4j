package stone.mlx4j.core;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("native")
class MlxSessionNativeTest {
    @Test
    void sessionExposesItsDeviceAndStream() {
        try (MlxSession session = MlxSession.cpu()) {
            assertEquals(DeviceType.CPU, session.deviceType());
            assertEquals(0, session.deviceIndex());
            try (MlxDevice device = session.device();
                 MlxStream stream = session.stream()) {
                assertEquals(DeviceType.CPU, device.type());
                assertEquals(DeviceType.CPU, stream.device().type());
            }
            session.synchronize();
        }
    }

    @Test
    void closingTheSessionReleasesEverythingItCreated() {
        MlxSession session = MlxSession.cpu();
        MlxArray array = session.floats(new int[] {1}, new float[] {1});
        MlxString text = session.string("value");
        MlxArrayVector vector = session.arrayVector(array);
        session.close();
        session.close();

        assertTrue(session.isClosed());
        assertTrue(array.isClosed());
        assertTrue(text.isClosed());
        assertTrue(vector.isClosed());
    }

    @Test
    void combiningArraysFromDifferentDevicesIsRejected() {
        try (MlxSession cpu = MlxSession.cpu();
             MlxSession gpu = MlxSession.gpu()) {
            MlxArray cpuArray = cpu.floats(new int[] {2}, new float[] {1, 2});
            MlxArray gpuArray = gpu.floats(new int[] {2}, new float[] {3, 4});
            IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                    () -> cpuArray.add(gpuArray));
            assertTrue(exception.getMessage().contains("cpu"), exception.getMessage());
            assertTrue(exception.getMessage().contains("gpu"), exception.getMessage());
        }
    }

    @Test
    void combiningArraysFromDifferentDeviceIndexesIsRejected() {
        try (MlxSession first = MlxSession.of(DeviceType.CPU, 0);
             MlxSession second = MlxSession.of(DeviceType.CPU, 1)) {
            MlxArray left = first.floats(new int[] {2}, new float[] {1, 2});
            MlxArray right = second.floats(new int[] {2}, new float[] {3, 4});
            IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                    () -> left.add(right));
            assertTrue(exception.getMessage().contains("cpu[0]"), exception.getMessage());
            assertTrue(exception.getMessage().contains("cpu[1]"), exception.getMessage());
        }
    }

    @Test
    void arraysFromDifferentSessionsOnTheSameDeviceCombine() {
        try (MlxSession first = MlxSession.cpu();
             MlxSession second = MlxSession.cpu()) {
            MlxArray left = first.floats(new int[] {2}, new float[] {1, 2});
            MlxArray right = second.floats(new int[] {2}, new float[] {10, 20});
            MlxArray sum = left.add(right);
            assertArrayEquals(new float[] {11, 22}, sum.toFloatArray());
            assertEquals(first, sum.session());
        }
    }

    @Test
    void creationOperationsProduceTheExpectedValues() {
        try (MlxSession session = MlxSession.cpu()) {
            MlxArray zeros = session.zeros(2, 3);
            assertArrayEquals(new int[] {2, 3}, zeros.shape());
            assertEquals(DType.FLOAT32, zeros.dtype());
            assertArrayEquals(new float[] {0, 0, 0, 0, 0, 0}, zeros.toFloatArray());

            MlxArray ones = session.ones(4);
            assertArrayEquals(new float[] {1, 1, 1, 1}, ones.toFloatArray());

            MlxArray full = session.full(new int[] {2, 2}, 2.5f);
            assertArrayEquals(new float[] {2.5f, 2.5f, 2.5f, 2.5f}, full.toFloatArray());

            MlxArray range = session.arange(0, 5, 1);
            assertArrayEquals(new float[] {0, 1, 2, 3, 4}, range.toFloatArray());

            MlxArray spaced = session.linspace(0, 1, 3);
            assertArrayEquals(new float[] {0f, 0.5f, 1f}, spaced.toFloatArray(), 1e-6f);

            MlxArray integerZeros = session.zeros(DType.INT32, 2);
            assertEquals(DType.INT32, integerZeros.dtype());
            assertArrayEquals(new int[] {0, 0}, integerZeros.toIntArray());
        }
    }

    @Test
    void creationOperationsMatchOnCpuAndGpu() {
        for (MlxSession session : new MlxSession[] {MlxSession.cpu(), MlxSession.gpu()}) {
            try (session) {
                assertArrayEquals(new float[] {0, 0, 0, 0, 0, 0}, session.zeros(2, 3).toFloatArray());
                assertArrayEquals(new float[] {1, 1, 1, 1}, session.ones(4).toFloatArray());
                assertArrayEquals(new float[] {2.5f, 2.5f, 2.5f, 2.5f},
                        session.full(new int[] {2, 2}, 2.5f).toFloatArray());
                assertArrayEquals(new float[] {0, 1, 2, 3, 4}, session.arange(0, 5, 1).toFloatArray());
                assertArrayEquals(new float[] {0f, 0.5f, 1f},
                        session.linspace(0, 1, 3).toFloatArray(), 1e-6f);
            }
        }
    }

    @Test
    void sessionOwnsContainersAndStrings() {        MlxSession session = MlxSession.cpu();
        MlxArray array = session.floats(new int[] {1}, new float[] {1});
        MlxArrayVector vector = session.arrayVector(array);
        MlxArrayVectorVector nested = session.arrayVectorVector(vector);
        MlxIntVector ints = session.intVector(1, 2, 3);
        MlxStringVector strings = session.stringVector("a", "b");
        MlxStringArrayMap arrays = session.stringArrayMap();
        MlxStringStringMap values = session.stringStringMap();
        MlxString text = session.string("text");

        assertEquals(1, vector.size());
        assertEquals(1, nested.size());
        assertArrayEquals(new int[] {1, 2, 3}, ints.toIntArray());
        assertEquals(List.of("a", "b"), strings.toList());
        assertTrue(arrays.entries().isEmpty());
        assertTrue(values.entries().isEmpty());
        assertEquals("text", text.value());

        assertFalse(vector.isClosed());
        session.close();
        assertTrue(vector.isClosed());
        assertTrue(nested.isClosed());
        assertTrue(ints.isClosed());
        assertTrue(strings.isClosed());
        assertTrue(arrays.isClosed());
        assertTrue(values.isClosed());
        assertTrue(text.isClosed());
    }

    @Test
    void releasingToAMarkDropsLaterValuesAndKeepsEarlierOnes() {
        try (MlxSession session = MlxSession.cpu()) {
            MlxArray kept = session.floats(new int[] {1}, new float[] {1});
            int mark = session.mark();
            MlxArray dropped = session.floats(new int[] {1}, new float[] {2});
            MlxArray derived = dropped.multiply(kept);

            assertFalse(dropped.isClosed());
            session.releaseTo(mark);

            assertFalse(kept.isClosed());
            assertTrue(dropped.isClosed());
            assertTrue(derived.isClosed());
            assertThrows(IllegalStateException.class, () -> dropped.shape());
            assertThrows(IllegalStateException.class, () -> derived.toFloatArray());
            assertArrayEquals(new float[] {1}, kept.toFloatArray());
        }
    }

    @Test
    void releasingToAMarkKeepsTheLiveSetStableAcrossSteps() {
        try (MlxSession session = MlxSession.cpu()) {
            MlxArray kept = session.floats(new int[] {1}, new float[] {1});
            int afterSetup = session.trackedHandles();

            for (int step = 0; step < 200; step++) {
                int mark = session.mark();
                MlxArray value = session.floats(new int[] {2}, new float[] {step, step});
                assertArrayEquals(new float[] {step, step}, value.multiply(kept).toFloatArray());
                session.releaseTo(mark);
            }

            assertEquals(afterSetup, session.trackedHandles());
            assertFalse(kept.isClosed());
        }
    }

    @Test
    void releasingToTheSameMarkTwiceIsHarmless() {
        try (MlxSession session = MlxSession.cpu()) {
            MlxArray kept = session.floats(new int[] {1}, new float[] {1});
            int mark = session.mark();
            session.floats(new int[] {1}, new float[] {2});
            session.releaseTo(mark);
            int after = session.trackedHandles();
            session.releaseTo(mark);
            assertEquals(after, session.trackedHandles());
            assertFalse(kept.isClosed());
        }
    }

    @Test
    void releasingToAnOutOfRangeMarkIsRejected() {
        try (MlxSession session = MlxSession.cpu()) {
            session.floats(new int[] {1}, new float[] {1});
            assertThrows(IllegalArgumentException.class, () -> session.releaseTo(-1));
            assertThrows(IllegalArgumentException.class, () -> session.releaseTo(99));
        }
    }

    @Test
    void usingAClosedSessionFailsBeforeAnyNativeCall() {
        MlxSession session = MlxSession.cpu();
        MlxArray array = session.floats(new int[] {2}, new float[] {1, 2});
        session.close();

        assertThrows(IllegalStateException.class, session::mark);
        assertThrows(IllegalStateException.class, () -> session.releaseTo(0));
        assertThrows(IllegalStateException.class, session::trackedHandles);
        assertThrows(IllegalStateException.class, () -> session.floats(new int[] {1}, new float[] {1}));
        assertThrows(IllegalStateException.class, () -> session.scalar(1));
        assertThrows(IllegalStateException.class, () -> session.zeros(2));
        assertThrows(IllegalStateException.class, session::synchronize);
        assertThrows(IllegalStateException.class, () -> array.add(array));
        assertThrows(IllegalStateException.class, array::shape);
    }

    @Test
    void valuesReadOutOfContainersBelongToTheSession() {
        MlxSession session = MlxSession.cpu();
        MlxStringArrayMap map = session.stringArrayMap();
        map.put("k", session.floats(new int[] {1}, new float[] {1}));
        MlxArray found = map.find("k").orElseThrow();
        assertFalse(found.isClosed());
        session.close();
        assertTrue(found.isClosed());
    }
}
