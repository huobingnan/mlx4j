package stone.mlx4j.core;

import java.util.Objects;

/**
 * The two keys that {@code mlx_random_split} produces from one key.
 *
 * <p>Splitting a key is how MLX derives an independent stream for one draw
 * while the original stream continues for the next one. A sampler therefore
 * keeps the returned pair and uses one half per step.</p>
 *
 * <p>Both keys belong to the session that created them and are released
 * with it.</p>
 */
public final class MlxRandomKeys {
    private final MlxArray first;
    private final MlxArray second;

    MlxRandomKeys(MlxArray first, MlxArray second) {
        this.first = Objects.requireNonNull(first, "first");
        this.second = Objects.requireNonNull(second, "second");
    }

    /**
     * Returns the key that continues the original stream.
     *
     * @return the first key
     */
    public MlxArray first() {
        return first;
    }

    /**
     * Returns the key that starts an independent stream.
     *
     * @return the second key
     */
    public MlxArray second() {
        return second;
    }

    @Override
    public String toString() {
        return "MlxRandomKeys[" + first + ", " + second + "]";
    }
}
