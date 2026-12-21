package stone.mlx4j.core.internal;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests the order of the native library resolution chain.
 *
 * <p>The chain is observed from a child JVM because the environment variable
 * cannot be changed inside a running JVM, and because the system library path
 * is only meaningful when it is set the way the JVM would set it.</p>
 */
class NativeLibraryLoaderTest {
    @TempDir
    Path tempRoot;

    @Test
    void theSystemLibraryPathWinsOverTheExplicitProperty() throws Exception {
        Path systemDirectory = fakeRuntime("system");
        Path propertyDirectory = fakeRuntime("property");

        ProbeResult result = runProbe(
                Map.of("java.library.path", systemDirectory.toString(),
                        "mlx4j.native.dir", propertyDirectory.toString()),
                Map.of());

        assertEquals(0, result.exitCode(), result.output());
        assertEquals(systemDirectory.toAbsolutePath().normalize(),
                Path.of(result.value("DIRECTORY=")));
        assertEquals("SYSTEM_PATH", result.value("SOURCE="));
    }

    @Test
    void theSystemLibraryPathAlsoAcceptsAnInstallPrefix() throws Exception {
        Path prefix = Files.createDirectories(tempRoot.resolve("prefix"));
        Path library = Files.createDirectories(prefix.resolve("lib"));
        fakeRuntime(library);

        ProbeResult result = runProbe(
                Map.of("java.library.path", prefix.toString()),
                Map.of());

        assertEquals(0, result.exitCode(), result.output());
        assertEquals(library.toAbsolutePath().normalize(),
                Path.of(result.value("DIRECTORY=")));
        assertEquals("SYSTEM_PATH", result.value("SOURCE="));
    }

    @Test
    void theSystemPropertyIsUsedWhenTheSystemLibraryPathHasNoRuntime() throws Exception {
        Path emptyDirectory = Files.createDirectories(tempRoot.resolve("empty"));
        Path propertyDirectory = fakeRuntime("property");

        ProbeResult result = runProbe(
                Map.of("java.library.path", emptyDirectory.toString(),
                        "mlx4j.native.dir", propertyDirectory.toString()),
                Map.of());

        assertEquals(0, result.exitCode(), result.output());
        assertEquals(propertyDirectory.toAbsolutePath().normalize(),
                Path.of(result.value("DIRECTORY=")));
        assertEquals("SYSTEM_PROPERTY", result.value("SOURCE="));
    }

    @Test
    void theEnvironmentVariableIsUsedWhenNeitherThePathNorThePropertyHasARuntime()
            throws Exception {
        Path emptyDirectory = Files.createDirectories(tempRoot.resolve("empty"));
        Path environmentDirectory = fakeRuntime("environment");

        ProbeResult result = runProbe(
                Map.of("java.library.path", emptyDirectory.toString()),
                Map.of("MLX4J_NATIVE_DIR", environmentDirectory.toString()));

        assertEquals(0, result.exitCode(), result.output());
        assertEquals(environmentDirectory.toAbsolutePath().normalize(),
                Path.of(result.value("DIRECTORY=")));
        assertEquals("ENVIRONMENT", result.value("SOURCE="));
    }

    @Test
    void theSystemPropertyWinsOverTheEnvironmentVariable() throws Exception {
        Path emptyDirectory = Files.createDirectories(tempRoot.resolve("empty"));
        Path propertyDirectory = fakeRuntime("property");
        Path environmentDirectory = fakeRuntime("environment");

        ProbeResult result = runProbe(
                Map.of("java.library.path", emptyDirectory.toString(),
                        "mlx4j.native.dir", propertyDirectory.toString()),
                Map.of("MLX4J_NATIVE_DIR", environmentDirectory.toString()));

        assertEquals(0, result.exitCode(), result.output());
        assertEquals(propertyDirectory.toAbsolutePath().normalize(),
                Path.of(result.value("DIRECTORY=")));
        assertEquals("SYSTEM_PROPERTY", result.value("SOURCE="));
    }

    @Test
    void anInvalidExplicitDirectoryFailsInsteadOfFallingBack() throws Exception {
        Path emptyDirectory = Files.createDirectories(tempRoot.resolve("empty"));

        ProbeResult result = runProbe(
                Map.of("java.library.path", emptyDirectory.toString(),
                        "mlx4j.native.dir", tempRoot.resolve("missing").toString()),
                Map.of());

        assertEquals(1, result.exitCode(), result.output());
        assertTrue(result.output().contains("Invalid system property mlx4j.native.dir"),
                result.output());
    }

    @Test
    void withoutAnyRuntimeTheFailureListsEveryStepThatWasTried() throws Exception {
        Path emptyDirectory = Files.createDirectories(tempRoot.resolve("empty"));

        ProbeResult result = runProbe(
                Map.of("java.library.path", emptyDirectory.toString()),
                Map.of());

        assertEquals(1, result.exitCode(), result.output());
        String output = result.output();
        assertTrue(output.contains("Could not find the MLX native runtime"), output);
        assertTrue(output.contains("the system library path"), output);
        assertTrue(output.contains("the system property mlx4j.native.dir"), output);
        assertTrue(output.contains("the environment variable MLX4J_NATIVE_DIR"), output);
        assertTrue(output.contains("the artifact repository"), output);
    }

    /**
     * Creates a directory that holds the file names of a complete runtime.
     *
     * <p>The files are empty: the probe only resolves the directory, it never
     * loads the library.</p>
     */
    private Path fakeRuntime(String name) throws IOException {
        return fakeRuntime(Files.createDirectories(tempRoot.resolve(name)));
    }

    private Path fakeRuntime(Path directory) throws IOException {
        for (String fileName : NativePlatform.requiredFileNames()) {
            Files.write(directory.resolve(fileName), new byte[0]);
        }
        return directory;
    }

    private ProbeResult runProbe(Map<String, String> systemProperties, Map<String, String> environment)
            throws IOException, InterruptedException {
        String java = Path.of(System.getProperty("java.home"), "bin", "java").toString();
        List<String> command = new ArrayList<>();
        command.add(java);
        command.add("--enable-native-access=ALL-UNNAMED");
        systemProperties.forEach((key, value) -> command.add("-D" + key + "=" + value));
        command.add("-cp");
        command.add(System.getProperty("java.class.path"));
        command.add(NativeLibraryProbe.class.getName());

        ProcessBuilder builder = new ProcessBuilder(command);
        builder.environment().remove("MLX4J_NATIVE_DIR");
        builder.environment().remove("MLX4J_NATIVE_REPO");
        builder.environment().putAll(environment);
        builder.redirectErrorStream(true);

        Process process = builder.start();
        boolean finished = process.waitFor(60, TimeUnit.SECONDS);
        if (!finished) {
            process.destroyForcibly();
            throw new AssertionError("the native library probe timed out");
        }
        String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        return new ProbeResult(process.exitValue(), output);
    }

    private record ProbeResult(int exitCode, String output) {
        String value(String prefix) {
            for (String line : output.lines().toList()) {
                if (line.startsWith(prefix)) {
                    return line.substring(prefix.length());
                }
            }
            throw new AssertionError("Missing " + prefix + " in probe output:\n" + output);
        }
    }
}
