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
     * Returns a token that identifies the handles tracked so far.
     *
     * <p>The token is the number of tracked handles at the time of the call.
     * Handles created afterwards can be released on their own with
     * {@link #releaseFrom(int)}, which keeps long-lived values (such as a
     * key-value cache) alive while the temporaries of one step are released.
     * </p>
     *
     * @return a token for {@link #releaseFrom(int)}
     */
    public synchronized int mark() {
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
        release(drain());
    }

    /**
     * Releases the handles created at or after {@code mark}, in reverse
     * creation order, and forgets them.
     *
     * <p>Unlike {@link #releaseAll()} this does not close the scope: the
     * handles tracked before {@code mark} stay alive, so a scope can be
     * reused for the next step.</p>
     *
     * <p>All handles released even when one of them fails. The first failure
     * is thrown and the remaining failures are attached to it as suppressed
     * exceptions.</p>
     *
     * @param mark a token obtained from {@link #mark()}
     * @throws IllegalArgumentException if the token is out of range
     */
    public void releaseFrom(int mark) {
        release(drainFrom(mark));
    }

    private void release(List<NativeHandle> ordered) {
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
     * Removes the handles created at or after {@code mark} from the scope and
     * returns them in creation order.
     */
    private synchronized List<NativeHandle> drainFrom(int mark) {
        if (mark < 0 || mark > handles.size()) {
            throw new IllegalArgumentException(
                    "mark out of range: " + mark + " (tracked handles: " + handles.size() + ")");
        }
        if (mark == handles.size()) {
            return new ArrayList<>();
        }
        List<NativeHandle> ordered = new ArrayList<>(handles);
        List<NativeHandle> tail = new ArrayList<>(ordered.subList(mark, ordered.size()));
        for (NativeHandle handle : tail) {
            handles.remove(handle);
        }
        return tail;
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
