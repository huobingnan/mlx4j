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
 */
@SuppressWarnings("restricted")
final class NativeSymbols {
    private static final Linker LINKER = Linker.nativeLinker();

    final MethodHandle arrayNewData;
    final MethodHandle arrayNewBool;
    final MethodHandle arrayNewInt;
    final MethodHandle arrayNewFloat;
    final MethodHandle arrayNewFloat64;
    final MethodHandle arrayNewComplex;
    final MethodHandle arrayFree;
    final MethodHandle arrayEval;
    final MethodHandle arraySize;
    final MethodHandle arrayNbytes;
    final MethodHandle arrayNdim;
    final MethodHandle arrayShape;
    final MethodHandle arrayDtype;
    final MethodHandle arrayItemsize;
    final MethodHandle arrayStrides;
    final MethodHandle arrayDim;
    final MethodHandle arrayTostring;
    final MethodHandle[] arrayItem = new MethodHandle[14];
    final MethodHandle arrayIsAvailable;
    final MethodHandle arrayWait;
    final MethodHandle arrayIsContiguous;
    final MethodHandle arrayIsRowContiguous;
    final MethodHandle arrayIsColContiguous;
    final MethodHandle dtypeSize;
    final MethodHandle[] arrayData = new MethodHandle[14];
    final MethodHandle contiguous;

    final MethodHandle add;
    final MethodHandle multiply;
    final MethodHandle matmul;
    final MethodHandle reshape;
    final MethodHandle transpose;
    final MethodHandle sum;
    final MethodHandle sumAxis;
    final MethodHandle softmax;
    final MethodHandle softmaxAxis;
    final MethodHandle zeros;
    final MethodHandle ones;
    final MethodHandle full;
    final MethodHandle arange;
    final MethodHandle linspace;

    final MethodHandle deviceNewType;
    final MethodHandle deviceFree;
    final MethodHandle deviceGetIndex;
    final MethodHandle deviceGetType;
    final MethodHandle deviceTostring;
    final MethodHandle deviceEqual;
    final MethodHandle getDefaultDevice;
    final MethodHandle getDefaultStream;
    final MethodHandle streamFree;
    final MethodHandle synchronize;
    final MethodHandle streamTostring;
    final MethodHandle streamEqual;
    final MethodHandle streamGetDevice;
    final MethodHandle streamGetIndex;
    final MethodHandle defaultCpuStreamNew;
    final MethodHandle defaultGpuStreamNew;

    final MethodHandle stringNewData;
    final MethodHandle stringSet;
    final MethodHandle stringFree;
    final MethodHandle stringData;
    final MethodHandle version;

    final MethodHandle clearCache;
    final MethodHandle getActiveMemory;
    final MethodHandle getCacheMemory;
    final MethodHandle getMemoryLimit;
    final MethodHandle getPeakMemory;
    final MethodHandle resetPeakMemory;
    final MethodHandle setCacheLimit;
    final MethodHandle setMemoryLimit;
    final MethodHandle setWiredLimit;

    final MethodHandle load;
    final MethodHandle save;
    final MethodHandle loadSafetensors;
    final MethodHandle saveSafetensors;
    final MethodHandle mapArrayNew;
    final MethodHandle mapArraySet;
    final MethodHandle mapArrayFree;
    final MethodHandle mapArrayInsert;
    final MethodHandle mapArrayGet;
    final MethodHandle mapArrayIteratorNew;
    final MethodHandle mapArrayIteratorNext;
    final MethodHandle mapArrayIteratorFree;
    final MethodHandle mapStringNew;
    final MethodHandle mapStringSet;
    final MethodHandle mapStringFree;
    final MethodHandle mapStringInsert;
    final MethodHandle mapStringGet;
    final MethodHandle mapStringIteratorNew;
    final MethodHandle mapStringIteratorNext;
    final MethodHandle mapStringIteratorFree;

    final MethodHandle vectorArrayNew;
    final MethodHandle vectorArraySet;
    final MethodHandle vectorArrayFree;
    final MethodHandle vectorArrayNewData;
    final MethodHandle vectorArrayNewValue;
    final MethodHandle vectorArraySetData;
    final MethodHandle vectorArraySetValue;
    final MethodHandle vectorArrayAppendData;
    final MethodHandle vectorArrayAppendValue;
    final MethodHandle vectorArraySize;
    final MethodHandle vectorArrayGet;
    final MethodHandle vectorVectorArrayNew;
    final MethodHandle vectorVectorArraySet;
    final MethodHandle vectorVectorArrayFree;
    final MethodHandle vectorVectorArrayNewData;
    final MethodHandle vectorVectorArrayNewValue;
    final MethodHandle vectorVectorArraySetData;
    final MethodHandle vectorVectorArraySetValue;
    final MethodHandle vectorVectorArrayAppendData;
    final MethodHandle vectorVectorArrayAppendValue;
    final MethodHandle vectorVectorArraySize;
    final MethodHandle vectorVectorArrayGet;
    final MethodHandle vectorIntNew;
    final MethodHandle vectorIntSet;
    final MethodHandle vectorIntFree;
    final MethodHandle vectorIntNewData;
    final MethodHandle vectorIntNewValue;
    final MethodHandle vectorIntSetData;
    final MethodHandle vectorIntSetValue;
    final MethodHandle vectorIntAppendData;
    final MethodHandle vectorIntAppendValue;
    final MethodHandle vectorIntSize;
    final MethodHandle vectorIntGet;
    final MethodHandle vectorStringNew;
    final MethodHandle vectorStringSet;
    final MethodHandle vectorStringFree;
    final MethodHandle vectorStringNewData;
    final MethodHandle vectorStringNewValue;
    final MethodHandle vectorStringSetData;
    final MethodHandle vectorStringSetValue;
    final MethodHandle vectorStringAppendData;
    final MethodHandle vectorStringAppendValue;
    final MethodHandle vectorStringSize;
    final MethodHandle vectorStringGet;

    private final MethodHandle setErrorHandler;

    NativeSymbols(SymbolLookup lookup) {
        arrayNewData = link(lookup, "mlx_array_new_data",
                FunctionDescriptor.of(FfmLayouts.HANDLE, ValueLayout.ADDRESS,
                        ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT));
        arrayNewBool = link(lookup, "mlx_array_new_bool",
                FunctionDescriptor.of(FfmLayouts.HANDLE, ValueLayout.JAVA_BOOLEAN));
        arrayNewInt = link(lookup, "mlx_array_new_int",
                FunctionDescriptor.of(FfmLayouts.HANDLE, ValueLayout.JAVA_INT));
        arrayNewFloat = link(lookup, "mlx_array_new_float",
                FunctionDescriptor.of(FfmLayouts.HANDLE, ValueLayout.JAVA_FLOAT));
        arrayNewFloat64 = link(lookup, "mlx_array_new_float64",
                FunctionDescriptor.of(FfmLayouts.HANDLE, ValueLayout.JAVA_DOUBLE));
        arrayNewComplex = link(lookup, "mlx_array_new_complex",
                FunctionDescriptor.of(FfmLayouts.HANDLE, ValueLayout.JAVA_FLOAT, ValueLayout.JAVA_FLOAT));
        arrayFree = link(lookup, "mlx_array_free",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, FfmLayouts.HANDLE));
        arrayEval = link(lookup, "mlx_array_eval",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, FfmLayouts.HANDLE));
        arraySize = link(lookup, "mlx_array_size",
                FunctionDescriptor.of(ValueLayout.JAVA_LONG, FfmLayouts.HANDLE));
        arrayNbytes = link(lookup, "mlx_array_nbytes",
                FunctionDescriptor.of(ValueLayout.JAVA_LONG, FfmLayouts.HANDLE));
        arrayNdim = link(lookup, "mlx_array_ndim",
                FunctionDescriptor.of(ValueLayout.JAVA_LONG, FfmLayouts.HANDLE));
        arrayShape = link(lookup, "mlx_array_shape",
                FunctionDescriptor.of(ValueLayout.ADDRESS, FfmLayouts.HANDLE));
        arrayDtype = link(lookup, "mlx_array_dtype",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, FfmLayouts.HANDLE));
        arrayItemsize = link(lookup, "mlx_array_itemsize",
                FunctionDescriptor.of(ValueLayout.JAVA_LONG, FfmLayouts.HANDLE));
        arrayStrides = link(lookup, "mlx_array_strides",
                FunctionDescriptor.of(ValueLayout.ADDRESS, FfmLayouts.HANDLE));
        arrayDim = link(lookup, "mlx_array_dim",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, FfmLayouts.HANDLE, ValueLayout.JAVA_INT));
        arrayTostring = link(lookup, "mlx_array_tostring",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, FfmLayouts.HANDLE));
        linkArrayItem(lookup);
        arrayIsAvailable = link(lookup, "_mlx_array_is_available",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, FfmLayouts.HANDLE));
        arrayWait = link(lookup, "_mlx_array_wait",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, FfmLayouts.HANDLE));
        arrayIsContiguous = link(lookup, "_mlx_array_is_contiguous",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, FfmLayouts.HANDLE));
        arrayIsRowContiguous = link(lookup, "_mlx_array_is_row_contiguous",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, FfmLayouts.HANDLE));
        arrayIsColContiguous = link(lookup, "_mlx_array_is_col_contiguous",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, FfmLayouts.HANDLE));
        dtypeSize = link(lookup, "mlx_dtype_size",
                FunctionDescriptor.of(ValueLayout.JAVA_LONG, ValueLayout.JAVA_INT));
        linkArrayData(lookup);
        contiguous = link(lookup, "mlx_contiguous",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS,
                        FfmLayouts.HANDLE, ValueLayout.JAVA_BOOLEAN, FfmLayouts.HANDLE));

        add = binaryLookup(lookup, "mlx_add");
        multiply = binaryLookup(lookup, "mlx_multiply");
        matmul = binaryLookup(lookup, "mlx_matmul");
        reshape = link(lookup, "mlx_reshape",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, FfmLayouts.HANDLE,
                        ValueLayout.ADDRESS, ValueLayout.JAVA_LONG, FfmLayouts.HANDLE));
        transpose = link(lookup, "mlx_transpose",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS,
                        FfmLayouts.HANDLE, FfmLayouts.HANDLE));
        sum = link(lookup, "mlx_sum",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, FfmLayouts.HANDLE,
                        ValueLayout.JAVA_BOOLEAN, FfmLayouts.HANDLE));
        sumAxis = link(lookup, "mlx_sum_axis",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, FfmLayouts.HANDLE,
                        ValueLayout.JAVA_INT, ValueLayout.JAVA_BOOLEAN, FfmLayouts.HANDLE));
        softmax = link(lookup, "mlx_softmax",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, FfmLayouts.HANDLE,
                        ValueLayout.JAVA_BOOLEAN, FfmLayouts.HANDLE));
        softmaxAxis = link(lookup, "mlx_softmax_axis",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, FfmLayouts.HANDLE,
                        ValueLayout.JAVA_INT, ValueLayout.JAVA_BOOLEAN, FfmLayouts.HANDLE));

        zeros = link(lookup, "mlx_zeros",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS,
                        ValueLayout.ADDRESS, ValueLayout.JAVA_LONG, ValueLayout.JAVA_INT, FfmLayouts.HANDLE));
        ones = link(lookup, "mlx_ones",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS,
                        ValueLayout.ADDRESS, ValueLayout.JAVA_LONG, ValueLayout.JAVA_INT, FfmLayouts.HANDLE));
        full = link(lookup, "mlx_full",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS,
                        ValueLayout.ADDRESS, ValueLayout.JAVA_LONG, FfmLayouts.HANDLE,
                        ValueLayout.JAVA_INT, FfmLayouts.HANDLE));
        arange = link(lookup, "mlx_arange",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS,
                        ValueLayout.JAVA_DOUBLE, ValueLayout.JAVA_DOUBLE, ValueLayout.JAVA_DOUBLE,
                        ValueLayout.JAVA_INT, FfmLayouts.HANDLE));
        linspace = link(lookup, "mlx_linspace",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS,
                        ValueLayout.JAVA_DOUBLE, ValueLayout.JAVA_DOUBLE, ValueLayout.JAVA_INT,
                        ValueLayout.JAVA_INT, FfmLayouts.HANDLE));

        deviceNewType = link(lookup, "mlx_device_new_type",
                FunctionDescriptor.of(FfmLayouts.HANDLE, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT));
        deviceFree = link(lookup, "mlx_device_free",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, FfmLayouts.HANDLE));
        deviceGetIndex = link(lookup, "mlx_device_get_index",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, FfmLayouts.HANDLE));
        deviceGetType = link(lookup, "mlx_device_get_type",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, FfmLayouts.HANDLE));
        deviceTostring = link(lookup, "mlx_device_tostring",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, FfmLayouts.HANDLE));
        deviceEqual = link(lookup, "mlx_device_equal",
                FunctionDescriptor.of(ValueLayout.JAVA_BOOLEAN, FfmLayouts.HANDLE, FfmLayouts.HANDLE));
        getDefaultDevice = link(lookup, "mlx_get_default_device",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS));
        getDefaultStream = link(lookup, "mlx_get_default_stream",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, FfmLayouts.HANDLE));
        streamFree = link(lookup, "mlx_stream_free",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, FfmLayouts.HANDLE));
        synchronize = link(lookup, "mlx_synchronize",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, FfmLayouts.HANDLE));
        streamTostring = link(lookup, "mlx_stream_tostring",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, FfmLayouts.HANDLE));
        streamEqual = link(lookup, "mlx_stream_equal",
                FunctionDescriptor.of(ValueLayout.JAVA_BOOLEAN, FfmLayouts.HANDLE, FfmLayouts.HANDLE));
        streamGetDevice = link(lookup, "mlx_stream_get_device",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, FfmLayouts.HANDLE));
        streamGetIndex = link(lookup, "mlx_stream_get_index",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, FfmLayouts.HANDLE));
        defaultCpuStreamNew = link(lookup, "mlx_default_cpu_stream_new",
                FunctionDescriptor.of(FfmLayouts.HANDLE));
        defaultGpuStreamNew = link(lookup, "mlx_default_gpu_stream_new",
                FunctionDescriptor.of(FfmLayouts.HANDLE));

        stringNewData = link(lookup, "mlx_string_new_data",
                FunctionDescriptor.of(FfmLayouts.HANDLE, ValueLayout.ADDRESS));
        stringSet = link(lookup, "mlx_string_set",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, FfmLayouts.HANDLE));
        stringFree = link(lookup, "mlx_string_free",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, FfmLayouts.HANDLE));
        stringData = link(lookup, "mlx_string_data",
                FunctionDescriptor.of(ValueLayout.ADDRESS, FfmLayouts.HANDLE));
        version = link(lookup, "mlx_version",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS));

        clearCache = link(lookup, "mlx_clear_cache",
                FunctionDescriptor.of(ValueLayout.JAVA_INT));
        getActiveMemory = link(lookup, "mlx_get_active_memory", memoryGetterDescriptor());
        getCacheMemory = link(lookup, "mlx_get_cache_memory", memoryGetterDescriptor());
        getMemoryLimit = link(lookup, "mlx_get_memory_limit", memoryGetterDescriptor());
        getPeakMemory = link(lookup, "mlx_get_peak_memory", memoryGetterDescriptor());
        resetPeakMemory = link(lookup, "mlx_reset_peak_memory",
                FunctionDescriptor.of(ValueLayout.JAVA_INT));
        setCacheLimit = link(lookup, "mlx_set_cache_limit", memorySetterDescriptor());
        setMemoryLimit = link(lookup, "mlx_set_memory_limit", memorySetterDescriptor());
        setWiredLimit = link(lookup, "mlx_set_wired_limit", memorySetterDescriptor());
        load = link(lookup, "mlx_load",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS,
                        ValueLayout.ADDRESS, FfmLayouts.HANDLE));
        save = link(lookup, "mlx_save",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, FfmLayouts.HANDLE));
        loadSafetensors = link(lookup, "mlx_load_safetensors",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS,
                        ValueLayout.ADDRESS, FfmLayouts.HANDLE));
        saveSafetensors = link(lookup, "mlx_save_safetensors",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS,
                        FfmLayouts.HANDLE, FfmLayouts.HANDLE));

        mapArrayNew = link(lookup, "mlx_map_string_to_array_new",
                FunctionDescriptor.of(FfmLayouts.HANDLE));
        mapArraySet = link(lookup, "mlx_map_string_to_array_set",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, FfmLayouts.HANDLE));
        mapArrayFree = link(lookup, "mlx_map_string_to_array_free",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, FfmLayouts.HANDLE));
        mapArrayInsert = link(lookup, "mlx_map_string_to_array_insert",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, FfmLayouts.HANDLE,
                        ValueLayout.ADDRESS, FfmLayouts.HANDLE));
        mapArrayGet = link(lookup, "mlx_map_string_to_array_get",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS,
                        FfmLayouts.HANDLE, ValueLayout.ADDRESS));
        mapArrayIteratorNew = link(lookup, "mlx_map_string_to_array_iterator_new",
                FunctionDescriptor.of(FfmLayouts.MAP_ITERATOR, FfmLayouts.HANDLE));
        mapArrayIteratorNext = link(lookup, "mlx_map_string_to_array_iterator_next",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS,
                        ValueLayout.ADDRESS, FfmLayouts.MAP_ITERATOR));
        mapArrayIteratorFree = link(lookup, "mlx_map_string_to_array_iterator_free",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, FfmLayouts.MAP_ITERATOR));
        mapStringNew = link(lookup, "mlx_map_string_to_string_new",
                FunctionDescriptor.of(FfmLayouts.HANDLE));
        mapStringSet = link(lookup, "mlx_map_string_to_string_set",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, FfmLayouts.HANDLE));
        mapStringFree = link(lookup, "mlx_map_string_to_string_free",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, FfmLayouts.HANDLE));
        mapStringInsert = link(lookup, "mlx_map_string_to_string_insert",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, FfmLayouts.HANDLE,
                        ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        mapStringGet = link(lookup, "mlx_map_string_to_string_get",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS,
                        FfmLayouts.HANDLE, ValueLayout.ADDRESS));
        mapStringIteratorNew = link(lookup, "mlx_map_string_to_string_iterator_new",
                FunctionDescriptor.of(FfmLayouts.MAP_ITERATOR, FfmLayouts.HANDLE));
        mapStringIteratorNext = link(lookup, "mlx_map_string_to_string_iterator_next",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS,
                        ValueLayout.ADDRESS, FfmLayouts.MAP_ITERATOR));
        mapStringIteratorFree = link(lookup, "mlx_map_string_to_string_iterator_free",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, FfmLayouts.MAP_ITERATOR));

        vectorArrayNew = link(lookup, "mlx_vector_array_new", FunctionDescriptor.of(FfmLayouts.HANDLE));
        vectorArraySet = link(lookup, "mlx_vector_array_set",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, FfmLayouts.HANDLE));
        vectorArrayFree = link(lookup, "mlx_vector_array_free",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, FfmLayouts.HANDLE));
        vectorArrayNewData = link(lookup, "mlx_vector_array_new_data",
                FunctionDescriptor.of(FfmLayouts.HANDLE, ValueLayout.ADDRESS, ValueLayout.JAVA_LONG));
        vectorArrayNewValue = link(lookup, "mlx_vector_array_new_value",
                FunctionDescriptor.of(FfmLayouts.HANDLE, FfmLayouts.HANDLE));
        vectorArraySetData = link(lookup, "mlx_vector_array_set_data",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS,
                        ValueLayout.ADDRESS, ValueLayout.JAVA_LONG));
        vectorArraySetValue = link(lookup, "mlx_vector_array_set_value",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, FfmLayouts.HANDLE));
        vectorArrayAppendData = link(lookup, "mlx_vector_array_append_data",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, FfmLayouts.HANDLE,
                        ValueLayout.ADDRESS, ValueLayout.JAVA_LONG));
        vectorArrayAppendValue = link(lookup, "mlx_vector_array_append_value",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, FfmLayouts.HANDLE, FfmLayouts.HANDLE));
        vectorArraySize = link(lookup, "mlx_vector_array_size",
                FunctionDescriptor.of(ValueLayout.JAVA_LONG, FfmLayouts.HANDLE));
        vectorArrayGet = link(lookup, "mlx_vector_array_get",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS,
                        FfmLayouts.HANDLE, ValueLayout.JAVA_LONG));

        vectorVectorArrayNew = link(lookup, "mlx_vector_vector_array_new",
                FunctionDescriptor.of(FfmLayouts.HANDLE));
        vectorVectorArraySet = link(lookup, "mlx_vector_vector_array_set",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, FfmLayouts.HANDLE));
        vectorVectorArrayFree = link(lookup, "mlx_vector_vector_array_free",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, FfmLayouts.HANDLE));
        vectorVectorArrayNewData = link(lookup, "mlx_vector_vector_array_new_data",
                FunctionDescriptor.of(FfmLayouts.HANDLE, ValueLayout.ADDRESS, ValueLayout.JAVA_LONG));
        vectorVectorArrayNewValue = link(lookup, "mlx_vector_vector_array_new_value",
                FunctionDescriptor.of(FfmLayouts.HANDLE, FfmLayouts.HANDLE));
        vectorVectorArraySetData = link(lookup, "mlx_vector_vector_array_set_data",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS,
                        ValueLayout.ADDRESS, ValueLayout.JAVA_LONG));
        vectorVectorArraySetValue = link(lookup, "mlx_vector_vector_array_set_value",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, FfmLayouts.HANDLE));
        vectorVectorArrayAppendData = link(lookup, "mlx_vector_vector_array_append_data",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, FfmLayouts.HANDLE,
                        ValueLayout.ADDRESS, ValueLayout.JAVA_LONG));
        vectorVectorArrayAppendValue = link(lookup, "mlx_vector_vector_array_append_value",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, FfmLayouts.HANDLE, FfmLayouts.HANDLE));
        vectorVectorArraySize = link(lookup, "mlx_vector_vector_array_size",
                FunctionDescriptor.of(ValueLayout.JAVA_LONG, FfmLayouts.HANDLE));
        vectorVectorArrayGet = link(lookup, "mlx_vector_vector_array_get",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS,
                        FfmLayouts.HANDLE, ValueLayout.JAVA_LONG));

        vectorIntNew = link(lookup, "mlx_vector_int_new", FunctionDescriptor.of(FfmLayouts.HANDLE));
        vectorIntSet = link(lookup, "mlx_vector_int_set",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, FfmLayouts.HANDLE));
        vectorIntFree = link(lookup, "mlx_vector_int_free",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, FfmLayouts.HANDLE));
        vectorIntNewData = link(lookup, "mlx_vector_int_new_data",
                FunctionDescriptor.of(FfmLayouts.HANDLE, ValueLayout.ADDRESS, ValueLayout.JAVA_LONG));
        vectorIntNewValue = link(lookup, "mlx_vector_int_new_value",
                FunctionDescriptor.of(FfmLayouts.HANDLE, ValueLayout.JAVA_INT));
        vectorIntSetData = link(lookup, "mlx_vector_int_set_data",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS,
                        ValueLayout.ADDRESS, ValueLayout.JAVA_LONG));
        vectorIntSetValue = link(lookup, "mlx_vector_int_set_value",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.JAVA_INT));
        vectorIntAppendData = link(lookup, "mlx_vector_int_append_data",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, FfmLayouts.HANDLE,
                        ValueLayout.ADDRESS, ValueLayout.JAVA_LONG));
        vectorIntAppendValue = link(lookup, "mlx_vector_int_append_value",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, FfmLayouts.HANDLE, ValueLayout.JAVA_INT));
        vectorIntSize = link(lookup, "mlx_vector_int_size",
                FunctionDescriptor.of(ValueLayout.JAVA_LONG, FfmLayouts.HANDLE));
        vectorIntGet = link(lookup, "mlx_vector_int_get",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS,
                        FfmLayouts.HANDLE, ValueLayout.JAVA_LONG));

        vectorStringNew = link(lookup, "mlx_vector_string_new",
                FunctionDescriptor.of(FfmLayouts.HANDLE));
        vectorStringSet = link(lookup, "mlx_vector_string_set",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, FfmLayouts.HANDLE));
        vectorStringFree = link(lookup, "mlx_vector_string_free",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, FfmLayouts.HANDLE));
        vectorStringNewData = link(lookup, "mlx_vector_string_new_data",
                FunctionDescriptor.of(FfmLayouts.HANDLE, ValueLayout.ADDRESS, ValueLayout.JAVA_LONG));
        vectorStringNewValue = link(lookup, "mlx_vector_string_new_value",
                FunctionDescriptor.of(FfmLayouts.HANDLE, ValueLayout.ADDRESS));
        vectorStringSetData = link(lookup, "mlx_vector_string_set_data",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS,
                        ValueLayout.ADDRESS, ValueLayout.JAVA_LONG));
        vectorStringSetValue = link(lookup, "mlx_vector_string_set_value",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        vectorStringAppendData = link(lookup, "mlx_vector_string_append_data",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, FfmLayouts.HANDLE,
                        ValueLayout.ADDRESS, ValueLayout.JAVA_LONG));
        vectorStringAppendValue = link(lookup, "mlx_vector_string_append_value",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, FfmLayouts.HANDLE, ValueLayout.ADDRESS));
        vectorStringSize = link(lookup, "mlx_vector_string_size",
                FunctionDescriptor.of(ValueLayout.JAVA_LONG, FfmLayouts.HANDLE));
        vectorStringGet = link(lookup, "mlx_vector_string_get",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS,
                        FfmLayouts.HANDLE, ValueLayout.JAVA_LONG));

        setErrorHandler = link(lookup, "mlx_set_error_handler",
                FunctionDescriptor.ofVoid(ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
    }

    private void linkArrayData(SymbolLookup lookup) {
        arrayData[0] = link(lookup, "mlx_array_data_bool", dataDescriptor());
        arrayData[1] = link(lookup, "mlx_array_data_uint8", dataDescriptor());
        arrayData[2] = link(lookup, "mlx_array_data_uint16", dataDescriptor());
        arrayData[3] = link(lookup, "mlx_array_data_uint32", dataDescriptor());
        arrayData[4] = link(lookup, "mlx_array_data_uint64", dataDescriptor());
        arrayData[5] = link(lookup, "mlx_array_data_int8", dataDescriptor());
        arrayData[6] = link(lookup, "mlx_array_data_int16", dataDescriptor());
        arrayData[7] = link(lookup, "mlx_array_data_int32", dataDescriptor());
        arrayData[8] = link(lookup, "mlx_array_data_int64", dataDescriptor());
        arrayData[9] = link(lookup, "mlx_array_data_float16", dataDescriptor());
        arrayData[10] = link(lookup, "mlx_array_data_float32", dataDescriptor());
        arrayData[11] = link(lookup, "mlx_array_data_float64", dataDescriptor());
        arrayData[12] = link(lookup, "mlx_array_data_bfloat16", dataDescriptor());
        arrayData[13] = link(lookup, "mlx_array_data_complex64", dataDescriptor());
    }

    private void linkArrayItem(SymbolLookup lookup) {
        arrayItem[0] = link(lookup, "mlx_array_item_bool", itemDescriptor());
        arrayItem[1] = link(lookup, "mlx_array_item_uint8", itemDescriptor());
        arrayItem[2] = link(lookup, "mlx_array_item_uint16", itemDescriptor());
        arrayItem[3] = link(lookup, "mlx_array_item_uint32", itemDescriptor());
        arrayItem[4] = link(lookup, "mlx_array_item_uint64", itemDescriptor());
        arrayItem[5] = link(lookup, "mlx_array_item_int8", itemDescriptor());
        arrayItem[6] = link(lookup, "mlx_array_item_int16", itemDescriptor());
        arrayItem[7] = link(lookup, "mlx_array_item_int32", itemDescriptor());
        arrayItem[8] = link(lookup, "mlx_array_item_int64", itemDescriptor());
        arrayItem[9] = link(lookup, "mlx_array_item_float16", itemDescriptor());
        arrayItem[10] = link(lookup, "mlx_array_item_float32", itemDescriptor());
        arrayItem[11] = link(lookup, "mlx_array_item_float64", itemDescriptor());
        arrayItem[12] = link(lookup, "mlx_array_item_bfloat16", itemDescriptor());
        arrayItem[13] = link(lookup, "mlx_array_item_complex64", itemDescriptor());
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
        invoke(setErrorHandler, handler, MemorySegment.NULL, MemorySegment.NULL);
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
