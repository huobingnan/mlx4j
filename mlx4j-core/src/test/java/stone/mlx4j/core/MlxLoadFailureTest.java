package stone.mlx4j.core;

import org.junit.jupiter.api.Test;

import java.io.File;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MlxLoadFailureTest {
    @Test
    void missingNativeDirectoryFailsWithAnActionableMessageInAFreshJvm() throws Exception {
        String java = Path.of(System.getProperty("java.home"), "bin", "java").toString();
        String classpath = classLocation(Mlx.class) + File.pathSeparator + classLocation(LoaderProbe.class);
        Process process = new ProcessBuilder(
                java,
                "--enable-native-access=ALL-UNNAMED",
                "-Dmlx4j.native.dir=" + Path.of("/definitely-not-a-mlx-install"),
                "-cp", classpath,
                LoaderProbe.class.getName())
                .redirectErrorStream(true)
                .start();
        String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        int exitCode = process.waitFor();
        assertEquals(0, exitCode, output);
        assertTrue(output.contains("Invalid system property mlx4j.native.dir"),
                "Expected the loader's actionable error message, got: " + output);
    }

    private static String classLocation(Class<?> type) {
        try {
            return Path.of(type.getProtectionDomain().getCodeSource().getLocation().toURI()).toString();
        } catch (URISyntaxException exception) {
            throw new IllegalStateException("Cannot determine class location for " + type, exception);
        }
    }
}
