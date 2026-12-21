package stone.mlx4j.core.internal;

import stone.mlx4j.core.DType;

import java.util.Objects;

/**
 * Pure Java validation of array shapes and data sizes.
 *
 * <p>These checks run before any native call, so a caller gets a precise
 * Java exception instead of an MLX diagnostic. Keeping them free of native
 * code also makes them testable without the native runtime.</p>
 */
public final class NativeShapes {
    private NativeShapes() {
    }

    /**
     * Returns the number of elements a shape describes.
     *
     * @param shape the dimensions
     * @return the element count
     * @throws IllegalArgumentException if a dimension is negative or the count
     *                                  overflows a Java long
     */
    public static long elementCount(int[] shape) {
        Objects.requireNonNull(shape, "shape");
        long count = 1;
        for (int dimension : shape) {
            if (dimension < 0) {
                throw new IllegalArgumentException("shape dimensions must be non-negative: " + dimension);
            }
            try {
                count = Math.multiplyExact(count, (long) dimension);
            } catch (ArithmeticException exception) {
                throw new IllegalArgumentException("array element count overflows a Java long", exception);
            }
        }
        return count;
    }

    /**
     * Returns the number of bytes a shape and element type require.
     *
     * @param shape the dimensions
     * @param dtype the element type
     * @return the byte count
     * @throws IllegalArgumentException if a dimension is negative or the byte
     *                                  count overflows a Java long
     */
    public static long byteCount(int[] shape, DType dtype) {
        Objects.requireNonNull(dtype, "dtype");
        long elements = elementCount(shape);
        try {
            return Math.multiplyExact(elements, (long) dtype.byteSize());
        } catch (ArithmeticException exception) {
            throw new IllegalArgumentException("array byte size overflows a Java long", exception);
        }
    }

    /**
     * Rejects a data buffer whose size does not match the shape and type.
     *
     * @param shape the dimensions
     * @param dtype the element type
     * @param actualBytes the size of the supplied data
     * @throws IllegalArgumentException if the sizes do not match
     */
    public static void requireDataSize(int[] shape, DType dtype, long actualBytes) {
        long expected = byteCount(shape, dtype);
        if (actualBytes != expected) {
            throw new IllegalArgumentException(
                    "data has " + actualBytes + " bytes, but shape and dtype require " + expected);
        }
    }
}
