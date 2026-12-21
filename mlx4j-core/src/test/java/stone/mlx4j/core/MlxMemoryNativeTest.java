package stone.mlx4j.core;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Verifies the nine documented memory entry points against the real native
 * library. Every test restores the process-global state it changes.
 */
@Tag("native")
class MlxMemoryNativeTest {
    @Test
    void statisticsAreNonNegativeAndConsistent() {
        long active = MlxMemory.activeMemory();
        long cache = MlxMemory.cacheMemory();
        long peak = MlxMemory.peakMemory();
        long limit = MlxMemory.memoryLimit();

        assertTrue(active >= 0, "active=" + active);
        assertTrue(cache >= 0, "cache=" + cache);
        assertTrue(peak >= active, "peak=" + peak + " active=" + active);
        assertTrue(limit > 0, "limit=" + limit);
    }

    @Test
    void peakMemoryResetsToZeroAndTracksNewAllocations() {
        try (MlxSession session = MlxSession.cpu()) {
            MlxMemory.resetPeakMemory();
            assertEquals(0, MlxMemory.peakMemory());

            try (MlxArray array = session.floats(new int[] {4096}, new float[4096]);
                 MlxArray doubled = array.add(array)) {
                doubled.eval();
                assertTrue(MlxMemory.activeMemory() > 0);
                assertTrue(MlxMemory.peakMemory() > 0);
            }
        }
    }

    @Test
    void clearCacheDoesNotIncreaseCachedBytes() {
        try (MlxSession session = MlxSession.cpu()) {
            MlxArray array = session.floats(new int[] {4096}, new float[4096]);
            array.eval();
        }
        long before = MlxMemory.cacheMemory();
        MlxMemory.clearCache();
        long after = MlxMemory.cacheMemory();

        assertTrue(after >= 0, "cache=" + after);
        assertTrue(after <= before, "cache before=" + before + " after=" + after);
    }

    @Test
    void limitSettersReturnThePreviousValueAndCanBeRestored() {
        long memoryLimit = MlxMemory.memoryLimit();
        long reduced = memoryLimit / 2;
        assertEquals(memoryLimit, MlxMemory.setMemoryLimit(reduced));
        try {
            assertEquals(reduced, MlxMemory.memoryLimit());
        } finally {
            assertEquals(reduced, MlxMemory.setMemoryLimit(memoryLimit));
        }
        assertEquals(memoryLimit, MlxMemory.memoryLimit());

        long previousCacheLimit = MlxMemory.setCacheLimit(0);
        try {
            assertTrue(previousCacheLimit >= 0, "previous cache limit=" + previousCacheLimit);
            assertEquals(0, MlxMemory.setCacheLimit(previousCacheLimit));
        } finally {
            MlxMemory.setCacheLimit(previousCacheLimit);
        }

        long previousWiredLimit = MlxMemory.setWiredLimit(0);
        try {
            assertTrue(previousWiredLimit >= 0, "previous wired limit=" + previousWiredLimit);
        } finally {
            assertEquals(0, MlxMemory.setWiredLimit(previousWiredLimit));
        }
    }

    @Test
    void negativeLimitsAreRejectedBeforeAnyNativeCall() {
        assertThrows(IllegalArgumentException.class, () -> MlxMemory.setMemoryLimit(-1));
        assertThrows(IllegalArgumentException.class, () -> MlxMemory.setCacheLimit(-1));
        assertThrows(IllegalArgumentException.class, () -> MlxMemory.setWiredLimit(-1));
    }
}
