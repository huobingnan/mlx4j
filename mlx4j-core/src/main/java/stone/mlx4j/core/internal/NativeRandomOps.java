package stone.mlx4j.core.internal;

import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.lang.invoke.MethodHandle;

/**
 * The random number entry points of the M2-LLM subset.
 *
 * <p>Only the three entries a sampler needs are bound: a seedable key, the
 * split of a key into two independent keys, and the categorical sampler. The
 * key is a small array of unsigned integers that MLX advances as the
 * generator runs, which is what makes sampling reproducible.</p>
 */
public final class NativeRandomOps {
    private NativeRandomOps() {
    }

    /**
     * Creates a key from a 64 bit seed with {@code mlx_random_key}.
     */
    public static NativeHandle key(long seed) {
        NativeSymbols symbols = NativeRuntime.symbols();
        return NativeArrayOps.outCall("mlx_random_key", NativeArrayOps::release, out -> {
            NativeErrors.clear();
            int status = (int) NativeSymbols.invoke(symbols.RANDOM_KEY, out, seed);
            NativeErrors.checkStatus("mlx_random_key", status);
        });
    }

    /**
     * Splits a key into two independent keys with {@code mlx_random_split}.
     */
    public static NativeHandle[] split(NativeHandle key, NativeHandle stream) {
        NativeSymbols symbols = NativeRuntime.symbols();
        Arena firstArena = Arena.ofShared();
        Arena secondArena = Arena.ofShared();
        MemorySegment first = firstArena.allocate(FfmLayouts.HANDLE);
        MemorySegment second = secondArena.allocate(FfmLayouts.HANDLE);
        try {
            key.use(keyCell -> stream.use(streamCell -> {
                NativeErrors.clear();
                int status = (int) NativeSymbols.invoke(
                        symbols.RANDOM_SPLIT, first, second, keyCell, streamCell);
                NativeErrors.checkStatus("mlx_random_split", status);
                return null;
            }));
            return new NativeHandle[] {
                    new NativeHandle(firstArena, first, NativeArrayOps::release),
                    new NativeHandle(secondArena, second, NativeArrayOps::release)};
        } catch (RuntimeException | Error failure) {
            NativeArrayOps.release(first);
            NativeArrayOps.release(second);
            firstArena.close();
            secondArena.close();
            throw failure;
        }
    }

    /**
     * Samples indices from categorical distributions with
     * {@code mlx_random_categorical}. The key may be null, in which case MLX
     * uses a global generator.
     */
    public static NativeHandle categorical(
            NativeHandle logits, int axis, NativeHandle key, NativeHandle stream) {
        NativeSymbols symbols = NativeRuntime.symbols();
        try (Arena temporary = Arena.ofConfined()) {
            MemorySegment keyCell = NativeFastOps.nullableHandle(temporary, key);
            return NativeArrayOps.outCall("mlx_random_categorical", NativeArrayOps::release, out ->
                    logits.use(logitsCell -> stream.use(streamCell -> {
                        NativeErrors.clear();
                        int status = (int) NativeSymbols.invoke(
                                symbols.RANDOM_CATEGORICAL, out, logitsCell, axis, keyCell, streamCell);
                        NativeErrors.checkStatus("mlx_random_categorical", status);
                        return null;
                    })));
        }
    }
}
