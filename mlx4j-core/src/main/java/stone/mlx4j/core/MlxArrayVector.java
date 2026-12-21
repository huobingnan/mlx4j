package stone.mlx4j.core;

import stone.mlx4j.core.internal.NativeHandle;
import stone.mlx4j.core.internal.NativeVectorOps;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * An owning wrapper for MLX's vector of arrays.
 *
 * <p>The C API contract is the <a
 * href="https://ml-explore.github.io/mlx-c/build/html/vector.html">Vector
 * reference</a> of MLX C 0.4.1. Instances own one native vector and implement
 * {@link AutoCloseable}; closing is idempotent, and using a closed vector throws
 * {@link IllegalStateException} before any native call.</p>
 *
 * <p><strong>Ownership.</strong> Mutations copy MLX values into the vector, so
 * the source {@link MlxArray} handles may be closed afterwards. Elements
 * returned by {@link #get(long)} and {@link #toList()} are new owning handles
 * that stay valid after this vector is closed; the caller must close them.</p>
 *
 * <p>A vector belongs to the {@link MlxSession} that created it and is
 * released when that session is closed.</p>
 */
public final class MlxArrayVector implements AutoCloseable {
    private final MlxSession session;
    private final NativeHandle handle;

    MlxArrayVector(MlxSession session, NativeHandle handle) {
        this.session = Objects.requireNonNull(session, "session");
        this.handle = handle;
    }

    /**
     * Creates an empty vector with {@code mlx_vector_array_new}.
     *
     * @param session the session that owns the vector
     * @return a new empty vector
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/vector.html">MLX C 0.4.1: Vector</a>
     */
    static MlxArrayVector empty(MlxSession session) {
        return new MlxArrayVector(session,
                session.registerHandle(NativeVectorOps.newArrayVector()));
    }

    /**
     * Creates a vector holding copies of the given arrays with
     * {@code mlx_vector_array_new_data}.
     *
     * @param session the session that owns the vector
     * @param arrays the arrays to copy; no element may be {@code null}
     * @return a new vector
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/vector.html">MLX C 0.4.1: Vector</a>
     */
    static MlxArrayVector of(MlxSession session, MlxArray... arrays) {
        Objects.requireNonNull(arrays, "arrays");
        return new MlxArrayVector(session,
                session.registerHandle(NativeVectorOps.newArrayVector(handles(List.of(arrays)))));
    }

    /**
     * Creates a vector holding copies of the given arrays with
     * {@code mlx_vector_array_new_data}.
     *
     * @param session the session that owns the vector
     * @param arrays the arrays to copy; no element may be {@code null}
     * @return a new vector
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/vector.html">MLX C 0.4.1: Vector</a>
     */
    static MlxArrayVector from(MlxSession session, List<MlxArray> arrays) {
        Objects.requireNonNull(arrays, "arrays");
        return new MlxArrayVector(session,
                session.registerHandle(NativeVectorOps.newArrayVector(handles(arrays))));
    }

    /**
     * Creates a vector holding a copy of exactly one array with
     * {@code mlx_vector_array_new_value}.
     *
     * @param session the session that owns the vector
     * @param array the array to copy
     * @return a new single-element vector
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/vector.html">MLX C 0.4.1: Vector</a>
     */
    static MlxArrayVector ofValue(MlxSession session, MlxArray array) {
        Objects.requireNonNull(array, "array");
        return new MlxArrayVector(session,
                session.registerHandle(NativeVectorOps.newArrayVectorValue(array.handle())));
    }

    /**
     * Returns a new owning handle to the element at {@code index} with
     * {@code mlx_vector_array_get}.
     *
     * @param index the zero-based element index
     * @return a new array handle owned by the caller
     * @throws MlxNativeException if the index is out of bounds
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/vector.html">MLX C 0.4.1: Vector</a>
     */
    public MlxArray get(long index) {
        return session.adopt(NativeVectorOps.arrayVectorGet(handle, index));
    }

    /**
     * Appends a copy of one array with {@code mlx_vector_array_append_value}.
     *
     * @param array the array to append
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/vector.html">MLX C 0.4.1: Vector</a>
     */
    public void append(MlxArray array) {
        Objects.requireNonNull(array, "array");
        NativeVectorOps.appendArrayVectorValue(handle, array.handle());
    }

    /**
     * Appends copies of several arrays with
     * {@code mlx_vector_array_append_data}. An empty list is a no-op.
     *
     * @param arrays the arrays to append; no element may be {@code null}
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/vector.html">MLX C 0.4.1: Vector</a>
     */
    public void appendAll(List<MlxArray> arrays) {
        Objects.requireNonNull(arrays, "arrays");
        if (!arrays.isEmpty()) {
            NativeVectorOps.appendArrayVectorData(handle, handles(arrays));
        }
    }

    /**
     * Replaces this vector's contents with a copy of the other vector using
     * {@code mlx_vector_array_set}.
     *
     * @param other the vector to copy
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/vector.html">MLX C 0.4.1: Vector</a>
     */
    public void replaceWith(MlxArrayVector other) {
        Objects.requireNonNull(other, "other");
        NativeVectorOps.setArrayVector(handle, other.handle());
    }

    /**
     * Replaces this vector's contents with copies of the given arrays using
     * {@code mlx_vector_array_set_data}. An empty list clears the vector.
     *
     * @param arrays the replacement arrays; no element may be {@code null}
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/vector.html">MLX C 0.4.1: Vector</a>
     */
    public void replaceAll(List<MlxArray> arrays) {
        Objects.requireNonNull(arrays, "arrays");
        NativeVectorOps.setArrayVectorData(handle, handles(arrays));
    }

    /**
     * Replaces this vector's contents with a copy of one array using
     * {@code mlx_vector_array_set_value}.
     *
     * @param array the replacement array
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/vector.html">MLX C 0.4.1: Vector</a>
     */
    public void replaceWithValue(MlxArray array) {
        Objects.requireNonNull(array, "array");
        NativeVectorOps.setArrayVectorValue(handle, array.handle());
    }

    /**
     * Returns the element count with {@code mlx_vector_array_size}.
     *
     * @return the number of elements
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/vector.html">MLX C 0.4.1: Vector</a>
     */
    public long size() {
        return NativeVectorOps.arrayVectorSize(handle);
    }

    /**
     * Returns every element as a new owning handle. The caller must close the
     * returned arrays.
     *
     * @return a fresh list of new array handles
     * @throws IllegalStateException if the vector is too large for a Java list
     */
    public List<MlxArray> toList() {
        long size = size();
        if (size > Integer.MAX_VALUE) {
            throw new IllegalStateException("vector has too many elements for a Java list: " + size);
        }
        List<MlxArray> result = new ArrayList<>((int) size);
        for (long index = 0; index < size; index++) {
            result.add(get(index));
        }
        return result;
    }

    /**
     * Returns whether this Java handle has been closed. No native call is made.
     *
     * @return {@code true} after {@link #close()}
     */
    public boolean isClosed() {
        return handle.isClosed();
    }

    /**
     * Frees the native vector with {@code mlx_vector_array_free}. Elements
     * already obtained through {@link #get(long)} or {@link #toList()} stay
     * valid. Calling this method more than once has no further effect.
     *
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/vector.html">MLX C 0.4.1: Vector</a>
     */
    @Override
    public void close() {
        try {
            handle.close();
        } finally {
            session.unregister(handle);
        }
    }

    NativeHandle handle() {
        return handle;
    }

    private static List<NativeHandle> handles(List<MlxArray> arrays) {
        List<NativeHandle> handles = new ArrayList<>(arrays.size());
        for (MlxArray array : arrays) {
            handles.add(Objects.requireNonNull(array, "array").handle());
        }
        return handles;
    }
}
