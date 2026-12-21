package stone.mlx4j.core;

import stone.mlx4j.core.internal.NativeHandle;
import stone.mlx4j.core.internal.NativeVectorOps;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * An owning wrapper for MLX's vector of vector-of-arrays.
 *
 * <p>The C API contract is the <a
 * href="https://ml-explore.github.io/mlx-c/build/html/vector.html">Vector
 * reference</a> of MLX C 0.4.1. Instances own one native vector and implement
 * {@link AutoCloseable}; closing is idempotent, and using a closed vector throws
 * {@link IllegalStateException} before any native call.</p>
 *
 * <p><strong>Ownership.</strong> Mutations copy MLX values into the outer
 * vector, so the source {@link MlxArrayVector} handles may be closed
 * afterwards. Elements returned by {@link #get(long)} and {@link #toList()}
 * are new owning inner vectors that stay valid after this vector is closed; the
 * caller must close them.</p>
 *
 * <p>A vector belongs to the {@link MlxSession} that created it and is
 * released when that session is closed.</p>
 */
public final class MlxArrayVectorVector implements AutoCloseable {
    private final MlxSession session;
    private final NativeHandle handle;

    MlxArrayVectorVector(MlxSession session, NativeHandle handle) {
        this.session = Objects.requireNonNull(session, "session");
        this.handle = handle;
    }

    /**
     * Creates an empty vector with {@code mlx_vector_vector_array_new}.
     *
     * @param session the session that owns the vector
     * @return a new empty vector
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/vector.html">MLX C 0.4.1: Vector</a>
     */
    static MlxArrayVectorVector empty(MlxSession session) {
        return new MlxArrayVectorVector(session,
                session.registerHandle(NativeVectorOps.newVectorVector()));
    }

    /**
     * Creates a vector holding copies of the given inner vectors with
     * {@code mlx_vector_vector_array_new_data}.
     *
     * @param session the session that owns the vector
     * @param vectors the inner vectors to copy; no element may be {@code null}
     * @return a new vector
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/vector.html">MLX C 0.4.1: Vector</a>
     */
    static MlxArrayVectorVector of(MlxSession session, MlxArrayVector... vectors) {
        Objects.requireNonNull(vectors, "vectors");
        return new MlxArrayVectorVector(session,
                session.registerHandle(NativeVectorOps.newVectorVector(handles(List.of(vectors)))));
    }

    /**
     * Creates a vector holding copies of the given inner vectors with
     * {@code mlx_vector_vector_array_new_data}.
     *
     * @param session the session that owns the vector
     * @param vectors the inner vectors to copy; no element may be {@code null}
     * @return a new vector
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/vector.html">MLX C 0.4.1: Vector</a>
     */
    static MlxArrayVectorVector from(MlxSession session, List<MlxArrayVector> vectors) {
        Objects.requireNonNull(vectors, "vectors");
        return new MlxArrayVectorVector(session,
                session.registerHandle(NativeVectorOps.newVectorVector(handles(vectors))));
    }

    /**
     * Creates a vector holding a copy of exactly one inner vector with
     * {@code mlx_vector_vector_array_new_value}.
     *
     * @param session the session that owns the vector
     * @param vector the inner vector to copy
     * @return a new single-element vector
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/vector.html">MLX C 0.4.1: Vector</a>
     */
    static MlxArrayVectorVector ofValue(MlxSession session, MlxArrayVector vector) {
        Objects.requireNonNull(vector, "vector");
        return new MlxArrayVectorVector(session,
                session.registerHandle(NativeVectorOps.newVectorVectorValue(vector.handle())));
    }

    /**
     * Returns a new owning handle to the inner vector at {@code index} with
     * {@code mlx_vector_vector_array_get}.
     *
     * @param index the zero-based element index
     * @return a new inner vector handle owned by the caller
     * @throws MlxNativeException if the index is out of bounds
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/vector.html">MLX C 0.4.1: Vector</a>
     */
    public MlxArrayVector get(long index) {
        return new MlxArrayVector(session,
                session.registerHandle(NativeVectorOps.vectorVectorGet(handle, index)));
    }

    /**
     * Appends a copy of one inner vector with
     * {@code mlx_vector_vector_array_append_value}.
     *
     * @param vector the inner vector to append
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/vector.html">MLX C 0.4.1: Vector</a>
     */
    public void append(MlxArrayVector vector) {
        Objects.requireNonNull(vector, "vector");
        NativeVectorOps.appendVectorVectorValue(handle, vector.handle());
    }

    /**
     * Appends copies of several inner vectors with
     * {@code mlx_vector_vector_array_append_data}. An empty list is a no-op.
     *
     * @param vectors the inner vectors to append; no element may be {@code null}
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/vector.html">MLX C 0.4.1: Vector</a>
     */
    public void appendAll(List<MlxArrayVector> vectors) {
        Objects.requireNonNull(vectors, "vectors");
        if (!vectors.isEmpty()) {
            NativeVectorOps.appendVectorVectorData(handle, handles(vectors));
        }
    }

    /**
     * Replaces this vector's contents with a copy of the other vector using
     * {@code mlx_vector_vector_array_set}.
     *
     * @param other the vector to copy
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/vector.html">MLX C 0.4.1: Vector</a>
     */
    public void replaceWith(MlxArrayVectorVector other) {
        Objects.requireNonNull(other, "other");
        NativeVectorOps.setVectorVector(handle, other.handle());
    }

    /**
     * Replaces this vector's contents with copies of the given inner vectors
     * using {@code mlx_vector_vector_array_set_data}. An empty list clears the
     * vector.
     *
     * @param vectors the replacement inner vectors; no element may be {@code null}
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/vector.html">MLX C 0.4.1: Vector</a>
     */
    public void replaceAll(List<MlxArrayVector> vectors) {
        Objects.requireNonNull(vectors, "vectors");
        NativeVectorOps.setVectorVectorData(handle, handles(vectors));
    }

    /**
     * Replaces this vector's contents with a copy of one inner vector using
     * {@code mlx_vector_vector_array_set_value}.
     *
     * @param vector the replacement inner vector
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/vector.html">MLX C 0.4.1: Vector</a>
     */
    public void replaceWithValue(MlxArrayVector vector) {
        Objects.requireNonNull(vector, "vector");
        NativeVectorOps.setVectorVectorValue(handle, vector.handle());
    }

    /**
     * Returns the element count with {@code mlx_vector_vector_array_size}.
     *
     * @return the number of inner vectors
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/vector.html">MLX C 0.4.1: Vector</a>
     */
    public long size() {
        return NativeVectorOps.vectorVectorSize(handle);
    }

    /**
     * Returns every inner vector as a new owning handle. The caller must close
     * the returned vectors.
     *
     * @return a fresh list of new inner vector handles
     * @throws IllegalStateException if the vector is too large for a Java list
     */
    public List<MlxArrayVector> toList() {
        long size = size();
        if (size > Integer.MAX_VALUE) {
            throw new IllegalStateException("vector has too many elements for a Java list: " + size);
        }
        List<MlxArrayVector> result = new ArrayList<>((int) size);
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
     * Frees the native vector with {@code mlx_vector_vector_array_free}. Inner
     * vectors already obtained through {@link #get(long)} or {@link #toList()}
     * stay valid. Calling this method more than once has no further effect.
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

    private static List<NativeHandle> handles(List<MlxArrayVector> vectors) {
        List<NativeHandle> handles = new ArrayList<>(vectors.size());
        for (MlxArrayVector vector : vectors) {
            handles.add(Objects.requireNonNull(vector, "vector").handle());
        }
        return handles;
    }
}
