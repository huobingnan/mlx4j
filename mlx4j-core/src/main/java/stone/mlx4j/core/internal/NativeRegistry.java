package stone.mlx4j.core.internal;

import stone.mlx4j.core.MlxNativeException;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Tracks the native handles created inside one scope so that they can be
 * released deterministically.
 *
 * <p>The registry keeps insertion order, so {@link #releaseAll()} frees the
 * handles in reverse creation order: later handles depend on earlier ones, so
 * releasing them backwards keeps every dependency valid while it is still
 * needed.</p>
 *
 * <p><strong>Locking.</strong> Every method that touches {@link #handles} is
 * synchronized on the registry. Native handles are never released while the
 * registry lock is held: {@link NativeHandle#close()} acquires the
 * process-wide lifecycle lock, and holding the registry lock across that
 * acquisition would invert the lock order used elsewhere.</p>
 */
public final class NativeRegistry {
    private final Set<NativeHandle> handles = new LinkedHashSet<>();
    private boolean closed;

    /**
     * Registers a handle for release when the scope ends.
     *
     * @param handle the handle to track
     * @throws IllegalStateException if the scope is already closed
     */
    public synchronized void register(NativeHandle handle) {
        Objects.requireNonNull(handle, "handle");
        if (closed) {
            throw new IllegalStateException("The MLX session is closed");
        }
        handles.add(handle);
    }

    /**
     * Removes a handle that was released explicitly by its owner.
     *
     * @param handle the handle to forget
     */
    public synchronized void unregister(NativeHandle handle) {
        handles.remove(handle);
    }

    /**
     * Returns whether the scope has been closed.
     *
     * @return {@code true} after the scope was closed
     */
    public synchronized boolean isClosed() {
        return closed;
    }

    /**
     * Returns the number of handles currently tracked.
     *
     * @return the tracked handle count
     */
    public synchronized int size() {
        return handles.size();
    }

    /**
     * Closes the scope and releases every tracked handle in reverse creation
     * order.
     *
     * <p>All handles are released even when one of them fails. The first
     * failure is thrown and the remaining failures are attached to it as
     * suppressed exceptions.</p>
     */
    public void releaseAll() {
        List<NativeHandle> ordered = drain();
        Throwable failure = null;
        for (int index = ordered.size() - 1; index >= 0; index--) {
            try {
                ordered.get(index).close();
            } catch (Throwable throwable) {
                if (failure == null) {
                    failure = throwable;
                } else {
                    failure.addSuppressed(throwable);
                }
            }
        }
        if (failure != null) {
            throw rethrow(failure);
        }
    }

    /**
     * Marks the scope closed and returns the tracked handles in creation
     * order. The registry is empty afterwards.
     */
    private synchronized List<NativeHandle> drain() {
        closed = true;
        List<NativeHandle> snapshot = new ArrayList<>(handles);
        handles.clear();
        return snapshot;
    }

    private static RuntimeException rethrow(Throwable failure) {
        if (failure instanceof RuntimeException runtimeException) {
            return runtimeException;
        }
        if (failure instanceof Error error) {
            throw error;
        }
        return new MlxNativeException("mlx_resource_free", failure.getMessage(), 0);
    }
}
