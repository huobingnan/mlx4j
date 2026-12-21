package stone.mlx4j.core;

import stone.mlx4j.core.internal.NativeHandle;
import stone.mlx4j.core.internal.NativeVectorOps;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * An owning wrapper for MLX's vector of strings.
 *
 * <p>The C API contract is the <a
 * href="https://ml-explore.github.io/mlx-c/build/html/vector.html">Vector
 * reference</a> of MLX C 0.4.1. Instances own one native vector and implement
 * {@link AutoCloseable}; closing is idempotent, and using a closed vector throws
 * {@link IllegalStateException} before any native call.</p>
 *
 * <p>Strings are copied into and out of the vector as Java {@link String}
 * values, so no element ownership is involved. C string arguments cannot
 * contain NUL; such a value is rejected with
 * {@link IllegalArgumentException}.</p>
 *
 * <p>A vector belongs to the {@link MlxSession} that created it and is
 * released when that session is closed.</p>
 */
public final class MlxStringVector implements AutoCloseable {
    private final MlxSession session;
    private final NativeHandle handle;

    MlxStringVector(MlxSession session, NativeHandle handle) {
        this.session = Objects.requireNonNull(session, "session");
        this.handle = handle;
    }

    /**
     * Creates an empty vector with {@code mlx_vector_string_new}.
     *
     * @param session the session that owns the vector
     * @return a new empty vector
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/vector.html">MLX C 0.4.1: Vector</a>
     */
    static MlxStringVector empty(MlxSession session) {
        return new MlxStringVector(session,
                session.registerHandle(NativeVectorOps.newStringVector()));
    }

    /**
     * Creates a vector holding copies of the given values with
     * {@code mlx_vector_string_new_data}.
     *
     * @param session the session that owns the vector
     * @param values the values to copy; no element may be {@code null}
     * @return a new vector
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/vector.html">MLX C 0.4.1: Vector</a>
     */
    static MlxStringVector of(MlxSession session, String... values) {
        Objects.requireNonNull(values, "values");
        return new MlxStringVector(session,
                session.registerHandle(NativeVectorOps.newStringVector(List.of(values))));
    }

    /**
     * Creates a vector holding copies of the given values with
     * {@code mlx_vector_string_new_data}.
     *
     * @param session the session that owns the vector
     * @param values the values to copy; no element may be {@code null}
     * @return a new vector
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/vector.html">MLX C 0.4.1: Vector</a>
     */
    static MlxStringVector from(MlxSession session, List<String> values) {
        Objects.requireNonNull(values, "values");
        return new MlxStringVector(session,
                session.registerHandle(NativeVectorOps.newStringVector(values)));
    }

    /**
     * Creates a vector holding exactly one value with
     * {@code mlx_vector_string_new_value}.
     *
     * @param session the session that owns the vector
     * @param value the single value
     * @return a new single-element vector
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/vector.html">MLX C 0.4.1: Vector</a>
     */
    static MlxStringVector ofValue(MlxSession session, String value) {
        Objects.requireNonNull(value, "value");
        return new MlxStringVector(session,
                session.registerHandle(NativeVectorOps.newStringVectorValue(value)));
    }

    /**
     * Returns the element at {@code index} with {@code mlx_vector_string_get}.
     *
     * @param index the zero-based element index
     * @return a copy of the element value
     * @throws MlxNativeException if the index is out of bounds
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/vector.html">MLX C 0.4.1: Vector</a>
     */
    public String get(long index) {
        return NativeVectorOps.stringVectorGet(handle, index);
    }

    /**
     * Appends one value with {@code mlx_vector_string_append_value}.
     *
     * @param value the value to append
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/vector.html">MLX C 0.4.1: Vector</a>
     */
    public void append(String value) {
        Objects.requireNonNull(value, "value");
        NativeVectorOps.appendStringVectorValue(handle, value);
    }

    /**
     * Appends several values with {@code mlx_vector_string_append_data}. An
     * empty list is a no-op.
     *
     * @param values the values to append; no element may be {@code null}
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/vector.html">MLX C 0.4.1: Vector</a>
     */
    public void appendAll(List<String> values) {
        Objects.requireNonNull(values, "values");
        if (!values.isEmpty()) {
            NativeVectorOps.appendStringVectorData(handle, values);
        }
    }

    /**
     * Replaces this vector's contents with a copy of the other vector using
     * {@code mlx_vector_string_set}.
     *
     * @param other the vector to copy
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/vector.html">MLX C 0.4.1: Vector</a>
     */
    public void replaceWith(MlxStringVector other) {
        Objects.requireNonNull(other, "other");
        NativeVectorOps.setStringVector(handle, other.handle());
    }

    /**
     * Replaces this vector's contents with copies of the given values using
     * {@code mlx_vector_string_set_data}. An empty list clears the vector.
     *
     * @param values the replacement values; no element may be {@code null}
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/vector.html">MLX C 0.4.1: Vector</a>
     */
    public void replaceAll(List<String> values) {
        Objects.requireNonNull(values, "values");
        NativeVectorOps.setStringVectorData(handle, values);
    }

    /**
     * Replaces this vector's contents with exactly one value using
     * {@code mlx_vector_string_set_value}.
     *
     * @param value the replacement value
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/vector.html">MLX C 0.4.1: Vector</a>
     */
    public void replaceWithValue(String value) {
        Objects.requireNonNull(value, "value");
        NativeVectorOps.setStringVectorValue(handle, value);
    }

    /**
     * Returns the element count with {@code mlx_vector_string_size}.
     *
     * @return the number of elements
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/vector.html">MLX C 0.4.1: Vector</a>
     */
    public long size() {
        return NativeVectorOps.stringVectorSize(handle);
    }

    /**
     * Returns every element as a fresh Java list.
     *
     * @return a fresh list in element order
     * @throws IllegalStateException if the vector is too large for a Java list
     */
    public List<String> toList() {
        long size = size();
        if (size > Integer.MAX_VALUE) {
            throw new IllegalStateException("vector has too many elements for a Java list: " + size);
        }
        List<String> result = new ArrayList<>((int) size);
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
     * Frees the native vector with {@code mlx_vector_string_free}. Calling this
     * method more than once has no further effect.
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
}
