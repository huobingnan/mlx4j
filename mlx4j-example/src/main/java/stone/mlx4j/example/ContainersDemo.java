package stone.mlx4j.example;

import stone.mlx4j.core.DType;
import stone.mlx4j.core.MlxArray;
import stone.mlx4j.core.MlxArrayVector;
import stone.mlx4j.core.MlxArrayVectorVector;
import stone.mlx4j.core.MlxIntVector;
import stone.mlx4j.core.MlxMemory;
import stone.mlx4j.core.MlxNativeException;
import stone.mlx4j.core.MlxOptionalDType;
import stone.mlx4j.core.MlxOptionalFloat;
import stone.mlx4j.core.MlxOptionalInt;
import stone.mlx4j.core.MlxSession;
import stone.mlx4j.core.MlxStringArrayMap;
import stone.mlx4j.core.MlxStringStringMap;
import stone.mlx4j.core.MlxStringVector;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;

/**
 * Prints a tour of the M1 container layer: the four MLX vector types, the two
 * public map types, the optional argument value types, and the memory
 * statistics and limits.
 *
 * <p>Run it with {@code gradle :mlx4j-example:runContainersDemo}.</p>
 */
public final class ContainersDemo {
    private ContainersDemo() {
    }

    public static void main(String[] args) {
        System.out.println("== mlx4j M1 container demo ==");
        arrayVector();
        nestedArrayVector();
        intVector();
        stringVector();
        maps();
        optionals();
        memory();
    }

    private static void arrayVector() {
        System.out.println("-- vector of arrays (mlx_vector_array_*) --");
        try (MlxSession session = MlxSession.cpu()) {
            MlxArray first = session.floats(new int[] {2}, new float[] {1, 2});
            MlxArray second = session.floats(new int[] {2}, new float[] {10, 20});
            MlxArray third = session.floats(new int[] {2}, new float[] {100, 200});
            MlxArray detached;
            try (MlxArrayVector vector = session.arrayVector()) {
                System.out.println("  empty(): size=" + vector.size());
                vector.append(first);
                vector.appendAll(List.of(second, third));
                System.out.println("  after append + appendAll: size=" + vector.size());

                List<MlxArray> snapshot = vector.toList();
                try {
                    System.out.println("  toList(): " + snapshot.size() + " owning copies");
                } finally {
                    snapshot.forEach(MlxArray::close);
                }

                detached = vector.get(1);
                System.out.println("  get(1) while the vector is open: " + values(detached));

                vector.replaceWithValue(first);
                try (MlxArray replaced = vector.get(0)) {
                    System.out.println("  replaceWithValue(first): size=" + vector.size()
                            + " get(0)=" + values(replaced));
                }
                vector.replaceAll(List.of(second, third));
                System.out.println("  replaceAll([second, third]): size=" + vector.size());
                vector.replaceAll(List.of());
                System.out.println("  replaceAll([]) clears: size=" + vector.size());
                try {
                    vector.get(0);
                } catch (MlxNativeException failure) {
                    System.out.println("  out of bounds -> " + failure.operation()
                            + ": " + failure.nativeMessage());
                }
            }
            try (detached) {
                System.out.println("  element outlives its vector: " + values(detached));
            }

            try (MlxArrayVector single = session.arrayVectorOfValue(second);
                 MlxArray element = single.get(0)) {
                System.out.println("  ofValue(second): size=" + single.size()
                        + " get(0)=" + values(element));
            }
        }
    }

    private static void nestedArrayVector() {
        System.out.println("-- vector of vector of arrays (mlx_vector_vector_array_*) --");
        try (MlxSession session = MlxSession.cpu()) {
            MlxArray left = session.floats(new int[] {2}, new float[] {1, 2});
            MlxArray right = session.floats(new int[] {2}, new float[] {3, 4});
            MlxArrayVector firstInner = session.arrayVector(left);
            MlxArrayVector secondInner = session.arrayVector(right);
            try (MlxArrayVectorVector outer = session.arrayVectorVector(firstInner, secondInner)) {
                System.out.println("  of(inner, inner): size=" + outer.size());
                try (MlxArrayVector inner = outer.get(1);
                     MlxArray value = inner.get(0)) {
                    System.out.println("  get(1).get(0): " + values(value));
                }

                List<MlxArrayVector> snapshot = outer.toList();
                try {
                    System.out.println("  toList(): " + snapshot.size() + " owning inner vectors");
                } finally {
                    snapshot.forEach(MlxArrayVector::close);
                }

                outer.replaceWithValue(firstInner);
                System.out.println("  replaceWithValue(firstInner): size=" + outer.size());
                outer.replaceAll(List.of(firstInner, secondInner));
                System.out.println("  replaceAll([...]): size=" + outer.size());
                outer.replaceAll(List.of());
                System.out.println("  replaceAll([]) clears: size=" + outer.size());
            }
        }
    }

    private static void intVector() {
        System.out.println("-- vector of ints (mlx_vector_int_*) --");
        try (MlxSession session = MlxSession.cpu()) {
            MlxIntVector vector = session.intVector();
            MlxIntVector replacement = session.intVector(9);
            vector.append(1);
            vector.appendAll(new int[] {2, 3});
            System.out.println("  after append + appendAll: " + vector + " get(2)=" + vector.get(2));
            vector.replaceWith(replacement);
            System.out.println("  replaceWith(of(9)): " + vector);
            vector.replaceAll(new int[] {4, 5, 6});
            System.out.println("  replaceAll([4,5,6]): " + vector);
            vector.replaceWithValue(7);
            System.out.println("  replaceWithValue(7): " + vector);
            vector.replaceAll(new int[0]);
            System.out.println("  replaceAll([]) clears: size=" + vector.size());
        }
        try (MlxSession session = MlxSession.cpu()) {
            MlxIntVector single = session.intVectorOfValue(42);
            System.out.println("  ofValue(42): " + single);
        }
    }

    private static void stringVector() {
        System.out.println("-- vector of strings (mlx_vector_string_*) --");
        try (MlxSession session = MlxSession.cpu()) {
            MlxStringVector vector = session.stringVector("a", "b");
            MlxStringVector replacement = session.stringVector(List.of("z"));
            vector.append("c");
            vector.appendAll(List.of("d", "e"));
            System.out.println("  after append + appendAll: " + vector.toList()
                    + " get(0)=" + vector.get(0));
            vector.replaceWith(replacement);
            System.out.println("  replaceWith(from([z])): " + vector.toList());
            vector.replaceAll(List.of("y", "z"));
            System.out.println("  replaceAll([y,z]): " + vector.toList());
            vector.replaceWithValue("x");
            System.out.println("  replaceWithValue(x): " + vector.toList());
            vector.replaceAll(List.of());
            System.out.println("  replaceAll([]) clears: size=" + vector.size());
        }
        try (MlxSession session = MlxSession.cpu()) {
            MlxStringVector single = session.stringVectorOfValue("only");
            System.out.println("  ofValue(only): " + single.toList());
        }
    }

    private static void maps() {
        System.out.println("-- maps (mlx_map_string_to_array_* / mlx_map_string_to_string_*) --");
        try (MlxSession session = MlxSession.cpu()) {
            MlxStringArrayMap arrays = session.stringArrayMap();
            MlxStringArrayMap arrayCopy = session.stringArrayMap();
            MlxStringStringMap metadata = session.stringStringMap();
            MlxStringStringMap metadataCopy = session.stringStringMap();
            MlxArray weight = session.floats(new int[] {2}, new float[] {0.5f, -0.5f});
            arrays.put("weight", weight);
            weight.close();
            System.out.println("  put(weight) then close the source array: find(weight) present="
                    + arrays.find("weight").isPresent()
                    + ", find(missing) present=" + arrays.find("missing").isPresent());
            try (MlxArray found = arrays.find("weight").orElseThrow()) {
                System.out.println("  find(weight): " + values(found));
            }

            Map<String, MlxArray> entries = arrays.entries();
            try {
                System.out.println("  entries(): keys=" + entries.keySet()
                        + " (" + entries.size() + " owning copies)");
            } finally {
                entries.values().forEach(MlxArray::close);
            }

            arrayCopy.copyFrom(arrays);
            try (MlxArray copied = arrayCopy.find("weight").orElseThrow()) {
                System.out.println("  copyFrom(arrays) -> find(weight): " + values(copied));
            }

            metadata.put("format", "mlx");
            metadata.put("revision", "1");
            System.out.println("  string map: " + metadata.entries()
                    + " find(format)=" + metadata.find("format").orElse("<absent>")
                    + " find(none)=" + metadata.find("none").orElse("<absent>"));
            metadataCopy.put("placeholder", "x");
            metadataCopy.copyFrom(metadata);
            System.out.println("  after copyFrom: " + metadataCopy.entries());
        }
    }

    private static void optionals() {
        System.out.println("-- optional argument types (mlx_optional_int/float/dtype) --");
        MlxOptionalInt axis = MlxOptionalInt.of(-1);
        MlxOptionalInt absentAxis = MlxOptionalInt.empty();
        System.out.println("  " + axis + " hasValue=" + axis.hasValue() + " value=" + axis.value());
        System.out.println("  " + absentAxis + " hasValue=" + absentAxis.hasValue()
                + " equals(empty)=" + absentAxis.equals(MlxOptionalInt.empty()));
        try {
            absentAxis.value();
        } catch (NoSuchElementException expected) {
            System.out.println("  reading an absent optional -> " + expected.getMessage());
        }
        System.out.println("  " + MlxOptionalFloat.of(0.5f));
        System.out.println("  " + MlxOptionalDType.of(DType.BFLOAT16)
                + " / " + MlxOptionalDType.empty());
        System.out.println("  (passing these to MLX by value is verified with the first M2.1 op)");
    }

    private static void memory() {
        System.out.println("-- memory statistics and limits (mlx_get_*_memory / mlx_set_*_limit) --");
        System.out.println("  active=" + MlxMemory.activeMemory()
                + " cache=" + MlxMemory.cacheMemory()
                + " peak=" + MlxMemory.peakMemory()
                + " limit=" + MlxMemory.memoryLimit());

        MlxMemory.resetPeakMemory();
        System.out.println("  after resetPeakMemory(): peak=" + MlxMemory.peakMemory());
        try (MlxSession session = MlxSession.cpu()) {
            MlxArray array = session.floats(new int[] {4096}, new float[4096]);
            MlxArray doubled = array.add(array);
            doubled.eval();
            System.out.println("  after evaluating a 4096-element graph: active="
                    + MlxMemory.activeMemory() + " peak=" + MlxMemory.peakMemory());
        }

        long cacheBefore = MlxMemory.cacheMemory();
        MlxMemory.clearCache();
        System.out.println("  clearCache(): cache " + cacheBefore + " -> " + MlxMemory.cacheMemory());

        long memoryLimit = MlxMemory.memoryLimit();
        long previousMemoryLimit = MlxMemory.setMemoryLimit(memoryLimit / 2);
        try {
            System.out.println("  setMemoryLimit(limit/2): previous=" + previousMemoryLimit
                    + " current=" + MlxMemory.memoryLimit());
        } finally {
            MlxMemory.setMemoryLimit(memoryLimit);
        }
        System.out.println("  restored memory limit: " + MlxMemory.memoryLimit());

        long previousCacheLimit = MlxMemory.setCacheLimit(0);
        try {
            System.out.println("  setCacheLimit(0): previous=" + previousCacheLimit);
        } finally {
            MlxMemory.setCacheLimit(previousCacheLimit);
        }

        long previousWiredLimit = MlxMemory.setWiredLimit(0);
        try {
            System.out.println("  setWiredLimit(0): previous=" + previousWiredLimit);
        } finally {
            MlxMemory.setWiredLimit(previousWiredLimit);
        }
        System.out.println("  all limits restored to their previous values");

        try {
            MlxMemory.setCacheLimit(-1);
        } catch (IllegalArgumentException rejected) {
            System.out.println("  negative limit rejected: " + rejected.getMessage());
        }
    }

    private static String values(MlxArray array) {
        return Arrays.toString(array.toFloatArray());
    }
}
