package stone.mlx4j.core;

/**
 * Base class for failures reported by the MLX binding.
 *
 * <p>Invalid Java arguments use {@link IllegalArgumentException}; using a
 * closed resource uses {@link IllegalStateException}.</p>
 */
public class MlxException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    /**
     * Creates an exception with a message.
     */
    public MlxException(String message) {
        super(message);
    }

    /**
     * Creates an exception with a message and cause.
     */
    public MlxException(String message, Throwable cause) {
        super(message, cause);
    }
}
