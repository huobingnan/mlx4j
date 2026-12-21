package stone.mlx4j.core;

import stone.mlx4j.core.internal.NativeArrayOps;
import stone.mlx4j.core.internal.NativeFastOps;
import stone.mlx4j.core.internal.NativeHandle;
import stone.mlx4j.core.internal.NativeRandomOps;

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
     * Applies the logistic function element-wise with C {@code mlx_sigmoid}.
     *
     * @return a new lazy array owned by this array's session
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/ops.html">MLX C 0.4.1: Operations</a>
     */
    public MlxArray sigmoid() {
        return session.adopt(NativeArrayOps.sigmoid(handle, session.streamHandle()));
    }

    /**
     * Raises every element to the base {@code e} with C {@code mlx_exp}.
     *
     * @return a new lazy array owned by this array's session
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/ops.html">MLX C 0.4.1: Operations</a>
     */
    public MlxArray exp() {
        return session.adopt(NativeArrayOps.exp(handle, session.streamHandle()));
    }

    /**
     * Takes the reciprocal square root element-wise with C {@code mlx_rsqrt}.
     *
     * @return a new lazy array owned by this array's session
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/ops.html">MLX C 0.4.1: Operations</a>
     */
    public MlxArray rsqrt() {
        return session.adopt(NativeArrayOps.rsqrt(handle, session.streamHandle()));
    }

    /**
     * Subtracts another array element-wise with C {@code mlx_subtract},
     * including MLX broadcasting.
     *
     * @param other the right-hand operand
     * @return a new lazy array owned by this array's session
     * @throws IllegalArgumentException if the operands live on different devices
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/ops.html">MLX C 0.4.1: Operations</a>
     */
    public MlxArray subtract(MlxArray other) {
        session.requireCompatible(other);
        return session.adopt(NativeArrayOps.subtract(handle, other.handle, session.streamHandle()));
    }

    /**
     * Divides element-wise with C {@code mlx_divide}, including MLX
     * broadcasting.
     *
     * @param other the divisor
     * @return a new lazy array owned by this array's session
     * @throws IllegalArgumentException if the operands live on different devices
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/ops.html">MLX C 0.4.1: Operations</a>
     */
    public MlxArray divide(MlxArray other) {
        session.requireCompatible(other);
        return session.adopt(NativeArrayOps.divide(handle, other.handle, session.streamHandle()));
    }

    /**
     * Takes the element-wise maximum with C {@code mlx_maximum}.
     *
     * @param other the right-hand operand
     * @return a new lazy array owned by this array's session
     * @throws IllegalArgumentException if the operands live on different devices
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/ops.html">MLX C 0.4.1: Operations</a>
     */
    public MlxArray maximum(MlxArray other) {
        session.requireCompatible(other);
        return session.adopt(NativeArrayOps.maximum(handle, other.handle, session.streamHandle()));
    }

    /**
     * Raises this array to the power of another with C {@code mlx_power}.
     *
     * @param other the exponent
     * @return a new lazy array owned by this array's session
     * @throws IllegalArgumentException if the operands live on different devices
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/ops.html">MLX C 0.4.1: Operations</a>
     */
    public MlxArray power(MlxArray other) {
        session.requireCompatible(other);
        return session.adopt(NativeArrayOps.power(handle, other.handle, session.streamHandle()));
    }

    /**
     * Computes the log-sum-exp over one axis with C
     * {@code mlx_logsumexp_axis}. It is numerically stable where a plain
     * {@code log(sum(exp(x)))} would overflow.
     *
     * @param axis the axis to reduce
     * @param keepDims whether to retain the reduced axis with extent one
     * @return a new lazy array owned by this array's session
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/ops.html">MLX C 0.4.1: Operations</a>
     */
    public MlxArray logsumexp(int axis, boolean keepDims) {
        return session.adopt(
                NativeArrayOps.logsumexpAxis(handle, axis, keepDims, session.streamHandle()));
    }

    /**
     * Returns the index of the maximum along one axis with C
     * {@code mlx_argmax_axis}.
     *
     * @param axis the axis to reduce
     * @param keepDims whether to retain the reduced axis with extent one
     * @return a new lazy array owned by this array's session
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/ops.html">MLX C 0.4.1: Operations</a>
     */
    public MlxArray argmax(int axis, boolean keepDims) {
        return session.adopt(NativeArrayOps.argmaxAxis(handle, axis, keepDims, session.streamHandle()));
    }

    /**
     * Selects values along one axis with C {@code mlx_take_along_axis}. This
     * is the lookup an embedding table uses: given a table of rows and a
     * vector of row indices, it returns those rows.
     *
     * @param indices the indices to take, broadcast against this array
     * @param axis the axis the indices apply to
     * @return a new lazy array owned by this array's session
     * @throws IllegalArgumentException if the operands live on different devices
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/ops.html">MLX C 0.4.1: Operations</a>
     */
    public MlxArray takeAlongAxis(MlxArray indices, int axis) {
        session.requireCompatible(indices);
        return session.adopt(
                NativeArrayOps.takeAlongAxis(handle, indices.handle, axis, session.streamHandle()));
    }

    /**
     * Takes elements along one axis with C {@code mlx_take_axis}.
     *
     * <p>The result has the shape of the indices followed by the remaining
     * dimensions of this array. That is the shape an embedding lookup needs:
     * a table of {@code (rows, width)} and indices of
     * {@code (batch, length)} produce {@code (batch, length, width)}.</p>
     *
     * <p>This differs from {@link #takeAlongAxis(MlxArray, int)}, which
     * requires the indices to have the same shape as this array apart from
     * the axis it takes along.</p>
     *
     * @param indices the indices to take
     * @param axis the axis the indices apply to
     * @return a new lazy array owned by this array's session
     * @throws IllegalArgumentException if the operands live on different devices
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/ops.html">MLX C 0.4.1: Operations</a>
     */
    public MlxArray takeAxis(MlxArray indices, int axis) {
        session.requireCompatible(indices);
        return session.adopt(
                NativeArrayOps.takeAxis(handle, indices.handle, axis, session.streamHandle()));
    }

    /**
     * Broadcasts the array to a new shape with C {@code mlx_broadcast_to}.
     *
     * @param shape the target shape
     * @return a new lazy array owned by this array's session
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/ops.html">MLX C 0.4.1: Operations</a>
     */
    public MlxArray broadcastTo(int... shape) {
        Objects.requireNonNull(shape, "shape");
        return session.adopt(NativeArrayOps.broadcastTo(handle, shape, session.streamHandle()));
    }

    /**
     * Repeats the array along one axis with C {@code mlx_repeat_axis}.
     *
     * @param repeats the number of repetitions
     * @param axis the axis to repeat
     * @return a new lazy array owned by this array's session
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/ops.html">MLX C 0.4.1: Operations</a>
     */
    public MlxArray repeat(int repeats, int axis) {
        return session.adopt(NativeArrayOps.repeatAxis(handle, repeats, axis, session.streamHandle()));
    }

    /**
     * Converts the array to another element type with C {@code mlx_astype}.
     *
     * @param dtype the target element type
     * @return a new lazy array owned by this array's session
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/ops.html">MLX C 0.4.1: Operations</a>
     */
    public MlxArray astype(DType dtype) {
        Objects.requireNonNull(dtype, "dtype");
        return session.adopt(NativeArrayOps.astype(handle, dtype, session.streamHandle()));
    }

    /**
     * Normalizes with the fused root-mean-square kernel
     * {@code mlx_fast_rms_norm}.
     *
     * @param weight the per-channel weight, or null for a unit weight
     * @param eps the epsilon added to the mean square before the root
     * @return a new lazy array owned by this array's session
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/fast.html">MLX C 0.4.1: Fast</a>
     */
    public MlxArray rmsNorm(MlxArray weight, float eps) {
        if (weight != null) {
            session.requireCompatible(weight);
        }
        return session.adopt(
                NativeFastOps.rmsNorm(handle, weight == null ? null : weight.handle, eps,
                        session.streamHandle()));
    }

    /**
     * Normalizes with the fused layer-norm kernel
     * {@code mlx_fast_layer_norm}.
     *
     * <p>MLX normalizes over the last axis of the input. The weight and the
     * bias may be null, in which case MLX uses a unit weight and no bias.</p>
     *
     * @param weight the per-channel weight, or null for a unit weight
     * @param bias the per-channel bias, or null for no bias
     * @param eps the epsilon added to the variance before the root
     * @return a new lazy array owned by this array's session
     * @throws IllegalArgumentException if the operands live on different devices
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/fast.html">MLX C 0.4.1: Fast</a>
     */
    public MlxArray layerNorm(MlxArray weight, MlxArray bias, float eps) {
        if (weight != null) {
            session.requireCompatible(weight);
        }
        if (bias != null) {
            session.requireCompatible(bias);
        }
        return session.adopt(NativeFastOps.layerNorm(handle, weight == null ? null : weight.handle,
                bias == null ? null : bias.handle, eps, session.streamHandle()));
    }

    /**
     * Applies rotary position embeddings with the fused kernel
     * {@code mlx_fast_rope}. MLX computes the rotation frequencies when they
     * are not supplied.
     *
     * @param dims the number of dimensions to rotate
     * @param traditional whether to use the traditional interleaved layout
     * @param base the base of the frequency progression
     * @param scale the scaling applied to the positions
     * @param offset the position of the first element
     * @return a new lazy array owned by this array's session
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/fast.html">MLX C 0.4.1: Fast</a>
     */
    public MlxArray rope(int dims, boolean traditional, float base, float scale, int offset) {
        return session.adopt(NativeFastOps.rope(handle, dims, traditional,
                MlxOptionalFloat.of(base), scale, offset, null, session.streamHandle()));
    }

    /**
     * Computes attention with the fused kernel
     * {@code mlx_fast_scaled_dot_product_attention}.
     *
     * @param keys the keys, shaped {@code (..., S, D)}
     * @param values the values, shaped {@code (..., S, D)}
     * @param scale the scaling applied to the query-key product
     * @param maskMode {@code "causal"} for a causal mask, {@code "array"} to
     *     use the mask array, or an empty string for no mask
     * @param mask the mask array, used only with the {@code "array"} mode
     * @return a new lazy array owned by this array's session
     * @throws IllegalArgumentException if the operands live on different devices
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/fast.html">MLX C 0.4.1: Fast</a>
     */
    public MlxArray scaledDotProductAttention(
            MlxArray keys, MlxArray values, float scale, String maskMode, MlxArray mask) {
        session.requireCompatible(keys);
        session.requireCompatible(values);
        if (mask != null) {
            session.requireCompatible(mask);
        }
        Objects.requireNonNull(maskMode, "maskMode");
        return session.adopt(NativeFastOps.scaledDotProductAttention(handle, keys.handle,
                values.handle, scale, maskMode, mask == null ? null : mask.handle,
                session.streamHandle()));
    }

    /**
     * Multiplies with weights that stay packed in 4 bit with C
     * {@code mlx_quantized_matmul}.
     *
     * @param weights the packed weights
     * @param scales the per-group scales
     * @param biases the per-group biases, or null when the quantization has
     *     no biases
     * @param transpose whether the packed weights are stored transposed
     * @param groupSize the number of weights per group
     * @param bits the number of bits per weight
     * @param mode the quantization mode, {@code "affine"} or
     *     {@code "mxfp4"}
     * @return a new lazy array owned by this array's session
     * @throws IllegalArgumentException if the operands live on different devices
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/ops.html">MLX C 0.4.1: Operations</a>
     */
    public MlxArray quantizedMatmul(
            MlxArray weights, MlxArray scales, MlxArray biases, boolean transpose, int groupSize,
            int bits, String mode) {
        session.requireCompatible(weights);
        session.requireCompatible(scales);
        if (biases != null) {
            session.requireCompatible(biases);
        }
        Objects.requireNonNull(mode, "mode");
        return session.adopt(NativeFastOps.quantizedMatmul(handle, weights.handle, scales.handle,
                biases == null ? null : biases.handle, transpose, MlxOptionalInt.of(groupSize),
                MlxOptionalInt.of(bits), mode, session.streamHandle()));
    }

    /**
     * Expands weights that are packed in 4 bit with C
     * {@code mlx_dequantize}.
     *
     * @param scales the per-group scales
     * @param biases the per-group biases, or null when the quantization has
     *     no biases
     * @param groupSize the number of weights per group
     * @param bits the number of bits per weight
     * @param mode the quantization mode, {@code "affine"} or
     *     {@code "mxfp4"}
     * @param dtype the element type of the result, or null for the MLX default
     * @return a new lazy array owned by this array's session
     * @throws IllegalArgumentException if the operands live on different devices
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/ops.html">MLX C 0.4.1: Operations</a>
     */
    public MlxArray dequantize(
            MlxArray scales, MlxArray biases, int groupSize, int bits, String mode, DType dtype) {
        session.requireCompatible(scales);
        if (biases != null) {
            session.requireCompatible(biases);
        }
        Objects.requireNonNull(mode, "mode");
        return session.adopt(NativeFastOps.dequantize(handle, scales.handle,
                biases == null ? null : biases.handle, MlxOptionalInt.of(groupSize),
                MlxOptionalInt.of(bits), mode,
                dtype == null ? MlxOptionalDType.empty() : MlxOptionalDType.of(dtype),
                session.streamHandle()));
    }

    /**
     * Samples indices from categorical distributions with C
     * {@code mlx_random_categorical}.
     *
     * @param axis the axis the categories are distributed over
     * @param key the random key, or null to use MLX's global generator
     * @return a new lazy array owned by this array's session
     * @see <a href="https://ml-explore.github.io/mlx-c/build/html/random.html">MLX C 0.4.1: Random</a>
     */
    public MlxArray randomCategorical(int axis, MlxArray key) {
        if (key != null) {
            session.requireCompatible(key);
        }
        return session.adopt(NativeRandomOps.categorical(handle, axis,
                key == null ? null : key.handle, session.streamHandle()));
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
