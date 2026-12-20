package stone.mlx4j.core;

/**
 * An MLX C operation failed.
 *
 * <p>The native message is copied immediately from the MLX error callback and
 * is not parsed by the binding.</p>
 */
public final class MlxNativeException extends MlxException {
    private static final long serialVersionUID = 1L;

    private final String operation;
    private final String nativeMessage;
    private final int status;

    /**
     * Creates an exception for a failed C call.
     */
    public MlxNativeException(String operation, String nativeMessage, int status) {
        super(format(operation, nativeMessage, status));
        this.operation = operation;
        this.nativeMessage = nativeMessage;
        this.status = status;
    }

    private static String format(String operation, String nativeMessage, int status) {
        if (nativeMessage != null && !nativeMessage.isBlank()) {
            return operation + " failed: " + nativeMessage;
        }
        return operation + " failed with native status " + status + " (no diagnostic message)";
    }

    /**
     * The C function whose call failed.
     *
     * @return the C symbol name
     */
    public String operation() {
        return operation;
    }

    /**
     * The unmodified message supplied by MLX, or {@code null} when it supplied none.
     *
     * @return the native diagnostic, or {@code null}
     */
    public String nativeMessage() {
        return nativeMessage;
    }

    /**
     * The C status, or zero when the failed operation was not status-returning.
     *
     * @return the native status
     */
    public int status() {
        return status;
    }
}
