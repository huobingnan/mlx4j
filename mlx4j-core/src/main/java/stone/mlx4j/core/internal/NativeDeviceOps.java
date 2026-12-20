package stone.mlx4j.core.internal;

import stone.mlx4j.core.DeviceType;
import stone.mlx4j.core.MlxNativeException;

import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;

/**
 * M1 device downcalls.
 */
public final class NativeDeviceOps {
    private NativeDeviceOps() {
    }

    public static NativeHandle of(DeviceType type, int index) {
        NativeSymbols symbols = NativeRuntime.symbols();
        return NativeArrayOps.valueCall(
                "mlx_device_new_type",
                NativeDeviceOps::release,
                allocator -> (MemorySegment) NativeSymbols.invoke(
                        symbols.deviceNewType, allocator, code(type), index));
    }

    public static DeviceType type(NativeHandle device) {
        return device.use(cell -> {
            NativeSymbols symbols = NativeRuntime.symbols();
            try (Arena temporary = Arena.ofConfined()) {
                MemorySegment result = temporary.allocate(ValueLayout.JAVA_INT);
                NativeErrors.clear();
                int status = (int) NativeSymbols.invoke(symbols.deviceGetType, result, cell);
                NativeErrors.checkStatus("mlx_device_get_type", status);
                return fromCode(result.get(ValueLayout.JAVA_INT, 0));
            }
        });
    }

    public static int index(NativeHandle device) {
        return device.use(cell -> {
            NativeSymbols symbols = NativeRuntime.symbols();
            try (Arena temporary = Arena.ofConfined()) {
                MemorySegment result = temporary.allocate(ValueLayout.JAVA_INT);
                NativeErrors.clear();
                int status = (int) NativeSymbols.invoke(symbols.deviceGetIndex, result, cell);
                NativeErrors.checkStatus("mlx_device_get_index", status);
                return result.get(ValueLayout.JAVA_INT, 0);
            }
        });
    }

    public static int release(MemorySegment device) {
        NativeErrors.clear();
        int status = (int) NativeSymbols.invoke(NativeRuntime.symbols().deviceFree, device);
        NativeErrors.checkStatus("mlx_device_free", status);
        return status;
    }

    static int code(DeviceType type) {
        return switch (type) {
            case CPU -> 0;
            case GPU -> 1;
        };
    }

    static DeviceType fromCode(int code) {
        return switch (code) {
            case 0 -> DeviceType.CPU;
            case 1 -> DeviceType.GPU;
            default -> throw new MlxNativeException(
                    "mlx_device_get_type", "invalid device type returned by MLX: " + code, 0);
        };
    }
}
