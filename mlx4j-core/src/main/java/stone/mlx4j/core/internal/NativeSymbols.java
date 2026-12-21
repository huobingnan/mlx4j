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
    final MethodHandle arrayFree;
    final MethodHandle arrayEval;
    final MethodHandle arraySize;
    final MethodHandle arrayNbytes;
    final MethodHandle arrayNdim;
    final MethodHandle arrayShape;
    final MethodHandle arrayDtype;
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

    final MethodHandle deviceNewType;
    final MethodHandle deviceFree;
    final MethodHandle deviceGetIndex;
    final MethodHandle deviceGetType;
    final MethodHandle getDefaultStream;
    final MethodHandle streamFree;
    final MethodHandle synchronize;
    final MethodHandle defaultCpuStreamNew;
    final MethodHandle defaultGpuStreamNew;

    final MethodHandle stringNewData;
    final MethodHandle stringFree;
    final MethodHandle stringData;
    final MethodHandle version;

    final MethodHandle load;
    final MethodHandle save;
    final MethodHandle loadSafetensors;
    final MethodHandle saveSafetensors;
    final MethodHandle mapArrayNew;
    final MethodHandle mapArrayFree;
    final MethodHandle mapArrayInsert;
    final MethodHandle mapArrayIteratorNew;
    final MethodHandle mapArrayIteratorNext;
    final MethodHandle mapArrayIteratorFree;
    final MethodHandle mapStringNew;
    final MethodHandle mapStringFree;
    final MethodHandle mapStringInsert;
    final MethodHandle mapStringIteratorNew;
    final MethodHandle mapStringIteratorNext;
    final MethodHandle mapStringIteratorFree;

    private final MethodHandle setErrorHandler;

    NativeSymbols(SymbolLookup lookup) {
        arrayNewData = link(lookup, "mlx_array_new_data",
                FunctionDescriptor.of(FfmLayouts.HANDLE, ValueLayout.ADDRESS,
                        ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT));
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

        deviceNewType = link(lookup, "mlx_device_new_type",
                FunctionDescriptor.of(FfmLayouts.HANDLE, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT));
        deviceFree = link(lookup, "mlx_device_free",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, FfmLayouts.HANDLE));
        deviceGetIndex = link(lookup, "mlx_device_get_index",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, FfmLayouts.HANDLE));
        deviceGetType = link(lookup, "mlx_device_get_type",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, FfmLayouts.HANDLE));
        getDefaultStream = link(lookup, "mlx_get_default_stream",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, FfmLayouts.HANDLE));
        streamFree = link(lookup, "mlx_stream_free",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, FfmLayouts.HANDLE));
        synchronize = link(lookup, "mlx_synchronize",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, FfmLayouts.HANDLE));
        defaultCpuStreamNew = link(lookup, "mlx_default_cpu_stream_new",
                FunctionDescriptor.of(FfmLayouts.HANDLE));
        defaultGpuStreamNew = link(lookup, "mlx_default_gpu_stream_new",
                FunctionDescriptor.of(FfmLayouts.HANDLE));

        stringNewData = link(lookup, "mlx_string_new_data",
                FunctionDescriptor.of(FfmLayouts.HANDLE, ValueLayout.ADDRESS));
        stringFree = link(lookup, "mlx_string_free",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, FfmLayouts.HANDLE));
        stringData = link(lookup, "mlx_string_data",
                FunctionDescriptor.of(ValueLayout.ADDRESS, FfmLayouts.HANDLE));
        version = link(lookup, "mlx_version",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS));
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
        mapArrayFree = link(lookup, "mlx_map_string_to_array_free",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, FfmLayouts.HANDLE));
        mapArrayInsert = link(lookup, "mlx_map_string_to_array_insert",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, FfmLayouts.HANDLE,
                        ValueLayout.ADDRESS, FfmLayouts.HANDLE));
        mapArrayIteratorNew = link(lookup, "mlx_map_string_to_array_iterator_new",
                FunctionDescriptor.of(FfmLayouts.MAP_ITERATOR, FfmLayouts.HANDLE));
        mapArrayIteratorNext = link(lookup, "mlx_map_string_to_array_iterator_next",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS,
                        ValueLayout.ADDRESS, FfmLayouts.MAP_ITERATOR));
        mapArrayIteratorFree = link(lookup, "mlx_map_string_to_array_iterator_free",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, FfmLayouts.MAP_ITERATOR));
        mapStringNew = link(lookup, "mlx_map_string_to_string_new",
                FunctionDescriptor.of(FfmLayouts.HANDLE));
        mapStringFree = link(lookup, "mlx_map_string_to_string_free",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, FfmLayouts.HANDLE));
        mapStringInsert = link(lookup, "mlx_map_string_to_string_insert",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, FfmLayouts.HANDLE,
                        ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        mapStringIteratorNew = link(lookup, "mlx_map_string_to_string_iterator_new",
                FunctionDescriptor.of(FfmLayouts.MAP_ITERATOR, FfmLayouts.HANDLE));
        mapStringIteratorNext = link(lookup, "mlx_map_string_to_string_iterator_next",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS,
                        ValueLayout.ADDRESS, FfmLayouts.MAP_ITERATOR));
        mapStringIteratorFree = link(lookup, "mlx_map_string_to_string_iterator_free",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, FfmLayouts.MAP_ITERATOR));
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
