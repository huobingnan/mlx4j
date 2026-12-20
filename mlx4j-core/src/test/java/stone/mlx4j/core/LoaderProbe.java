package stone.mlx4j.core;

/**
 * Child-process entry point for the loader failure test.
 */
public final class LoaderProbe {
    private LoaderProbe() {
    }

    public static void main(String[] args) {
        try {
            Mlx.initialize();
            throw new AssertionError("initialization unexpectedly succeeded");
        } catch (MlxLoadException exception) {
            System.out.println(exception.getMessage());
        }
    }
}
