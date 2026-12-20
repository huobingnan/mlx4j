package stone.mlx4j.core;

/**
 * Element types supported by MLX C 0.4.1.
 *
 * <p>The values correspond to {@code mlx_dtype} in the C API. The enum's
 * declaration order is not part of this class's contract. The numeric values
 * and caller-visible semantics are defined by the <a
 * href="https://ml-explore.github.io/mlx-c/build/html/array.html#_CPPv49mlx_dtype">mlx_dtype
 * documentation</a>; the public header is used to check the numeric layout.</p>
 */
public enum DType {
    /** Boolean values. */
    BOOL(1),
    /** Unsigned 8-bit integers. */
    UINT8(1),
    /** Unsigned 16-bit integers. */
    UINT16(2),
    /** Unsigned 32-bit integers. */
    UINT32(4),
    /** Unsigned 64-bit integers. */
    UINT64(8),
    /** Signed 8-bit integers. */
    INT8(1),
    /** Signed 16-bit integers. */
    INT16(2),
    /** Signed 32-bit integers. */
    INT32(4),
    /** Signed 64-bit integers. */
    INT64(8),
    /** IEEE 754 binary16 values. */
    FLOAT16(2),
    /** IEEE 754 binary32 values. */
    FLOAT32(4),
    /** IEEE 754 binary64 values. */
    FLOAT64(8),
    /** Brain floating-point 16-bit values. */
    BFLOAT16(2),
    /** Interleaved single-precision complex values. */
    COMPLEX64(8);

    private final int byteSize;

    DType(int byteSize) {
        this.byteSize = byteSize;
    }

    /**
     * Returns the size of one value in bytes, matching
     * {@code mlx_dtype_size(dtype)} in the documented array API.
     *
     * @return the size in bytes
     */
    public int byteSize() {
        return byteSize;
    }
}
