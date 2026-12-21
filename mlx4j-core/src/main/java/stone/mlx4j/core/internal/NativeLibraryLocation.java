package stone.mlx4j.core.internal;

import java.nio.file.Path;

/**
 * A resolved native runtime directory together with the step that found it.
 *
 * @param directory the absolute directory that holds the native runtime
 * @param source    the resolution step that produced the directory
 */
record NativeLibraryLocation(Path directory, NativeLibrarySource source) {
    NativeLibraryLocation {
        directory = directory.toAbsolutePath().normalize();
    }
}
