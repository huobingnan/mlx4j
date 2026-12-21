package stone.mlx4j.core;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("native")
class MlxIONativeTest {
    @TempDir
    Path tempDir;

    @Test
    void npyRoundTripCopiesShapeDtypeAndValues() throws Exception {
        try (MlxSession session = MlxSession.cpu()) {
            Path file = tempDir.resolve("array.npy");
            MlxArray original = session.floats(new int[] {2, 2}, new float[] {1.25f, -2, 3.5f, 4});
            session.save(file, original);
            assertTrue(Files.size(file) > 0);
            MlxArray loaded = session.load(file);
            assertEquals(DType.FLOAT32, loaded.dtype());
            assertArrayEquals(new int[] {2, 2}, loaded.shape());
            assertArrayEquals(new float[] {1.25f, -2, 3.5f, 4}, loaded.toFloatArray());
        }
    }

    @Test
    void safetensorsRoundTripPreservesArraysAndMetadata() throws Exception {
        try (MlxSession session = MlxSession.cpu()) {
            MlxArray weight = session.floats(new int[] {2, 2}, new float[] {1, 2, 3, 4});
            MlxArray bias = session.floats(new int[] {2}, new float[] {-7, 9});
            Map<String, MlxArray> tensors = new LinkedHashMap<>();
            tensors.put("weight", weight);
            tensors.put("bias", bias);
            Map<String, String> metadata = new LinkedHashMap<>();
            metadata.put("format", "mlx4j-test");
            metadata.put("说明", "权重");

            Path file = tempDir.resolve("权重.safetensors");
            session.saveSafetensors(file, tensors, metadata);
            assertTrue(Files.size(file) > 0);

            MlxSafetensors archive = session.loadSafetensors(file);
            try (archive) {
                assertEquals(Set.of("weight", "bias"), archive.arrays().keySet());
                assertEquals(metadata, archive.metadata());
                assertArrayEquals(new int[] {2, 2}, archive.array("weight").shape());
                assertArrayEquals(new float[] {1, 2, 3, 4}, archive.array("weight").toFloatArray());
                assertArrayEquals(new float[] {-7, 9}, archive.array("bias").toFloatArray());
                assertThrows(IllegalArgumentException.class, () -> archive.array("missing"));
            }
            assertTrue(archive.array("weight").isClosed());
            assertTrue(archive.array("bias").isClosed());
        }
    }

    @Test
    void safetensorsWithoutMetadataLoadsAnEmptyMetadataMap() throws Exception {
        try (MlxSession session = MlxSession.cpu()) {
            MlxArray array = session.floats(new int[] {1}, new float[] {42});
            Path file = tempDir.resolve("single.safetensors");
            session.saveSafetensors(file, Map.of("only", array));
            try (MlxSafetensors archive = session.loadSafetensors(file)) {
                assertTrue(archive.metadata().isEmpty());
                assertArrayEquals(new float[] {42}, archive.array("only").toFloatArray());
            }
        }
    }

    @Test
    void missingFilesProduceMlxExceptionsAndDoNotBreakLaterCalls() throws Exception {
        try (MlxSession session = MlxSession.cpu()) {
            assertThrows(MlxNativeException.class,
                    () -> session.load(tempDir.resolve("missing.npy")));
            assertThrows(MlxNativeException.class,
                    () -> session.loadSafetensors(tempDir.resolve("missing.safetensors")));
            MlxArray array = session.floats(new int[] {1}, new float[] {5});
            try (MlxArray sum = array.add(array)) {
                assertArrayEquals(new float[] {10}, sum.toFloatArray());
            }
        }
    }

    @Test
    void loadedArchiveArraysAreClosedAndMapIsUnmodifiable() throws Exception {
        try (MlxSession session = MlxSession.cpu()) {
            MlxArray array = session.floats(new int[] {1}, new float[] {1});
            Path file = tempDir.resolve("map.safetensors");
            session.saveSafetensors(file, Map.of("value", array));
            MlxSafetensors archive = session.loadSafetensors(file);
            assertFalse(archive.arrays().isEmpty());
            assertThrows(UnsupportedOperationException.class,
                    () -> archive.arrays().put("new", array));
            archive.close();
            archive.close();
            assertTrue(archive.array("value").isClosed());
        }
    }
}
