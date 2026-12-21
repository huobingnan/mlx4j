package stone.mlx4j.core;

import java.util.NoSuchElementException;
import java.util.Objects;

/**
 * A present-or-absent {@code int} argument for MLX operations.
 *
 * <p>Corresponds to the documented {@code mlx_optional_int} C type. An absent
 * optional means "MLX uses its own default"; it never carries a value.</p>
 */
public final class MlxOptionalInt {
    private static final MlxOptionalInt EMPTY = new MlxOptionalInt(false, 0);

    private final boolean present;
    private final int value;

    private MlxOptionalInt(boolean present, int value) {
        this.present = present;
        this.value = value;
    }

    /**
     * Returns a present optional carrying {@code value}.
     *
     * @param value the argument value passed to MLX
     * @return a present optional
     */
    public static MlxOptionalInt of(int value) {
        return new MlxOptionalInt(true, value);
    }

    /**
     * Returns the shared absent optional, which tells MLX to use its own
     * default.
     *
     * @return an absent optional
     */
    public static MlxOptionalInt empty() {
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
    public int value() {
        if (!present) {
            throw new NoSuchElementException("mlx_optional_int is empty");
        }
        return value;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof MlxOptionalInt optional
                && optional.present == present
                && (!present || optional.value == value);
    }

    @Override
    public int hashCode() {
        return Objects.hash(present, value);
    }

    @Override
    public String toString() {
        return present ? "MlxOptionalInt[" + value + "]" : "MlxOptionalInt.empty";
    }
}
