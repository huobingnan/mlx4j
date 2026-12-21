package stone.mlx4j.core;

import stone.mlx4j.core.internal.NativeHandle;
import stone.mlx4j.core.internal.NativeStringOps;

import java.util.Objects;

/**
 * A Java handle to an MLX C string object.
 *
 * <p>The C API contract is the <a
 * href="https://ml-explore.github.io/mlx-c/build/html/string.html">String
 * reference</a> of MLX C 0.4.1. An instance owns one native string and
 * implements {@link AutoCloseable}; closing is idempotent, and using a closed
 * string throws {@link IllegalStateException} before any native call.</p>
 *
 * <p>The documented {@code mlx_string_new} entry point is deliberately not
 * bound: it returns an empty handle with a null context, which only becomes
 * usable after a {@code mlx_string_set} call. {@link MlxSession#string(String)} plus
 * {@link #copyFrom(MlxString)} cover construction and assignment without
 * exposing that C-level placeholder.</p>
 *
 * <p>A string belongs to the {@link MlxSession} that created it and is
 * released when that session is closed.</p>
 */
public final class MlxString implements AutoCloseable {
    private final MlxSession session;
    private final NativeHandle handle;

    MlxString(MlxSession session, NativeHandle handle) {
        this.session = Objects.requireNonNull(session, "session");
        this.handle = handle;
    }

    /**
     * Creates an owning copy of a Java string with
     * {@code mlx_string_new_data}.
     *
     * @param session the session that owns the string
     * @param value the text to copy; it must not contain NUL
     * @return a new string handle
     * @throws IllegalArgumentException if {@code value} contains NUL
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/string.html">MLX C 0.4.1: String</a>
     */
    static MlxString of(MlxSession session, String value) {
        Objects.requireNonNull(value, "value");
        return new MlxString(session, session.registerHandle(NativeStringOps.of(value)));
    }

    /**
     * Copies the current contents with {@code mlx_string_data}.
     *
     * @return a fresh Java string with the current contents
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/string.html">MLX C 0.4.1: String</a>
     */
    public String value() {
        return NativeStringOps.value(handle);
    }

    /**
     * Replaces this string's contents with a copy of the other string using
     * {@code mlx_string_set}. The other string is not closed and may be closed
     * by the caller afterwards.
     *
     * @param other the string to copy from
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/string.html">MLX C 0.4.1: String</a>
     */
    public void copyFrom(MlxString other) {
        Objects.requireNonNull(other, "other");
        NativeStringOps.set(handle, other.handle);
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
     * Frees the native string with {@code mlx_string_free}. Calling this
     * method more than once has no further effect.
     *
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/string.html">MLX C 0.4.1: String</a>
     */
    @Override
    public void close() {
        try {
            handle.close();
        } finally {
            session.unregister(handle);
        }
    }
}
