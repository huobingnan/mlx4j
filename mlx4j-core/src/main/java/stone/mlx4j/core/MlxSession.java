package stone.mlx4j.core;

import stone.mlx4j.core.internal.NativeArrayOps;
import stone.mlx4j.core.internal.NativeFastOps;
import stone.mlx4j.core.internal.NativeHandle;
import stone.mlx4j.core.internal.NativeIOOps;
import stone.mlx4j.core.internal.NativeRandomOps;
import stone.mlx4j.core.internal.NativeRegistry;
import stone.mlx4j.core.internal.NativeShapes;

import java.lang.foreign.MemorySegment;
import java.lang.ref.Cleaner;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * An MLX execution context and lifetime scope.
 *
 * <p>A session owns one device, the default stream of that device, and every
 * native handle created through it. Operations scheduled on the session's
 * stream are the only ones the session performs, so callers never pass a
 * stream explicitly: {@link MlxArray#add(MlxArray)} and friends schedule on
 * the stream of the array's own session.</p>
 *
 * <p>The C API contract is the <a
 * href="https://ml-explore.github.io/mlx-c/build/html/index.html">MLX C 0.4.1
 * documentation</a>. The native fixture is pinned to mlx-c v0.4.1 and MLX
 * v0.30.1.</p>
 *
 * <p><strong>Scope semantics.</strong> A session is an arena-like scope: every
 * array, container, and string it creates is released when the session is
 * closed. Values must not outlive their session. Individual values may still
 * be closed earlier for fine-grained control; closing them twice is
 * harmless.</p>
 *
 * <p>Closing a session synchronizes its stream first, so pending work
 * completes and asynchronous MLX errors surface at the closing point instead
 * of being lost. Use {@link #close(boolean)} to skip the synchronization.</p>
 *
 * <p>A process-wide lifecycle guard serializes Java-initiated native calls,
 * so sharing a session across threads is safe and never races with
 * {@link #close()}. This is not a promise of parallel native execution; the
 * documented MLX C API does not guarantee concurrent graph evaluation.</p>
 */
public final class MlxSession implements AutoCloseable {
    private static final Cleaner CLEANER = Cleaner.create();

    private final DeviceType deviceType;
    private final int deviceIndex;
    private final State state;
    private final Cleaner.Cleanable cleanable;

    private MlxSession(DeviceType deviceType, int deviceIndex, State state) {
        this.deviceType = deviceType;
        this.deviceIndex = deviceIndex;
        this.state = state;
        this.cleanable = CLEANER.register(this, state);
    }

    /**
     * Creates a session on the CPU device with index zero.
     *
     * @return a new CPU session
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/device.html">MLX C 0.4.1: Device</a>
     */
    public static MlxSession cpu() {
        return of(DeviceType.CPU, 0);
    }

    /**
     * Creates a session on the GPU device with index zero.
     *
     * @return a new GPU session
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/device.html">MLX C 0.4.1: Device</a>
     */
    public static MlxSession gpu() {
        return of(DeviceType.GPU, 0);
    }

    /**
     * Creates a session on a device of the given kind and zero-based index.
     *
     * <p>The session owns its device handle and the default stream of that
     * device.</p>
     *
     * @param type the device kind
     * @param index the non-negative device index
     * @return a new session
     * @throws IllegalArgumentException if the index is negative
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/device.html">MLX C 0.4.1: Device</a>
     */
    public static MlxSession of(DeviceType type, int index) {
        Objects.requireNonNull(type, "type");
        if (index < 0) {
            throw new IllegalArgumentException("device index must be non-negative: " + index);
        }
        MlxDevice device = MlxDevice.of(type, index);
        MlxStream stream;
        try {
            stream = MlxStream.onDevice(device);
        } catch (RuntimeException | Error failure) {
            device.close();
            throw failure;
        }
        return new MlxSession(type, index, new State(device, stream, new NativeRegistry()));
    }

    /**
     * Returns the kind of device this session runs on.
     *
     * @return the device kind
     */
    public DeviceType deviceType() {
        return deviceType;
    }

    /**
     * Returns the index of the device this session runs on.
     *
     * @return the zero-based device index
     */
    public int deviceIndex() {
        return deviceIndex;
    }

    /**
     * Returns a new independent handle to this session's device.
     *
     * <p>The caller owns the returned handle and must close it. The session
     * keeps its own device handle and is unaffected.</p>
     *
     * @return a new device handle owned by the caller
     */
    public MlxDevice device() {
        ensureOpen();
        return MlxDevice.of(deviceType, deviceIndex);
    }

    /**
     * Returns a new independent handle to this session's stream.
     *
     * <p>The caller owns the returned handle and must close it. The session
     * keeps its own stream handle and is unaffected.</p>
     *
     * @return a new stream handle owned by the caller
     */
    public MlxStream stream() {
        ensureOpen();
        MlxDevice device = MlxDevice.of(deviceType, deviceIndex);
        try {
            return MlxStream.onDevice(device);
        } finally {
            device.close();
        }
    }

    /**
     * Blocks until the work scheduled on this session's stream has completed.
     *
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/stream.html">MLX C 0.4.1: Stream</a>
     */
    public void synchronize() {
        ensureOpen();
        state.stream.synchronize();
    }

    // ------------------------------------------------------------------
    // Generation based release
    // ------------------------------------------------------------------

    /**
     * Returns a token that identifies the native handles this session has
     * created so far.
     *
     * <p>A session owns every value it creates until it is closed, which is
     * the right default for a short computation but not for a decoding loop:
     * each generated token creates hundreds of intermediate arrays, and
     * keeping them all alive exhausts memory on a small machine. Take a mark
     * before the step and release it afterwards with {@link #releaseTo(int)}
     * to drop the step's temporaries while long-lived values (a key-value
     * cache, the model weights) stay alive.</p>
     *
     * <p>Handles released this way behave like closed values: using the
     * corresponding {@link MlxArray} afterwards fails with
     * {@link IllegalStateException}.</p>
     *
     * @return a token for {@link #releaseTo(int)}
     * @throws IllegalStateException if the session is closed
     */
    public int mark() {
        ensureOpen();
        return state.registry.mark();
    }

    /**
     * Releases every native handle this session created at or after
     * {@code mark}, in reverse creation order, and forgets them.
     *
     * <p>The session stays open, so it can be used for the next step. Values
     * created before {@code mark} are untouched. Releasing a handle twice is
     * harmless: the second call finds nothing to release.</p>
     *
     * @param mark a token obtained from {@link #mark()}
     * @throws IllegalStateException if the session is closed
     * @throws IllegalArgumentException if the token is out of range
     */
    public void releaseTo(int mark) {
        ensureOpen();
        state.registry.releaseFrom(mark);
    }

    /**
     * Returns the number of native handles this session currently tracks.
     *
     * <p>The count is a cheap proxy for the live set of native values: it
     * grows with every value the session creates and drops again when values
     * are released with {@link #releaseTo(int)} or closed individually. It is
     * useful to assert that a decoding loop does not accumulate
     * intermediates.</p>
     *
     * @return the number of tracked handles
 * @throws IllegalStateException if the session is closed
     */
    public int trackedHandles() {
        ensureOpen();
        return state.registry.size();
    }

    // ------------------------------------------------------------------
    // Array factories
    // ------------------------------------------------------------------

    /**
     * Creates an array by copying exactly {@code data.byteSize()} bytes using
     * C {@code mlx_array_new_data}.
     *
     * @param dtype the element type
     * @param shape dimensions with a product matching the data byte count
     * @param data bytes in native byte order
     * @return a new array owned by this session
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/array.html">MLX C 0.4.1: Array</a>
     */
    public MlxArray array(DType dtype, int[] shape, MemorySegment data) {
        ensureOpen();
        return adopt(NativeArrayOps.fromData(dtype, shape, data));
    }

    /**
     * Creates an array from raw bytes in native byte order via
     * {@code mlx_array_new_data}.
     *
     * @param dtype the element type
     * @param shape the dimensions
     * @param data raw data in native byte order
     * @return a new array owned by this session
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/array.html">MLX C 0.4.1: Array</a>
     */
    public MlxArray array(DType dtype, int[] shape, byte[] data) {
        Objects.requireNonNull(data, "data");
        return array(dtype, shape, MemorySegment.ofArray(data));
    }

    /**
     * Creates a FLOAT32 array from Java floats via {@code mlx_array_new_data}.
     *
     * @param shape the dimensions
     * @param data the values to copy
     * @return a new array owned by this session
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/array.html">MLX C 0.4.1: Array</a>
     */
    public MlxArray floats(int[] shape, float[] data) {
        Objects.requireNonNull(data, "data");
        return array(DType.FLOAT32, shape, MemorySegment.ofArray(data));
    }

    /**
     * Creates a FLOAT64 array from Java doubles via {@code mlx_array_new_data}.
     *
     * @param shape the dimensions
     * @param data the values to copy
     * @return a new array owned by this session
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/array.html">MLX C 0.4.1: Array</a>
     */
    public MlxArray doubles(int[] shape, double[] data) {
        Objects.requireNonNull(data, "data");
        return array(DType.FLOAT64, shape, MemorySegment.ofArray(data));
    }

    /**
     * Creates an INT32 array from Java ints via {@code mlx_array_new_data}.
     *
     * @param shape the dimensions
     * @param data the values to copy
     * @return a new array owned by this session
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/array.html">MLX C 0.4.1: Array</a>
     */
    public MlxArray ints(int[] shape, int[] data) {
        Objects.requireNonNull(data, "data");
        return array(DType.INT32, shape, MemorySegment.ofArray(data));
    }

    /**
     * Creates an INT64 array from Java longs via {@code mlx_array_new_data}.
     *
     * @param shape the dimensions
     * @param data the values to copy
     * @return a new array owned by this session
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/array.html">MLX C 0.4.1: Array</a>
     */
    public MlxArray longs(int[] shape, long[] data) {
        Objects.requireNonNull(data, "data");
        return array(DType.INT64, shape, MemorySegment.ofArray(data));
    }

    /**
     * Creates a BOOL array from Java booleans via {@code mlx_array_new_data}.
     *
     * @param shape the dimensions
     * @param data the values to copy
     * @return a new array owned by this session
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/array.html">MLX C 0.4.1: Array</a>
     */
    public MlxArray booleans(int[] shape, boolean[] data) {
        Objects.requireNonNull(data, "data");
        byte[] bytes = new byte[data.length];
        for (int index = 0; index < data.length; index++) {
            bytes[index] = (byte) (data[index] ? 1 : 0);
        }
        return array(DType.BOOL, shape, bytes);
    }

    /**
     * Creates a zero-dimensional BOOL scalar with {@code mlx_array_new_bool}.
     *
     * @param value the scalar value
     * @return a new array owned by this session
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/array.html">MLX C 0.4.1: Array</a>
     */
    public MlxArray scalar(boolean value) {
        ensureOpen();
        return adopt(NativeArrayOps.newBool(value));
    }

    /**
     * Creates a zero-dimensional INT32 scalar with {@code mlx_array_new_int}.
     *
     * @param value the scalar value
     * @return a new array owned by this session
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/array.html">MLX C 0.4.1: Array</a>
     */
    public MlxArray scalar(int value) {
        ensureOpen();
        return adopt(NativeArrayOps.newInt(value));
    }

    /**
     * Creates a zero-dimensional FLOAT32 scalar with {@code mlx_array_new_float}.
     *
     * @param value the scalar value
     * @return a new array owned by this session
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/array.html">MLX C 0.4.1: Array</a>
     */
    public MlxArray scalar(float value) {
        ensureOpen();
        return adopt(NativeArrayOps.newFloat(value));
    }

    /**
     * Creates a zero-dimensional FLOAT64 scalar with
     * {@code mlx_array_new_float64}.
     *
     * @param value the scalar value
     * @return a new array owned by this session
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/array.html">MLX C 0.4.1: Array</a>
     */
    public MlxArray scalar(double value) {
        ensureOpen();
        return adopt(NativeArrayOps.newFloat64(value));
    }

    /**
     * Creates a zero-dimensional COMPLEX64 scalar with
     * {@code mlx_array_new_complex}.
     *
     * @param real the real part
     * @param imaginary the imaginary part
     * @return a new array owned by this session
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/array.html">MLX C 0.4.1: Array</a>
     */
    public MlxArray complex(float real, float imaginary) {
        ensureOpen();
        return adopt(NativeArrayOps.newComplex(real, imaginary));
    }

    // ------------------------------------------------------------------
    // Creation operations
    // ------------------------------------------------------------------

    /**
     * Creates a FLOAT32 array of zeros with C {@code mlx_zeros}.
     *
     * @param shape the dimensions
     * @return a new array owned by this session
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/ops.html">MLX C 0.4.1: Operations</a>
     */
    public MlxArray zeros(int... shape) {
        return zeros(DType.FLOAT32, shape);
    }

    /**
     * Creates an array of zeros with C {@code mlx_zeros}.
     *
     * @param dtype the element type
     * @param shape the dimensions
     * @return a new array owned by this session
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/ops.html">MLX C 0.4.1: Operations</a>
     */
    public MlxArray zeros(DType dtype, int... shape) {
        Objects.requireNonNull(dtype, "dtype");
        Objects.requireNonNull(shape, "shape");
        ensureOpen();
        return adopt(NativeArrayOps.zeros(dtype, shape, state.stream.handle()));
    }

    /**
     * Creates a FLOAT32 array of ones with C {@code mlx_ones}.
     *
     * @param shape the dimensions
     * @return a new array owned by this session
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/ops.html">MLX C 0.4.1: Operations</a>
     */
    public MlxArray ones(int... shape) {
        return ones(DType.FLOAT32, shape);
    }

    /**
     * Creates an array of ones with C {@code mlx_ones}.
     *
     * @param dtype the element type
     * @param shape the dimensions
     * @return a new array owned by this session
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/ops.html">MLX C 0.4.1: Operations</a>
     */
    public MlxArray ones(DType dtype, int... shape) {
        Objects.requireNonNull(dtype, "dtype");
        Objects.requireNonNull(shape, "shape");
        ensureOpen();
        return adopt(NativeArrayOps.ones(dtype, shape, state.stream.handle()));
    }

    /**
     * Creates a FLOAT32 array filled with one value using C {@code mlx_full}.
     *
     * <p>The fill value is interpreted as a float32 and then cast to
     * {@code dtype}, matching MLX and NumPy semantics: an INT32 fill of
     * {@code 7.9f} produces {@code 7}.</p>
     *
     * @param shape the dimensions
     * @param value the value every element receives
     * @return a new array owned by this session
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/ops.html">MLX C 0.4.1: Operations</a>
     */
    public MlxArray full(int[] shape, float value) {
        return full(DType.FLOAT32, shape, value);
    }

    /**
     * Creates an array filled with one value using C {@code mlx_full}.
     *
     * <p>The fill value is interpreted as a float32 and then cast to
     * {@code dtype}.</p>
     *
     * @param dtype the element type
     * @param shape the dimensions
     * @param value the value every element receives
     * @return a new array owned by this session
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/ops.html">MLX C 0.4.1: Operations</a>
     */
    public MlxArray full(DType dtype, int[] shape, float value) {
        Objects.requireNonNull(dtype, "dtype");
        Objects.requireNonNull(shape, "shape");
        ensureOpen();
        // Validate the shape before allocating the temporary fill value.
        NativeShapes.elementCount(shape);
        MlxArray values = scalar(value);
        try {
            return adopt(NativeArrayOps.full(dtype, shape, values.handle(), state.stream.handle()));
        } finally {
            values.close();
        }
    }

    /**
     * Creates a FLOAT32 range with C {@code mlx_arange}.
     *
     * @param start the first value
     * @param stop the exclusive upper bound
     * @param step the distance between values
     * @return a new array owned by this session
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/ops.html">MLX C 0.4.1: Operations</a>
     */
    public MlxArray arange(double start, double stop, double step) {
        return arange(DType.FLOAT32, start, stop, step);
    }

    /**
     * Creates a range with C {@code mlx_arange}.
     *
     * @param dtype the element type
     * @param start the first value
     * @param stop the exclusive upper bound
     * @param step the distance between values
     * @return a new array owned by this session
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/ops.html">MLX C 0.4.1: Operations</a>
     */
    public MlxArray arange(DType dtype, double start, double stop, double step) {
        Objects.requireNonNull(dtype, "dtype");
        ensureOpen();
        return adopt(NativeArrayOps.arange(dtype, start, stop, step, state.stream.handle()));
    }

    /**
     * Creates a FLOAT32 evenly spaced range with C {@code mlx_linspace}.
     *
     * @param start the first value
     * @param stop the last value
     * @param count the number of values
     * @return a new array owned by this session
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/ops.html">MLX C 0.4.1: Operations</a>
     */
    public MlxArray linspace(double start, double stop, int count) {
        return linspace(DType.FLOAT32, start, stop, count);
    }

    /**
     * Creates an evenly spaced range with C {@code mlx_linspace}.
     *
     * @param dtype the element type
     * @param start the first value
     * @param stop the last value
     * @param count the number of values
     * @return a new array owned by this session
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/ops.html">MLX C 0.4.1: Operations</a>
     */
    public MlxArray linspace(DType dtype, double start, double stop, int count) {
        Objects.requireNonNull(dtype, "dtype");
        ensureOpen();
        return adopt(NativeArrayOps.linspace(dtype, start, stop, count, state.stream.handle()));
    }

    /**
     * Quantizes weights with C {@code mlx_quantize}.
     *
     * <p>The result is a vector of three arrays: the packed weights, the
     * per-group scales and the per-group biases. The packed weights are the
     * input of {@link MlxArray#quantizedMatmul}, so a weight can stay in 4
     * bit for the whole life of a model.</p>
     *
     * @param weights the weights to quantize
     * @param groupSize the number of weights per group
     * @param bits the number of bits per weight
     * @param mode the quantization mode, {@code "affine"} or
     *     {@code "mxfp4"}
     * @return a vector with the packed weights, the scales and the biases
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/ops.html">MLX C 0.4.1: Operations</a>
     */
    public MlxArrayVector quantize(MlxArray weights, int groupSize, int bits, String mode) {
        Objects.requireNonNull(weights, "weights");
        Objects.requireNonNull(mode, "mode");
        ensureOpen();
        NativeHandle handle = NativeFastOps.quantize(weights.handle(), MlxOptionalInt.of(groupSize),
                MlxOptionalInt.of(bits), mode, state.stream.handle());
        return new MlxArrayVector(this, registerHandle(handle));
    }

    /**
     * Creates a random key from a 64 bit seed with C
     * {@code mlx_random_key}.
     *
     * <p>A key is the state of MLX's random generator. Keeping it lets a
     * sampler produce the same tokens for the same seed.</p>
     *
     * @param seed the seed
     * @return a new key owned by this session
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/random.html">MLX C 0.4.1: Random</a>
     */
    public MlxArray randomKey(long seed) {
        ensureOpen();
        return adopt(NativeRandomOps.key(seed));
    }

    /**
     * Splits a random key into two independent keys with C
     * {@code mlx_random_split}.
     *
     * <p>The pair is returned together because a split always produces two
     * keys; the first continues the stream and the second starts an
     * independent one.</p>
     *
     * @param key the key to split
     * @return the two new keys, owned by this session
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/random.html">MLX C 0.4.1: Random</a>
     */
    public MlxRandomKeys randomSplit(MlxArray key) {
        Objects.requireNonNull(key, "key");
        ensureOpen();
        NativeHandle[] handles = NativeRandomOps.split(key.handle(), state.stream.handle());
        MlxArray first = adopt(handles[0]);
        MlxArray second = adopt(handles[1]);
        return new MlxRandomKeys(first, second);
    }

    /**
     * Concatenates the arrays of a vector along one axis with C
     * {@code mlx_concatenate_axis}.
     *
     * @param arrays the arrays to concatenate; all of them must have the same
     *     shape except along the concatenation axis
     * @param axis the axis to concatenate along
     * @return a new array owned by this session
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/ops.html">MLX C 0.4.1: Operations</a>
     */
    public MlxArray concatenateNoAxis(MlxArrayVector arrays) {
        Objects.requireNonNull(arrays, "arrays");
        ensureOpen();
        return adopt(NativeArrayOps.concatenate(arrays.handle(), state.stream.handle()));
    }

    public MlxArray concatenate(MlxArrayVector arrays, int axis) {
        Objects.requireNonNull(arrays, "arrays");
        ensureOpen();
        return adopt(NativeArrayOps.concatenateAxis(arrays.handle(), axis, state.stream.handle()));
    }

    // ------------------------------------------------------------------
    // File IO
    // ------------------------------------------------------------------

    /**
     * Loads a single NPY array with C {@code mlx_load}.
     *
     * @param file the .npy file path
     * @return a new array owned by this session
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/io.html">MLX C 0.4.1: IO Operations</a>
     */
    public MlxArray load(Path file) {
        Objects.requireNonNull(file, "file");
        ensureOpen();
        return adopt(NativeIOOps.loadArray(file, state.stream.handle()));
    }

    /**
     * Loads all arrays and metadata from a safetensors file with C
     * {@code mlx_load_safetensors}.
     *
     * <p>The archive owns the loaded arrays; closing the session releases
     * them as well.</p>
     *
     * @param file the .safetensors file path
     * @return an archive that owns all loaded arrays
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/io.html">MLX C 0.4.1: IO Operations</a>
     */
    public MlxSafetensors loadSafetensors(Path file) {
        Objects.requireNonNull(file, "file");
        ensureOpen();
        NativeIOOps.LoadedSafetensors loaded =
                NativeIOOps.loadSafetensors(file, state.stream.handle());
        Map<String, MlxArray> arrays = new LinkedHashMap<>();
        try {
            for (Map.Entry<String, NativeHandle> entry : loaded.arrays().entrySet()) {
                arrays.put(entry.getKey(), adopt(entry.getValue()));
            }
        } catch (RuntimeException | Error failure) {
            for (NativeHandle handle : loaded.arrays().values()) {
                try {
                    handle.close();
                } catch (RuntimeException | Error ignored) {
                    // Best-effort cleanup after a failed wrapping step.
                }
            }
            throw failure;
        }
        return new MlxSafetensors(arrays, loaded.metadata());
    }

    /**
     * Saves an array in NPY format with C {@code mlx_save}. The array is not
     * closed by this call.
     *
     * @param file the destination .npy file path
     * @param array the array to save
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/io.html">MLX C 0.4.1: IO Operations</a>
     */
    public void save(Path file, MlxArray array) {
        Objects.requireNonNull(file, "file");
        Objects.requireNonNull(array, "array");
        ensureOpen();
        NativeIOOps.saveArray(file, array.handle());
    }

    /**
     * Saves arrays and metadata as safetensors with C
     * {@code mlx_save_safetensors}. The source arrays are not closed.
     *
     * @param file the destination .safetensors file path
     * @param arrays tensor names mapped to open arrays
     * @param metadata optional string metadata (must not be null)
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/io.html">MLX C 0.4.1: IO Operations</a>
     */
    public void saveSafetensors(
            Path file, Map<String, MlxArray> arrays, Map<String, String> metadata) {
        Objects.requireNonNull(file, "file");
        Objects.requireNonNull(arrays, "arrays");
        Objects.requireNonNull(metadata, "metadata");
        ensureOpen();
        Map<String, NativeHandle> handles = new LinkedHashMap<>();
        for (Map.Entry<String, MlxArray> entry : arrays.entrySet()) {
            String name = Objects.requireNonNull(entry.getKey(), "array key");
            MlxArray array = Objects.requireNonNull(entry.getValue(), "array for " + name);
            handles.put(name, array.handle());
        }
        NativeIOOps.saveSafetensors(file, handles, metadata);
    }

    /**
     * Saves arrays as safetensors with empty metadata.
     *
     * @param file the destination .safetensors file path
     * @param arrays tensor names mapped to open arrays
     */
    public void saveSafetensors(Path file, Map<String, MlxArray> arrays) {
        saveSafetensors(file, arrays, Map.of());
    }

    // ------------------------------------------------------------------
    // Containers
    // ------------------------------------------------------------------

    /**
     * Creates an empty vector of arrays with {@code mlx_vector_array_new}.
     *
     * @return a new vector owned by this session
     */
    public MlxArrayVector arrayVector() {
        ensureOpen();
        return MlxArrayVector.empty(this);
    }

    /**
     * Creates a vector holding copies of the given arrays with
     * {@code mlx_vector_array_new_data}.
     *
     * @param arrays the arrays to copy; no element may be {@code null}
     * @return a new vector owned by this session
     */
    public MlxArrayVector arrayVector(MlxArray... arrays) {
        Objects.requireNonNull(arrays, "arrays");
        ensureOpen();
        return MlxArrayVector.of(this, arrays);
    }

    /**
     * Creates a vector holding copies of the given arrays with
     * {@code mlx_vector_array_new_data}.
     *
     * @param arrays the arrays to copy; no element may be {@code null}
     * @return a new vector owned by this session
     */
    public MlxArrayVector arrayVector(List<MlxArray> arrays) {
        Objects.requireNonNull(arrays, "arrays");
        ensureOpen();
        return MlxArrayVector.from(this, arrays);
    }

    /**
     * Creates a vector holding a copy of exactly one array with
     * {@code mlx_vector_array_new_value}.
     *
     * @param array the array to copy
     * @return a new single-element vector owned by this session
     */
    public MlxArrayVector arrayVectorOfValue(MlxArray array) {
        Objects.requireNonNull(array, "array");
        ensureOpen();
        return MlxArrayVector.ofValue(this, array);
    }

    /**
     * Creates an empty vector of vectors of arrays with
     * {@code mlx_vector_vector_array_new}.
     *
     * @return a new vector owned by this session
     */
    public MlxArrayVectorVector arrayVectorVector() {
        ensureOpen();
        return MlxArrayVectorVector.empty(this);
    }

    /**
     * Creates a vector holding copies of the given inner vectors with
     * {@code mlx_vector_vector_array_new_data}.
     *
     * @param vectors the inner vectors to copy; no element may be {@code null}
     * @return a new vector owned by this session
     */
    public MlxArrayVectorVector arrayVectorVector(MlxArrayVector... vectors) {
        Objects.requireNonNull(vectors, "vectors");
        ensureOpen();
        return MlxArrayVectorVector.of(this, vectors);
    }

    /**
     * Creates a vector holding copies of the given inner vectors with
     * {@code mlx_vector_vector_array_new_data}.
     *
     * @param vectors the inner vectors to copy; no element may be {@code null}
     * @return a new vector owned by this session
     */
    public MlxArrayVectorVector arrayVectorVector(List<MlxArrayVector> vectors) {
        Objects.requireNonNull(vectors, "vectors");
        ensureOpen();
        return MlxArrayVectorVector.from(this, vectors);
    }

    /**
     * Creates a vector holding a copy of exactly one inner vector with
     * {@code mlx_vector_vector_array_new_value}.
     *
     * @param vector the inner vector to copy
     * @return a new single-element vector owned by this session
     */
    public MlxArrayVectorVector arrayVectorVectorOfValue(MlxArrayVector vector) {
        Objects.requireNonNull(vector, "vector");
        ensureOpen();
        return MlxArrayVectorVector.ofValue(this, vector);
    }

    /**
     * Creates an empty vector of ints with {@code mlx_vector_int_new}.
     *
     * @return a new vector owned by this session
     */
    public MlxIntVector intVector() {
        ensureOpen();
        return MlxIntVector.empty(this);
    }

    /**
     * Creates a vector holding copies of the given values with
     * {@code mlx_vector_int_new_data}.
     *
     * @param values the values to copy
     * @return a new vector owned by this session
     */
    public MlxIntVector intVector(int... values) {
        Objects.requireNonNull(values, "values");
        ensureOpen();
        return MlxIntVector.of(this, values);
    }

    /**
     * Creates a vector holding exactly one value with
     * {@code mlx_vector_int_new_value}.
     *
     * @param value the single value
     * @return a new single-element vector owned by this session
     */
    public MlxIntVector intVectorOfValue(int value) {
        ensureOpen();
        return MlxIntVector.ofValue(this, value);
    }

    /**
     * Creates an empty vector of strings with {@code mlx_vector_string_new}.
     *
     * @return a new vector owned by this session
     */
    public MlxStringVector stringVector() {
        ensureOpen();
        return MlxStringVector.empty(this);
    }

    /**
     * Creates a vector holding copies of the given values with
     * {@code mlx_vector_string_new_data}.
     *
     * @param values the values to copy; no element may be {@code null}
     * @return a new vector owned by this session
     */
    public MlxStringVector stringVector(String... values) {
        Objects.requireNonNull(values, "values");
        ensureOpen();
        return MlxStringVector.of(this, values);
    }

    /**
     * Creates a vector holding copies of the given values with
     * {@code mlx_vector_string_new_data}.
     *
     * @param values the values to copy; no element may be {@code null}
     * @return a new vector owned by this session
     */
    public MlxStringVector stringVector(List<String> values) {
        Objects.requireNonNull(values, "values");
        ensureOpen();
        return MlxStringVector.from(this, values);
    }

    /**
     * Creates a vector holding exactly one value with
     * {@code mlx_vector_string_new_value}.
     *
     * @param value the single value
     * @return a new single-element vector owned by this session
     */
    public MlxStringVector stringVectorOfValue(String value) {
        Objects.requireNonNull(value, "value");
        ensureOpen();
        return MlxStringVector.ofValue(this, value);
    }

    /**
     * Creates an empty string-to-array map with
     * {@code mlx_map_string_to_array_new}.
     *
     * @return a new map owned by this session
     */
    public MlxStringArrayMap stringArrayMap() {
        ensureOpen();
        return MlxStringArrayMap.empty(this);
    }

    /**
     * Creates an empty string-to-string map with
     * {@code mlx_map_string_to_string_new}.
     *
     * @return a new map owned by this session
     */
    public MlxStringStringMap stringStringMap() {
        ensureOpen();
        return MlxStringStringMap.empty(this);
    }

    /**
     * Creates an owning copy of a Java string with {@code mlx_string_new_data}.
     *
     * @param value the text to copy; it must not contain NUL
     * @return a new string owned by this session
     * @throws IllegalArgumentException if {@code value} contains NUL
     */
    public MlxString string(String value) {
        Objects.requireNonNull(value, "value");
        ensureOpen();
        return MlxString.of(this, value);
    }

    // ------------------------------------------------------------------
    // Lifetime
    // ------------------------------------------------------------------

    /**
     * Returns whether this session has been closed. No native call is made.
     *
     * @return {@code true} after {@link #close()}
     */
    public boolean isClosed() {
        return state.released.get();
    }

    /**
     * Synchronizes the session's stream and releases every handle the session
     * created, in reverse creation order, then releases the session's own
     * stream and device.
     *
     * <p>Calling this method more than once has no further effect.</p>
     *
     * @throws MlxNativeException if releasing a native resource fails
     */
    @Override
    public void close() {
        close(true);
    }

    /**
     * Releases every handle the session created, in reverse creation order,
     * then releases the session's own stream and device.
     *
     * @param synchronize whether to wait for the session's pending work first
     * @throws MlxNativeException if releasing a native resource fails
     */
    public void close(boolean synchronize) {
        try {
            state.release(synchronize);
        } finally {
            cleanable.clean();
        }
    }

    @Override
    public String toString() {
        return isClosed()
                ? "MlxSession[closed]"
                : "MlxSession[" + deviceType.name().toLowerCase(java.util.Locale.ROOT) + "]";
    }

    // ------------------------------------------------------------------
    // Internal contract
    // ------------------------------------------------------------------

    /**
     * Registers a handle with this session and wraps it in an array.
     *
     * <p>If the session was closed in the meantime, the handle is released
     * instead of being leaked.</p>
     */
    MlxArray adopt(NativeHandle handle) {
        registerOrRelease(handle);
        return new MlxArray(this, handle);
    }

    /**
     * Registers a handle with this session and returns it.
     *
     * <p>If the session was closed in the meantime, the handle is released
     * instead of being leaked.</p>
     */
    NativeHandle registerHandle(NativeHandle handle) {
        registerOrRelease(handle);
        return handle;
    }

    private void registerOrRelease(NativeHandle handle) {
        try {
            register(handle);
        } catch (RuntimeException | Error failure) {
            try {
                handle.close();
            } catch (RuntimeException | Error ignored) {
                // The registration failure is the more useful one to report.
            }
            throw failure;
        }
    }

    /**
     * Removes a handle that its owner released explicitly.
     */
    void unregister(NativeHandle handle) {
        state.registry.unregister(handle);
    }

    /**
     * Returns this session's stream handle for native calls.
     */
    NativeHandle streamHandle() {
        ensureOpen();
        return state.stream.handle();
    }

    /**
     * Checks that an operand may be combined with an array of this session.
     *
     * <p>Operands must live on the same device — same kind <em>and</em> same
     * index — because the operation is scheduled on the receiver's stream.</p>
     *
     * @throws IllegalStateException if the operand's session is closed
     * @throws IllegalArgumentException if the operands live on different devices
     */
    void requireCompatible(MlxArray other) {
        Objects.requireNonNull(other, "other");
        MlxSession otherSession = other.session();
        if (otherSession.isClosed()) {
            throw new IllegalStateException(
                    "The session that owns the other array is closed");
        }
        if (otherSession.deviceType != deviceType || otherSession.deviceIndex != deviceIndex) {
            throw new IllegalArgumentException("cannot combine a "
                    + otherSession.deviceLabel() + " array with a " + deviceLabel() + " array");
        }
    }

    /**
     * Returns a human readable name for this session's device.
     */
    String deviceLabel() {
        return deviceType.name().toLowerCase(java.util.Locale.ROOT) + "[" + deviceIndex + "]";
    }

    /**
     * Fails when the session has been closed.
     */
    void ensureOpen() {
        if (isClosed()) {
            throw new IllegalStateException("The MLX session is closed");
        }
    }

    private void register(NativeHandle handle) {
        if (isClosed()) {
            throw new IllegalStateException("The MLX session is closed");
        }
        state.registry.register(handle);
    }

    /**
     * The resources a session owns. The state never references the session
     * itself, so it can be handed to a {@link Cleaner}.
     */
    private static final class State implements Runnable {
        private final MlxDevice device;
        private final MlxStream stream;
        private final NativeRegistry registry;
        private final AtomicBoolean released = new AtomicBoolean();

        private State(MlxDevice device, MlxStream stream, NativeRegistry registry) {
            this.device = device;
            this.stream = stream;
            this.registry = registry;
        }

        @Override
        public void run() {
            try {
                release(false);
            } catch (RuntimeException | Error ignored) {
                // A cleaner thread has no Java caller to report a failure to.
            }
        }

        void release(boolean synchronize) {
            if (!released.compareAndSet(false, true)) {
                return;
            }
            Throwable failure = null;
            if (synchronize) {
                try {
                    stream.synchronize();
                } catch (Throwable throwable) {
                    failure = throwable;
                }
            }
            try {
                registry.releaseAll();
            } catch (Throwable throwable) {
                failure = merge(failure, throwable);
            }
            try {
                stream.close();
            } catch (Throwable throwable) {
                failure = merge(failure, throwable);
            }
            try {
                device.close();
            } catch (Throwable throwable) {
                failure = merge(failure, throwable);
            }
            if (failure != null) {
                throw rethrow(failure);
            }
        }

        private static Throwable merge(Throwable first, Throwable next) {
            if (first == null) {
                return next;
            }
            first.addSuppressed(next);
            return first;
        }

        private static RuntimeException rethrow(Throwable failure) {
            if (failure instanceof RuntimeException runtimeException) {
                return runtimeException;
            }
            if (failure instanceof Error error) {
                throw error;
            }
            return new MlxNativeException("mlx_resource_free", failure.getMessage(), 0);
        }
    }
}
