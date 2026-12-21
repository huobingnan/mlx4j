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
        try (MlxStream stream = MlxStream.cpu()) {
            Path file = tempDir.resolve("array.npy");
            try (MlxArray original = MlxArray.ofFloats(
                    new int[] {2, 2}, new float[] {1.25f, -2, 3.5f, 4})) {
                MlxIO.save(file, original);
            }
            assertTrue(Files.size(file) > 0);
            try (MlxArray loaded = MlxIO.load(file, stream)) {
                assertEquals(DType.FLOAT32, loaded.dtype());
                assertArrayEquals(new int[] {2, 2}, loaded.shape());
                assertArrayEquals(new float[] {1.25f, -2, 3.5f, 4}, loaded.toFloatArray(stream));
            }
        }
    }

    @Test
    void safetensorsRoundTripPreservesArraysAndMetadata() throws Exception {
        try (MlxStream stream = MlxStream.cpu();
             MlxArray weight = MlxArray.ofFloats(
                     new int[] {2, 2}, new float[] {1, 2, 3, 4});
             MlxArray bias = MlxArray.ofFloats(new int[] {2}, new float[] {-7, 9})) {
            Map<String, MlxArray> tensors = new LinkedHashMap<>();
            tensors.put("weight", weight);
            tensors.put("bias", bias);
            Map<String, String> metadata = new LinkedHashMap<>();
            metadata.put("format", "mlx4j-test");
            metadata.put("说明", "权重");

            Path file = tempDir.resolve("权重.safetensors");
            MlxIO.saveSafetensors(file, tensors, metadata);
            assertTrue(Files.size(file) > 0);

            MlxSafetensors archive = MlxIO.loadSafetensors(file, stream);
            try (archive) {
                assertEquals(Set.of("weight", "bias"), archive.arrays().keySet());
                assertEquals(metadata, archive.metadata());
                assertArrayEquals(new int[] {2, 2}, archive.array("weight").shape());
                assertArrayEquals(new float[] {1, 2, 3, 4},
                        archive.array("weight").toFloatArray(stream));
                assertArrayEquals(new float[] {-7, 9},
                        archive.array("bias").toFloatArray(stream));
                assertThrows(IllegalArgumentException.class, () -> archive.array("missing"));
            }
            assertTrue(archive.array("weight").isClosed());
            assertTrue(archive.array("bias").isClosed());
        }
    }

    @Test
    void safetensorsWithoutMetadataLoadsAnEmptyMetadataMap() throws Exception {
        try (MlxStream stream = MlxStream.cpu();
             MlxArray array = MlxArray.ofFloats(new int[] {1}, new float[] {42})) {
            Path file = tempDir.resolve("single.safetensors");
            MlxIO.saveSafetensors(file, Map.of("only", array));
            try (MlxSafetensors archive = MlxIO.loadSafetensors(file, stream)) {
                assertTrue(archive.metadata().isEmpty());
                assertArrayEquals(new float[] {42}, archive.array("only").toFloatArray(stream));
            }
        }
    }

    @Test
    void missingFilesProduceMlxExceptionsAndDoNotBreakLaterCalls() throws Exception {
        try (MlxStream stream = MlxStream.cpu()) {
            assertThrows(MlxNativeException.class,
                    () -> MlxIO.load(tempDir.resolve("missing.npy"), stream));
            assertThrows(MlxNativeException.class,
                    () -> MlxIO.loadSafetensors(tempDir.resolve("missing.safetensors"), stream));
            try (MlxArray array = MlxArray.ofFloats(new int[] {1}, new float[] {5})) {
                try (MlxArray sum = array.add(array, stream)) {
                    assertArrayEquals(new float[] {10}, sum.toFloatArray(stream));
                }
            }
        }
    }

    @Test
    void loadedArchiveArraysAreClosedAndMapIsUnmodifiable() throws Exception {
        try (MlxStream stream = MlxStream.cpu();
             MlxArray array = MlxArray.ofFloats(new int[] {1}, new float[] {1})) {
            Path file = tempDir.resolve("map.safetensors");
            MlxIO.saveSafetensors(file, Map.of("value", array));
            MlxSafetensors archive = MlxIO.loadSafetensors(file, stream);
            assertFalse(archive.arrays().isEmpty());
            assertThrows(UnsupportedOperationException.class,
                    () -> archive.arrays().put("new", array));
            archive.close();
            archive.close();
            assertTrue(archive.array("value").isClosed());
        }
    }
}
