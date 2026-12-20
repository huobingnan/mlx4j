package stone.mlx4j.core;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.InputStream;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.zip.GZIPInputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("native")
class BundledRuntimeLoadTest {
    private static final String BUNDLED_LIBRARY =
            "/stone/mlx4j/core/native/mlx-c-0.4.1/macos-aarch64/libmlxc.dylib";

    @TempDir
    Path tempRoot;

    @TempDir
    Path explicitDirectory;

    @Test
    void extractsAndLinksTheBundledRuntimeWithoutAnOverride() throws Exception {
        ProbeResult result = runProbe(
                "-Djava.io.tmpdir=" + tempRoot.toAbsolutePath(),
                null);

        assertEquals(0, result.exitCode(), result.output());
        assertTrue(result.output().contains("VERSION=0.30.1"), result.output());
        assertTrue(result.output().contains("VALUES=[2.0, 4.0]"), result.output());

        Path extractedDirectory = value(result.output(), "NATIVE_DIR=");
        assertTrue(extractedDirectory.startsWith(tempRoot.toAbsolutePath().normalize()),
                "bundled runtime must be extracted below java.io.tmpdir: " + extractedDirectory);
        assertFalse(Files.exists(extractedDirectory),
                "the extracted runtime directory should be removed at JVM shutdown");
        try (var entries = Files.list(tempRoot)) {
            assertEquals(0, entries.count(), "no temporary extraction should remain");
        }
    }

    @Test
    void explicitNativeDirectoryStillWinsWithoutExtraction() throws Exception {
        materializeExplicitRuntime(explicitDirectory);
        ProbeResult result = runProbe(
                "-Djava.io.tmpdir=" + tempRoot.toAbsolutePath(),
                explicitDirectory);

        assertEquals(0, result.exitCode(), result.output());
        assertEquals(explicitDirectory.toAbsolutePath().normalize(),
                value(result.output(), "NATIVE_DIR="));
        try (var entries = Files.list(tempRoot)) {
            assertEquals(0, entries.count(),
                    "an explicit -Dmlx4j.native.dir must bypass bundled extraction");
        }
    }

    private static void materializeExplicitRuntime(Path target) throws IOException, URISyntaxException {
        Path bundleDirectory = bundledDirectory();
        for (String filename : List.of("libmlxc.dylib", "libmlx.dylib")) {
            Files.copy(bundleDirectory.resolve(filename), target.resolve(filename));
        }
        try (InputStream input = Files.newInputStream(bundleDirectory.resolve("mlx.metallib.gz"));
             GZIPInputStream compressed = new GZIPInputStream(input)) {
            Files.copy(compressed, target.resolve("mlx.metallib"));
        }
    }

    private ProbeResult runProbe(String tempDirectoryArgument, Path explicitNativeDirectory)
            throws IOException, InterruptedException {
        String java = Path.of(System.getProperty("java.home"), "bin", "java").toString();
        ProcessBuilder builder = new ProcessBuilder(
                java,
                "--enable-native-access=ALL-UNNAMED",
                tempDirectoryArgument,
                "-cp", System.getProperty("java.class.path"),
                BundledRuntimeProbe.class.getName());
        if (explicitNativeDirectory != null) {
            builder.command().add(2, "-Dmlx4j.native.dir=" + explicitNativeDirectory);
        }
        builder.environment().remove("MLX4J_NATIVE_DIR");
        builder.redirectErrorStream(true);

        Process process = builder.start();
        boolean finished = process.waitFor(60, TimeUnit.SECONDS);
        if (!finished) {
            process.destroyForcibly();
            throw new AssertionError("bundled runtime probe timed out");
        }
        String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        return new ProbeResult(process.exitValue(), output);
    }

    private static Path bundledDirectory() throws URISyntaxException {
        URL resource = BundledRuntimeLoadTest.class.getResource(BUNDLED_LIBRARY);
        assertNotNull(resource, "bundled resource is missing: " + BUNDLED_LIBRARY);
        return Path.of(resource.toURI()).toAbsolutePath().normalize().getParent();
    }

    private static Path value(String output, String prefix) {
        return output.lines()
                .filter(line -> line.startsWith(prefix))
                .map(line -> Path.of(line.substring(prefix.length())))
                .map(path -> path.toAbsolutePath().normalize())
                .findFirst()
                .orElseThrow(() -> new AssertionError("Missing " + prefix + " in probe output:\n" + output));
    }

    private record ProbeResult(int exitCode, String output) {
    }
}
