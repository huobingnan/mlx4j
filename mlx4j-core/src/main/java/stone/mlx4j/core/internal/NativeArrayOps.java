package stone.mlx4j.core.internal;

import stone.mlx4j.core.DType;
import stone.mlx4j.core.MlxNativeException;

import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.SegmentAllocator;
import java.lang.foreign.ValueLayout;
import java.lang.invoke.MethodHandle;
import java.util.Objects;
import java.util.function.Function;
import java.util.function.ToIntFunction;

/**
 * M1 array downcalls and their output-handle ownership.
 */
@SuppressWarnings("restricted")
public final class NativeArrayOps {
    private NativeArrayOps() {
    }

    public static NativeHandle fromData(DType dtype, int[] shape, MemorySegment data) {
        Objects.requireNonNull(dtype, "dtype");
        Objects.requireNonNull(shape, "shape");
        Objects.requireNonNull(data, "data");
        long bytes = NativeShapes.byteCount(shape, dtype);
        NativeShapes.requireDataSize(shape, dtype, data.byteSize());

        NativeSymbols symbols = NativeRuntime.symbols();
        try (Arena temporary = Arena.ofConfined()) {
            MemorySegment nativeShape = nativeShape(temporary, shape);
            MemorySegment nativeData;
            if (bytes == 0) {
                nativeData = temporary.allocate(1);
            } else {
                nativeData = temporary.allocate(bytes, Math.min(8, dtype.byteSize()));
                MemorySegment.copy(data, 0, nativeData, 0, bytes);
            }
            return valueCall(
                    "mlx_array_new_data",
                    NativeArrayOps::release,
                    allocator -> (MemorySegment) NativeSymbols.invoke(
                            symbols.ARRAY_NEW_DATA, allocator,
                            nativeData, nativeShape, shape.length, DTypeCode.of(dtype)));
        }
    }

    public static DType dtype(NativeHandle array) {
        return array.use(cell -> {
            NativeErrors.clear();
            int code = (int) NativeSymbols.invoke(NativeRuntime.symbols().ARRAY_DTYPE, cell);
            NativeErrors.checkNoError("mlx_array_dtype");
            return DTypeCode.fromC(code);
        });
    }

    public static NativeHandle newBool(boolean value) {
        NativeSymbols symbols = NativeRuntime.symbols();
        return valueCall("mlx_array_new_bool", NativeArrayOps::release,
                allocator -> (MemorySegment) NativeSymbols.invoke(symbols.ARRAY_NEW_BOOL, allocator, value));
    }

    public static NativeHandle newInt(int value) {
        NativeSymbols symbols = NativeRuntime.symbols();
        return valueCall("mlx_array_new_int", NativeArrayOps::release,
                allocator -> (MemorySegment) NativeSymbols.invoke(symbols.ARRAY_NEW_INT, allocator, value));
    }

    public static NativeHandle newFloat(float value) {
        NativeSymbols symbols = NativeRuntime.symbols();
        return valueCall("mlx_array_new_float", NativeArrayOps::release,
                allocator -> (MemorySegment) NativeSymbols.invoke(symbols.ARRAY_NEW_FLOAT, allocator, value));
    }

    public static NativeHandle newFloat64(double value) {
        NativeSymbols symbols = NativeRuntime.symbols();
        return valueCall("mlx_array_new_float64", NativeArrayOps::release,
                allocator -> (MemorySegment) NativeSymbols.invoke(symbols.ARRAY_NEW_FLOAT64, allocator, value));
    }

    public static NativeHandle newComplex(float real, float imaginary) {
        NativeSymbols symbols = NativeRuntime.symbols();
        return valueCall("mlx_array_new_complex", NativeArrayOps::release,
                allocator -> (MemorySegment) NativeSymbols.invoke(
                        symbols.ARRAY_NEW_COMPLEX, allocator, real, imaginary));
    }

    public static int[] shape(NativeHandle array) {
        return array.use(cell -> {
            NativeSymbols symbols = NativeRuntime.symbols();
            NativeErrors.clear();
            long ndim = (long) NativeSymbols.invoke(symbols.ARRAY_NDIM, cell);
            NativeErrors.checkNoError("mlx_array_ndim");
            if (ndim < 0 || ndim > Integer.MAX_VALUE) {
                throw new IllegalStateException("Invalid MLX array dimension: " + ndim);
            }
            NativeErrors.clear();
            MemorySegment pointer = (MemorySegment) NativeSymbols.invoke(symbols.ARRAY_SHAPE, cell);
            NativeErrors.checkNoError("mlx_array_shape");
            if (ndim == 0) {
                return new int[0];
            }
            if (pointer.address() == 0) {
                throw new MlxNativeException(
                        "mlx_array_shape", "MLX returned a null shape pointer for a non-scalar array", 0);
            }
            MemorySegment values = pointer.reinterpret(ndim * Integer.BYTES);
            int[] result = new int[(int) ndim];
            for (int index = 0; index < result.length; index++) {
                result[index] = values.getAtIndex(ValueLayout.JAVA_INT, index);
            }
            return result;
        });
    }

    public static int ndim(NativeHandle array) {
        return array.use(cell -> {
            NativeErrors.clear();
            long ndim = (long) NativeSymbols.invoke(NativeRuntime.symbols().ARRAY_NDIM, cell);
            NativeErrors.checkNoError("mlx_array_ndim");
            if (ndim < 0 || ndim > Integer.MAX_VALUE) {
                throw new IllegalStateException("Invalid MLX array dimension: " + ndim);
            }
            return (int) ndim;
        });
    }

    public static long size(NativeHandle array) {
        return array.use(cell -> {
            NativeErrors.clear();
            long value = (long) NativeSymbols.invoke(NativeRuntime.symbols().ARRAY_SIZE, cell);
            NativeErrors.checkNoError("mlx_array_size");
            return value;
        });
    }

    public static long nbytes(NativeHandle array) {
        return array.use(cell -> {
            NativeErrors.clear();
            long value = (long) NativeSymbols.invoke(NativeRuntime.symbols().ARRAY_NBYTES, cell);
            NativeErrors.checkNoError("mlx_array_nbytes");
            return value;
        });
    }

    public static long itemsize(NativeHandle array) {
        return array.use(cell -> {
            NativeErrors.clear();
            long value = (long) NativeSymbols.invoke(
                    NativeRuntime.symbols().ARRAY_ITEMSIZE, cell);
            NativeErrors.checkNoError("mlx_array_itemsize");
            return value;
        });
    }

    public static long[] strides(NativeHandle array) {
        return array.use(cell -> {
            NativeSymbols symbols = NativeRuntime.symbols();
            NativeErrors.clear();
            long ndim = (long) NativeSymbols.invoke(symbols.ARRAY_NDIM, cell);
            NativeErrors.checkNoError("mlx_array_ndim");
            if (ndim < 0 || ndim > Integer.MAX_VALUE) {
                throw new IllegalStateException("Invalid MLX array dimension: " + ndim);
            }
            NativeErrors.clear();
            MemorySegment pointer = (MemorySegment) NativeSymbols.invoke(symbols.ARRAY_STRIDES, cell);
            NativeErrors.checkNoError("mlx_array_strides");
            if (ndim == 0) {
                return new long[0];
            }
            if (pointer.address() == 0) {
                throw new MlxNativeException(
                        "mlx_array_strides", "MLX returned a null strides pointer", 0);
            }
            MemorySegment values = pointer.reinterpret(ndim * Long.BYTES);
            long[] result = new long[(int) ndim];
            for (int index = 0; index < result.length; index++) {
                result[index] = values.getAtIndex(ValueLayout.JAVA_LONG, index);
            }
            return result;
        });
    }

    public static int dim(NativeHandle array, int dimension) {
        return array.use(cell -> {
            NativeErrors.clear();
            int value = (int) NativeSymbols.invoke(
                    NativeRuntime.symbols().ARRAY_DIM, cell, dimension);
            NativeErrors.checkNoError("mlx_array_dim");
            return value;
        });
    }

    public static String describe(NativeHandle array) {
        return array.use(cell ->
                NativeDescriptions.read(
                        NativeRuntime.symbols().ARRAY_TOSTRING, cell, "mlx_array_tostring"));
    }

    public static void waitForResult(NativeHandle array) {
        array.use(cell -> {
            NativeErrors.clear();
            int status = (int) NativeSymbols.invoke(
                    NativeRuntime.symbols().ARRAY_WAIT, cell);
            NativeErrors.checkStatus("_mlx_array_wait", status);
            return null;
        });
    }

    public static boolean isAvailable(NativeHandle array) {
        return booleanFlag(array, NativeRuntime.symbols().ARRAY_IS_AVAILABLE, "_mlx_array_is_available");
    }

    public static boolean isContiguous(NativeHandle array) {
        return booleanFlag(array, NativeRuntime.symbols().ARRAY_IS_CONTIGUOUS, "_mlx_array_is_contiguous");
    }

    public static boolean isRowContiguous(NativeHandle array) {
        return booleanFlag(array, NativeRuntime.symbols().ARRAY_IS_ROW_CONTIGUOUS, "_mlx_array_is_row_contiguous");
    }

    public static boolean isColContiguous(NativeHandle array) {
        return booleanFlag(array, NativeRuntime.symbols().ARRAY_IS_COL_CONTIGUOUS, "_mlx_array_is_col_contiguous");
    }

    public static byte[] itemBytes(NativeHandle array, int itemIndex, String operation) {
        int size = DTypeCode.fromC(itemIndex).byteSize();
        return array.use(cell -> {
            try (Arena temporary = Arena.ofConfined()) {
                MemorySegment out = temporary.allocate(size);
                NativeErrors.clear();
                int status = (int) NativeSymbols.invoke(
                        NativeRuntime.symbols().ARRAY_ITEM[itemIndex], out, cell);
                NativeErrors.checkStatus(operation, status);
                byte[] result = new byte[size];
                MemorySegment.copy(out, ValueLayout.JAVA_BYTE, 0, result, 0, size);
                return result;
            }
        });
    }

    private static boolean booleanFlag(NativeHandle array, MethodHandle function, String operation) {
        return array.use(cell -> {
            try (Arena temporary = Arena.ofConfined()) {
                MemorySegment out = temporary.allocate(ValueLayout.JAVA_BOOLEAN);
                NativeErrors.clear();
                int status = (int) NativeSymbols.invoke(function, out, cell);
                NativeErrors.checkStatus(operation, status);
                return out.get(ValueLayout.JAVA_BOOLEAN, 0);
            }
        });
    }

    public static void eval(NativeHandle array) {
        array.use(cell -> {
            NativeSymbols symbols = NativeRuntime.symbols();
            NativeErrors.clear();
            int status = (int) NativeSymbols.invoke(symbols.ARRAY_EVAL, cell);
            NativeErrors.checkStatus("mlx_array_eval", status);
            return null;
        });
    }

    public static NativeHandle contiguous(NativeHandle array, NativeHandle stream) {
        NativeSymbols symbols = NativeRuntime.symbols();
        return outCall("mlx_contiguous", NativeArrayOps::release, out -> {
            asResult(out, "mlx_contiguous", symbols.CONTIGUOUS, array, stream);
        });
    }

    public static NativeHandle add(NativeHandle a, NativeHandle b, NativeHandle stream) {
        return binary("mlx_add", NativeRuntime.symbols().ADD, a, b, stream);
    }

    public static NativeHandle multiply(NativeHandle a, NativeHandle b, NativeHandle stream) {
        return binary("mlx_multiply", NativeRuntime.symbols().MULTIPLY, a, b, stream);
    }

    public static NativeHandle matmul(NativeHandle a, NativeHandle b, NativeHandle stream) {
        return binary("mlx_matmul", NativeRuntime.symbols().MATMUL, a, b, stream);
    }

    public static NativeHandle reshape(NativeHandle array, int[] shape, NativeHandle stream) {
        Objects.requireNonNull(shape, "shape");
        NativeSymbols symbols = NativeRuntime.symbols();
        try (Arena temporary = Arena.ofConfined()) {
            MemorySegment nativeShape = nativeShape(temporary, shape);
            return outCall("mlx_reshape", NativeArrayOps::release, out ->
                    array.use(arrayCell -> stream.use(streamCell -> {
                        NativeErrors.clear();
                        int status = (int) NativeSymbols.invoke(
                                symbols.RESHAPE, out, arrayCell, nativeShape, (long) shape.length, streamCell);
                        NativeErrors.checkStatus("mlx_reshape", status);
                        return null;
                    })));
        }
    }

    public static NativeHandle transpose(NativeHandle array, NativeHandle stream) {
        NativeSymbols symbols = NativeRuntime.symbols();
        return outCall("mlx_transpose", NativeArrayOps::release, out ->
                array.use(arrayCell -> stream.use(streamCell -> {
                    NativeErrors.clear();
                    int status = (int) NativeSymbols.invoke(symbols.TRANSPOSE, out, arrayCell, streamCell);
                    NativeErrors.checkStatus("mlx_transpose", status);
                    return null;
                })));
    }

    public static NativeHandle sum(NativeHandle array, boolean keepDims, NativeHandle stream) {
        NativeSymbols symbols = NativeRuntime.symbols();
        return outCall("mlx_sum", NativeArrayOps::release, out ->
                array.use(arrayCell -> stream.use(streamCell -> {
                    NativeErrors.clear();
                    int status = (int) NativeSymbols.invoke(symbols.SUM, out, arrayCell, keepDims, streamCell);
                    NativeErrors.checkStatus("mlx_sum", status);
                    return null;
                })));
    }

    public static NativeHandle sumAxis(
            NativeHandle array, int axis, boolean keepDims, NativeHandle stream) {
        NativeSymbols symbols = NativeRuntime.symbols();
        return outCall("mlx_sum_axis", NativeArrayOps::release, out ->
                array.use(arrayCell -> stream.use(streamCell -> {
                    NativeErrors.clear();
                    int status = (int) NativeSymbols.invoke(
                            symbols.SUM_AXIS, out, arrayCell, axis, keepDims, streamCell);
                    NativeErrors.checkStatus("mlx_sum_axis", status);
                    return null;
                })));
    }

    public static NativeHandle softmax(NativeHandle array, boolean precise, NativeHandle stream) {
        NativeSymbols symbols = NativeRuntime.symbols();
        return outCall("mlx_softmax", NativeArrayOps::release, out ->
                array.use(arrayCell -> stream.use(streamCell -> {
                    NativeErrors.clear();
                    int status = (int) NativeSymbols.invoke(
                            symbols.SOFTMAX, out, arrayCell, precise, streamCell);
                    NativeErrors.checkStatus("mlx_softmax", status);
                    return null;
                })));
    }

    public static NativeHandle softmaxAxis(
            NativeHandle array, int axis, boolean precise, NativeHandle stream) {
        NativeSymbols symbols = NativeRuntime.symbols();
        return outCall("mlx_softmax_axis", NativeArrayOps::release, out ->
                array.use(arrayCell -> stream.use(streamCell -> {
                    NativeErrors.clear();
                    int status = (int) NativeSymbols.invoke(
                            symbols.SOFTMAX_AXIS, out, arrayCell, axis, precise, streamCell);
                    NativeErrors.checkStatus("mlx_softmax_axis", status);
                    return null;
                })));
    }

    public static NativeHandle zeros(DType dtype, int[] shape, NativeHandle stream) {
        Objects.requireNonNull(dtype, "dtype");
        Objects.requireNonNull(shape, "shape");
        NativeShapes.elementCount(shape);
        NativeSymbols symbols = NativeRuntime.symbols();
        try (Arena temporary = Arena.ofConfined()) {
            MemorySegment nativeShape = nativeShape(temporary, shape);
            return outCall("mlx_zeros", NativeArrayOps::release, out ->
                    stream.use(streamCell -> {
                        NativeErrors.clear();
                        int status = (int) NativeSymbols.invoke(
                                symbols.ZEROS, out, nativeShape, (long) shape.length,
                                DTypeCode.of(dtype), streamCell);
                        NativeErrors.checkStatus("mlx_zeros", status);
                        return null;
                    }));
        }
    }

    public static NativeHandle ones(DType dtype, int[] shape, NativeHandle stream) {
        Objects.requireNonNull(dtype, "dtype");
        Objects.requireNonNull(shape, "shape");
        NativeShapes.elementCount(shape);
        NativeSymbols symbols = NativeRuntime.symbols();
        try (Arena temporary = Arena.ofConfined()) {
            MemorySegment nativeShape = nativeShape(temporary, shape);
            return outCall("mlx_ones", NativeArrayOps::release, out ->
                    stream.use(streamCell -> {
                        NativeErrors.clear();
                        int status = (int) NativeSymbols.invoke(
                                symbols.ONES, out, nativeShape, (long) shape.length,
                                DTypeCode.of(dtype), streamCell);
                        NativeErrors.checkStatus("mlx_ones", status);
                        return null;
                    }));
        }
    }

    public static NativeHandle full(
            DType dtype, int[] shape, NativeHandle values, NativeHandle stream) {
        Objects.requireNonNull(dtype, "dtype");
        Objects.requireNonNull(shape, "shape");
        Objects.requireNonNull(values, "values");
        NativeShapes.elementCount(shape);
        NativeSymbols symbols = NativeRuntime.symbols();
        try (Arena temporary = Arena.ofConfined()) {
            MemorySegment nativeShape = nativeShape(temporary, shape);
            return outCall("mlx_full", NativeArrayOps::release, out ->
                    values.use(valuesCell -> stream.use(streamCell -> {
                        NativeErrors.clear();
                        int status = (int) NativeSymbols.invoke(
                                symbols.FULL, out, nativeShape, (long) shape.length,
                                valuesCell, DTypeCode.of(dtype), streamCell);
                        NativeErrors.checkStatus("mlx_full", status);
                        return null;
                    })));
        }
    }

    public static NativeHandle arange(
            DType dtype, double start, double stop, double step, NativeHandle stream) {
        Objects.requireNonNull(dtype, "dtype");
        NativeSymbols symbols = NativeRuntime.symbols();
        return outCall("mlx_arange", NativeArrayOps::release, out ->
                stream.use(streamCell -> {
                    NativeErrors.clear();
                    int status = (int) NativeSymbols.invoke(
                            symbols.ARANGE, out, start, stop, step, DTypeCode.of(dtype), streamCell);
                    NativeErrors.checkStatus("mlx_arange", status);
                    return null;
                }));
    }

    public static NativeHandle linspace(
            DType dtype, double start, double stop, int count, NativeHandle stream) {
        Objects.requireNonNull(dtype, "dtype");
        NativeSymbols symbols = NativeRuntime.symbols();
        return outCall("mlx_linspace", NativeArrayOps::release, out ->
                stream.use(streamCell -> {
                    NativeErrors.clear();
                    int status = (int) NativeSymbols.invoke(
                            symbols.LINSPACE, out, start, stop, count,
                            DTypeCode.of(dtype), streamCell);
                    NativeErrors.checkStatus("mlx_linspace", status);
                    return null;
                }));
    }

    // ------------------------------------------------------------------
    // M2-LLM operation templates and operations
    //
    // The LLM subset shares a handful of call shapes, so a new operation is
    // the symbol plus one call:
    //   unary        (res, a, stream)
    //   binary       (res, a, b, stream)
    //   axisInt      (res, a, axis, keepdims, stream)
    //   binaryAxis   (res, a, b, axis, stream)
    //   unaryTwoFloat(res, a, b, c, eps, stream)
    // ------------------------------------------------------------------

    /**
     * Runs an operation with the signature {@code (res, a, stream)}.
     */
    public static NativeHandle unary(
            String operation, MethodHandle handle, NativeHandle a, NativeHandle stream) {
        return outCall(operation, NativeArrayOps::release, out ->
                a.use(aCell -> stream.use(streamCell -> {
                    NativeErrors.clear();
                    int status = (int) NativeSymbols.invoke(handle, out, aCell, streamCell);
                    NativeErrors.checkStatus(operation, status);
                    return null;
                })));
    }

    /**
     * Runs an operation with the signature {@code (res, a, axis, keepdims, stream)}.
     */
    public static NativeHandle axisInt(
            String operation, MethodHandle handle, NativeHandle a, int axis, boolean keepDims,
            NativeHandle stream) {
        return outCall(operation, NativeArrayOps::release, out ->
                a.use(aCell -> stream.use(streamCell -> {
                    NativeErrors.clear();
                    int status = (int) NativeSymbols.invoke(
                            handle, out, aCell, axis, keepDims, streamCell);
                    NativeErrors.checkStatus(operation, status);
                    return null;
                })));
    }

    /**
     * Runs an operation with the signature {@code (res, a, b, axis, stream)}.
     */
    public static NativeHandle binaryAxis(
            String operation, MethodHandle handle, NativeHandle a, NativeHandle b, int axis,
            NativeHandle stream) {
        return outCall(operation, NativeArrayOps::release, out ->
                a.use(aCell -> b.use(bCell -> stream.use(streamCell -> {
                    NativeErrors.clear();
                    int status = (int) NativeSymbols.invoke(
                            handle, out, aCell, bCell, axis, streamCell);
                    NativeErrors.checkStatus(operation, status);
                    return null;
                }))));
    }

    /**
     * Runs an operation with the signature {@code (res, a, b, c, eps, stream)}.
     *
     * <p>{@code b} and {@code c} may be null: the C API spells an absent
     * optional array as a zeroed handle cell, which is what a null handle
     * becomes here.</p>
     */
    public static NativeHandle unaryTwoFloat(
            String operation, MethodHandle handle, NativeHandle a, NativeHandle b, NativeHandle c,
            float eps, NativeHandle stream) {
        try (Arena temporary = Arena.ofConfined()) {
            MemorySegment bCell = nullableHandle(temporary, b);
            MemorySegment cCell = nullableHandle(temporary, c);
            return outCall(operation, NativeArrayOps::release, out ->
                    a.use(aCell -> stream.use(streamCell -> {
                        NativeErrors.clear();
                        int status = (int) NativeSymbols.invoke(
                                handle, out, aCell, bCell, cCell, eps, streamCell);
                        NativeErrors.checkStatus(operation, status);
                        return null;
                    })));
        }
    }

    public static NativeHandle sigmoid(NativeHandle a, NativeHandle stream) {
        return unary("mlx_sigmoid", NativeRuntime.symbols().SIGMOID, a, stream);
    }

    public static NativeHandle exp(NativeHandle a, NativeHandle stream) {
        return unary("mlx_exp", NativeRuntime.symbols().EXP, a, stream);
    }

    public static NativeHandle rsqrt(NativeHandle a, NativeHandle stream) {
        return unary("mlx_rsqrt", NativeRuntime.symbols().RSQRT, a, stream);
    }

    public static NativeHandle subtract(NativeHandle a, NativeHandle b, NativeHandle stream) {
        return binary("mlx_subtract", NativeRuntime.symbols().SUBTRACT, a, b, stream);
    }

    public static NativeHandle divide(NativeHandle a, NativeHandle b, NativeHandle stream) {
        return binary("mlx_divide", NativeRuntime.symbols().DIVIDE, a, b, stream);
    }

    public static NativeHandle maximum(NativeHandle a, NativeHandle b, NativeHandle stream) {
        return binary("mlx_maximum", NativeRuntime.symbols().MAXIMUM, a, b, stream);
    }

    public static NativeHandle power(NativeHandle a, NativeHandle b, NativeHandle stream) {
        return binary("mlx_power", NativeRuntime.symbols().POWER, a, b, stream);
    }

    public static NativeHandle logsumexpAxis(
            NativeHandle a, int axis, boolean keepDims, NativeHandle stream) {
        return axisInt("mlx_logsumexp_axis", NativeRuntime.symbols().LOGSUMEXP_AXIS, a, axis,
                keepDims, stream);
    }

    public static NativeHandle argmaxAxis(
            NativeHandle a, int axis, boolean keepDims, NativeHandle stream) {
        return axisInt("mlx_argmax_axis", NativeRuntime.symbols().ARGMAX_AXIS, a, axis,
                keepDims, stream);
    }

    public static NativeHandle takeAlongAxis(
            NativeHandle a, NativeHandle indices, int axis, NativeHandle stream) {
        NativeSymbols symbols = NativeRuntime.symbols();
        return outCall("mlx_take_along_axis", NativeArrayOps::release, out ->
                a.use(aCell -> indices.use(indicesCell -> stream.use(streamCell -> {
                    NativeErrors.clear();
                    int status = (int) NativeSymbols.invoke(
                            symbols.TAKE_ALONG_AXIS, out, aCell, indicesCell, axis, streamCell);
                    NativeErrors.checkStatus("mlx_take_along_axis", status);
                    return null;
                }))));
    }

    /**
     * Takes elements along one axis with {@code mlx_take_axis}.
     *
     * <p>The result has the shape of the indices followed by the remaining
     * dimensions of the source, which is the shape an embedding lookup
     * needs: a table of {@code (rows, width)} and indices of
     * {@code (batch, length)} produce {@code (batch, length, width)}.</p>
     */
    public static NativeHandle takeAxis(
            NativeHandle a, NativeHandle indices, int axis, NativeHandle stream) {
        return binaryAxis("mlx_take_axis", NativeRuntime.symbols().TAKE_AXIS, a, indices, axis,
                stream);
    }

    public static NativeHandle broadcastTo(NativeHandle a, int[] shape, NativeHandle stream) {
        Objects.requireNonNull(shape, "shape");
        NativeShapes.elementCount(shape);
        NativeSymbols symbols = NativeRuntime.symbols();
        try (Arena temporary = Arena.ofConfined()) {
            MemorySegment nativeShape = nativeShape(temporary, shape);
            return outCall("mlx_broadcast_to", NativeArrayOps::release, out ->
                    a.use(aCell -> stream.use(streamCell -> {
                        NativeErrors.clear();
                        int status = (int) NativeSymbols.invoke(
                                symbols.BROADCAST_TO, out, aCell, nativeShape, (long) shape.length,
                                streamCell);
                        NativeErrors.checkStatus("mlx_broadcast_to", status);
                        return null;
                    })));
        }
    }

    public static NativeHandle repeatAxis(
            NativeHandle a, int repeats, int axis, NativeHandle stream) {
        NativeSymbols symbols = NativeRuntime.symbols();
        return outCall("mlx_repeat_axis", NativeArrayOps::release, out ->
                a.use(aCell -> stream.use(streamCell -> {
                    NativeErrors.clear();
                    int status = (int) NativeSymbols.invoke(
                            symbols.REPEAT_AXIS, out, aCell, repeats, axis, streamCell);
                    NativeErrors.checkStatus("mlx_repeat_axis", status);
                    return null;
                })));
    }

    public static NativeHandle astype(NativeHandle a, DType dtype, NativeHandle stream) {
        Objects.requireNonNull(dtype, "dtype");
        NativeSymbols symbols = NativeRuntime.symbols();
        return outCall("mlx_astype", NativeArrayOps::release, out ->
                a.use(aCell -> stream.use(streamCell -> {
                    NativeErrors.clear();
                    int status = (int) NativeSymbols.invoke(
                            symbols.ASTYPE, out, aCell, DTypeCode.of(dtype), streamCell);
                    NativeErrors.checkStatus("mlx_astype", status);
                    return null;
                })));
    }

    /**
     * Concatenates the arrays of a vector along one axis with
     * {@code mlx_concatenate_axis}.
     */
    public static NativeHandle concatenateAxis(
            NativeHandle arrays, int axis, NativeHandle stream) {
        NativeSymbols symbols = NativeRuntime.symbols();
        return outCall("mlx_concatenate_axis", NativeArrayOps::release, out ->
                arrays.use(arraysCell -> stream.use(streamCell -> {
                    NativeErrors.clear();
                    int status = (int) NativeSymbols.invoke(
                            symbols.CONCATENATE_AXIS, out, arraysCell, axis, streamCell);
                    NativeErrors.checkStatus("mlx_concatenate_axis", status);
                    return null;
                })));
    }

    /**
     * Concatenates the arrays of a vector along axis zero with
     * {@code mlx_concatenate}.
     */
    public static NativeHandle concatenate(NativeHandle arrays, NativeHandle stream) {
        NativeSymbols symbols = NativeRuntime.symbols();
        return outCall("mlx_concatenate", NativeArrayOps::release, out ->
                arrays.use(arraysCell -> stream.use(streamCell -> {
                    NativeErrors.clear();
                    int status = (int) NativeSymbols.invoke(
                            symbols.CONCATENATE, out, arraysCell, streamCell);
                    NativeErrors.checkStatus("mlx_concatenate", status);
                    return null;
                })));
    }

    public static byte[] bytes(NativeHandle array, NativeHandle stream) {
        try (NativeHandle contiguous = contiguous(array, stream)) {
            eval(contiguous);
            return contiguous.use(cell -> {
                NativeSymbols symbols = NativeRuntime.symbols();
                NativeErrors.clear();
                long count = (long) NativeSymbols.invoke(symbols.ARRAY_NBYTES, cell);
                NativeErrors.checkNoError("mlx_array_nbytes");
                NativeErrors.clear();
                int dtypeCode = (int) NativeSymbols.invoke(symbols.ARRAY_DTYPE, cell);
                NativeErrors.checkNoError("mlx_array_dtype");
                DTypeCode.fromC(dtypeCode);
                if (count > Integer.MAX_VALUE) {
                    throw new IllegalStateException("Array contains too many bytes for a Java byte[]: " + count);
                }
                if (count == 0) {
                    return new byte[0];
                }
                NativeErrors.clear();
                MemorySegment pointer =
                        (MemorySegment) NativeSymbols.invoke(symbols.ARRAY_DATA[dtypeCode], cell);
                NativeErrors.checkNoError("mlx_array_data");
                if (pointer.address() == 0) {
                    throw new MlxNativeException(
                            "mlx_array_data", "MLX returned a null data pointer after evaluation", 0);
                }
                byte[] result = new byte[(int) count];
                MemorySegment.copy(pointer.reinterpret(count), ValueLayout.JAVA_BYTE, 0, result, 0, result.length);
                return result;
            });
        }
    }

    public static int release(MemorySegment array) {
        NativeErrors.clear();
        int status = (int) NativeSymbols.invoke(NativeRuntime.symbols().ARRAY_FREE, array);
        NativeErrors.checkStatus("mlx_array_free", status);
        return status;
    }

    /**
     * Runs an operation with the signature {@code (res, a, b, stream)}.
     */
    public static NativeHandle binary(
            String operation, MethodHandle handle, NativeHandle a, NativeHandle b, NativeHandle stream) {
        return outCall(operation, NativeArrayOps::release, out -> {
            a.use(aCell -> b.use(bCell -> stream.use(streamCell -> {
                NativeErrors.clear();
                int status = (int) NativeSymbols.invoke(handle, out, aCell, bCell, streamCell);
                NativeErrors.checkStatus(operation, status);
                return null;
            })));
        });
    }

    private static void asResult(
            MemorySegment out, String operation, MethodHandle handle, NativeHandle array, NativeHandle stream) {
        array.use(arrayCell -> stream.use(streamCell -> {
            NativeErrors.clear();
            int status = (int) NativeSymbols.invoke(handle, out, arrayCell, false, streamCell);
            NativeErrors.checkStatus(operation, status);
            return null;
        }));
    }

    static NativeHandle outCall(
            String operation, ToIntFunction<MemorySegment> release, OutCall call) {
        Arena arena = Arena.ofShared();
        MemorySegment out = arena.allocate(FfmLayouts.HANDLE);
        try {
            call.invoke(out);
            if (NativeHandle.isEmpty(out)) {
                NativeErrors.failEmptyResult(operation);
            }
            return new NativeHandle(arena, out, release);
        } catch (RuntimeException | Error failure) {
            discardOutput(out, release);
            arena.close();
            throw failure;
        }
    }

    static NativeHandle valueCall(
            String operation,
            ToIntFunction<MemorySegment> release,
            Function<SegmentAllocator, MemorySegment> call) {
        try (Arena scratch = Arena.ofConfined()) {
            MemorySegment value = MemorySegment.NULL;
            try {
                NativeErrors.clear();
                value = call.apply(scratch);
                NativeErrors.checkNoError(operation);
                Arena arena = Arena.ofShared();
                MemorySegment out = arena.allocate(FfmLayouts.HANDLE);
                NativeHandle.copyHandle(value, out);
                if (NativeHandle.isEmpty(out)) {
                    arena.close();
                    NativeErrors.failEmptyResult(operation);
                }
                try {
                    return new NativeHandle(arena, out, release);
                } catch (RuntimeException | Error failure) {
                    arena.close();
                    throw failure;
                }
            } catch (RuntimeException | Error failure) {
                if (value.address() != 0 && !NativeHandle.isEmpty(value)) {
                    discardOutput(value, release);
                }
                throw failure;
            }
        }
    }

    private static void discardOutput(MemorySegment output, ToIntFunction<MemorySegment> release) {
        if (output == null || output.address() == 0 || NativeHandle.isEmpty(output)) {
            return;
        }
        try {
            NativeErrors.clear();
            release.applyAsInt(output);
        } catch (RuntimeException | Error ignored) {
            // The original failure is more useful than a failure during cleanup.
        }
    }

    /**
     * Copies a handle into a fresh cell, or leaves the cell zeroed when the
     * handle is null. A null {@code ctx} is how the MLX C API spells an
     * absent optional array.
     */
    public static MemorySegment nullableHandle(Arena arena, NativeHandle handle) {
        MemorySegment cell = arena.allocate(FfmLayouts.HANDLE);
        if (handle != null) {
            handle.use(value -> {
                NativeHandle.copyHandle(value, cell);
                return null;
            });
        }
        return cell;
    }

    /**
     * Copies a Java shape into a native {@code int} array.
     */
    private static MemorySegment nativeShape(Arena arena, int[] shape) {
        long shapeBytes = Math.max(4L, (long) shape.length * Integer.BYTES);
        MemorySegment nativeShape = arena.allocate(shapeBytes, Integer.BYTES);
        for (int index = 0; index < shape.length; index++) {
            nativeShape.setAtIndex(ValueLayout.JAVA_INT, index, shape[index]);
        }
        return nativeShape;
    }

    @FunctionalInterface
    interface OutCall {
        void invoke(MemorySegment out);
    }
}
