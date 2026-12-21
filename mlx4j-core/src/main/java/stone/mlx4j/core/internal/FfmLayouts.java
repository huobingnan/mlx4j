package stone.mlx4j.core.internal;

import java.lang.foreign.MemoryLayout;
import java.lang.foreign.StructLayout;
import java.lang.foreign.ValueLayout;

/**
 * Memory layouts that are part of the public mlx-c ABI.
 *
 * <p>Most MLX C objects are public structs containing one {@code void* ctx};
 * map iterators contain two pointer fields. Access to private C++
 * implementation structs is neither needed nor used.</p>
 */
public final class FfmLayouts {
    public static final StructLayout HANDLE =
            MemoryLayout.structLayout(ValueLayout.ADDRESS.withName("ctx")).withName("mlx_handle");
    public static final StructLayout MAP_ITERATOR = MemoryLayout.structLayout(
                    ValueLayout.ADDRESS.withName("ctx"),
                    ValueLayout.ADDRESS.withName("map_ctx"))
            .withName("mlx_map_iterator");

    private FfmLayouts() {
    }
}
