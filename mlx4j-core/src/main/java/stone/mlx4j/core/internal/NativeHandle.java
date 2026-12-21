package stone.mlx4j.core.internal;

import stone.mlx4j.core.MlxNativeException;

import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;
import java.lang.ref.Cleaner;
import java.util.Objects;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.function.ToIntFunction;

/**
 * Owns one native handle and the off-heap cell containing its by-value C
 * struct.
 *
 * <p>Every access and every close acquires one process-wide reentrant
 * lifecycle lock. This both prevents a C pointer from being freed while a
 * downcall is using it and avoids concurrent mutation of MLX graph nodes,
 * which the C API contract does not promise to support.</p>
 */
public final class NativeHandle implements AutoCloseable {
    private static final ReentrantLock LIFECYCLE = new ReentrantLock();
    private static final Cleaner CLEANER = Cleaner.create();

    private final State state;
    private final Cleaner.Cleanable cleanable;

    NativeHandle(Arena arena, MemorySegment cell, ToIntFunction<MemorySegment> release) {
        this.state = new State(arena, cell, release);
        this.cleanable = CLEANER.register(this, state);
    }

    /**
     * Returns whether the caller's by-value handle has a null {@code ctx}.
     * Native output cells must be inspected without assuming a status alone.
     */
    public static boolean isEmpty(MemorySegment cell) {
        return cell.get(ValueLayout.ADDRESS, 0).address() == 0;
    }

    public static void copyHandle(MemorySegment source, MemorySegment destination) {
        MemorySegment.copy(source, 0, destination, 0, FfmLayouts.HANDLE.byteSize());
    }

    public <T> T use(Function<MemorySegment, T> action) {
        Objects.requireNonNull(action, "action");
        LIFECYCLE.lock();
        try {
            ensureOpen();
            return action.apply(state.cell);
        } finally {
            LIFECYCLE.unlock();
        }
    }

    /**
     * Runs an internal multi-call operation under the same process-wide
     * lifecycle guard used by {@link #use(Function)}. Reentrant.
     */
    public static <T> T callLocked(Supplier<T> action) {
        Objects.requireNonNull(action, "action");
        LIFECYCLE.lock();
        try {
            return action.get();
        } finally {
            LIFECYCLE.unlock();
        }
    }

    public boolean isClosed() {
        return state.closed;
    }

    private void ensureOpen() {
        if (state.closed) {
            throw new IllegalStateException("MLX native resource is closed");
        }
    }

    @Override
    public void close() {
        Throwable failure = closeState(state);
        cleanable.clean();
        if (failure != null) {
            if (failure instanceof RuntimeException runtimeException) {
                throw runtimeException;
            }
            if (failure instanceof Error error) {
                throw error;
            }
            throw new MlxNativeException("mlx_resource_free", failure.getMessage(), 0);
        }
    }

    private static Throwable closeState(State state) {
        LIFECYCLE.lock();
        try {
            if (state.closed) {
                return null;
            }
            state.closed = true;
            Throwable failure = null;
            try {
                state.release.applyAsInt(state.cell);
            } catch (Throwable throwable) {
                failure = throwable;
            } finally {
                try {
                    state.arena.close();
                } catch (Throwable throwable) {
                    if (failure == null) {
                        failure = throwable;
                    } else {
                        failure.addSuppressed(throwable);
                    }
                }
            }
            return failure;
        } finally {
            LIFECYCLE.unlock();
        }
    }

    private static final class State implements Runnable {
        private final Arena arena;
        private final MemorySegment cell;
        private final ToIntFunction<MemorySegment> release;
        private volatile boolean closed;

        private State(Arena arena, MemorySegment cell, ToIntFunction<MemorySegment> release) {
            this.arena = Objects.requireNonNull(arena, "arena");
            this.cell = Objects.requireNonNull(cell, "cell");
            this.release = Objects.requireNonNull(release, "release");
            if (cell.byteSize() != FfmLayouts.HANDLE.byteSize()) {
                throw new IllegalArgumentException("native handle cell has the wrong size");
            }
        }

        @Override
        public void run() {
            // Cleaner threads have no Java caller to report a failure to.
            closeState(this);
        }
    }
}
