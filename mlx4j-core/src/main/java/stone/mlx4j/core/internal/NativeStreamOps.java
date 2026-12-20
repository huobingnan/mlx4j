package stone.mlx4j.core.internal;

import java.lang.foreign.MemorySegment;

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

    public static int release(MemorySegment stream) {
        NativeErrors.clear();
        int status = (int) NativeSymbols.invoke(NativeRuntime.symbols().streamFree, stream);
        NativeErrors.checkStatus("mlx_stream_free", status);
        return status;
    }
}
