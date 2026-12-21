package stone.mlx4j.core;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("native")
class MlxMapNativeTest {
    @Test
    void stringArrayMapStoresCopiesAndFindsValues() {
        try (MlxStream stream = MlxStream.cpu();
             MlxStringArrayMap map = MlxStringArrayMap.empty()) {
            MlxArray source = MlxArray.ofFloats(new int[] {1}, new float[] {3});
            map.put("k", source);
            source.close();

            assertTrue(map.find("k").isPresent());
            assertFalse(map.find("missing").isPresent());
            try (MlxArray found = map.find("k").orElseThrow()) {
                assertArrayEquals(new float[] {3}, found.toFloatArray(stream));
            }

            map.put("k", MlxArray.ofFloats(new int[] {1}, new float[] {4}));
            try (MlxArray replaced = map.find("k").orElseThrow()) {
                assertArrayEquals(new float[] {4}, replaced.toFloatArray(stream));
            }
        }
    }

    @Test
    @SuppressWarnings("try")
    void stringArrayMapEntriesAreOwningCopiesAndCopyFromReplaces() {
        try (MlxStream stream = MlxStream.cpu();
             MlxArray value = MlxArray.ofFloats(new int[] {1}, new float[] {5});
             MlxStringArrayMap source = MlxStringArrayMap.empty();
             MlxStringArrayMap target = MlxStringArrayMap.empty()) {
            source.put("only", value);
            Map<String, MlxArray> snapshot = source.entries();
            assertEquals(java.util.Set.of("only"), snapshot.keySet());
            target.copyFrom(source);
            try (MlxArray fromTarget = target.find("only").orElseThrow()) {
                assertArrayEquals(new float[] {5}, fromTarget.toFloatArray(stream));
            }
            source.close();
            try (MlxArray copied = snapshot.get("only")) {
                assertArrayEquals(new float[] {5}, copied.toFloatArray(stream));
            }
            assertThrows(IllegalStateException.class, () -> target.copyFrom(source));
        }
    }

    @Test
    @SuppressWarnings("try")
    void stringStringMapStoresAndFindsValues() {
        try (MlxStringStringMap map = MlxStringStringMap.empty();
             MlxStringStringMap replacement = MlxStringStringMap.empty()) {
            map.put("a", "1");
            map.put("b", "2");
            assertEquals("1", map.find("a").orElseThrow());
            assertTrue(map.find("z").isEmpty());
            assertEquals(Map.of("a", "1", "b", "2"), map.entries());

            replacement.put("c", "3");
            map.copyFrom(replacement);
            assertEquals(Map.of("c", "3"), map.entries());
            assertTrue(map.find("a").isEmpty());

            map.close();
            assertThrows(IllegalStateException.class, () -> map.find("c"));
        }
    }
}
