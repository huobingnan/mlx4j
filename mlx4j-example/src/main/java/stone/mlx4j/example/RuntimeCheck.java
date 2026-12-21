package stone.mlx4j.example;

import stone.mlx4j.core.DType;
import stone.mlx4j.core.DeviceType;
import stone.mlx4j.core.Mlx;
import stone.mlx4j.core.MlxArray;
import stone.mlx4j.core.MlxDevice;
import stone.mlx4j.core.MlxSafetensors;
import stone.mlx4j.core.MlxSession;
import stone.mlx4j.core.MlxStream;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.lang.foreign.MemorySegment;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Map;

/**
 * A small executable sanity check for the native runtime and the M1 API.
 *
 * <p>It exits with status zero only when every check passes. It is not a
 * replacement for the JUnit integration suite.</p>
 */
public final class RuntimeCheck {
    private static final float TOLERANCE = 1e-5f;

    private RuntimeCheck() {
    }

    public static void main(String[] args) {
        System.out.println("== mlx4j runtime check ==");
        System.out.println("  Java: " + System.getProperty("java.version")
                + " (" + System.getProperty("java.vendor") + ")");
        System.out.println("  OS: " + System.getProperty("os.name")
                + " " + System.getProperty("os.arch"));
        String nativeDir = System.getProperty("mlx4j.native.dir");
        if (nativeDir == null || nativeDir.isBlank()) {
            nativeDir = System.getenv("MLX4J_NATIVE_DIR");
        }
        System.out.println("  native override: "
                + (nativeDir == null || nativeDir.isBlank()
                        ? "(none; the system library path, then the artifact repository)"
                        : nativeDir));

        try {
            Mlx.initialize();
            System.out.println("  MLX runtime: " + Mlx.runtimeVersion());
            System.out.println("  native directory: " + Mlx.nativeLibraryDirectory());
            System.out.println("  native source: " + Mlx.nativeLibrarySource());
        } catch (RuntimeException exception) {
            System.out.println("  [FAIL] native runtime: " + exception.getMessage());
            exception.printStackTrace(System.out);
            System.exit(1);
            return;
        }

        int failures = 0;
        failures += check("CPU softmax graph", RuntimeCheck::checkCpuGraph);
        failures += check("GPU softmax graph", RuntimeCheck::checkGpuGraph);
        failures += check("device metadata and default streams", RuntimeCheck::checkDevices);
        failures += check("all dtype byte round-trips", RuntimeCheck::checkDtypes);
        failures += check("safetensors file round-trip", RuntimeCheck::checkSafetensorsRoundTrip);
        failures += check("session scope releases its values", RuntimeCheck::checkSessionScope);

        if (failures == 0) {
            System.out.println("All checks passed.");
        } else {
            System.out.println(failures + " check(s) failed.");
            System.exit(1);
        }
    }

    private static int check(String name, Check check) {
        try {
            check.run();
            System.out.println("  [PASS] " + name);
            return 0;
        } catch (RuntimeException | AssertionError exception) {
            System.out.println("  [FAIL] " + name + ": " + exception.getMessage());
            exception.printStackTrace(System.out);
            return 1;
        }
    }

    private static void checkCpuGraph() {
        try (MlxSession session = MlxSession.cpu()) {
            checkSoftmaxGraph(session);
        }
    }

    private static void checkGpuGraph() {
        try (MlxSession session = MlxSession.gpu()) {
            checkSoftmaxGraph(session);
        }
    }

    private static void checkSoftmaxGraph(MlxSession session) {
        MlxArray x = session.floats(new int[] {2, 3}, new float[] {1, 2, 3, 4, 5, 6});
        MlxArray w = session.floats(
                new int[] {3, 2}, new float[] {0.5f, -0.5f, 1, 0.25f, -1, 2});
        MlxArray bias = session.floats(new int[] {2}, new float[] {0.25f, -0.5f});
        MlxArray product = x.matmul(w);
        MlxArray logits = product.add(bias);
        MlxArray probabilities = logits.softmax(-1);
        float[] actual = probabilities.toFloatArray();
        float[] expected = rowSoftmax(rowLogits());
        assertClose(expected, actual);
    }

    private static void checkDevices() {
        try (MlxDevice cpu = MlxDevice.cpu();
             MlxDevice gpu = MlxDevice.gpu();
             MlxStream cpuStream = MlxStream.onDevice(cpu);
             MlxStream gpuStream = MlxStream.onDevice(gpu)) {
            if (cpu.type() != DeviceType.CPU || cpu.index() != 0) {
                throw new AssertionError("unexpected CPU device metadata");
            }
            if (gpu.type() != DeviceType.GPU || gpu.index() != 0) {
                throw new AssertionError("unexpected GPU device metadata");
            }
            cpuStream.synchronize();
            gpuStream.synchronize();
        }
    }

    private static void checkDtypes() {
        try (MlxSession session = MlxSession.cpu()) {
            for (DType dtype : DType.values()) {
                byte[] expected = new byte[2 * dtype.byteSize()];
                for (int index = 0; index < expected.length; index++) {
                    expected[index] = (byte) (index * 37 + 11);
                }
                if (dtype == DType.BOOL) {
                    expected[0] = 0;
                    expected[1] = 1;
                }
                MlxArray array = session.array(
                        dtype, new int[] {2}, MemorySegment.ofArray(expected));
                if (array.dtype() != dtype) {
                    throw new AssertionError("dtype changed: " + dtype);
                }
                if (!Arrays.equals(expected, array.toByteArray())) {
                    throw new AssertionError("byte round-trip failed for " + dtype);
                }
            }
        }
    }

    private static void checkSafetensorsRoundTrip() {
        Path file = null;
        try {
            file = Files.createTempFile("mlx4j-runtime-check-", ".safetensors");
            try (MlxSession session = MlxSession.cpu()) {
                MlxArray left = session.floats(new int[] {2}, new float[] {1, 2});
                MlxArray right = session.floats(new int[] {2}, new float[] {3, 4});
                Map<String, String> metadata = Map.of("probe", "runtime-check");
                session.saveSafetensors(file, Map.of("left", left, "right", right), metadata);
                try (MlxSafetensors archive = session.loadSafetensors(file)) {
                    if (!metadata.equals(archive.metadata())) {
                        throw new AssertionError("metadata mismatch: " + archive.metadata());
                    }
                    assertClose(new float[] {1, 2}, archive.array("left").toFloatArray());
                    assertClose(new float[] {3, 4}, archive.array("right").toFloatArray());
                }
            }
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        } finally {
            if (file != null) {
                try {
                    Files.deleteIfExists(file);
                } catch (IOException ignored) {
                    // Best-effort deletion of the probe file.
                }
            }
        }
    }

    private static void checkSessionScope() {
        MlxSession session = MlxSession.cpu();
        MlxArray array = session.floats(new int[] {2}, new float[] {1, 2});
        session.close();
        if (!array.isClosed()) {
            throw new AssertionError("the session did not release its array");
        }
        try {
            session.floats(new int[] {1}, new float[] {1});
            throw new AssertionError("a closed session still accepted a new array");
        } catch (IllegalStateException expected) {
            // The closed session rejects new work.
        }
    }

    private static float[] rowLogits() {
        return new float[] {-0.25f, 5.5f, 1.25f, 10.75f};
    }

    private static float[] rowSoftmax(float[] logits) {
        float[] result = new float[logits.length];
        for (int row = 0; row < 2; row++) {
            double maximum = Math.max(logits[row * 2], logits[row * 2 + 1]);
            double lower = Math.exp(logits[row * 2] - maximum);
            double upper = Math.exp(logits[row * 2 + 1] - maximum);
            result[row * 2] = (float) (lower / (lower + upper));
            result[row * 2 + 1] = (float) (upper / (lower + upper));
        }
        return result;
    }

    private static void assertClose(float[] expected, float[] actual) {
        if (expected.length != actual.length) {
            throw new AssertionError("length mismatch: " + Arrays.toString(actual));
        }
        for (int index = 0; index < expected.length; index++) {
            if (Math.abs(expected[index] - actual[index]) > TOLERANCE) {
                throw new AssertionError(
                        "expected " + Arrays.toString(expected) + ", got " + Arrays.toString(actual));
            }
        }
    }

    @FunctionalInterface
    private interface Check {
        void run();
    }
}
