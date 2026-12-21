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
        try (MlxSession session = MlxSession.cpu()) {
            MlxStringArrayMap map = session.stringArrayMap();
            MlxArray source = session.floats(new int[] {1}, new float[] {3});
            map.put("k", source);
            source.close();

            assertTrue(map.find("k").isPresent());
            assertFalse(map.find("missing").isPresent());
            try (MlxArray found = map.find("k").orElseThrow()) {
                assertArrayEquals(new float[] {3}, found.toFloatArray());
            }

            map.put("k", session.floats(new int[] {1}, new float[] {4}));
            try (MlxArray replaced = map.find("k").orElseThrow()) {
                assertArrayEquals(new float[] {4}, replaced.toFloatArray());
            }
        }
    }

    @Test
    @SuppressWarnings("try")
    void stringArrayMapEntriesAreOwningCopiesAndCopyFromReplaces() {
        try (MlxSession session = MlxSession.cpu()) {
            MlxArray value = session.floats(new int[] {1}, new float[] {5});
            MlxStringArrayMap source = session.stringArrayMap();
            MlxStringArrayMap target = session.stringArrayMap();
            source.put("only", value);
            Map<String, MlxArray> snapshot = source.entries();
            assertEquals(java.util.Set.of("only"), snapshot.keySet());
            target.copyFrom(source);
            try (MlxArray fromTarget = target.find("only").orElseThrow()) {
                assertArrayEquals(new float[] {5}, fromTarget.toFloatArray());
            }
            source.close();
            try (MlxArray copied = snapshot.get("only")) {
                assertArrayEquals(new float[] {5}, copied.toFloatArray());
            }
            assertThrows(IllegalStateException.class, () -> target.copyFrom(source));
        }
    }

    @Test
    @SuppressWarnings("try")
    void stringStringMapStoresAndFindsValues() {
        try (MlxSession session = MlxSession.cpu()) {
            MlxStringStringMap map = session.stringStringMap();
            MlxStringStringMap replacement = session.stringStringMap();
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
