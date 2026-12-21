package stone.mlx4j.core;

import stone.mlx4j.core.internal.NativeArrayOps;
import stone.mlx4j.core.internal.NativeHandle;

import java.lang.foreign.MemorySegment;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.util.Objects;

/**
 * A Java handle to a lazy MLX array.
 *
 * <p>The C API contract is the <a
 * href="https://ml-explore.github.io/mlx-c/build/html/array.html">Array
 * reference</a> and the <a
 * href="https://ml-explore.github.io/mlx-c/build/html/ops.html">Operations
 * reference</a> of MLX C 0.4.1.</p>
 *
 * <p>An instance owns one native value. Operations return new arrays and
 * never mutate their inputs. The array is lazy: call {@link #eval()} or a
 * data-reading method to force evaluation. All operations take an explicit
 * stream. A process-wide lifecycle guard serializes Java-initiated native
 * calls, so sharing handles across threads is safe and never races with
 * {@link #close()}. This is not a promise of parallel native execution; the
 * documented MLX C API does not guarantee concurrent graph evaluation. Later
 * calls after close fail with {@link IllegalStateException}. Closing is
 * idempotent.</p>
 */
public final class MlxArray implements AutoCloseable {
    private final NativeHandle handle;

    private MlxArray(NativeHandle handle) {
        this.handle = handle;
    }

    static MlxArray wrap(NativeHandle handle) {
        return new MlxArray(handle);
    }

    NativeHandle handle() {
        return handle;
    }

    /**
     * Creates an array by copying exactly {@code data.byteSize()} bytes using
     * C {@code mlx_array_new_data}.
     *
     * @param dtype the element type
     * @param shape dimensions with a product matching the data byte count
     * @param data bytes in native byte order
     * @return a new owning array handle
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/array.html">MLX C 0.4.1: Array</a>
     */
    public static MlxArray of(DType dtype, int[] shape, MemorySegment data) {
        return new MlxArray(NativeArrayOps.fromData(dtype, shape, data));
    }

    /**
     * Creates an array from raw bytes in native byte order via
     * {@code mlx_array_new_data}.
     *
     * @param dtype the element type
     * @param shape the dimensions
     * @param data raw data in native byte order
     * @return a new owning array handle
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/array.html">MLX C 0.4.1: Array</a>
     */
    public static MlxArray ofBytes(DType dtype, int[] shape, byte[] data) {
        Objects.requireNonNull(data, "data");
        return new MlxArray(NativeArrayOps.fromData(
                dtype, shape, MemorySegment.ofArray(data)));
    }

    /**
     * Creates a FLOAT32 array from Java floats via {@code mlx_array_new_data}.
     *
     * @param shape the dimensions
     * @param data the values to copy
     * @return a new owning array handle
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/array.html">MLX C 0.4.1: Array</a>
     */
    public static MlxArray ofFloats(int[] shape, float[] data) {
        Objects.requireNonNull(data, "data");
        return new MlxArray(NativeArrayOps.fromData(
                DType.FLOAT32, shape, MemorySegment.ofArray(data)));
    }

    /**
     * Creates a FLOAT64 array from Java doubles via {@code mlx_array_new_data}.
     *
     * @param shape the dimensions
     * @param data the values to copy
     * @return a new owning array handle
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/array.html">MLX C 0.4.1: Array</a>
     */
    public static MlxArray ofDoubles(int[] shape, double[] data) {
        Objects.requireNonNull(data, "data");
        return new MlxArray(NativeArrayOps.fromData(
                DType.FLOAT64, shape, MemorySegment.ofArray(data)));
    }

    /**
     * Creates an INT32 array from Java ints via {@code mlx_array_new_data}.
     *
     * @param shape the dimensions
     * @param data the values to copy
     * @return a new owning array handle
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/array.html">MLX C 0.4.1: Array</a>
     */
    public static MlxArray ofInts(int[] shape, int[] data) {
        Objects.requireNonNull(data, "data");
        return new MlxArray(NativeArrayOps.fromData(
                DType.INT32, shape, MemorySegment.ofArray(data)));
    }

    /**
     * Creates an INT64 array from Java longs via {@code mlx_array_new_data}.
     *
     * @param shape the dimensions
     * @param data the values to copy
     * @return a new owning array handle
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/array.html">MLX C 0.4.1: Array</a>
     */
    public static MlxArray ofLongs(int[] shape, long[] data) {
        Objects.requireNonNull(data, "data");
        return new MlxArray(NativeArrayOps.fromData(
                DType.INT64, shape, MemorySegment.ofArray(data)));
    }

    /**
     * Creates a BOOL array from Java booleans via {@code mlx_array_new_data}.
     *
     * @param shape the dimensions
     * @param data the values to copy
     * @return a new owning array handle
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/array.html">MLX C 0.4.1: Array</a>
     */
    public static MlxArray ofBooleans(int[] shape, boolean[] data) {
        Objects.requireNonNull(data, "data");
        byte[] bytes = new byte[data.length];
        for (int index = 0; index < data.length; index++) {
            bytes[index] = (byte) (data[index] ? 1 : 0);
        }
        return new MlxArray(NativeArrayOps.fromData(DType.BOOL, shape, MemorySegment.ofArray(bytes)));
    }

    /**
     * Creates a zero-dimensional BOOL scalar with {@code mlx_array_new_bool}.
     *
     * @param value the scalar value
     * @return a new owning array handle
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/array.html">MLX C 0.4.1: Array</a>
     */
    public static MlxArray ofScalar(boolean value) {
        return new MlxArray(NativeArrayOps.newBool(value));
    }

    /**
     * Creates a zero-dimensional INT32 scalar with {@code mlx_array_new_int}.
     *
     * @param value the scalar value
     * @return a new owning array handle
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/array.html">MLX C 0.4.1: Array</a>
     */
    public static MlxArray ofScalar(int value) {
        return new MlxArray(NativeArrayOps.newInt(value));
    }

    /**
     * Creates a zero-dimensional FLOAT32 scalar with {@code mlx_array_new_float}.
     *
     * @param value the scalar value
     * @return a new owning array handle
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/array.html">MLX C 0.4.1: Array</a>
     */
    public static MlxArray ofScalar(float value) {
        return new MlxArray(NativeArrayOps.newFloat(value));
    }

    /**
     * Creates a zero-dimensional FLOAT64 scalar with
     * {@code mlx_array_new_float64}.
     *
     * @param value the scalar value
     * @return a new owning array handle
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/array.html">MLX C 0.4.1: Array</a>
     */
    public static MlxArray ofScalar(double value) {
        return new MlxArray(NativeArrayOps.newFloat64(value));
    }

    /**
     * Creates a zero-dimensional COMPLEX64 scalar with
     * {@code mlx_array_new_complex}.
     *
     * @param real the real part
     * @param imaginary the imaginary part
     * @return a new owning array handle
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/array.html">MLX C 0.4.1: Array</a>
     */
    public static MlxArray ofComplex(float real, float imaginary) {
        return new MlxArray(NativeArrayOps.newComplex(real, imaginary));
    }

    /**
     * Returns the element type with C {@code mlx_array_dtype}.
     *
     * @return the array's element type
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/array.html">MLX C 0.4.1: Array</a>
     */
    public DType dtype() {
        return NativeArrayOps.dtype(handle);
    }

    /**
     * Returns a fresh copy of the shape obtained from {@code mlx_array_shape}.
     * A scalar has shape {@code int[0]}.
     *
     * @return a new shape array
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/array.html">MLX C 0.4.1: Array</a>
     */
    public int[] shape() {
        return NativeArrayOps.shape(handle);
    }

    /**
     * Returns the number of dimensions with C {@code mlx_array_ndim}.
     *
     * @return the number of dimensions
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/array.html">MLX C 0.4.1: Array</a>
     */
    public int ndim() {
        return NativeArrayOps.ndim(handle);
    }

    /**
     * Returns the number of elements with C {@code mlx_array_size}.
     *
     * @return the element count
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/array.html">MLX C 0.4.1: Array</a>
     */
    public long size() {
        return NativeArrayOps.size(handle);
    }

    /**
     * Returns the byte count with C {@code mlx_array_nbytes}.
     *
     * @return the byte count
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/array.html">MLX C 0.4.1: Array</a>
     */
    public long nbytes() {
        return NativeArrayOps.nbytes(handle);
    }

    /**
     * Returns the size of one element with C {@code mlx_array_itemsize}.
     *
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/array.html">MLX C 0.4.1: Array</a>
     */
    public long itemsize() {
        return NativeArrayOps.itemsize(handle);
    }

    /**
     * Returns a fresh copy of the strides obtained from
     * {@code mlx_array_strides}.
     *
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/array.html">MLX C 0.4.1: Array</a>
     */
    public long[] strides() {
        return NativeArrayOps.strides(handle);
    }

    /**
     * Returns the extent of one dimension with C {@code mlx_array_dim}.
     *
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/array.html">MLX C 0.4.1: Array</a>
     */
    public int dim(int dimension) {
        return NativeArrayOps.dim(handle, dimension);
    }

    /**
     * Returns MLX's textual description via {@code mlx_array_tostring}.
     *
     * @return the description MLX renders for this array
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/array.html">MLX C 0.4.1: Array</a>
     */
    public String describe() {
        return NativeArrayOps.describe(handle);
    }

    /**
     * Blocks until the array is available using {@code _mlx_array_wait}.
     *
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/array.html">MLX C 0.4.1: Array</a>
     */
    public void waitForResult() {
        NativeArrayOps.waitForResult(handle);
    }

    /**
     * Returns whether the array has already been evaluated using
     * {@code _mlx_array_is_available}.
     *
     * <p>A lazy array reports {@code false} until it is evaluated by
     * {@link #eval()}, a data-reading method, or an operation that needs its
     * values.</p>
     *
     * @return {@code true} when no further evaluation is needed
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/array.html">MLX C 0.4.1: Array</a>
     */
    public boolean isAvailable() {
        return NativeArrayOps.isAvailable(handle);
    }

    /**
     * Returns whether the array's elements are laid out contiguously in memory
     * using {@code _mlx_array_is_contiguous}.
     *
     * @return {@code true} when the array is contiguous in either order
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/array.html">MLX C 0.4.1: Array</a>
     */
    public boolean isContiguous() {
        return NativeArrayOps.isContiguous(handle);
    }

    /**
     * Returns whether the array is contiguous in row-major order using
     * {@code _mlx_array_is_row_contiguous}.
     *
     * @return {@code true} when the layout is row-major contiguous
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/array.html">MLX C 0.4.1: Array</a>
     */
    public boolean isRowContiguous() {
        return NativeArrayOps.isRowContiguous(handle);
    }

    /**
     * Returns whether the array is contiguous in column-major order using
     * {@code _mlx_array_is_col_contiguous}.
     *
     * @return {@code true} when the layout is column-major contiguous
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/array.html">MLX C 0.4.1: Array</a>
     */
    public boolean isColContiguous() {
        return NativeArrayOps.isColContiguous(handle);
    }

    /**
     * Reads a BOOL scalar with {@code mlx_array_item_bool}.
     *
     * @return the single element as a boolean
     * @throws MlxNativeException if the array does not hold exactly one element
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/array.html">MLX C 0.4.1: Array</a>
     */
    public boolean itemBoolean() {
        return bytes(0, "mlx_array_item_bool").get() != 0;
    }

    /**
     * Reads a UINT8 scalar with {@code mlx_array_item_uint8}.
     *
     * @return the single element, zero-extended to {@code 0..255}
     * @throws MlxNativeException if the array does not hold exactly one element
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/array.html">MLX C 0.4.1: Array</a>
     */
    public int itemUInt8() {
        return bytes(1, "mlx_array_item_uint8").get() & 0xFF;
    }

    /**
     * Reads a UINT16 scalar with {@code mlx_array_item_uint16}.
     *
     * @return the single element, zero-extended to {@code 0..65535}
     * @throws MlxNativeException if the array does not hold exactly one element
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/array.html">MLX C 0.4.1: Array</a>
     */
    public int itemUInt16() {
        return Short.toUnsignedInt(bytes(2, "mlx_array_item_uint16").getShort());
    }

    /**
     * Reads a UINT32 scalar with {@code mlx_array_item_uint32}.
     *
     * @return the single element, zero-extended to {@code 0..4294967295}
     * @throws MlxNativeException if the array does not hold exactly one element
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/array.html">MLX C 0.4.1: Array</a>
     */
    public long itemUInt32() {
        return Integer.toUnsignedLong(bytes(3, "mlx_array_item_uint32").getInt());
    }

    /**
     * Returns the raw 64-bit pattern of a UINT64 scalar. Java has no unsigned
     * long; use {@link Long#toUnsignedString(long)} to format values above
     * {@link Long#MAX_VALUE}.
     *
     * @return the raw 64-bit pattern of the single element
     * @throws MlxNativeException if the array does not hold exactly one element
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/array.html">MLX C 0.4.1: Array</a>
     */
    public long itemUInt64() {
        return bytes(4, "mlx_array_item_uint64").getLong();
    }

    /**
     * Reads an INT8 scalar with {@code mlx_array_item_int8}.
     *
     * @return the single element
     * @throws MlxNativeException if the array does not hold exactly one element
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/array.html">MLX C 0.4.1: Array</a>
     */
    public byte itemInt8() {
        return bytes(5, "mlx_array_item_int8").get();
    }

    /**
     * Reads an INT16 scalar with {@code mlx_array_item_int16}.
     *
     * @return the single element
     * @throws MlxNativeException if the array does not hold exactly one element
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/array.html">MLX C 0.4.1: Array</a>
     */
    public short itemInt16() {
        return bytes(6, "mlx_array_item_int16").getShort();
    }

    /**
     * Reads an INT32 scalar with {@code mlx_array_item_int32}.
     *
     * @return the single element
     * @throws MlxNativeException if the array does not hold exactly one element
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/array.html">MLX C 0.4.1: Array</a>
     */
    public int itemInt32() {
        return bytes(7, "mlx_array_item_int32").getInt();
    }

    /**
     * Reads an INT64 scalar with {@code mlx_array_item_int64}.
     *
     * @return the single element
     * @throws MlxNativeException if the array does not hold exactly one element
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/array.html">MLX C 0.4.1: Array</a>
     */
    public long itemInt64() {
        return bytes(8, "mlx_array_item_int64").getLong();
    }

    /**
     * Reads a FLOAT16 scalar with {@code mlx_array_item_float16} and widens it
     * to a Java {@code float}.
     *
     * @return the single element
     * @throws MlxNativeException if the array does not hold exactly one element
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/array.html">MLX C 0.4.1: Array</a>
     */
    public float itemFloat16() {
        return Float.float16ToFloat(bytes(9, "mlx_array_item_float16").getShort());
    }

    /**
     * Reads a FLOAT32 scalar with {@code mlx_array_item_float32}.
     *
     * @return the single element
     * @throws MlxNativeException if the array does not hold exactly one element
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/array.html">MLX C 0.4.1: Array</a>
     */
    public float itemFloat32() {
        return bytes(10, "mlx_array_item_float32").getFloat();
    }

    /**
     * Reads a FLOAT64 scalar with {@code mlx_array_item_float64}.
     *
     * @return the single element
     * @throws MlxNativeException if the array does not hold exactly one element
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/array.html">MLX C 0.4.1: Array</a>
     */
    public double itemFloat64() {
        return bytes(11, "mlx_array_item_float64").getDouble();
    }

    /**
     * Reads a BFLOAT16 scalar with {@code mlx_array_item_bfloat16} and widens
     * it to a Java {@code float}.
     *
     * @return the single element
     * @throws MlxNativeException if the array does not hold exactly one element
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/array.html">MLX C 0.4.1: Array</a>
     */
    public float itemBfloat16() {
        int bits = Short.toUnsignedInt(bytes(12, "mlx_array_item_bfloat16").getShort());
        return Float.intBitsToFloat(bits << 16);
    }

    /**
     * Reads a COMPLEX64 scalar with {@code mlx_array_item_complex64}.
     *
     * @return a fresh array holding the real and imaginary parts
     * @throws MlxNativeException if the array does not hold exactly one element
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/array.html">MLX C 0.4.1: Array</a>
     */
    public float[] itemComplex64() {
        java.nio.ByteBuffer buffer = bytes(13, "mlx_array_item_complex64");
        return new float[] {buffer.getFloat(), buffer.getFloat()};
    }

    private java.nio.ByteBuffer bytes(int itemIndex, String operation) {
        return ByteBuffer.wrap(NativeArrayOps.itemBytes(handle, itemIndex, operation))
                .order(ByteOrder.nativeOrder());
    }

    /**
     * Forces evaluation with {@code mlx_array_eval} and returns this array.
     *
     * @return this array
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/array.html">MLX C 0.4.1: Array</a>
     */
    public MlxArray eval() {
        NativeArrayOps.eval(handle);
        return this;
    }

    /**
     * Adds another array with C {@code mlx_add}, including MLX broadcasting.
     *
     * @param other the right-hand operand
     * @param stream the stream used to schedule the operation
     * @return a new lazy array
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/ops.html">MLX C 0.4.1: Operations</a>
     */
    public MlxArray add(MlxArray other, MlxStream stream) {
        Objects.requireNonNull(other, "other");
        Objects.requireNonNull(stream, "stream");
        return new MlxArray(NativeArrayOps.add(handle, other.handle, stream.handle()));
    }

    /**
     * Multiplies element-wise with C {@code mlx_multiply}, including MLX
     * broadcasting.
     *
     * @param other the right-hand operand
     * @param stream the stream used to schedule the operation
     * @return a new lazy array
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/ops.html">MLX C 0.4.1: Operations</a>
     */
    public MlxArray multiply(MlxArray other, MlxStream stream) {
        Objects.requireNonNull(other, "other");
        Objects.requireNonNull(stream, "stream");
        return new MlxArray(NativeArrayOps.multiply(handle, other.handle, stream.handle()));
    }

    /**
     * Matrix-multiplies with C {@code mlx_matmul}.
     *
     * @param other the right-hand operand
     * @param stream the stream used to schedule the operation
     * @return a new lazy array
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/ops.html">MLX C 0.4.1: Operations</a>
     */
    public MlxArray matmul(MlxArray other, MlxStream stream) {
        Objects.requireNonNull(other, "other");
        Objects.requireNonNull(stream, "stream");
        return new MlxArray(NativeArrayOps.matmul(handle, other.handle, stream.handle()));
    }

    /**
     * Reshapes the array with C {@code mlx_reshape}. MLX accepts one {@code -1}
     * element to infer that dimension. Other dimensions must be non-negative.
     *
     * @param stream the stream used to schedule the operation
     * @param shape the requested dimensions, with at most one {@code -1}
     * @return a new lazy array
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/ops.html">MLX C 0.4.1: Operations</a>
     */
    public MlxArray reshape(MlxStream stream, int... shape) {
        Objects.requireNonNull(stream, "stream");
        Objects.requireNonNull(shape, "shape");
        int inferred = 0;
        for (int dimension : shape) {
            if (dimension < -1) {
                throw new IllegalArgumentException("reshape dimensions must be non-negative or -1: " + dimension);
            }
            if (dimension == -1 && ++inferred > 1) {
                throw new IllegalArgumentException("reshape accepts at most one -1 dimension");
            }
        }
        return new MlxArray(NativeArrayOps.reshape(handle, shape, stream.handle()));
    }

    /**
     * Reverses the order of all axes with C {@code mlx_transpose}.
     *
     * @param stream the stream used to schedule the operation
     * @return a new lazy array
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/ops.html">MLX C 0.4.1: Operations</a>
     */
    public MlxArray transpose(MlxStream stream) {
        Objects.requireNonNull(stream, "stream");
        return new MlxArray(NativeArrayOps.transpose(handle, stream.handle()));
    }

    /**
     * Sums over all axes without retaining reduced dimensions using C
     * {@code mlx_sum}.
     *
     * @param stream the stream used to schedule the operation
     * @return a new lazy array
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/ops.html">MLX C 0.4.1: Operations</a>
     */
    public MlxArray sum(MlxStream stream) {
        Objects.requireNonNull(stream, "stream");
        return new MlxArray(NativeArrayOps.sum(handle, false, stream.handle()));
    }

    /**
     * Sums over all axes with C {@code mlx_sum}.
     *
     * @param keepDims whether to retain reduced axes with extent one
     * @param stream the stream used to schedule the operation
     * @return a new lazy array
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/ops.html">MLX C 0.4.1: Operations</a>
     */
    public MlxArray sum(boolean keepDims, MlxStream stream) {
        Objects.requireNonNull(stream, "stream");
        return new MlxArray(NativeArrayOps.sum(handle, keepDims, stream.handle()));
    }

    /**
     * Sums over one axis with C {@code mlx_sum_axis}.
     *
     * @param axis the axis to reduce
     * @param keepDims whether to retain the reduced axis with extent one
     * @param stream the stream used to schedule the operation
     * @return a new lazy array
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/ops.html">MLX C 0.4.1: Operations</a>
     */
    public MlxArray sum(int axis, boolean keepDims, MlxStream stream) {
        Objects.requireNonNull(stream, "stream");
        return new MlxArray(NativeArrayOps.sumAxis(handle, axis, keepDims, stream.handle()));
    }

    /**
     * Applies C {@code mlx_softmax}: softmax over all axes (all elements).
     * Use {@link #softmax(int, MlxStream)} for a particular axis.
     *
     * @param stream the stream used to schedule the operation
     * @return a new lazy array
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/ops.html">MLX C 0.4.1: Operations</a>
     */
    public MlxArray softmax(MlxStream stream) {
        Objects.requireNonNull(stream, "stream");
        return new MlxArray(NativeArrayOps.softmax(handle, false, stream.handle()));
    }

    /**
     * Applies softmax over one axis with C {@code mlx_softmax_axis}. Negative
     * axes are handled by MLX.
     *
     * @param axis the axis to normalize over
     * @param stream the stream used to schedule the operation
     * @return a new lazy array
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/ops.html">MLX C 0.4.1: Operations</a>
     */
    public MlxArray softmax(int axis, MlxStream stream) {
        Objects.requireNonNull(stream, "stream");
        return new MlxArray(NativeArrayOps.softmaxAxis(handle, axis, false, stream.handle()));
    }

    /**
     * Evaluates and returns row-major contents as raw bytes in native byte
     * order. The binding uses {@code mlx_contiguous}, {@code mlx_array_eval},
     * {@code mlx_array_nbytes}, and the dtype's {@code mlx_array_data_*}
     * accessor described in the Array reference.
     *
     * @param stream the stream used for the contiguous conversion and evaluation
     * @return a fresh byte array in native byte order
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/array.html">MLX C 0.4.1: Array</a>
     */
    public byte[] toByteArray(MlxStream stream) {
        Objects.requireNonNull(stream, "stream");
        return NativeArrayOps.bytes(handle, stream.handle());
    }

    /**
     * Evaluates and copies a FLOAT32 array into a Java array. Reading uses the
     * same row-major copy path as {@link #toByteArray(MlxStream)}.
     *
     * @param stream the stream used for the contiguous conversion and evaluation
     * @return a fresh float array in row-major order
     * @throws IllegalArgumentException if this is not a FLOAT32 array
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/array.html">MLX C 0.4.1: Array</a>
     */
    public float[] toFloatArray(MlxStream stream) {
        Objects.requireNonNull(stream, "stream");
        DType actual = dtype();
        if (actual != DType.FLOAT32) {
            throw new IllegalArgumentException("toFloatArray requires FLOAT32, but this array is " + actual);
        }
        byte[] bytes = NativeArrayOps.bytes(handle, stream.handle());
        FloatBuffer floats = ByteBuffer.wrap(bytes).order(ByteOrder.nativeOrder()).asFloatBuffer();
        float[] result = new float[floats.remaining()];
        floats.get(result);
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
     * Frees the native array with C {@code mlx_array_free}. Calling this method
     * more than once has no further effect.
     *
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/array.html">MLX C 0.4.1: Array</a>
     */
    @Override
    public void close() {
        handle.close();
    }
}
