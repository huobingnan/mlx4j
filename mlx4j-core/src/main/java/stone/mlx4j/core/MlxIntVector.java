package stone.mlx4j.core;

import stone.mlx4j.core.internal.NativeHandle;
import stone.mlx4j.core.internal.NativeVectorOps;

import java.util.Arrays;
import java.util.Objects;

/**
 * An owning wrapper for MLX's vector of ints.
 *
 * <p>The C API contract is the <a
 * href="https://ml-explore.github.io/mlx-c/build/html/vector.html">Vector
 * reference</a> of MLX C 0.4.1. Instances own one native vector and implement
 * {@link AutoCloseable}; closing is idempotent, and using a closed vector throws
 * {@link IllegalStateException} before any native call. Elements are plain
 * Java {@code int} values, so no element ownership is involved.</p>
 */
public final class MlxIntVector implements AutoCloseable {
    private final NativeHandle handle;

    private MlxIntVector(NativeHandle handle) {
        this.handle = handle;
    }

    /**
     * Creates an empty vector with {@code mlx_vector_int_new}.
     *
     * @return a new empty vector
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/vector.html">MLX C 0.4.1: Vector</a>
     */
    public static MlxIntVector empty() {
        return new MlxIntVector(NativeVectorOps.newIntVector());
    }

    /**
     * Creates a vector holding copies of the given values with
     * {@code mlx_vector_int_new_data}.
     *
     * @param values the values to copy
     * @return a new vector
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/vector.html">MLX C 0.4.1: Vector</a>
     */
    public static MlxIntVector of(int... values) {
        Objects.requireNonNull(values, "values");
        return new MlxIntVector(NativeVectorOps.newIntVector(values));
    }

    /**
     * Creates a vector holding exactly one value with
     * {@code mlx_vector_int_new_value}.
     *
     * @param value the single value
     * @return a new single-element vector
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/vector.html">MLX C 0.4.1: Vector</a>
     */
    public static MlxIntVector ofValue(int value) {
        return new MlxIntVector(NativeVectorOps.newIntVectorValue(value));
    }

    /**
     * Returns the element at {@code index} with {@code mlx_vector_int_get}.
     *
     * @param index the zero-based element index
     * @return the element value
     * @throws MlxNativeException if the index is out of bounds
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/vector.html">MLX C 0.4.1: Vector</a>
     */
    public int get(long index) {
        return NativeVectorOps.intVectorGet(handle, index);
    }

    /**
     * Appends one value with {@code mlx_vector_int_append_value}.
     *
     * @param value the value to append
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/vector.html">MLX C 0.4.1: Vector</a>
     */
    public void append(int value) {
        NativeVectorOps.appendIntVectorValue(handle, value);
    }

    /**
     * Appends several values with {@code mlx_vector_int_append_data}. An empty
     * array is a no-op.
     *
     * @param values the values to append
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/vector.html">MLX C 0.4.1: Vector</a>
     */
    public void appendAll(int[] values) {
        Objects.requireNonNull(values, "values");
        if (values.length > 0) {
            NativeVectorOps.appendIntVectorData(handle, values);
        }
    }

    /**
     * Replaces this vector's contents with a copy of the other vector using
     * {@code mlx_vector_int_set}.
     *
     * @param other the vector to copy
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/vector.html">MLX C 0.4.1: Vector</a>
     */
    public void replaceWith(MlxIntVector other) {
        Objects.requireNonNull(other, "other");
        NativeVectorOps.setIntVector(handle, other.handle());
    }

    /**
     * Replaces this vector's contents with copies of the given values using
     * {@code mlx_vector_int_set_data}. An empty array clears the vector.
     *
     * @param values the replacement values
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/vector.html">MLX C 0.4.1: Vector</a>
     */
    public void replaceAll(int[] values) {
        Objects.requireNonNull(values, "values");
        NativeVectorOps.setIntVectorData(handle, values);
    }

    /**
     * Replaces this vector's contents with exactly one value using
     * {@code mlx_vector_int_set_value}.
     *
     * @param value the replacement value
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/vector.html">MLX C 0.4.1: Vector</a>
     */
    public void replaceWithValue(int value) {
        NativeVectorOps.setIntVectorValue(handle, value);
    }

    /**
     * Returns the element count with {@code mlx_vector_int_size}.
     *
     * @return the number of elements
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/vector.html">MLX C 0.4.1: Vector</a>
     */
    public long size() {
        return NativeVectorOps.intVectorSize(handle);
    }

    /**
     * Returns every element as a fresh Java array.
     *
     * @return a fresh array in element order
     * @throws IllegalStateException if the vector is too large for a Java array
     */
    public int[] toIntArray() {
        long size = size();
        if (size > Integer.MAX_VALUE) {
            throw new IllegalStateException("vector has too many elements for a Java array: " + size);
        }
        int[] result = new int[(int) size];
        for (int index = 0; index < result.length; index++) {
            result[index] = get(index);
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
     * Frees the native vector with {@code mlx_vector_int_free}. Calling this
     * method more than once has no further effect.
     *
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/vector.html">MLX C 0.4.1: Vector</a>
     */
    @Override
    public void close() {
        handle.close();
    }

    NativeHandle handle() {
        return handle;
    }

    @Override
    public String toString() {
        return isClosed() ? "MlxIntVector[closed]" : Arrays.toString(toIntArray());
    }
}
