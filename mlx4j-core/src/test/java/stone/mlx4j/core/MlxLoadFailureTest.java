package stone.mlx4j.core;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MlxLoadFailureTest {
    @TempDir
    Path tempRoot;

    @Test
    void missingNativeDirectoryFailsWithAnActionableMessageInAFreshJvm() throws Exception {
        String output = runProbe(
                "-Dmlx4j.native.dir=" + Path.of("/definitely-not-a-mlx-install"),
                null);

        assertTrue(output.contains("Invalid system property mlx4j.native.dir"),
                "Expected the loader's actionable error message, got: " + output);
    }

    @Test
    void aMissingEnvironmentDirectoryFailsWithAnActionableMessageInAFreshJvm() throws Exception {
        String output = runProbe(null, Path.of("/definitely-not-a-mlx-install").toString());

        assertTrue(output.contains("Invalid environment variable MLX4J_NATIVE_DIR"),
                "Expected the loader's actionable error message, got: " + output);
    }

    /**
     * Runs the loader in a fresh JVM and returns everything it printed.
     *
     * <p>The system library path is emptied so that the test does not depend
     * on what the machine happens to have installed.</p>
     */
    private String runProbe(String property, String environment) throws Exception {
        String java = Path.of(System.getProperty("java.home"), "bin", "java").toString();
        String classpath = classLocation(Mlx.class) + File.pathSeparator + classLocation(LoaderProbe.class);
        List<String> command = new ArrayList<>();
        command.add(java);
        command.add("--enable-native-access=ALL-UNNAMED");
        command.add("-Djava.library.path=" + Files.createDirectories(tempRoot.resolve("empty")));
        if (property != null) {
            command.add(property);
        }
        command.add("-cp");
        command.add(classpath);
        command.add(LoaderProbe.class.getName());

        ProcessBuilder builder = new ProcessBuilder(command);
        builder.environment().remove("MLX4J_NATIVE_DIR");
        builder.environment().remove("MLX4J_NATIVE_REPO");
        if (environment != null) {
            builder.environment().put("MLX4J_NATIVE_DIR", environment);
        }
        builder.redirectErrorStream(true);

        Process process = builder.start();
        boolean finished = process.waitFor(60, TimeUnit.SECONDS);
        if (!finished) {
            process.destroyForcibly();
            throw new AssertionError("the loader probe timed out");
        }
        String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        assertEquals(0, process.exitValue(), output);
        return output;
    }

    private static String classLocation(Class<?> type) {
        try {
            return Path.of(type.getProtectionDomain().getCodeSource().getLocation().toURI()).toString();
        } catch (URISyntaxException exception) {
            throw new IllegalStateException("Cannot determine class location for " + type, exception);
        }
    }
}
