package stone.mlx4j.core;

import java.util.NoSuchElementException;
import java.util.Objects;

/**
 * A present-or-absent {@code float} argument for MLX operations.
 *
 * <p>Corresponds to the documented {@code mlx_optional_float} C type.</p>
 */
public final class MlxOptionalFloat {
    private static final MlxOptionalFloat EMPTY = new MlxOptionalFloat(false, 0f);

    private final boolean present;
    private final float value;

    private MlxOptionalFloat(boolean present, float value) {
        this.present = present;
        this.value = value;
    }

    /**
     * Returns a present optional carrying {@code value}.
     *
     * @param value the argument value passed to MLX
     * @return a present optional
     */
    public static MlxOptionalFloat of(float value) {
        return new MlxOptionalFloat(true, value);
    }

    /**
     * Returns the shared absent optional, which tells MLX to use its own
     * default.
     *
     * @return an absent optional
     */
    public static MlxOptionalFloat empty() {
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
    public float value() {
        if (!present) {
            throw new NoSuchElementException("mlx_optional_float is empty");
        }
        return value;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof MlxOptionalFloat optional
                && optional.present == present
                && (!present || Float.compare(optional.value, value) == 0);
    }

    @Override
    public int hashCode() {
        return Objects.hash(present, value);
    }

    @Override
    public String toString() {
        return present ? "MlxOptionalFloat[" + value + "]" : "MlxOptionalFloat.empty";
    }
}
