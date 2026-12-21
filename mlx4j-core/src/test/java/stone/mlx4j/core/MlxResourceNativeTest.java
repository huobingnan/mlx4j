package stone.mlx4j.core;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("native")
class MlxResourceNativeTest {
    @Test
    void closeIsIdempotentAndUsingAClosedResourceFailsBeforeNativeAccess() {
        try (MlxSession session = MlxSession.cpu()) {
            MlxArray array = session.floats(new int[] {2}, new float[] {1, 2});
            array.close();
            array.close();
            assertTrue(array.isClosed());
            assertThrows(IllegalStateException.class, array::shape);
            assertThrows(IllegalStateException.class, array::dtype);
            assertThrows(IllegalStateException.class, array::eval);
            assertThrows(IllegalStateException.class, array::toByteArray);
            assertThrows(IllegalStateException.class, () -> array.add(array));
        }
    }

    @Test
    void closingTheSessionReleasesEveryValueItCreated() {
        MlxSession session = MlxSession.cpu();
        MlxArray array = session.floats(new int[] {2}, new float[] {1, 2});
        MlxString text = session.string("value");
        session.close();
        session.close();
        assertTrue(session.isClosed());
        assertTrue(array.isClosed());
        assertTrue(text.isClosed());
        assertThrows(IllegalStateException.class, array::shape);
        assertThrows(IllegalStateException.class, text::value);
        assertThrows(IllegalStateException.class, () -> session.floats(new int[] {1}, new float[] {1}));
        assertThrows(IllegalStateException.class, session::synchronize);
    }

    @Test
    void callsFromMultipleThreadsAreSerializedByTheLifecycleGuard() throws Exception {
        try (MlxSession session = MlxSession.cpu()) {
            MlxArray a = session.floats(new int[] {2}, new float[] {1, 2});
            MlxArray b = session.floats(new int[] {2}, new float[] {10, 20});
            MlxArray shared = a.add(b);
            ExecutorService executor = Executors.newFixedThreadPool(4);
            try (shared) {
                List<Future<float[]>> futures = new ArrayList<>();
                for (int i = 0; i < 12; i++) {
                    futures.add(executor.submit(() -> {
                        try (MlxArray result = shared.add(shared)) {
                            return result.toFloatArray();
                        }
                    }));
                }
                for (Future<float[]> future : futures) {
                    try {
                        assertArrayEquals(new float[] {22, 44}, future.get());
                    } catch (ExecutionException exception) {
                        throw new AssertionError("Worker failed", exception.getCause());
                    }
                }
            } finally {
                executor.shutdownNow();
            }
        }
    }

    @Test
    void repeatedCreationEvaluationAndCloseDoesNotFail() {
        for (int i = 0; i < 1_000; i++) {
            try (MlxSession session = MlxSession.cpu()) {
                MlxArray left = session.floats(new int[] {4}, new float[] {i, i + 1, i + 2, i + 3});
                MlxArray right = session.floats(new int[] {4}, new float[] {1, 2, 3, 4});
                MlxArray sum = left.add(right);
                MlxArray product = left.multiply(sum);
                assertEquals(4, product.size());
                assertEquals(4, product.toFloatArray().length);
            }
        }
    }
}
