package stone.mlx4j.core;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("native")
class MlxVectorNativeTest {
    @Test
    void arrayVectorCollectsValuesAndReturnsIndependentCopies() {
        try (MlxStream stream = MlxStream.cpu();
             MlxArray first = MlxArray.ofFloats(new int[] {1}, new float[] {1});
             MlxArray second = MlxArray.ofFloats(new int[] {1}, new float[] {2})) {
            MlxArrayVector vector = MlxArrayVector.of(first, second);
            assertEquals(2, vector.size());
            MlxArray detached = vector.get(0);
            vector.close();
            vector.close();
            assertTrue(vector.isClosed());
            try (detached) {
                assertArrayEquals(new float[] {1}, detached.toFloatArray(stream));
            }
            assertThrows(IllegalStateException.class, () -> vector.get(0));
        }
    }

    @Test
    void arrayVectorSupportsAppendAndReplace() {
        try (MlxStream stream = MlxStream.cpu();
             MlxArray first = MlxArray.ofFloats(new int[] {1}, new float[] {1});
             MlxArray second = MlxArray.ofFloats(new int[] {1}, new float[] {2});
             MlxArray third = MlxArray.ofFloats(new int[] {1}, new float[] {3});
             MlxArrayVector vector = MlxArrayVector.empty();
             MlxArrayVector replacement = MlxArrayVector.from(List.of(third))) {
            assertEquals(0, vector.size());
            vector.append(first);
            vector.appendAll(List.of(second));
            assertEquals(2, vector.size());
            List<MlxArray> values = vector.toList();
            try {
                assertArrayEquals(new float[] {1}, values.get(0).toFloatArray(stream));
                assertArrayEquals(new float[] {2}, values.get(1).toFloatArray(stream));
            } finally {
                values.forEach(MlxArray::close);
            }
            vector.replaceWith(replacement);
            assertEquals(1, vector.size());
            try (MlxArray only = vector.get(0)) {
                assertArrayEquals(new float[] {3}, only.toFloatArray(stream));
            }
        }
    }

    @Test
    void arrayVectorRejectsOutOfBoundsAccess() {
        try (MlxArrayVector vector = MlxArrayVector.empty()) {
            assertThrows(MlxNativeException.class, () -> vector.get(0));
        }
    }

    @Test
    void arrayVectorSupportsSingleValueAndBulkReplacement() {
        try (MlxStream stream = MlxStream.cpu();
             MlxArray first = MlxArray.ofFloats(new int[] {1}, new float[] {1});
             MlxArray second = MlxArray.ofFloats(new int[] {1}, new float[] {2});
             MlxArray third = MlxArray.ofFloats(new int[] {1}, new float[] {3})) {
            try (MlxArrayVector single = MlxArrayVector.ofValue(first)) {
                assertEquals(1, single.size());
                try (MlxArray value = single.get(0)) {
                    assertArrayEquals(new float[] {1}, value.toFloatArray(stream));
                }
            }

            try (MlxArrayVector vector = MlxArrayVector.of(first, second, third)) {
                assertEquals(3, vector.size());
                vector.replaceWithValue(second);
                assertEquals(1, vector.size());
                try (MlxArray value = vector.get(0)) {
                    assertArrayEquals(new float[] {2}, value.toFloatArray(stream));
                }

                vector.replaceAll(List.of(first, third));
                assertEquals(2, vector.size());
                try (MlxArray value = vector.get(1)) {
                    assertArrayEquals(new float[] {3}, value.toFloatArray(stream));
                }

                vector.replaceAll(List.of());
                assertEquals(0, vector.size());
                assertThrows(MlxNativeException.class, () -> vector.get(0));
            }

            try (MlxArrayVector none = MlxArrayVector.of()) {
                assertEquals(0, none.size());
            }
        }
    }

    @Test
    @SuppressWarnings("try")
    void arrayVectorRejectsUseAfterClose() {
        try (MlxArray array = MlxArray.ofFloats(new int[] {1}, new float[] {1});
             MlxArrayVector other = MlxArrayVector.ofValue(array)) {
            MlxArrayVector vector = MlxArrayVector.ofValue(array);
            vector.close();
            assertThrows(IllegalStateException.class, () -> vector.get(0));
            assertThrows(IllegalStateException.class, vector::size);
            assertThrows(IllegalStateException.class, () -> vector.append(array));
            assertThrows(IllegalStateException.class, () -> vector.appendAll(List.of(array)));
            assertThrows(IllegalStateException.class, () -> vector.replaceAll(List.of(array)));
            assertThrows(IllegalStateException.class, () -> vector.replaceWithValue(array));
            assertThrows(IllegalStateException.class, () -> vector.replaceWith(other));
            assertThrows(IllegalStateException.class, vector::toList);
        }
    }

    @Test
    void nestedArrayVectorRoundTripsInnerVectors() {
        try (MlxStream stream = MlxStream.cpu();
             MlxArray first = MlxArray.ofFloats(new int[] {1}, new float[] {1});
             MlxArray second = MlxArray.ofFloats(new int[] {1}, new float[] {2});
             MlxArrayVector inner = MlxArrayVector.of(first);
             MlxArrayVectorVector outer = MlxArrayVectorVector.empty()) {
            outer.append(inner);
            outer.appendAll(List.of(MlxArrayVector.of(second)));
            assertEquals(2, outer.size());
            try (MlxArrayVector read = outer.get(1);
                 MlxArray value = read.get(0)) {
                assertArrayEquals(new float[] {2}, value.toFloatArray(stream));
            }
            assertThrows(MlxNativeException.class, () -> outer.get(9));
        }
    }

    @Test
    void nestedArrayVectorSupportsSingleValueBulkReplacementAndToList() {
        try (MlxStream stream = MlxStream.cpu();
             MlxArray first = MlxArray.ofFloats(new int[] {1}, new float[] {1});
             MlxArray second = MlxArray.ofFloats(new int[] {1}, new float[] {2});
             MlxArrayVector firstInner = MlxArrayVector.of(first);
             MlxArrayVector secondInner = MlxArrayVector.of(second)) {
            try (MlxArrayVectorVector single = MlxArrayVectorVector.ofValue(firstInner)) {
                assertEquals(1, single.size());
                try (MlxArrayVector read = single.get(0);
                     MlxArray value = read.get(0)) {
                    assertArrayEquals(new float[] {1}, value.toFloatArray(stream));
                }
            }

            try (MlxArrayVectorVector outer = MlxArrayVectorVector.of(firstInner, secondInner)) {
                List<MlxArrayVector> snapshot = outer.toList();
                try {
                    assertEquals(2, snapshot.size());
                    try (MlxArray value = snapshot.get(1).get(0)) {
                        assertArrayEquals(new float[] {2}, value.toFloatArray(stream));
                    }
                } finally {
                    snapshot.forEach(MlxArrayVector::close);
                }

                outer.replaceWithValue(secondInner);
                assertEquals(1, outer.size());

                outer.replaceAll(List.of(firstInner, secondInner));
                assertEquals(2, outer.size());

                outer.replaceAll(List.of());
                assertEquals(0, outer.size());
                assertThrows(MlxNativeException.class, () -> outer.get(0));
            }
        }
    }

    @Test
    @SuppressWarnings("try")
    void intVectorSupportsEveryMutation() {
        try (MlxIntVector vector = MlxIntVector.empty();
             MlxIntVector replacement = MlxIntVector.of(9)) {
            vector.append(1);
            vector.appendAll(new int[] {2, 3});
            assertArrayEquals(new int[] {1, 2, 3}, vector.toIntArray());
            assertEquals(3, vector.get(2));
            vector.replaceWith(replacement);
            assertArrayEquals(new int[] {9}, vector.toIntArray());
            assertThrows(MlxNativeException.class, () -> vector.get(5));
            vector.close();
            assertThrows(IllegalStateException.class, () -> vector.get(0));
        }
    }

    @Test
    void intVectorSupportsSingleValueAndBulkReplacement() {
        try (MlxIntVector single = MlxIntVector.ofValue(7);
             MlxIntVector vector = MlxIntVector.of(1, 2, 3)) {
            assertArrayEquals(new int[] {7}, single.toIntArray());

            vector.replaceWithValue(5);
            assertArrayEquals(new int[] {5}, vector.toIntArray());

            vector.replaceAll(new int[] {4, 5, 6});
            assertArrayEquals(new int[] {4, 5, 6}, vector.toIntArray());

            vector.replaceAll(new int[0]);
            assertEquals(0, vector.size());
            assertThrows(MlxNativeException.class, () -> vector.get(0));
        }
    }

    @Test
    void stringVectorSupportsEveryMutation() {
        try (MlxStringVector vector = MlxStringVector.of("a", "b");
             MlxStringVector replacement = MlxStringVector.from(List.of("z"))) {
            vector.append("c");
            vector.appendAll(List.of("d", "e"));
            assertEquals(List.of("a", "b", "c", "d", "e"), vector.toList());
            vector.replaceWith(replacement);
            assertEquals(List.of("z"), vector.toList());
            assertThrows(MlxNativeException.class, () -> vector.get(4));
        }
    }

    @Test
    void stringVectorSupportsSingleValueAndBulkReplacement() {
        try (MlxStringVector single = MlxStringVector.ofValue("only");
             MlxStringVector vector = MlxStringVector.of("a", "b", "c")) {
            assertEquals(List.of("only"), single.toList());

            vector.replaceWithValue("x");
            assertEquals(List.of("x"), vector.toList());

            vector.replaceAll(List.of("y", "z"));
            assertEquals(List.of("y", "z"), vector.toList());

            vector.replaceAll(List.of());
            assertEquals(0, vector.size());
            assertThrows(MlxNativeException.class, () -> vector.get(0));
        }
    }

    @Test
    void vectorsHoldGpuEvaluatedResults() {
        try (MlxStream stream = MlxStream.gpu();
             MlxArray left = MlxArray.ofFloats(new int[] {2}, new float[] {1, 2});
             MlxArray right = MlxArray.ofFloats(new int[] {2}, new float[] {10, 20});
             MlxArray sum = left.add(right, stream);
             MlxArrayVector vector = MlxArrayVector.of(sum)) {
            sum.eval();
            try (MlxArray value = vector.get(0)) {
                assertArrayEquals(new float[] {11, 22}, value.toFloatArray(stream));
            }
            assertEquals(1, vector.size());
        }
    }
}
