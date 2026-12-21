package stone.mlx4j.core;

import stone.mlx4j.core.internal.NativeDeviceOps;
import stone.mlx4j.core.internal.NativeHandle;

import java.util.Objects;

/**
 * An MLX compute device. The C API contract is the <a
 * href="https://ml-explore.github.io/mlx-c/build/html/device.html">Device
 * reference</a>.
 *
 * <p>Create a stream with {@link MlxStream#onDevice(MlxDevice)} or use the
 * convenience factories {@link MlxStream#cpu()} and {@link MlxStream#gpu()}.
 * Closing the device does not invalidate streams already created from it.</p>
 *
 * <p>Instances own a native handle. Use them in a try-with-resources block or
 * close them explicitly. Closing is idempotent.</p>
 */
public final class MlxDevice implements AutoCloseable {
    private final NativeHandle handle;

    MlxDevice(NativeHandle handle) {
        this.handle = handle;
    }

    /**
     * Creates a CPU device at index zero using {@code mlx_device_new_type}.
     *
     * @return a new CPU device handle
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/device.html">MLX C 0.4.1: Device</a>
     */
    public static MlxDevice cpu() {
        return of(DeviceType.CPU, 0);
    }

    /**
     * Creates a GPU device at index zero using {@code mlx_device_new_type}.
     *
     * @return a new GPU device handle
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/device.html">MLX C 0.4.1: Device</a>
     */
    public static MlxDevice gpu() {
        return of(DeviceType.GPU, 0);
    }

    /**
     * Creates a device of the given kind and zero-based index with
     * {@code mlx_device_new_type}.
     *
     * @param type the device kind
     * @param index the non-negative device index
     * @return a new device handle
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/device.html">MLX C 0.4.1: Device</a>
     */
    public static MlxDevice of(DeviceType type, int index) {
        Objects.requireNonNull(type, "type");
        if (index < 0) {
            throw new IllegalArgumentException("device index must be non-negative: " + index);
        }
        return new MlxDevice(NativeDeviceOps.of(type, index));
    }

    /**
     * Returns a new handle to MLX's current default device with
     * {@code mlx_get_default_device}.
     *
     * @return a new device handle owned by the caller
     */
    public static MlxDevice defaultDevice() {
        return new MlxDevice(NativeDeviceOps.defaultDevice());
    }

    /**
     * Returns the device kind reported by {@code mlx_device_get_type}.
     *
     * @return the device kind
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/device.html">MLX C 0.4.1: Device</a>
     */
    public DeviceType type() {
        return NativeDeviceOps.type(handle);
    }

    /**
     * Returns the zero-based index reported by {@code mlx_device_get_index}.
     *
     * @return the device index
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/device.html">MLX C 0.4.1: Device</a>
     */
    public int index() {
        return NativeDeviceOps.index(handle);
    }

    /**
     * Returns MLX's textual description via {@code mlx_device_tostring}.
     */
    public String describe() {
        return NativeDeviceOps.describe(handle);
    }

    /**
     * Checks device equality with {@code mlx_device_equal}. This is MLX
     * identity, not Java object identity.
     */
    public boolean sameAs(MlxDevice other) {
        Objects.requireNonNull(other, "other");
        return NativeDeviceOps.sameAs(handle, other.handle);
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
     * Frees the native device with {@code mlx_device_free}.
     *
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/device.html">MLX C 0.4.1: Device</a>
     */
    @Override
    public void close() {
        handle.close();
    }

    NativeHandle handle() {
        return handle;
    }
}
