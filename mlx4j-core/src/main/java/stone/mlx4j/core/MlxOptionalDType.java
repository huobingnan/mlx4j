package stone.mlx4j.core;

import java.util.NoSuchElementException;
import java.util.Objects;

/**
 * A present-or-absent {@link DType} argument for MLX operations.
 *
 * <p>Corresponds to the documented {@code mlx_optional_dtype} C type.</p>
 */
public final class MlxOptionalDType {
    private static final MlxOptionalDType EMPTY = new MlxOptionalDType(false, null);

    private final boolean present;
    private final DType value;

    private MlxOptionalDType(boolean present, DType value) {
        this.present = present;
        this.value = value;
    }

    /**
     * Returns a present optional carrying {@code value}.
     *
     * @param value the argument value passed to MLX
     * @return a present optional
     */
    public static MlxOptionalDType of(DType value) {
        return new MlxOptionalDType(true, Objects.requireNonNull(value, "value"));
    }

    /**
     * Returns the shared absent optional, which tells MLX to use its own
     * default.
     *
     * @return an absent optional
     */
    public static MlxOptionalDType empty() {
        return EMPTY;
    }

    /**
     * Returns whether a value is present.
     *
     * @return {@code true} when this optional carries a value
     */
    public boolean hasValue() {
        return present;
    }

    /**
     * @throws NoSuchElementException if this optional is empty
     */
    public DType value() {
        if (!present) {
            throw new NoSuchElementException("mlx_optional_dtype is empty");
        }
        return value;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof MlxOptionalDType optional
                && optional.present == present
                && (!present || optional.value == value);
    }

    @Override
    public int hashCode() {
        return Objects.hash(present, value);
    }

    @Override
    public String toString() {
        return present ? "MlxOptionalDType[" + value + "]" : "MlxOptionalDType.empty";
    }
}
