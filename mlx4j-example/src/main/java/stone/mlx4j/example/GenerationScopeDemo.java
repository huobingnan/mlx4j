package stone.mlx4j.example;

import stone.mlx4j.core.MlxArray;
import stone.mlx4j.core.MlxMemory;
import stone.mlx4j.core.MlxSession;

import java.util.Arrays;
import java.util.Locale;

/**
 * Shows the generation based release of the M2.6 scope.
 *
 * <p>A session owns every value it creates until it is closed. That is the
 * right default for a short computation, but a decoding loop creates
 * hundreds of intermediate arrays per step, so keeping them all alive
 * exhausts memory on a small machine.</p>
 *
 * <p>The demo runs the same synthetic step twice: once without any release,
 * where the live set grows with every step, and once with
 * {@link MlxSession#mark()} and {@link MlxSession#releaseTo(int)}, where the
 * live set stays at the size of the values that must survive the step.</p>
 */
public final class GenerationScopeDemo {
    private static final int STEPS_WITHOUT_RELEASE = 50;
    private static final int STEPS_WITH_RELEASE = 200;
    private static final int ARRAYS_PER_STEP = 24;

    private GenerationScopeDemo() {
    }

    public static void main(String[] args) {
        System.out.println("== mlx4j generation scope demo ==");
        System.out.println();
        System.out.println("-- a step that keeps every intermediate --");
        int growing = runWithoutRelease();
        System.out.println();
        System.out.println("-- a step that releases its intermediates --");
        int stable = runWithRelease();
        System.out.println();
        System.out.println("summary");
        System.out.println("  live handles after " + STEPS_WITHOUT_RELEASE + " steps without release: " + growing);
        System.out.println("  live handles after " + STEPS_WITH_RELEASE + " steps with release:    " + stable);
        System.out.println("  peak memory: " + format(MlxMemory.peakMemory()) + " bytes");
        System.out.println("  allocator cache: " + format(MlxMemory.cacheMemory()) + " bytes");
    }

    /**
     * Runs the synthetic steps without releasing anything, so the live set
     * grows with every step.
     */
    private static int runWithoutRelease() {
        try (MlxSession session = MlxSession.cpu()) {
            MlxArray weights = filled(session, new int[] {4, 4}, 1f);
            int before = session.trackedHandles();
            for (int step = 0; step < STEPS_WITHOUT_RELEASE; step++) {
                step(session, weights);
            }
            int after = session.trackedHandles();
            System.out.println("  live handles before the steps: " + before);
            System.out.println("  live handles after the steps:  " + after);
            System.out.println("  growth per step:               " + (after - before) / STEPS_WITHOUT_RELEASE);
            return after;
        }
    }

    /**
     * Runs the synthetic steps and releases the intermediates of every step,
     * so only the values that outlive a step stay alive.
     */
    private static int runWithRelease() {
        try (MlxSession session = MlxSession.cpu()) {
            // The values that must survive every step: the model weights and
            // the key-value cache of the decoding loop.
            MlxArray weights = filled(session, new int[] {4, 4}, 1f);
            MlxArray cache = session.zeros(new int[] {4, 4});

            int before = session.trackedHandles();
            for (int step = 0; step < STEPS_WITH_RELEASE; step++) {
                int mark = session.mark();
                MlxArray result = step(session, weights);
                // The step is done: read the result and drop the temporaries.
                float value = result.toFloatArray()[0];
                if (value < 0) {
                    throw new IllegalStateException("unreachable " + value);
                }
                session.releaseTo(mark);
            }
            int after = session.trackedHandles();
            System.out.println("  live handles before the steps: " + before);
            System.out.println("  live handles after the steps:  " + after);
            System.out.println("  values that survive a step:      " + (after - before));
            System.out.println("  the weights are still usable:    " + Arrays.toString(weights.shape()));
            System.out.println("  the cache is still usable:       " + Arrays.toString(cache.shape()));
            return after;
        }
    }

    /**
     * Creates an array of the given shape whose elements all have the given
     * value.
     */
    private static MlxArray filled(MlxSession session, int[] shape, float value) {
        int count = 1;
        for (int dimension : shape) {
            count *= dimension;
        }
        float[] data = new float[count];
        java.util.Arrays.fill(data, value);
        return session.floats(shape, data);
    }

    /**
     * One synthetic decoding step: a chain of matrix products, the kind of
     * work a transformer layer does.
     */
    private static MlxArray step(MlxSession session, MlxArray weights) {
        MlxArray hidden = session.floats(new int[] {1, 4}, new float[] {1, 2, 3, 4});
        MlxArray current = hidden;
        for (int layer = 0; layer < ARRAYS_PER_STEP; layer++) {
            current = current.matmul(weights).add(hidden).softmax(-1);
        }
        return current;
    }

    private static String format(long bytes) {
        return String.format(Locale.ROOT, "%,d", bytes);
    }
}
