package stone.mlx4j.core;

import java.util.Arrays;

/**
 * Child-process entry point for the bundled-native-resource tests.
 */
public final class BundledRuntimeProbe {
    private BundledRuntimeProbe() {
    }

    public static void main(String[] args) {
        try (MlxStream stream = MlxStream.cpu();
             MlxArray array = MlxArray.ofFloats(new int[] {2}, new float[] {1, 2});
             MlxArray doubled = array.add(array, stream)) {
            System.out.println("VERSION=" + Mlx.runtimeVersion());
            System.out.println("NATIVE_DIR=" + Mlx.nativeLibraryDirectory().toAbsolutePath());
            System.out.println("VALUES=" + Arrays.toString(doubled.toFloatArray(stream)));
        } catch (Throwable throwable) {
            throwable.printStackTrace(System.out);
            System.exit(1);
        }
    }
}
