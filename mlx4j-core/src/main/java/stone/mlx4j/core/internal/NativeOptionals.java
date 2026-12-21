package stone.mlx4j.core.internal;

import stone.mlx4j.core.MlxOptionalDType;
import stone.mlx4j.core.MlxOptionalFloat;
import stone.mlx4j.core.MlxOptionalInt;

import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;

/**
 * Converts the documented MLX optional scalar types to and from their by-value
 * C struct representation.
 */
public final class NativeOptionals {
    private static final long VALUE_OFFSET = 0;
    private static final long HAS_VALUE_OFFSET = 4;

    private NativeOptionals() {
    }

    public static MemorySegment encode(Arena arena, MlxOptionalInt optional) {
        MemorySegment segment = arena.allocate(FfmLayouts.OPTIONAL_INT);
        if (optional.hasValue()) {
            segment.set(ValueLayout.JAVA_INT, VALUE_OFFSET, optional.value());
            segment.set(ValueLayout.JAVA_BOOLEAN, HAS_VALUE_OFFSET, true);
        }
        return segment;
    }

    public static MemorySegment encode(Arena arena, MlxOptionalFloat optional) {
        MemorySegment segment = arena.allocate(FfmLayouts.OPTIONAL_FLOAT);
        if (optional.hasValue()) {
            segment.set(ValueLayout.JAVA_FLOAT, VALUE_OFFSET, optional.value());
            segment.set(ValueLayout.JAVA_BOOLEAN, HAS_VALUE_OFFSET, true);
        }
        return segment;
    }

    public static MemorySegment encode(Arena arena, MlxOptionalDType optional) {
        MemorySegment segment = arena.allocate(FfmLayouts.OPTIONAL_DTYPE);
        if (optional.hasValue()) {
            segment.set(ValueLayout.JAVA_INT, VALUE_OFFSET, DTypeCode.of(optional.value()));
            segment.set(ValueLayout.JAVA_BOOLEAN, HAS_VALUE_OFFSET, true);
        }
        return segment;
    }

    public static MlxOptionalInt decodeInt(MemorySegment segment) {
        return segment.get(ValueLayout.JAVA_BOOLEAN, HAS_VALUE_OFFSET)
                ? MlxOptionalInt.of(segment.get(ValueLayout.JAVA_INT, VALUE_OFFSET))
                : MlxOptionalInt.empty();
    }

    public static MlxOptionalFloat decodeFloat(MemorySegment segment) {
        return segment.get(ValueLayout.JAVA_BOOLEAN, HAS_VALUE_OFFSET)
                ? MlxOptionalFloat.of(segment.get(ValueLayout.JAVA_FLOAT, VALUE_OFFSET))
                : MlxOptionalFloat.empty();
    }

    public static MlxOptionalDType decodeDType(MemorySegment segment) {
        return segment.get(ValueLayout.JAVA_BOOLEAN, HAS_VALUE_OFFSET)
                ? MlxOptionalDType.of(DTypeCode.fromC(segment.get(ValueLayout.JAVA_INT, VALUE_OFFSET)))
                : MlxOptionalDType.empty();
    }
}
