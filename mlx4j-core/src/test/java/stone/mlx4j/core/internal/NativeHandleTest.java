package stone.mlx4j.core.internal;

import org.junit.jupiter.api.Test;

import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NativeHandleTest {
    @Test
    void cleanerReleasesAHandleThatTheCallerDropped() throws Exception {
        CountDownLatch released = new CountDownLatch(1);
        createDroppedHandle(released);
        for (int attempt = 0; attempt < 50 && released.getCount() > 0; attempt++) {
            System.gc();
            if (released.await(100, TimeUnit.MILLISECONDS)) {
                return;
            }
        }
        assertTrue(released.await(5, TimeUnit.SECONDS), "Cleaner did not run for an unreachable handle");
    }

    private static void createDroppedHandle(CountDownLatch released) {
        Arena arena = Arena.ofShared();
        MemorySegment cell = arena.allocate(FfmLayouts.HANDLE);
        new NativeHandle(arena, cell, ignored -> {
            released.countDown();
            return 0;
        });
    }

    @Test
    void usesAreSerializedAcrossThreads() throws Exception {
        CountDownLatch entered = new CountDownLatch(1);
        CountDownLatch releaseFirst = new CountDownLatch(1);
        CountDownLatch secondEntered = new CountDownLatch(1);
        Arena arena = Arena.ofShared();
        NativeHandle handle = new NativeHandle(arena, arena.allocate(FfmLayouts.HANDLE), ignored -> 0);
        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            Future<Integer> first = executor.submit(() -> handle.use(ignored -> {
                entered.countDown();
                await(releaseFirst);
                return 1;
            }));
            assertTrue(entered.await(10, TimeUnit.SECONDS));
            Future<Integer> second = executor.submit(() -> handle.use(ignored -> {
                secondEntered.countDown();
                return 2;
            }));
            assertFalse(secondEntered.await(150, TimeUnit.MILLISECONDS));
            releaseFirst.countDown();
            assertEquals(1, first.get(10, TimeUnit.SECONDS));
            assertEquals(2, second.get(10, TimeUnit.SECONDS));
            assertTrue(secondEntered.await(10, TimeUnit.SECONDS));
        } finally {
            releaseFirst.countDown();
            executor.shutdownNow();
            handle.close();
        }
    }

    private static void await(CountDownLatch latch) {
        try {
            assertTrue(latch.await(10, TimeUnit.SECONDS));
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new AssertionError("Interrupted while holding the use lease", exception);
        }
    }

    @Test
    void closeWaitsForAnInFlightUseAndReleasesExactlyOnce() throws Exception {
        AtomicInteger releaseCount = new AtomicInteger();
        CountDownLatch entered = new CountDownLatch(1);
        CountDownLatch allowUseToFinish = new CountDownLatch(1);
        CountDownLatch closeStarted = new CountDownLatch(1);
        Arena arena = Arena.ofShared();
        MemorySegment cell = arena.allocate(FfmLayouts.HANDLE);
        NativeHandle handle = new NativeHandle(arena, cell, ignored -> {
            releaseCount.incrementAndGet();
            return 0;
        });
        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            Future<Integer> use = executor.submit(() -> handle.use(ignored -> {
                entered.countDown();
                try {
                    assertTrue(allowUseToFinish.await(10, TimeUnit.SECONDS));
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    throw new AssertionError("Interrupted while holding the use lease", exception);
                }
                return 42;
            }));
            assertTrue(entered.await(10, TimeUnit.SECONDS));
            Future<?> close = executor.submit(() -> {
                closeStarted.countDown();
                handle.close();
            });
            assertTrue(closeStarted.await(10, TimeUnit.SECONDS));
            Thread.sleep(100);
            assertFalse(close.isDone(), "close must wait for the use lease");
            assertFalse(handle.isClosed());

            allowUseToFinish.countDown();
            assertEquals(42, use.get(10, TimeUnit.SECONDS));
            close.get(10, TimeUnit.SECONDS);
            assertTrue(handle.isClosed());
            assertEquals(1, releaseCount.get());
            handle.close();
            assertEquals(1, releaseCount.get());
            assertThrows(IllegalStateException.class, () -> handle.use(ignored -> 1));
        } finally {
            allowUseToFinish.countDown();
            executor.shutdownNow();
        }
    }
}
