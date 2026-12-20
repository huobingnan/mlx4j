package stone.mlx4j.core.internal;

import java.lang.foreign.MemoryLayout;
import java.lang.foreign.StructLayout;
import java.lang.foreign.ValueLayout;

/**
 * Memory layouts that are part of the public mlx-c ABI.
 *
 * <p>Every MLX C object is a public struct containing one {@code void* ctx}.
 * Access to private C++ implementation structs is neither needed nor used.</p>
 */
public final class FfmLayouts {
    public static final StructLayout HANDLE =
            MemoryLayout.structLayout(ValueLayout.ADDRESS.withName("ctx")).withName("mlx_handle");

    private FfmLayouts() {
    }
}
