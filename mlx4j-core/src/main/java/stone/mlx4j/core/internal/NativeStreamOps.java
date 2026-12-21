package stone.mlx4j.core.internal;

import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;

/**
 * M1 stream downcalls and stream lifetime.
 */
public final class NativeStreamOps {
    private NativeStreamOps() {
    }

    public static NativeHandle cpu() {
        return NativeArrayOps.valueCall(
                "mlx_default_cpu_stream_new",
                NativeStreamOps::release,
                allocator -> (MemorySegment) NativeSymbols.invoke(
                        NativeRuntime.symbols().defaultCpuStreamNew, allocator));
    }

    public static NativeHandle gpu() {
        return NativeArrayOps.valueCall(
                "mlx_default_gpu_stream_new",
                NativeStreamOps::release,
                allocator -> (MemorySegment) NativeSymbols.invoke(
                        NativeRuntime.symbols().defaultGpuStreamNew, allocator));
    }

    public static NativeHandle onDevice(NativeHandle device) {
        NativeSymbols symbols = NativeRuntime.symbols();
        return NativeArrayOps.outCall("mlx_get_default_stream", NativeStreamOps::release, out ->
                device.use(cell -> {
                    NativeErrors.clear();
                    int status = (int) NativeSymbols.invoke(symbols.getDefaultStream, out, cell);
                    NativeErrors.checkStatus("mlx_get_default_stream", status);
                    return null;
                }));
    }

    public static void synchronize(NativeHandle stream) {
        stream.use(cell -> {
            NativeErrors.clear();
            int status = (int) NativeSymbols.invoke(NativeRuntime.symbols().synchronize, cell);
            NativeErrors.checkStatus("mlx_synchronize", status);
            return null;
        });
    }

    public static String describe(NativeHandle stream) {
        return stream.use(cell ->
                NativeDescriptions.read(
                        NativeRuntime.symbols().streamTostring, cell, "mlx_stream_tostring"));
    }

    public static boolean sameAs(NativeHandle left, NativeHandle right) {
        return NativeHandle.callLocked(() -> left.use(leftCell -> right.use(rightCell -> {
            NativeErrors.clear();
            boolean result = (boolean) NativeSymbols.invoke(
                    NativeRuntime.symbols().streamEqual, leftCell, rightCell);
            NativeErrors.checkNoError("mlx_stream_equal");
            return result;
        })));
    }

    public static NativeHandle device(NativeHandle stream) {
        return NativeArrayOps.outCall("mlx_stream_get_device", NativeDeviceOps::release, out ->
                stream.use(streamCell -> {
                    NativeErrors.clear();
                    int status = (int) NativeSymbols.invoke(
                            NativeRuntime.symbols().streamGetDevice, out, streamCell);
                    NativeErrors.checkStatus("mlx_stream_get_device", status);
                    return null;
                }));
    }

    public static int index(NativeHandle stream) {
        return stream.use(streamCell -> {
            try (Arena temporary = Arena.ofConfined()) {
                MemorySegment out = temporary.allocate(ValueLayout.JAVA_INT);
                NativeErrors.clear();
                int status = (int) NativeSymbols.invoke(
                        NativeRuntime.symbols().streamGetIndex, out, streamCell);
                NativeErrors.checkStatus("mlx_stream_get_index", status);
                return out.get(ValueLayout.JAVA_INT, 0);
            }
        });
    }

    public static int release(MemorySegment stream) {
        NativeErrors.clear();
        int status = (int) NativeSymbols.invoke(NativeRuntime.symbols().streamFree, stream);
        NativeErrors.checkStatus("mlx_stream_free", status);
        return status;
    }
}
