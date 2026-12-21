package stone.mlx4j.core.internal;

/**
 * Child-process entry point for the native library resolution tests.
 *
 * <p>It only resolves the runtime directory, it never loads the library, so
 * the probe runs without the native fixture and without a Metal device.</p>
 */
public final class NativeLibraryProbe {
    private NativeLibraryProbe() {
    }

    public static void main(String[] args) {
        try {
            NativeLibraryLocation location = NativeLibraryLoader.resolve();
            System.out.println("DIRECTORY=" + location.directory());
            System.out.println("SOURCE=" + location.source().name());
        } catch (RuntimeException exception) {
            System.out.println("ERROR=" + exception.getMessage());
            System.exit(1);
        }
    }
}
