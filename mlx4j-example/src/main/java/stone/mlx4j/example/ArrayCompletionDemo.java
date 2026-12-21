package stone.mlx4j.example;

import stone.mlx4j.core.DType;
import stone.mlx4j.core.DeviceType;
import stone.mlx4j.core.MlxArray;
import stone.mlx4j.core.MlxDevice;
import stone.mlx4j.core.MlxNativeException;
import stone.mlx4j.core.MlxSession;
import stone.mlx4j.core.MlxStream;
import stone.mlx4j.core.MlxString;

import java.lang.foreign.MemorySegment;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Arrays;
import java.util.function.Function;

/**
 * Prints a tour of the M1 completion layer: the remaining {@code MlxArray}
 * entry points, plus the {@code MlxDevice}, {@code MlxStream} and
 * {@code MlxString} metadata APIs.
 *
 * <p>Run it with {@code gradle :mlx4j-example:runArrayCompletionDemo}.</p>
 */
public final class ArrayCompletionDemo {
    private ArrayCompletionDemo() {
    }

    public static void main(String[] args) {
        System.out.println("== mlx4j M1 completion demo ==");
        metadata();
        lazinessAndAvailability();
        contiguity();
        scalarConstructors();
        itemReads();
        itemReadFailure();
        devices();
        streams();
        strings();
    }

    private static void metadata() {
        System.out.println("-- array metadata (mlx_array_itemsize/strides/dim/tostring) --");
        try (MlxSession session = MlxSession.cpu()) {
            MlxArray array = session.floats(new int[] {2, 3}, new float[] {1, 2, 3, 4, 5, 6});
            System.out.println("  ndim=" + array.ndim()
                    + " size=" + array.size()
                    + " nbytes=" + array.nbytes()
                    + " itemsize=" + array.itemsize());
            System.out.println("  shape=" + Arrays.toString(array.shape())
                    + " strides=" + Arrays.toString(array.strides()));
            System.out.println("  dim(0)=" + array.dim(0) + " dim(1)=" + array.dim(1));
            System.out.println("  describe(): " + array.describe());
        }
    }

    private static void lazinessAndAvailability() {
        System.out.println("-- laziness (_mlx_array_is_available / _mlx_array_wait) --");
        try (MlxSession session = MlxSession.cpu()) {
            MlxArray array = session.floats(new int[] {2}, new float[] {1, 2});
            MlxArray lazy = array.add(array);
            System.out.println("  lazy.isAvailable() before eval: " + lazy.isAvailable());
            lazy.eval();
            System.out.println("  lazy.isAvailable() after eval:  " + lazy.isAvailable());
            lazy.waitForResult();
            System.out.println("  after waitForResult():         " + lazy.isAvailable()
                    + ", values=" + Arrays.toString(lazy.toFloatArray()));
        }
    }

    private static void contiguity() {
        System.out.println("-- contiguity (_mlx_array_is_*_contiguous) --");
        try (MlxSession session = MlxSession.cpu()) {
            MlxArray array = session.floats(new int[] {2, 3}, new float[] {1, 2, 3, 4, 5, 6});
            MlxArray transposed = array.transpose();
            System.out.println("  row-major source:  " + flags(array)
                    + " strides=" + Arrays.toString(array.strides()));
            transposed.eval();
            System.out.println("  transposed:        " + flags(transposed)
                    + " strides=" + Arrays.toString(transposed.strides())
                    + " shape=" + Arrays.toString(transposed.shape()));
        }
    }

    private static String flags(MlxArray array) {
        return "contiguous=" + array.isContiguous()
                + " row=" + array.isRowContiguous()
                + " col=" + array.isColContiguous();
    }

    private static void scalarConstructors() {
        System.out.println("-- scalar constructors (mlx_array_new_bool/int/float/float64/complex) --");
        try (MlxSession session = MlxSession.cpu()) {
            MlxArray bool = session.scalar(true);
            MlxArray int32 = session.scalar(-7);
            MlxArray float32 = session.scalar(2.5f);
            MlxArray float64 = session.scalar(-1.25);
            MlxArray complex = session.complex(1.5f, -2f);
            System.out.println("  scalar(true)   -> dtype=" + bool.dtype()
                    + " ndim=" + bool.ndim() + " item=" + bool.itemBoolean());
            System.out.println("  scalar(-7)     -> dtype=" + int32.dtype()
                    + " ndim=" + int32.ndim() + " item=" + int32.itemInt32());
            System.out.println("  scalar(2.5f)   -> dtype=" + float32.dtype()
                    + " ndim=" + float32.ndim() + " item=" + float32.itemFloat32());
            System.out.println("  scalar(-1.25)  -> dtype=" + float64.dtype()
                    + " ndim=" + float64.ndim() + " item=" + float64.itemFloat64());
            System.out.println("  complex(1.5,-2)-> dtype=" + complex.dtype()
                    + " ndim=" + complex.ndim()
                    + " item=" + Arrays.toString(complex.itemComplex64()));
        }
    }

    private static void itemReads() {
        System.out.println("-- 14 scalar item accessors (mlx_array_item_*) --");
        try (MlxSession session = MlxSession.cpu()) {
            print("BOOL", read(session.scalar(true), MlxArray::itemBoolean));
            print("UINT8", read(session.array(DType.UINT8, new int[0],
                    MemorySegment.ofArray(new byte[] {(byte) 0xFF})), MlxArray::itemUInt8));
            print("UINT16", read(session.array(DType.UINT16, new int[0], shortBytes(0xFFFF)),
                    MlxArray::itemUInt16));
            print("UINT32", read(session.array(DType.UINT32, new int[0], intBytes(0xFFFFFFFF)),
                    MlxArray::itemUInt32));
            print("UINT64", read(session.array(DType.UINT64, new int[0], longBytes(1L << 40)),
                    MlxArray::itemUInt64));
            print("INT8", read(session.array(DType.INT8, new int[0],
                    MemorySegment.ofArray(new byte[] {(byte) -3})), MlxArray::itemInt8));
            print("INT16", read(session.array(DType.INT16, new int[0], shortBytes(-300)),
                    MlxArray::itemInt16));
            print("INT32", read(session.ints(new int[0], new int[] {-7}), MlxArray::itemInt32));
            print("INT64", read(session.longs(new int[0], new long[] {1L << 40}),
                    MlxArray::itemInt64));
            print("FLOAT16", read(session.array(DType.FLOAT16, new int[0], shortBytes(0x3E00)),
                    MlxArray::itemFloat16));
            print("FLOAT32", read(session.floats(new int[0], new float[] {2.5f}),
                    MlxArray::itemFloat32));
            print("FLOAT64", read(session.doubles(new int[0], new double[] {-1.25}),
                    MlxArray::itemFloat64));
            print("BFLOAT16", read(session.array(DType.BFLOAT16, new int[0], shortBytes(0x3FC0)),
                    MlxArray::itemBfloat16));
            print("COMPLEX64", read(session.array(DType.COMPLEX64, new int[0],
                            intBytes(0x3FC00000, 0x40000000)),
                    array -> Arrays.toString(array.itemComplex64())));
        }
    }

    private static void itemReadFailure() {
        System.out.println("-- item accessors reject non-scalar arrays --");
        try (MlxSession session = MlxSession.cpu()) {
            MlxArray array = session.floats(new int[] {2}, new float[] {1, 2});
            try {
                array.itemFloat32();
                System.out.println("  unexpected success");
            } catch (MlxNativeException failure) {
                System.out.println("  " + failure.operation() + " -> " + failure.nativeMessage());
            }
        }
    }

    private static void devices() {
        System.out.println("-- devices (mlx_get_default_device / mlx_device_equal / tostring) --");
        try (MlxDevice defaultDevice = MlxDevice.defaultDevice();
             MlxDevice cpu = MlxDevice.cpu();
             MlxDevice otherCpu = MlxDevice.of(DeviceType.CPU, 0);
             MlxDevice gpu = MlxDevice.gpu()) {
            System.out.println("  default device: " + defaultDevice.describe()
                    + " type=" + defaultDevice.type() + " index=" + defaultDevice.index());
            System.out.println("  cpu:  " + cpu.describe() + " sameAs(other cpu)=" + cpu.sameAs(otherCpu));
            System.out.println("  gpu:  " + gpu.describe() + " sameAs(cpu)=" + gpu.sameAs(cpu));
        }
    }

    private static void streams() {
        System.out.println("-- streams (mlx_stream_equal / get_device / get_index / tostring) --");
        try (MlxStream cpu = MlxStream.cpu();
             MlxStream otherCpu = MlxStream.cpu();
             MlxStream gpu = MlxStream.gpu();
             MlxDevice cpuDevice = cpu.device();
             MlxDevice gpuDevice = gpu.device()) {
            System.out.println("  cpu: " + cpu.describe()
                    + " index=" + cpu.index()
                    + " device=" + cpuDevice.type() + "/" + cpuDevice.index()
                    + " sameAs(other cpu)=" + cpu.sameAs(otherCpu));
            System.out.println("  gpu: " + gpu.describe()
                    + " index=" + gpu.index()
                    + " device=" + gpuDevice.type() + "/" + gpuDevice.index()
                    + " sameAs(cpu)=" + gpu.sameAs(cpu));
        }
    }

    private static void strings() {
        System.out.println("-- strings (mlx_string_new_data / set / data) --");
        try (MlxSession session = MlxSession.cpu()) {
            MlxString source = session.string("héllo");
            MlxString target = session.string("placeholder");
            System.out.println("  source.value()=" + source.value());
            target.copyFrom(source);
            System.out.println("  target after copyFrom=" + target.value());
        }
        try (MlxSession session = MlxSession.cpu()) {
            session.string("a\0b");
            System.out.println("  unexpected success");
        } catch (IllegalArgumentException rejected) {
            System.out.println("  embedded NUL rejected: " + rejected.getMessage());
        }
    }

    private static <T> String read(MlxArray array, Function<MlxArray, T> reader) {
        try (array) {
            return String.valueOf(reader.apply(array));
        }
    }

    private static void print(String dtype, String value) {
        System.out.println("  " + pad(dtype) + " -> " + value);
    }

    private static String pad(String value) {
        return value + " ".repeat(Math.max(0, 10 - value.length()));
    }

    private static MemorySegment shortBytes(int value) {
        return MemorySegment.ofArray(ByteBuffer.allocate(2)
                .order(ByteOrder.nativeOrder()).putShort((short) value).array());
    }

    private static MemorySegment intBytes(int value) {
        return MemorySegment.ofArray(ByteBuffer.allocate(4)
                .order(ByteOrder.nativeOrder()).putInt(value).array());
    }

    private static MemorySegment intBytes(int first, int second) {
        return MemorySegment.ofArray(ByteBuffer.allocate(8)
                .order(ByteOrder.nativeOrder()).putInt(first).putInt(second).array());
    }

    private static MemorySegment longBytes(long value) {
        return MemorySegment.ofArray(ByteBuffer.allocate(8)
                .order(ByteOrder.nativeOrder()).putLong(value).array());
    }
}
