package stone.mlx4j.core.internal;

import stone.mlx4j.core.MlxLoadException;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

/**
 * The pinned catalog of published native artifacts.
 *
 * <p>The catalog is a tiny properties resource inside the jar. It names the
 * archive that holds the native runtime for each platform and pins its
 * SHA-256 digest, so a download can always be verified. It carries no native
 * code: the runtime itself is never shipped inside the jar.</p>
 *
 * <p>The resource layout is:</p>
 *
 * <pre>{@code
 * artifact.<contract>-<platform>.file   = mlx4j-native-<contract>-<platform>.zip
 * artifact.<contract>-<platform>.sha256 = <hex digest of the archive>
 * artifact.<contract>-<platform>.url    = <optional absolute URL>
 * }</pre>
 */
final class NativeArtifactCatalog {
    /** The pinned mlx-c contract version this binding speaks. */
    static final String CONTRACT_VERSION = "0.4.1";

    private static final String RESOURCE = "/META-INF/mlx4j/native-artifacts.properties";

    private final Properties entries;

    private NativeArtifactCatalog(Properties entries) {
        this.entries = entries;
    }

    /**
     * Loads the catalog from the classpath.
     *
     * <p>A missing catalog is not an error here: it only means that no
     * artifact has been published yet, which the download step reports with an
     * actionable message.</p>
     */
    static NativeArtifactCatalog load() {
        try (InputStream input = NativeArtifactCatalog.class.getResourceAsStream(RESOURCE)) {
            if (input == null) {
                return new NativeArtifactCatalog(new Properties());
            }
            Properties properties = new Properties();
            properties.load(input);
            return new NativeArtifactCatalog(properties);
        } catch (IOException exception) {
            throw new MlxLoadException("Could not read the native artifact catalog " + RESOURCE, exception);
        }
    }

    /**
     * Returns the artifact published for an identifier.
     *
     * @param artifactId the artifact identifier, for example {@code 0.4.1-macos-aarch64}
     * @return the entry, or {@code null} when the catalog has none
     */
    NativeArtifactEntry find(String artifactId) {
        String fileName = trimToNull(entries.getProperty("artifact." + artifactId + ".file"));
        if (fileName == null) {
            return null;
        }
        return new NativeArtifactEntry(
                artifactId,
                fileName,
                trimToNull(entries.getProperty("artifact." + artifactId + ".sha256")),
                trimToNull(entries.getProperty("artifact." + artifactId + ".url")));
    }

    private static String trimToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
