package stone.mlx4j.core;

import stone.mlx4j.core.internal.NativeHandle;
import stone.mlx4j.core.internal.NativeStreamOps;

import java.util.Objects;

/**
 * An MLX stream, created on a device and passed explicitly to array
 * operations.
 *
 * <p>The C API contract is the <a
 * href="https://ml-explore.github.io/mlx-c/build/html/stream.html">Stream
 * reference</a>.</p>
 *
 * <p>The convenience factories return independent handles to MLX's default
 * streams. They never change MLX's process-wide default device or stream.</p>
 *
 * <p>The pinned MLX 0.30.1 scheduler has no API to remove a newly created
 * stream or its worker thread. This slice therefore exposes the documented
 * default-stream lookup ({@code mlx_get_default_stream}) rather than
 * {@code mlx_stream_new_device}; repeatedly creating non-default streams
 * needs pooling and is deliberately outside this slice.</p>
 */
public final class MlxStream implements AutoCloseable {
    private final NativeHandle handle;

    private MlxStream(NativeHandle handle) {
        this.handle = handle;
    }

    /**
     * Creates a new handle to the current default CPU stream with
     * {@code mlx_default_cpu_stream_new}.
     *
     * @return a new CPU stream handle
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/stream.html">MLX C 0.4.1: Stream</a>
     */
    public static MlxStream cpu() {
        return new MlxStream(NativeStreamOps.cpu());
    }

    /**
     * Creates a new handle to the current default GPU stream with
     * {@code mlx_default_gpu_stream_new}.
     *
     * @return a new GPU stream handle
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/stream.html">MLX C 0.4.1: Stream</a>
     */
    public static MlxStream gpu() {
        return new MlxStream(NativeStreamOps.gpu());
    }

    /**
     * Returns an independent handle to the current default stream for the
     * given device using {@code mlx_get_default_stream}. The device may be
     * closed after this call returns.
     *
     * <p>This is not a newly scheduled MLX stream. A future non-default-stream
     * API needs explicit pooling because the pinned scheduler cannot reclaim
     * created stream entries.</p>
     *
     * @param device the device on which the stream is created
     * @return a new stream handle
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/stream.html">MLX C 0.4.1: Stream</a>
     */
    public static MlxStream onDevice(MlxDevice device) {
        Objects.requireNonNull(device, "device");
        return new MlxStream(NativeStreamOps.onDevice(device.handle()));
    }

    /**
     * Blocks until work previously submitted to this stream has completed
     * with {@code mlx_synchronize}.
     *
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/stream.html">MLX C 0.4.1: Stream</a>
     */
    public void synchronize() {
        NativeStreamOps.synchronize(handle);
    }

    /**
     * Returns MLX's textual description via {@code mlx_stream_tostring}.
     */
    public String describe() {
        return NativeStreamOps.describe(handle);
    }

    /**
     * Checks stream identity with {@code mlx_stream_equal}.
     */
    public boolean sameAs(MlxStream other) {
        Objects.requireNonNull(other, "other");
        return NativeStreamOps.sameAs(handle, other.handle);
    }

    /**
     * Returns a new handle to this stream's device using
     * {@code mlx_stream_get_device}.
     *
     * @return a new device handle owned by the caller
     */
    public MlxDevice device() {
        return new MlxDevice(NativeStreamOps.device(handle));
    }

    /**
     * Returns the stream index using {@code mlx_stream_get_index}.
     */
    public int index() {
        return NativeStreamOps.index(handle);
    }

    /**
     * Returns whether this handle has been closed. No native call is made.
     *
     * @return {@code true} after {@link #close()}
     */
    public boolean isClosed() {
        return handle.isClosed();
    }

    /**
     * Frees the native stream with {@code mlx_stream_free}.
     *
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/stream.html">MLX C 0.4.1: Stream</a>
     */
    @Override
    public void close() {
        handle.close();
    }

    NativeHandle handle() {
        return handle;
    }
}
