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
        MlxStream stream = MlxStream.cpu();
        MlxArray array = MlxArray.ofFloats(new int[] {2}, new float[] {1, 2});
        array.close();
        array.close();
        assertTrue(array.isClosed());
        assertThrows(IllegalStateException.class, array::shape);
        assertThrows(IllegalStateException.class, array::dtype);
        assertThrows(IllegalStateException.class, array::eval);
        assertThrows(IllegalStateException.class, () -> array.toByteArray(stream));
        assertThrows(IllegalStateException.class, () -> array.add(array, stream));
        stream.close();
        stream.close();
        assertTrue(stream.isClosed());
        assertThrows(IllegalStateException.class, stream::synchronize);
    }

    @Test
    void callsFromMultipleThreadsAreSerializedByTheLifecycleGuard() throws Exception {
        MlxStream seed = MlxStream.cpu();
        MlxArray shared;
        try (seed;
             MlxArray a = MlxArray.ofFloats(new int[] {2}, new float[] {1, 2});
             MlxArray b = MlxArray.ofFloats(new int[] {2}, new float[] {10, 20})) {
            shared = a.add(b, seed);
        }
        ExecutorService executor = Executors.newFixedThreadPool(4);
        try (shared) {
            List<Future<float[]>> futures = new ArrayList<>();
            for (int i = 0; i < 12; i++) {
                futures.add(executor.submit(() -> {
                    try (MlxStream stream = MlxStream.cpu();
                         MlxArray result = shared.add(shared, stream)) {
                        return result.toFloatArray(stream);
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

    @Test
    void repeatedCreationEvaluationAndCloseDoesNotFail() {
        for (int i = 0; i < 1_000; i++) {
            try (MlxStream stream = MlxStream.cpu();
                 MlxArray left = MlxArray.ofFloats(new int[] {4}, new float[] {i, i + 1, i + 2, i + 3});
                 MlxArray right = MlxArray.ofFloats(new int[] {4}, new float[] {1, 2, 3, 4});
                 MlxArray sum = left.add(right, stream);
                 MlxArray product = left.multiply(sum, stream)) {
                assertEquals(4, product.size());
                assertEquals(4, product.toFloatArray(stream).length);
            }
        }
    }
}
