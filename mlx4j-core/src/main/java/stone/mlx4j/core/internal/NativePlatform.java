package stone.mlx4j.core.internal;

import java.util.List;
import java.util.Locale;

/**
 * The platform facts the native loader needs.
 *
 * <p>The loader keeps the file names and the default search directories in one
 * place so that adding a platform does not touch the resolution chain. The
 * current fixture only supports macOS arm64, but the search itself is written
 * in platform-neutral terms.</p>
 */
final class NativePlatform {
    private NativePlatform() {
    }

    /**
     * Returns the operating system identifier, for example {@code macos}.
     */
    static String osName() {
        String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        if (os.contains("mac") || os.contains("darwin")) {
            return "macos";
        }
        if (os.contains("win")) {
            return "windows";
        }
        if (os.contains("nux") || os.contains("nix") || os.contains("aix")) {
            return "linux";
        }
        return os.isBlank() ? "unknown" : os;
    }

    /**
     * Returns the CPU architecture identifier, for example {@code aarch64}.
     */
    static String archName() {
        String arch = System.getProperty("os.arch", "").toLowerCase(Locale.ROOT);
        return switch (arch) {
            case "aarch64", "arm64" -> "aarch64";
            case "x86_64", "amd64" -> "x86_64";
            default -> arch.isBlank() ? "unknown" : arch;
        };
    }

    /**
     * Returns the artifact catalog identifier, for example {@code macos-aarch64}.
     */
    static String id() {
        return osName() + "-" + archName();
    }

    /**
     * Returns the file name of the C binding that exposes the MLX C API.
     */
    static String bindingLibraryFileName() {
        return switch (osName()) {
            case "macos" -> "libmlxc.dylib";
            case "windows" -> "mlxc.dll";
            default -> "libmlxc.so";
        };
    }

    /**
     * Returns the file name of the MLX runtime the binding links against.
     */
    static String runtimeLibraryFileName() {
        return switch (osName()) {
            case "macos" -> "libmlx.dylib";
            case "windows" -> "mlx.dll";
            default -> "libmlx.so";
        };
    }

    /**
     * Returns the file names a complete runtime directory must contain.
     *
     * <p>The Metal shader library is only part of the runtime on macOS. The
     * binding is linked with an {@code @loader_path} rpath, so the runtime
     * library always has to sit next to the binding library.</p>
     */
    static List<String> requiredFileNames() {
        return switch (osName()) {
            case "macos" -> List.of(
                    bindingLibraryFileName(),
                    runtimeLibraryFileName(),
                    "mlx.metallib");
            default -> List.of(bindingLibraryFileName(), runtimeLibraryFileName());
        };
    }

    /**
     * Returns the directories searched in addition to {@code java.library.path}.
     *
     * <p>These are the conventional install prefixes of the platform, so a
     * runtime installed with a package manager is found without any
     * configuration.</p>
     */
    static List<String> defaultLibraryDirectories() {
        return switch (osName()) {
            case "macos" -> List.of(
                    "/usr/local/lib",
                    "/opt/homebrew/lib",
                    "/opt/local/lib",
                    "/usr/lib");
            case "windows" -> List.of(windowsSystemDirectory());
            default -> List.of(
                    "/usr/local/lib",
                    "/usr/lib64",
                    "/usr/lib",
                    "/lib");
        };
    }

    private static String windowsSystemDirectory() {
        String root = System.getenv("SystemRoot");
        if (root == null || root.isBlank()) {
            root = "C:\\Windows";
        }
        return root + "\\System32";
    }
}
