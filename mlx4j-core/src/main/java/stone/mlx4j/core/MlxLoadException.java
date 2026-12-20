package stone.mlx4j.core;

/**
 * The native MLX C library could not be located, loaded, or bound.
 */
public final class MlxLoadException extends MlxException {
    private static final long serialVersionUID = 1L;

    /**
     * Creates an exception with a message.
     */
    public MlxLoadException(String message) {
        super(message);
    }

    /**
     * Creates an exception with a message and cause.
     */
    public MlxLoadException(String message, Throwable cause) {
        super(message, cause);
    }
}
