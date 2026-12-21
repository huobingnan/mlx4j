package stone.mlx4j.core.internal;

import stone.mlx4j.core.MlxLoadException;

import java.lang.foreign.FunctionDescriptor;
import java.lang.foreign.Linker;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.SymbolLookup;
import java.lang.foreign.ValueLayout;
import java.lang.invoke.MethodHandle;

/**
 * Resolved FFM downcall handles for the documented mlx-c API used so far.
 *
 * <p>Field names mirror the native symbol they bind: the {@code mlx_} or
 * {@code _mlx_} prefix is dropped and the remaining name is uppercased with
 * underscores, so {@code mlx_array_new_data} is bound to {@code ARRAY_NEW_DATA}
 * and {@code mlx_map_string_to_array_new} to {@code MAP_STRING_TO_ARRAY_NEW}.
 * The uppercase spelling is a deliberate deviation from the Java convention
 * for instance fields: it keeps every handle greppable against the mlx-c
 * headers.
 *
 * <p>The handles are instance state rather than constants because the native
 * library is dlopen'ed lazily, and a downcall can only be bound once that
 * succeeds. Making them {@code static final} would move the load into the
 * class initializer and turn a load failure into an
 * {@link ExceptionInInitializerError} instead of {@link MlxLoadException}.
 */
@SuppressWarnings("restricted")
final class NativeSymbols {
    private static final Linker LINKER = Linker.nativeLinker();

    final MethodHandle ARRAY_NEW_DATA;
    final MethodHandle ARRAY_NEW_BOOL;
    final MethodHandle ARRAY_NEW_INT;
    final MethodHandle ARRAY_NEW_FLOAT;
    final MethodHandle ARRAY_NEW_FLOAT64;
    final MethodHandle ARRAY_NEW_COMPLEX;
    final MethodHandle ARRAY_FREE;
    final MethodHandle ARRAY_EVAL;
    final MethodHandle ARRAY_SIZE;
    final MethodHandle ARRAY_NBYTES;
    final MethodHandle ARRAY_NDIM;
    final MethodHandle ARRAY_SHAPE;
    final MethodHandle ARRAY_DTYPE;
    final MethodHandle ARRAY_ITEMSIZE;
    final MethodHandle ARRAY_STRIDES;
    final MethodHandle ARRAY_DIM;
    final MethodHandle ARRAY_TOSTRING;
    final MethodHandle[] ARRAY_ITEM = new MethodHandle[14];
    final MethodHandle ARRAY_IS_AVAILABLE;
    final MethodHandle ARRAY_WAIT;
    final MethodHandle ARRAY_IS_CONTIGUOUS;
    final MethodHandle ARRAY_IS_ROW_CONTIGUOUS;
    final MethodHandle ARRAY_IS_COL_CONTIGUOUS;
    final MethodHandle DTYPE_SIZE;
    final MethodHandle[] ARRAY_DATA = new MethodHandle[14];
    final MethodHandle CONTIGUOUS;

    final MethodHandle ADD;
    final MethodHandle MULTIPLY;
    final MethodHandle MATMUL;
    final MethodHandle RESHAPE;
    final MethodHandle TRANSPOSE;
    final MethodHandle SUM;
    final MethodHandle SUM_AXIS;
    final MethodHandle SOFTMAX;
    final MethodHandle SOFTMAX_AXIS;
    final MethodHandle ZEROS;
    final MethodHandle ONES;
    final MethodHandle FULL;
    final MethodHandle ARANGE;
    final MethodHandle LINSPACE;

    final MethodHandle SIGMOID;
    final MethodHandle EXP;
    final MethodHandle RSQRT;
    final MethodHandle SUBTRACT;
    final MethodHandle DIVIDE;
    final MethodHandle MAXIMUM;
    final MethodHandle POWER;
    final MethodHandle LOGSUMEXP_AXIS;
    final MethodHandle ARGMAX_AXIS;
    final MethodHandle TAKE_ALONG_AXIS;
    final MethodHandle TAKE_AXIS;
    final MethodHandle CONCATENATE_AXIS;
    final MethodHandle CONCATENATE;
    final MethodHandle BROADCAST_TO;
    final MethodHandle REPEAT_AXIS;
    final MethodHandle ASTYPE;
    final MethodHandle FAST_RMS_NORM;
    final MethodHandle FAST_LAYER_NORM;
    final MethodHandle FAST_ROPE;
    final MethodHandle FAST_SCALED_DOT_PRODUCT_ATTENTION;
    final MethodHandle QUANTIZED_MATMUL;
    final MethodHandle DEQUANTIZE;
    final MethodHandle QUANTIZE;
    final MethodHandle RANDOM_KEY;
    final MethodHandle RANDOM_SPLIT;
    final MethodHandle RANDOM_CATEGORICAL;

    final MethodHandle DEVICE_NEW_TYPE;
    final MethodHandle DEVICE_FREE;
    final MethodHandle DEVICE_GET_INDEX;
    final MethodHandle DEVICE_GET_TYPE;
    final MethodHandle DEVICE_TOSTRING;
    final MethodHandle DEVICE_EQUAL;
    final MethodHandle GET_DEFAULT_DEVICE;
    final MethodHandle GET_DEFAULT_STREAM;
    final MethodHandle STREAM_FREE;
    final MethodHandle SYNCHRONIZE;
    final MethodHandle STREAM_TOSTRING;
    final MethodHandle STREAM_EQUAL;
    final MethodHandle STREAM_GET_DEVICE;
    final MethodHandle STREAM_GET_INDEX;
    final MethodHandle DEFAULT_CPU_STREAM_NEW;
    final MethodHandle DEFAULT_GPU_STREAM_NEW;

    final MethodHandle STRING_NEW_DATA;
    final MethodHandle STRING_SET;
    final MethodHandle STRING_FREE;
    final MethodHandle STRING_DATA;
    final MethodHandle VERSION;

    final MethodHandle CLEAR_CACHE;
    final MethodHandle GET_ACTIVE_MEMORY;
    final MethodHandle GET_CACHE_MEMORY;
    final MethodHandle GET_MEMORY_LIMIT;
    final MethodHandle GET_PEAK_MEMORY;
    final MethodHandle RESET_PEAK_MEMORY;
    final MethodHandle SET_CACHE_LIMIT;
    final MethodHandle SET_MEMORY_LIMIT;
    final MethodHandle SET_WIRED_LIMIT;

    final MethodHandle LOAD;
    final MethodHandle SAVE;
    final MethodHandle LOAD_SAFETENSORS;
    final MethodHandle SAVE_SAFETENSORS;
    final MethodHandle MAP_STRING_TO_ARRAY_NEW;
    final MethodHandle MAP_STRING_TO_ARRAY_SET;
    final MethodHandle MAP_STRING_TO_ARRAY_FREE;
    final MethodHandle MAP_STRING_TO_ARRAY_INSERT;
    final MethodHandle MAP_STRING_TO_ARRAY_GET;
    final MethodHandle MAP_STRING_TO_ARRAY_ITERATOR_NEW;
    final MethodHandle MAP_STRING_TO_ARRAY_ITERATOR_NEXT;
    final MethodHandle MAP_STRING_TO_ARRAY_ITERATOR_FREE;
    final MethodHandle MAP_STRING_TO_STRING_NEW;
    final MethodHandle MAP_STRING_TO_STRING_SET;
    final MethodHandle MAP_STRING_TO_STRING_FREE;
    final MethodHandle MAP_STRING_TO_STRING_INSERT;
    final MethodHandle MAP_STRING_TO_STRING_GET;
    final MethodHandle MAP_STRING_TO_STRING_ITERATOR_NEW;
    final MethodHandle MAP_STRING_TO_STRING_ITERATOR_NEXT;
    final MethodHandle MAP_STRING_TO_STRING_ITERATOR_FREE;

    final MethodHandle VECTOR_ARRAY_NEW;
    final MethodHandle VECTOR_ARRAY_SET;
    final MethodHandle VECTOR_ARRAY_FREE;
    final MethodHandle VECTOR_ARRAY_NEW_DATA;
    final MethodHandle VECTOR_ARRAY_NEW_VALUE;
    final MethodHandle VECTOR_ARRAY_SET_DATA;
    final MethodHandle VECTOR_ARRAY_SET_VALUE;
    final MethodHandle VECTOR_ARRAY_APPEND_DATA;
    final MethodHandle VECTOR_ARRAY_APPEND_VALUE;
    final MethodHandle VECTOR_ARRAY_SIZE;
    final MethodHandle VECTOR_ARRAY_GET;
    final MethodHandle VECTOR_VECTOR_ARRAY_NEW;
    final MethodHandle VECTOR_VECTOR_ARRAY_SET;
    final MethodHandle VECTOR_VECTOR_ARRAY_FREE;
    final MethodHandle VECTOR_VECTOR_ARRAY_NEW_DATA;
    final MethodHandle VECTOR_VECTOR_ARRAY_NEW_VALUE;
    final MethodHandle VECTOR_VECTOR_ARRAY_SET_DATA;
    final MethodHandle VECTOR_VECTOR_ARRAY_SET_VALUE;
    final MethodHandle VECTOR_VECTOR_ARRAY_APPEND_DATA;
    final MethodHandle VECTOR_VECTOR_ARRAY_APPEND_VALUE;
    final MethodHandle VECTOR_VECTOR_ARRAY_SIZE;
    final MethodHandle VECTOR_VECTOR_ARRAY_GET;
    final MethodHandle VECTOR_INT_NEW;
    final MethodHandle VECTOR_INT_SET;
    final MethodHandle VECTOR_INT_FREE;
    final MethodHandle VECTOR_INT_NEW_DATA;
    final MethodHandle VECTOR_INT_NEW_VALUE;
    final MethodHandle VECTOR_INT_SET_DATA;
    final MethodHandle VECTOR_INT_SET_VALUE;
    final MethodHandle VECTOR_INT_APPEND_DATA;
    final MethodHandle VECTOR_INT_APPEND_VALUE;
    final MethodHandle VECTOR_INT_SIZE;
    final MethodHandle VECTOR_INT_GET;
    final MethodHandle VECTOR_STRING_NEW;
    final MethodHandle VECTOR_STRING_SET;
    final MethodHandle VECTOR_STRING_FREE;
    final MethodHandle VECTOR_STRING_NEW_DATA;
    final MethodHandle VECTOR_STRING_NEW_VALUE;
    final MethodHandle VECTOR_STRING_SET_DATA;
    final MethodHandle VECTOR_STRING_SET_VALUE;
    final MethodHandle VECTOR_STRING_APPEND_DATA;
    final MethodHandle VECTOR_STRING_APPEND_VALUE;
    final MethodHandle VECTOR_STRING_SIZE;
    final MethodHandle VECTOR_STRING_GET;

    private final MethodHandle SET_ERROR_HANDLER;

    NativeSymbols(SymbolLookup lookup) {
        ARRAY_NEW_DATA = link(lookup, "mlx_array_new_data",
                FunctionDescriptor.of(FfmLayouts.HANDLE, ValueLayout.ADDRESS,
                        ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT));
        ARRAY_NEW_BOOL = link(lookup, "mlx_array_new_bool",
                FunctionDescriptor.of(FfmLayouts.HANDLE, ValueLayout.JAVA_BOOLEAN));
        ARRAY_NEW_INT = link(lookup, "mlx_array_new_int",
                FunctionDescriptor.of(FfmLayouts.HANDLE, ValueLayout.JAVA_INT));
        ARRAY_NEW_FLOAT = link(lookup, "mlx_array_new_float",
                FunctionDescriptor.of(FfmLayouts.HANDLE, ValueLayout.JAVA_FLOAT));
        ARRAY_NEW_FLOAT64 = link(lookup, "mlx_array_new_float64",
                FunctionDescriptor.of(FfmLayouts.HANDLE, ValueLayout.JAVA_DOUBLE));
        ARRAY_NEW_COMPLEX = link(lookup, "mlx_array_new_complex",
                FunctionDescriptor.of(FfmLayouts.HANDLE, ValueLayout.JAVA_FLOAT, ValueLayout.JAVA_FLOAT));
        ARRAY_FREE = link(lookup, "mlx_array_free",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, FfmLayouts.HANDLE));
        ARRAY_EVAL = link(lookup, "mlx_array_eval",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, FfmLayouts.HANDLE));
        ARRAY_SIZE = link(lookup, "mlx_array_size",
                FunctionDescriptor.of(ValueLayout.JAVA_LONG, FfmLayouts.HANDLE));
        ARRAY_NBYTES = link(lookup, "mlx_array_nbytes",
                FunctionDescriptor.of(ValueLayout.JAVA_LONG, FfmLayouts.HANDLE));
        ARRAY_NDIM = link(lookup, "mlx_array_ndim",
                FunctionDescriptor.of(ValueLayout.JAVA_LONG, FfmLayouts.HANDLE));
        ARRAY_SHAPE = link(lookup, "mlx_array_shape",
                FunctionDescriptor.of(ValueLayout.ADDRESS, FfmLayouts.HANDLE));
        ARRAY_DTYPE = link(lookup, "mlx_array_dtype",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, FfmLayouts.HANDLE));
        ARRAY_ITEMSIZE = link(lookup, "mlx_array_itemsize",
                FunctionDescriptor.of(ValueLayout.JAVA_LONG, FfmLayouts.HANDLE));
        ARRAY_STRIDES = link(lookup, "mlx_array_strides",
                FunctionDescriptor.of(ValueLayout.ADDRESS, FfmLayouts.HANDLE));
        ARRAY_DIM = link(lookup, "mlx_array_dim",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, FfmLayouts.HANDLE, ValueLayout.JAVA_INT));
        ARRAY_TOSTRING = link(lookup, "mlx_array_tostring",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, FfmLayouts.HANDLE));
        linkArrayItem(lookup);
        ARRAY_IS_AVAILABLE = link(lookup, "_mlx_array_is_available",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, FfmLayouts.HANDLE));
        ARRAY_WAIT = link(lookup, "_mlx_array_wait",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, FfmLayouts.HANDLE));
        ARRAY_IS_CONTIGUOUS = link(lookup, "_mlx_array_is_contiguous",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, FfmLayouts.HANDLE));
        ARRAY_IS_ROW_CONTIGUOUS = link(lookup, "_mlx_array_is_row_contiguous",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, FfmLayouts.HANDLE));
        ARRAY_IS_COL_CONTIGUOUS = link(lookup, "_mlx_array_is_col_contiguous",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, FfmLayouts.HANDLE));
        DTYPE_SIZE = link(lookup, "mlx_dtype_size",
                FunctionDescriptor.of(ValueLayout.JAVA_LONG, ValueLayout.JAVA_INT));
        linkArrayData(lookup);
        CONTIGUOUS = link(lookup, "mlx_contiguous",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS,
                        FfmLayouts.HANDLE, ValueLayout.JAVA_BOOLEAN, FfmLayouts.HANDLE));

        ADD = binaryLookup(lookup, "mlx_add");
        MULTIPLY = binaryLookup(lookup, "mlx_multiply");
        MATMUL = binaryLookup(lookup, "mlx_matmul");
        RESHAPE = link(lookup, "mlx_reshape",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, FfmLayouts.HANDLE,
                        ValueLayout.ADDRESS, ValueLayout.JAVA_LONG, FfmLayouts.HANDLE));
        TRANSPOSE = link(lookup, "mlx_transpose",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS,
                        FfmLayouts.HANDLE, FfmLayouts.HANDLE));
        SUM = link(lookup, "mlx_sum",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, FfmLayouts.HANDLE,
                        ValueLayout.JAVA_BOOLEAN, FfmLayouts.HANDLE));
        SUM_AXIS = link(lookup, "mlx_sum_axis",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, FfmLayouts.HANDLE,
                        ValueLayout.JAVA_INT, ValueLayout.JAVA_BOOLEAN, FfmLayouts.HANDLE));
        SOFTMAX = link(lookup, "mlx_softmax",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, FfmLayouts.HANDLE,
                        ValueLayout.JAVA_BOOLEAN, FfmLayouts.HANDLE));
        SOFTMAX_AXIS = link(lookup, "mlx_softmax_axis",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, FfmLayouts.HANDLE,
                        ValueLayout.JAVA_INT, ValueLayout.JAVA_BOOLEAN, FfmLayouts.HANDLE));

        ZEROS = link(lookup, "mlx_zeros",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS,
                        ValueLayout.ADDRESS, ValueLayout.JAVA_LONG, ValueLayout.JAVA_INT, FfmLayouts.HANDLE));
        ONES = link(lookup, "mlx_ones",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS,
                        ValueLayout.ADDRESS, ValueLayout.JAVA_LONG, ValueLayout.JAVA_INT, FfmLayouts.HANDLE));
        FULL = link(lookup, "mlx_full",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS,
                        ValueLayout.ADDRESS, ValueLayout.JAVA_LONG, FfmLayouts.HANDLE,
                        ValueLayout.JAVA_INT, FfmLayouts.HANDLE));
        ARANGE = link(lookup, "mlx_arange",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS,
                        ValueLayout.JAVA_DOUBLE, ValueLayout.JAVA_DOUBLE, ValueLayout.JAVA_DOUBLE,
                        ValueLayout.JAVA_INT, FfmLayouts.HANDLE));
        LINSPACE = link(lookup, "mlx_linspace",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS,
                        ValueLayout.JAVA_DOUBLE, ValueLayout.JAVA_DOUBLE, ValueLayout.JAVA_INT,
                        ValueLayout.JAVA_INT, FfmLayouts.HANDLE));

        SIGMOID = unaryLookup(lookup, "mlx_sigmoid");
        EXP = unaryLookup(lookup, "mlx_exp");
        RSQRT = unaryLookup(lookup, "mlx_rsqrt");
        SUBTRACT = binaryLookup(lookup, "mlx_subtract");
        DIVIDE = binaryLookup(lookup, "mlx_divide");
        MAXIMUM = binaryLookup(lookup, "mlx_maximum");
        POWER = binaryLookup(lookup, "mlx_power");
        LOGSUMEXP_AXIS = link(lookup, "mlx_logsumexp_axis",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, FfmLayouts.HANDLE,
                        ValueLayout.JAVA_INT, ValueLayout.JAVA_BOOLEAN, FfmLayouts.HANDLE));
        ARGMAX_AXIS = link(lookup, "mlx_argmax_axis",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, FfmLayouts.HANDLE,
                        ValueLayout.JAVA_INT, ValueLayout.JAVA_BOOLEAN, FfmLayouts.HANDLE));
        TAKE_ALONG_AXIS = link(lookup, "mlx_take_along_axis",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, FfmLayouts.HANDLE,
                        FfmLayouts.HANDLE, ValueLayout.JAVA_INT, FfmLayouts.HANDLE));
        TAKE_AXIS = link(lookup, "mlx_take_axis",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, FfmLayouts.HANDLE,
                        FfmLayouts.HANDLE, ValueLayout.JAVA_INT, FfmLayouts.HANDLE));
        CONCATENATE_AXIS = link(lookup, "mlx_concatenate_axis",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS,
                        FfmLayouts.HANDLE, ValueLayout.JAVA_INT, FfmLayouts.HANDLE));
        CONCATENATE = link(lookup, "mlx_concatenate",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS,
                        FfmLayouts.HANDLE, FfmLayouts.HANDLE));
        BROADCAST_TO = link(lookup, "mlx_broadcast_to",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, FfmLayouts.HANDLE,
                        ValueLayout.ADDRESS, ValueLayout.JAVA_LONG, FfmLayouts.HANDLE));
        REPEAT_AXIS = link(lookup, "mlx_repeat_axis",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, FfmLayouts.HANDLE,
                        ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, FfmLayouts.HANDLE));
        ASTYPE = link(lookup, "mlx_astype",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, FfmLayouts.HANDLE,
                        ValueLayout.JAVA_INT, FfmLayouts.HANDLE));
        FAST_RMS_NORM = link(lookup, "mlx_fast_rms_norm",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, FfmLayouts.HANDLE,
                        FfmLayouts.HANDLE, ValueLayout.JAVA_FLOAT, FfmLayouts.HANDLE));
        FAST_LAYER_NORM = link(lookup, "mlx_fast_layer_norm",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, FfmLayouts.HANDLE,
                        FfmLayouts.HANDLE, FfmLayouts.HANDLE, ValueLayout.JAVA_FLOAT,
                        FfmLayouts.HANDLE));
        FAST_ROPE = link(lookup, "mlx_fast_rope",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, FfmLayouts.HANDLE,
                        ValueLayout.JAVA_INT, ValueLayout.JAVA_BOOLEAN, FfmLayouts.OPTIONAL_FLOAT,
                        ValueLayout.JAVA_FLOAT, ValueLayout.JAVA_INT, FfmLayouts.HANDLE,
                        FfmLayouts.HANDLE));
        FAST_SCALED_DOT_PRODUCT_ATTENTION = link(lookup,
                "mlx_fast_scaled_dot_product_attention",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, FfmLayouts.HANDLE,
                        FfmLayouts.HANDLE, FfmLayouts.HANDLE, ValueLayout.JAVA_FLOAT,
                        ValueLayout.ADDRESS, FfmLayouts.HANDLE, FfmLayouts.HANDLE,
                        FfmLayouts.HANDLE));
        QUANTIZED_MATMUL = link(lookup, "mlx_quantized_matmul",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, FfmLayouts.HANDLE,
                        FfmLayouts.HANDLE, FfmLayouts.HANDLE, FfmLayouts.HANDLE,
                        ValueLayout.JAVA_BOOLEAN, FfmLayouts.OPTIONAL_INT, FfmLayouts.OPTIONAL_INT,
                        ValueLayout.ADDRESS, FfmLayouts.HANDLE));
        DEQUANTIZE = link(lookup, "mlx_dequantize",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, FfmLayouts.HANDLE,
                        FfmLayouts.HANDLE, FfmLayouts.HANDLE, FfmLayouts.OPTIONAL_INT,
                        FfmLayouts.OPTIONAL_INT, ValueLayout.ADDRESS, FfmLayouts.OPTIONAL_DTYPE,
                        FfmLayouts.HANDLE));
        QUANTIZE = link(lookup, "mlx_quantize",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, FfmLayouts.HANDLE,
                        FfmLayouts.OPTIONAL_INT, FfmLayouts.OPTIONAL_INT, ValueLayout.ADDRESS,
                        FfmLayouts.HANDLE));
        RANDOM_KEY = link(lookup, "mlx_random_key",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.JAVA_LONG));
        RANDOM_SPLIT = link(lookup, "mlx_random_split",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS,
                        FfmLayouts.HANDLE, FfmLayouts.HANDLE));
        RANDOM_CATEGORICAL = link(lookup, "mlx_random_categorical",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, FfmLayouts.HANDLE,
                        ValueLayout.JAVA_INT, FfmLayouts.HANDLE, FfmLayouts.HANDLE));

        DEVICE_NEW_TYPE = link(lookup, "mlx_device_new_type",
                FunctionDescriptor.of(FfmLayouts.HANDLE, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT));
        DEVICE_FREE = link(lookup, "mlx_device_free",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, FfmLayouts.HANDLE));
        DEVICE_GET_INDEX = link(lookup, "mlx_device_get_index",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, FfmLayouts.HANDLE));
        DEVICE_GET_TYPE = link(lookup, "mlx_device_get_type",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, FfmLayouts.HANDLE));
        DEVICE_TOSTRING = link(lookup, "mlx_device_tostring",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, FfmLayouts.HANDLE));
        DEVICE_EQUAL = link(lookup, "mlx_device_equal",
                FunctionDescriptor.of(ValueLayout.JAVA_BOOLEAN, FfmLayouts.HANDLE, FfmLayouts.HANDLE));
        GET_DEFAULT_DEVICE = link(lookup, "mlx_get_default_device",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS));
        GET_DEFAULT_STREAM = link(lookup, "mlx_get_default_stream",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, FfmLayouts.HANDLE));
        STREAM_FREE = link(lookup, "mlx_stream_free",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, FfmLayouts.HANDLE));
        SYNCHRONIZE = link(lookup, "mlx_synchronize",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, FfmLayouts.HANDLE));
        STREAM_TOSTRING = link(lookup, "mlx_stream_tostring",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, FfmLayouts.HANDLE));
        STREAM_EQUAL = link(lookup, "mlx_stream_equal",
                FunctionDescriptor.of(ValueLayout.JAVA_BOOLEAN, FfmLayouts.HANDLE, FfmLayouts.HANDLE));
        STREAM_GET_DEVICE = link(lookup, "mlx_stream_get_device",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, FfmLayouts.HANDLE));
        STREAM_GET_INDEX = link(lookup, "mlx_stream_get_index",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, FfmLayouts.HANDLE));
        DEFAULT_CPU_STREAM_NEW = link(lookup, "mlx_default_cpu_stream_new",
                FunctionDescriptor.of(FfmLayouts.HANDLE));
        DEFAULT_GPU_STREAM_NEW = link(lookup, "mlx_default_gpu_stream_new",
                FunctionDescriptor.of(FfmLayouts.HANDLE));

        STRING_NEW_DATA = link(lookup, "mlx_string_new_data",
                FunctionDescriptor.of(FfmLayouts.HANDLE, ValueLayout.ADDRESS));
        STRING_SET = link(lookup, "mlx_string_set",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, FfmLayouts.HANDLE));
        STRING_FREE = link(lookup, "mlx_string_free",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, FfmLayouts.HANDLE));
        STRING_DATA = link(lookup, "mlx_string_data",
                FunctionDescriptor.of(ValueLayout.ADDRESS, FfmLayouts.HANDLE));
        VERSION = link(lookup, "mlx_version",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS));

        CLEAR_CACHE = link(lookup, "mlx_clear_cache",
                FunctionDescriptor.of(ValueLayout.JAVA_INT));
        GET_ACTIVE_MEMORY = link(lookup, "mlx_get_active_memory", memoryGetterDescriptor());
        GET_CACHE_MEMORY = link(lookup, "mlx_get_cache_memory", memoryGetterDescriptor());
        GET_MEMORY_LIMIT = link(lookup, "mlx_get_memory_limit", memoryGetterDescriptor());
        GET_PEAK_MEMORY = link(lookup, "mlx_get_peak_memory", memoryGetterDescriptor());
        RESET_PEAK_MEMORY = link(lookup, "mlx_reset_peak_memory",
                FunctionDescriptor.of(ValueLayout.JAVA_INT));
        SET_CACHE_LIMIT = link(lookup, "mlx_set_cache_limit", memorySetterDescriptor());
        SET_MEMORY_LIMIT = link(lookup, "mlx_set_memory_limit", memorySetterDescriptor());
        SET_WIRED_LIMIT = link(lookup, "mlx_set_wired_limit", memorySetterDescriptor());
        LOAD = link(lookup, "mlx_load",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS,
                        ValueLayout.ADDRESS, FfmLayouts.HANDLE));
        SAVE = link(lookup, "mlx_save",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, FfmLayouts.HANDLE));
        LOAD_SAFETENSORS = link(lookup, "mlx_load_safetensors",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS,
                        ValueLayout.ADDRESS, FfmLayouts.HANDLE));
        SAVE_SAFETENSORS = link(lookup, "mlx_save_safetensors",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS,
                        FfmLayouts.HANDLE, FfmLayouts.HANDLE));

        MAP_STRING_TO_ARRAY_NEW = link(lookup, "mlx_map_string_to_array_new",
                FunctionDescriptor.of(FfmLayouts.HANDLE));
        MAP_STRING_TO_ARRAY_SET = link(lookup, "mlx_map_string_to_array_set",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, FfmLayouts.HANDLE));
        MAP_STRING_TO_ARRAY_FREE = link(lookup, "mlx_map_string_to_array_free",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, FfmLayouts.HANDLE));
        MAP_STRING_TO_ARRAY_INSERT = link(lookup, "mlx_map_string_to_array_insert",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, FfmLayouts.HANDLE,
                        ValueLayout.ADDRESS, FfmLayouts.HANDLE));
        MAP_STRING_TO_ARRAY_GET = link(lookup, "mlx_map_string_to_array_get",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS,
                        FfmLayouts.HANDLE, ValueLayout.ADDRESS));
        MAP_STRING_TO_ARRAY_ITERATOR_NEW = link(lookup, "mlx_map_string_to_array_iterator_new",
                FunctionDescriptor.of(FfmLayouts.MAP_ITERATOR, FfmLayouts.HANDLE));
        MAP_STRING_TO_ARRAY_ITERATOR_NEXT = link(lookup, "mlx_map_string_to_array_iterator_next",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS,
                        ValueLayout.ADDRESS, FfmLayouts.MAP_ITERATOR));
        MAP_STRING_TO_ARRAY_ITERATOR_FREE = link(lookup, "mlx_map_string_to_array_iterator_free",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, FfmLayouts.MAP_ITERATOR));
        MAP_STRING_TO_STRING_NEW = link(lookup, "mlx_map_string_to_string_new",
                FunctionDescriptor.of(FfmLayouts.HANDLE));
        MAP_STRING_TO_STRING_SET = link(lookup, "mlx_map_string_to_string_set",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, FfmLayouts.HANDLE));
        MAP_STRING_TO_STRING_FREE = link(lookup, "mlx_map_string_to_string_free",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, FfmLayouts.HANDLE));
        MAP_STRING_TO_STRING_INSERT = link(lookup, "mlx_map_string_to_string_insert",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, FfmLayouts.HANDLE,
                        ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        MAP_STRING_TO_STRING_GET = link(lookup, "mlx_map_string_to_string_get",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS,
                        FfmLayouts.HANDLE, ValueLayout.ADDRESS));
        MAP_STRING_TO_STRING_ITERATOR_NEW = link(lookup, "mlx_map_string_to_string_iterator_new",
                FunctionDescriptor.of(FfmLayouts.MAP_ITERATOR, FfmLayouts.HANDLE));
        MAP_STRING_TO_STRING_ITERATOR_NEXT = link(lookup, "mlx_map_string_to_string_iterator_next",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS,
                        ValueLayout.ADDRESS, FfmLayouts.MAP_ITERATOR));
        MAP_STRING_TO_STRING_ITERATOR_FREE = link(lookup, "mlx_map_string_to_string_iterator_free",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, FfmLayouts.MAP_ITERATOR));

        VECTOR_ARRAY_NEW = link(lookup, "mlx_vector_array_new", FunctionDescriptor.of(FfmLayouts.HANDLE));
        VECTOR_ARRAY_SET = link(lookup, "mlx_vector_array_set",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, FfmLayouts.HANDLE));
        VECTOR_ARRAY_FREE = link(lookup, "mlx_vector_array_free",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, FfmLayouts.HANDLE));
        VECTOR_ARRAY_NEW_DATA = link(lookup, "mlx_vector_array_new_data",
                FunctionDescriptor.of(FfmLayouts.HANDLE, ValueLayout.ADDRESS, ValueLayout.JAVA_LONG));
        VECTOR_ARRAY_NEW_VALUE = link(lookup, "mlx_vector_array_new_value",
                FunctionDescriptor.of(FfmLayouts.HANDLE, FfmLayouts.HANDLE));
        VECTOR_ARRAY_SET_DATA = link(lookup, "mlx_vector_array_set_data",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS,
                        ValueLayout.ADDRESS, ValueLayout.JAVA_LONG));
        VECTOR_ARRAY_SET_VALUE = link(lookup, "mlx_vector_array_set_value",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, FfmLayouts.HANDLE));
        VECTOR_ARRAY_APPEND_DATA = link(lookup, "mlx_vector_array_append_data",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, FfmLayouts.HANDLE,
                        ValueLayout.ADDRESS, ValueLayout.JAVA_LONG));
        VECTOR_ARRAY_APPEND_VALUE = link(lookup, "mlx_vector_array_append_value",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, FfmLayouts.HANDLE, FfmLayouts.HANDLE));
        VECTOR_ARRAY_SIZE = link(lookup, "mlx_vector_array_size",
                FunctionDescriptor.of(ValueLayout.JAVA_LONG, FfmLayouts.HANDLE));
        VECTOR_ARRAY_GET = link(lookup, "mlx_vector_array_get",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS,
                        FfmLayouts.HANDLE, ValueLayout.JAVA_LONG));

        VECTOR_VECTOR_ARRAY_NEW = link(lookup, "mlx_vector_vector_array_new",
                FunctionDescriptor.of(FfmLayouts.HANDLE));
        VECTOR_VECTOR_ARRAY_SET = link(lookup, "mlx_vector_vector_array_set",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, FfmLayouts.HANDLE));
        VECTOR_VECTOR_ARRAY_FREE = link(lookup, "mlx_vector_vector_array_free",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, FfmLayouts.HANDLE));
        VECTOR_VECTOR_ARRAY_NEW_DATA = link(lookup, "mlx_vector_vector_array_new_data",
                FunctionDescriptor.of(FfmLayouts.HANDLE, ValueLayout.ADDRESS, ValueLayout.JAVA_LONG));
        VECTOR_VECTOR_ARRAY_NEW_VALUE = link(lookup, "mlx_vector_vector_array_new_value",
                FunctionDescriptor.of(FfmLayouts.HANDLE, FfmLayouts.HANDLE));
        VECTOR_VECTOR_ARRAY_SET_DATA = link(lookup, "mlx_vector_vector_array_set_data",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS,
                        ValueLayout.ADDRESS, ValueLayout.JAVA_LONG));
        VECTOR_VECTOR_ARRAY_SET_VALUE = link(lookup, "mlx_vector_vector_array_set_value",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, FfmLayouts.HANDLE));
        VECTOR_VECTOR_ARRAY_APPEND_DATA = link(lookup, "mlx_vector_vector_array_append_data",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, FfmLayouts.HANDLE,
                        ValueLayout.ADDRESS, ValueLayout.JAVA_LONG));
        VECTOR_VECTOR_ARRAY_APPEND_VALUE = link(lookup, "mlx_vector_vector_array_append_value",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, FfmLayouts.HANDLE, FfmLayouts.HANDLE));
        VECTOR_VECTOR_ARRAY_SIZE = link(lookup, "mlx_vector_vector_array_size",
                FunctionDescriptor.of(ValueLayout.JAVA_LONG, FfmLayouts.HANDLE));
        VECTOR_VECTOR_ARRAY_GET = link(lookup, "mlx_vector_vector_array_get",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS,
                        FfmLayouts.HANDLE, ValueLayout.JAVA_LONG));

        VECTOR_INT_NEW = link(lookup, "mlx_vector_int_new", FunctionDescriptor.of(FfmLayouts.HANDLE));
        VECTOR_INT_SET = link(lookup, "mlx_vector_int_set",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, FfmLayouts.HANDLE));
        VECTOR_INT_FREE = link(lookup, "mlx_vector_int_free",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, FfmLayouts.HANDLE));
        VECTOR_INT_NEW_DATA = link(lookup, "mlx_vector_int_new_data",
                FunctionDescriptor.of(FfmLayouts.HANDLE, ValueLayout.ADDRESS, ValueLayout.JAVA_LONG));
        VECTOR_INT_NEW_VALUE = link(lookup, "mlx_vector_int_new_value",
                FunctionDescriptor.of(FfmLayouts.HANDLE, ValueLayout.JAVA_INT));
        VECTOR_INT_SET_DATA = link(lookup, "mlx_vector_int_set_data",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS,
                        ValueLayout.ADDRESS, ValueLayout.JAVA_LONG));
        VECTOR_INT_SET_VALUE = link(lookup, "mlx_vector_int_set_value",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.JAVA_INT));
        VECTOR_INT_APPEND_DATA = link(lookup, "mlx_vector_int_append_data",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, FfmLayouts.HANDLE,
                        ValueLayout.ADDRESS, ValueLayout.JAVA_LONG));
        VECTOR_INT_APPEND_VALUE = link(lookup, "mlx_vector_int_append_value",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, FfmLayouts.HANDLE, ValueLayout.JAVA_INT));
        VECTOR_INT_SIZE = link(lookup, "mlx_vector_int_size",
                FunctionDescriptor.of(ValueLayout.JAVA_LONG, FfmLayouts.HANDLE));
        VECTOR_INT_GET = link(lookup, "mlx_vector_int_get",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS,
                        FfmLayouts.HANDLE, ValueLayout.JAVA_LONG));

        VECTOR_STRING_NEW = link(lookup, "mlx_vector_string_new",
                FunctionDescriptor.of(FfmLayouts.HANDLE));
        VECTOR_STRING_SET = link(lookup, "mlx_vector_string_set",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, FfmLayouts.HANDLE));
        VECTOR_STRING_FREE = link(lookup, "mlx_vector_string_free",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, FfmLayouts.HANDLE));
        VECTOR_STRING_NEW_DATA = link(lookup, "mlx_vector_string_new_data",
                FunctionDescriptor.of(FfmLayouts.HANDLE, ValueLayout.ADDRESS, ValueLayout.JAVA_LONG));
        VECTOR_STRING_NEW_VALUE = link(lookup, "mlx_vector_string_new_value",
                FunctionDescriptor.of(FfmLayouts.HANDLE, ValueLayout.ADDRESS));
        VECTOR_STRING_SET_DATA = link(lookup, "mlx_vector_string_set_data",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS,
                        ValueLayout.ADDRESS, ValueLayout.JAVA_LONG));
        VECTOR_STRING_SET_VALUE = link(lookup, "mlx_vector_string_set_value",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        VECTOR_STRING_APPEND_DATA = link(lookup, "mlx_vector_string_append_data",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, FfmLayouts.HANDLE,
                        ValueLayout.ADDRESS, ValueLayout.JAVA_LONG));
        VECTOR_STRING_APPEND_VALUE = link(lookup, "mlx_vector_string_append_value",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, FfmLayouts.HANDLE, ValueLayout.ADDRESS));
        VECTOR_STRING_SIZE = link(lookup, "mlx_vector_string_size",
                FunctionDescriptor.of(ValueLayout.JAVA_LONG, FfmLayouts.HANDLE));
        VECTOR_STRING_GET = link(lookup, "mlx_vector_string_get",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS,
                        FfmLayouts.HANDLE, ValueLayout.JAVA_LONG));

        SET_ERROR_HANDLER = link(lookup, "mlx_set_error_handler",
                FunctionDescriptor.ofVoid(ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
    }

    private void linkArrayData(SymbolLookup lookup) {
        ARRAY_DATA[0] = link(lookup, "mlx_array_data_bool", dataDescriptor());
        ARRAY_DATA[1] = link(lookup, "mlx_array_data_uint8", dataDescriptor());
        ARRAY_DATA[2] = link(lookup, "mlx_array_data_uint16", dataDescriptor());
        ARRAY_DATA[3] = link(lookup, "mlx_array_data_uint32", dataDescriptor());
        ARRAY_DATA[4] = link(lookup, "mlx_array_data_uint64", dataDescriptor());
        ARRAY_DATA[5] = link(lookup, "mlx_array_data_int8", dataDescriptor());
        ARRAY_DATA[6] = link(lookup, "mlx_array_data_int16", dataDescriptor());
        ARRAY_DATA[7] = link(lookup, "mlx_array_data_int32", dataDescriptor());
        ARRAY_DATA[8] = link(lookup, "mlx_array_data_int64", dataDescriptor());
        ARRAY_DATA[9] = link(lookup, "mlx_array_data_float16", dataDescriptor());
        ARRAY_DATA[10] = link(lookup, "mlx_array_data_float32", dataDescriptor());
        ARRAY_DATA[11] = link(lookup, "mlx_array_data_float64", dataDescriptor());
        ARRAY_DATA[12] = link(lookup, "mlx_array_data_bfloat16", dataDescriptor());
        ARRAY_DATA[13] = link(lookup, "mlx_array_data_complex64", dataDescriptor());
    }

    private void linkArrayItem(SymbolLookup lookup) {
        ARRAY_ITEM[0] = link(lookup, "mlx_array_item_bool", itemDescriptor());
        ARRAY_ITEM[1] = link(lookup, "mlx_array_item_uint8", itemDescriptor());
        ARRAY_ITEM[2] = link(lookup, "mlx_array_item_uint16", itemDescriptor());
        ARRAY_ITEM[3] = link(lookup, "mlx_array_item_uint32", itemDescriptor());
        ARRAY_ITEM[4] = link(lookup, "mlx_array_item_uint64", itemDescriptor());
        ARRAY_ITEM[5] = link(lookup, "mlx_array_item_int8", itemDescriptor());
        ARRAY_ITEM[6] = link(lookup, "mlx_array_item_int16", itemDescriptor());
        ARRAY_ITEM[7] = link(lookup, "mlx_array_item_int32", itemDescriptor());
        ARRAY_ITEM[8] = link(lookup, "mlx_array_item_int64", itemDescriptor());
        ARRAY_ITEM[9] = link(lookup, "mlx_array_item_float16", itemDescriptor());
        ARRAY_ITEM[10] = link(lookup, "mlx_array_item_float32", itemDescriptor());
        ARRAY_ITEM[11] = link(lookup, "mlx_array_item_float64", itemDescriptor());
        ARRAY_ITEM[12] = link(lookup, "mlx_array_item_bfloat16", itemDescriptor());
        ARRAY_ITEM[13] = link(lookup, "mlx_array_item_complex64", itemDescriptor());
    }

    private static FunctionDescriptor itemDescriptor() {
        return FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, FfmLayouts.HANDLE);
    }

    /**
     * {@code int mlx_get_*_memory(size_t* res)}.
     */
    private static FunctionDescriptor memoryGetterDescriptor() {
        return FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS);
    }

    /**
     * {@code int mlx_set_*_limit(size_t* res, size_t limit)}. The out
     * parameter receives the previous limit.
     */
    private static FunctionDescriptor memorySetterDescriptor() {
        return FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.JAVA_LONG);
    }

    private static FunctionDescriptor dataDescriptor() {
        return FunctionDescriptor.of(ValueLayout.ADDRESS, FfmLayouts.HANDLE);
    }

    private static MethodHandle binaryLookup(SymbolLookup lookup, String name) {
        return link(lookup, name, FunctionDescriptor.of(ValueLayout.JAVA_INT,
                ValueLayout.ADDRESS, FfmLayouts.HANDLE, FfmLayouts.HANDLE, FfmLayouts.HANDLE));
    }

    private static MethodHandle unaryLookup(SymbolLookup lookup, String name) {
        return link(lookup, name, FunctionDescriptor.of(ValueLayout.JAVA_INT,
                ValueLayout.ADDRESS, FfmLayouts.HANDLE, FfmLayouts.HANDLE));
    }

    private static MethodHandle link(SymbolLookup lookup, String name, FunctionDescriptor descriptor) {
        MemorySegment symbol = lookup.find(name).orElseThrow(
                () -> new MlxLoadException("Required MLX C symbol is missing: " + name));
        try {
            return LINKER.downcallHandle(symbol, descriptor);
        } catch (RuntimeException exception) {
            throw new MlxLoadException("Could not bind MLX C symbol " + name + ": " + exception.getMessage(),
                    exception);
        }
    }

    void setErrorHandler(MemorySegment handler) {
        invoke(SET_ERROR_HANDLER, handler, MemorySegment.NULL, MemorySegment.NULL);
    }

    static Object invoke(MethodHandle handle, Object... arguments) {
        try {
            return handle.invokeWithArguments(arguments);
        } catch (RuntimeException | Error throwable) {
            throw throwable;
        } catch (Throwable throwable) {
            throw new IllegalStateException("Unexpected checked exception from an FFM downcall", throwable);
        }
    }
}
