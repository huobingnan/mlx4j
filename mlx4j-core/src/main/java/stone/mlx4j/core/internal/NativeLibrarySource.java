package stone.mlx4j.core.internal;

/**
 * The step of the resolution chain that produced a native runtime.
 *
 * <p>The order of the constants is the order in which the loader consults
 * them.</p>
 */
enum NativeLibrarySource {
    /** The system library path: {@code java.library.path} and the platform defaults. */
    SYSTEM_PATH("system library path"),

    /** The {@code mlx4j.native.dir} system property. */
    SYSTEM_PROPERTY("system property mlx4j.native.dir"),

    /** The {@code MLX4J_NATIVE_DIR} environment variable. */
    ENVIRONMENT("environment variable MLX4J_NATIVE_DIR"),

    /** An artifact downloaded from the configured repository. */
    DOWNLOAD("downloaded artifact");

    private final String description;

    NativeLibrarySource(String description) {
        this.description = description;
    }

    /**
     * Returns a human readable description of the configuration source.
     */
    String description() {
        return description;
    }
}
