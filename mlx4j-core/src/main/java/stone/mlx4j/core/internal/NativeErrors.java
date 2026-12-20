package stone.mlx4j.core.internal;

import stone.mlx4j.core.MlxNativeException;

import java.lang.foreign.MemorySegment;
import java.nio.charset.StandardCharsets;

/**
 * Bridges the process-wide MLX C error callback to Java calls.
 *
 * <p>The callback must never throw: FFM would terminate the calling thread.
 * MLX invokes it synchronously from a C wrapper before that wrapper returns
 * an error status, so a thread-local slot identifies the failing Java call
 * without parsing the message.</p>
 */
@SuppressWarnings("restricted")
public final class NativeErrors {
    private static final long MAX_MESSAGE_BYTES = 64L * 1024;
    private static final ThreadLocal<ErrorState> PENDING = new ThreadLocal<>();

    private NativeErrors() {
    }

    /**
     * Target of the FFM upcall. This method must not throw.
     */
    public static void handleNativeError(MemorySegment message, MemorySegment data) {
        ErrorState state;
        try {
            state = PENDING.get();
            if (state == null) {
                state = new ErrorState();
                PENDING.set(state);
            }
        } catch (Throwable ignored) {
            // If even recording the fact of an error fails, there is nothing
            // safe left for an upcall to do.
            return;
        }

        // Mark the error before decoding. A malformed or oversized message can
        // make getString fail, but a statusless C call must still be treated
        // as failed rather than returning its sentinel value as a result.
        state.seen = true;
        try {
            String text;
            if (message == null || message.address() == 0) {
                text = "<MLX error handler received a null message>";
            } else {
                text = message.reinterpret(MAX_MESSAGE_BYTES).getString(0, StandardCharsets.UTF_8);
            }
            state.message = state.message == null ? text : state.message + "\n" + text;
        } catch (Throwable ignored) {
            // Keep state.seen set; the Java exception will say that no
            // diagnostic could be captured.
        }
    }

    static void clear() {
        PENDING.remove();
    }

    static void checkNoError(String operation) {
        ErrorState state = PENDING.get();
        if (state != null && state.seen) {
            PENDING.remove();
            throw new MlxNativeException(operation, state.message, 0);
        }
    }

    static void checkStatus(String operation, int status) {
        ErrorState state = PENDING.get();
        if (status != 0 || (state != null && state.seen)) {
            PENDING.remove();
            throw new MlxNativeException(operation, state == null ? null : state.message, status);
        }
    }

    static void failEmptyResult(String operation) {
        PENDING.remove();
        throw new MlxNativeException(
                operation, "the MLX call returned an empty handle without an error message", 0);
    }

    private static final class ErrorState {
        private boolean seen;
        private String message;
    }
}
