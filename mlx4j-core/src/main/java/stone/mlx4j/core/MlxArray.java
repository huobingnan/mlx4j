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
 * data-reading method to force evaluation.</p>
 *
 * <p><strong>Execution context.</strong> Every array belongs to the
 * {@link MlxSession} that created it. Operations schedule on that session's
 * stream, so no stream argument appears in the Java API. Combining arrays
 * that live on different devices is rejected with
 * {@link IllegalArgumentException} before any native call.</p>
 *
 * <p><strong>Ownership.</strong> The array is released when its session is
 * closed. It may also be closed earlier; closing twice is harmless. A
 * process-wide lifecycle guard serializes Java-initiated native calls, so
 * sharing handles across threads is safe and never races with
 * {@link #close()}. This is not a promise of parallel native execution; the
 * documented MLX C API does not guarantee concurrent graph evaluation. Later
 * calls after close fail with {@link IllegalStateException}.</p>
 */
public final class MlxArray implements AutoCloseable {
    private final MlxSession session;
    private final NativeHandle handle;

    MlxArray(MlxSession session, NativeHandle handle) {
        this.session = Objects.requireNonNull(session, "session");
        this.handle = Objects.requireNonNull(handle, "handle");
    }

    /**
     * Returns the session that owns this array.
     *
     * @return the owning session
     */
    public MlxSession session() {
        return session;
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
        ByteBuffer buffer = bytes(13, "mlx_array_item_complex64");
        return new float[] {buffer.getFloat(), buffer.getFloat()};
    }

    private ByteBuffer bytes(int itemIndex, String operation) {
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
     * @return a new lazy array owned by this array's session
     * @throws IllegalArgumentException if the operands live on different devices
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/ops.html">MLX C 0.4.1: Operations</a>
     */
    public MlxArray add(MlxArray other) {
        session.requireCompatible(other);
        return session.adopt(NativeArrayOps.add(handle, other.handle, session.streamHandle()));
    }

    /**
     * Multiplies element-wise with C {@code mlx_multiply}, including MLX
     * broadcasting.
     *
     * @param other the right-hand operand
     * @return a new lazy array owned by this array's session
     * @throws IllegalArgumentException if the operands live on different devices
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/ops.html">MLX C 0.4.1: Operations</a>
     */
    public MlxArray multiply(MlxArray other) {
        session.requireCompatible(other);
        return session.adopt(NativeArrayOps.multiply(handle, other.handle, session.streamHandle()));
    }

    /**
     * Matrix-multiplies with C {@code mlx_matmul}.
     *
     * @param other the right-hand operand
     * @return a new lazy array owned by this array's session
     * @throws IllegalArgumentException if the operands live on different devices
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/ops.html">MLX C 0.4.1: Operations</a>
     */
    public MlxArray matmul(MlxArray other) {
        session.requireCompatible(other);
        return session.adopt(NativeArrayOps.matmul(handle, other.handle, session.streamHandle()));
    }

    /**
     * Reshapes the array with C {@code mlx_reshape}. MLX accepts one {@code -1}
     * element to infer that dimension. Other dimensions must be non-negative.
     *
     * @param shape the requested dimensions, with at most one {@code -1}
     * @return a new lazy array owned by this array's session
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/ops.html">MLX C 0.4.1: Operations</a>
     */
    public MlxArray reshape(int... shape) {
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
        return session.adopt(NativeArrayOps.reshape(handle, shape, session.streamHandle()));
    }

    /**
     * Reverses the order of all axes with C {@code mlx_transpose}.
     *
     * @return a new lazy array owned by this array's session
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/ops.html">MLX C 0.4.1: Operations</a>
     */
    public MlxArray transpose() {
        return session.adopt(NativeArrayOps.transpose(handle, session.streamHandle()));
    }

    /**
     * Sums over all axes without retaining reduced dimensions using C
     * {@code mlx_sum}.
     *
     * @return a new lazy array owned by this array's session
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/ops.html">MLX C 0.4.1: Operations</a>
     */
    public MlxArray sum() {
        return sum(false);
    }

    /**
     * Sums over all axes with C {@code mlx_sum}.
     *
     * @param keepDims whether to retain reduced axes with extent one
     * @return a new lazy array owned by this array's session
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/ops.html">MLX C 0.4.1: Operations</a>
     */
    public MlxArray sum(boolean keepDims) {
        return session.adopt(NativeArrayOps.sum(handle, keepDims, session.streamHandle()));
    }

    /**
     * Sums over one axis with C {@code mlx_sum_axis}.
     *
     * @param axis the axis to reduce
     * @param keepDims whether to retain the reduced axis with extent one
     * @return a new lazy array owned by this array's session
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/ops.html">MLX C 0.4.1: Operations</a>
     */
    public MlxArray sum(int axis, boolean keepDims) {
        return session.adopt(NativeArrayOps.sumAxis(handle, axis, keepDims, session.streamHandle()));
    }

    /**
     * Applies C {@code mlx_softmax}: softmax over all axes (all elements).
     * Use {@link #softmax(int)} for a particular axis.
     *
     * @return a new lazy array owned by this array's session
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/ops.html">MLX C 0.4.1: Operations</a>
     */
    public MlxArray softmax() {
        return session.adopt(NativeArrayOps.softmax(handle, false, session.streamHandle()));
    }

    /**
     * Applies softmax over one axis with C {@code mlx_softmax_axis}. Negative
     * axes are handled by MLX.
     *
     * @param axis the axis to normalize over
     * @return a new lazy array owned by this array's session
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/ops.html">MLX C 0.4.1: Operations</a>
     */
    public MlxArray softmax(int axis) {
        return session.adopt(NativeArrayOps.softmaxAxis(handle, axis, false, session.streamHandle()));
    }

    /**
     * Evaluates and returns row-major contents as raw bytes in native byte
     * order. The binding uses {@code mlx_contiguous}, {@code mlx_array_eval},
     * {@code mlx_array_nbytes}, and the dtype's {@code mlx_array_data_*}
     * accessor described in the Array reference.
     *
     * @return a fresh byte array in native byte order
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/array.html">MLX C 0.4.1: Array</a>
     */
    public byte[] toByteArray() {
        return NativeArrayOps.bytes(handle, session.streamHandle());
    }

    /**
     * Evaluates and copies a FLOAT32 array into a Java array. Reading uses the
     * same row-major copy path as {@link #toByteArray()}.
     *
     * @return a fresh float array in row-major order
     * @throws IllegalArgumentException if this is not a FLOAT32 array
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/array.html">MLX C 0.4.1: Array</a>
     */
    public float[] toFloatArray() {
        requireDType(DType.FLOAT32, "toFloatArray");
        ByteBuffer floats = ByteBuffer.wrap(NativeArrayOps.bytes(handle, session.streamHandle()))
                .order(ByteOrder.nativeOrder());
        float[] result = new float[floats.remaining() / Float.BYTES];
        for (int index = 0; index < result.length; index++) {
            result[index] = floats.getFloat();
        }
        return result;
    }

    /**
     * Evaluates and copies a FLOAT64 array into a Java array.
     *
     * @return a fresh double array in row-major order
     * @throws IllegalArgumentException if this is not a FLOAT64 array
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/array.html">MLX C 0.4.1: Array</a>
     */
    public double[] toDoubleArray() {
        requireDType(DType.FLOAT64, "toDoubleArray");
        ByteBuffer doubles = ByteBuffer.wrap(NativeArrayOps.bytes(handle, session.streamHandle()))
                .order(ByteOrder.nativeOrder());
        double[] result = new double[doubles.remaining() / Double.BYTES];
        for (int index = 0; index < result.length; index++) {
            result[index] = doubles.getDouble();
        }
        return result;
    }

    /**
     * Evaluates and copies an INT32 array into a Java array.
     *
     * @return a fresh int array in row-major order
     * @throws IllegalArgumentException if this is not an INT32 array
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/array.html">MLX C 0.4.1: Array</a>
     */
    public int[] toIntArray() {
        requireDType(DType.INT32, "toIntArray");
        ByteBuffer ints = ByteBuffer.wrap(NativeArrayOps.bytes(handle, session.streamHandle()))
                .order(ByteOrder.nativeOrder());
        int[] result = new int[ints.remaining() / Integer.BYTES];
        for (int index = 0; index < result.length; index++) {
            result[index] = ints.getInt();
        }
        return result;
    }

    /**
     * Evaluates and copies an INT64 array into a Java array.
     *
     * @return a fresh long array in row-major order
     * @throws IllegalArgumentException if this is not an INT64 array
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/array.html">MLX C 0.4.1: Array</a>
     */
    public long[] toLongArray() {
        requireDType(DType.INT64, "toLongArray");
        ByteBuffer longs = ByteBuffer.wrap(NativeArrayOps.bytes(handle, session.streamHandle()))
                .order(ByteOrder.nativeOrder());
        long[] result = new long[longs.remaining() / Long.BYTES];
        for (int index = 0; index < result.length; index++) {
            result[index] = longs.getLong();
        }
        return result;
    }

    /**
     * Evaluates and copies a BOOL array into a Java array.
     *
     * @return a fresh boolean array in row-major order
     * @throws IllegalArgumentException if this is not a BOOL array
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/array.html">MLX C 0.4.1: Array</a>
     */
    public boolean[] toBooleanArray() {
        requireDType(DType.BOOL, "toBooleanArray");
        byte[] bytes = NativeArrayOps.bytes(handle, session.streamHandle());
        boolean[] result = new boolean[bytes.length];
        for (int index = 0; index < bytes.length; index++) {
            result[index] = bytes[index] != 0;
        }
        return result;
    }

    private void requireDType(DType expected, String operation) {
        DType actual = dtype();
        if (actual != expected) {
            throw new IllegalArgumentException(
                    operation + " requires " + expected + ", but this array is " + actual);
        }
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
     * Frees the native array with C {@code mlx_array_free} and removes it from
     * its session. Calling this method more than once has no further effect.
     *
     * <p>Closing an array does not invalidate graphs that already reference
     * it: MLX keeps its own reference to the underlying data.</p>
     *
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/array.html">MLX C 0.4.1: Array</a>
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
}
