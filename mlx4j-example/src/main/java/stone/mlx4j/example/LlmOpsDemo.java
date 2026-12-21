package stone.mlx4j.example;

import stone.mlx4j.core.DType;
import stone.mlx4j.core.MlxArray;
import stone.mlx4j.core.MlxArrayVector;
import stone.mlx4j.core.MlxRandomKeys;
import stone.mlx4j.core.MlxSession;

import java.util.Arrays;
import java.util.Locale;

/**
 * Prints a tour of the M2-LLM operation subset.
 *
 * <p>These are the operations an LLM inference path spends its time in: the
 * element-wise arithmetic, the reductions a sampler needs, the lookup into an
 * embedding table, the fused kernels for normalization, rotary position
 * embeddings and attention, and the 4 bit matrix product.</p>
 */
public final class LlmOpsDemo {
    private LlmOpsDemo() {
    }

    public static void main(String[] args) {
        System.out.println("== mlx4j LLM operation demo ==");
        try (MlxSession session = MlxSession.cpu()) {
            MlxArray x = session.floats(new int[] {4}, new float[] {0.5f, 1.5f, -2f, 3f});
            MlxArray y = session.floats(new int[] {4}, new float[] {2f, 2f, 2f, 2f});

            System.out.println();
            System.out.println("-- element-wise --");
            System.out.println("x                = " + format(x.toFloatArray()));
            System.out.println("sigmoid(x)       = " + format(x.sigmoid().toFloatArray()));
            System.out.println("exp(x)           = " + format(x.exp().toFloatArray()));
            System.out.println("rsqrt(x)         = " + format(x.rsqrt().toFloatArray()));
            System.out.println("x - y            = " + format(x.subtract(y).toFloatArray()));
            System.out.println("x / y            = " + format(x.divide(y).toFloatArray()));
            System.out.println("maximum(x, y)    = " + format(x.maximum(y).toFloatArray()));
            System.out.println("x ** 2           = " + format(x.power(y).toFloatArray()));

            System.out.println();
            System.out.println("-- reductions --");
            MlxArray logits = session.floats(new int[] {4}, new float[] {0.1f, 2.5f, -1f, 0.3f});
            System.out.println("logits           = " + format(logits.toFloatArray()));
            System.out.println("logsumexp(0)     = " + format(logits.logsumexp(0, false).toFloatArray()));
            // The index of a reduction is unsigned, so it is read as an int32.
            System.out.println("argmax(0)        = "
                    + format(logits.argmax(0, false).astype(DType.INT32).toIntArray()));

            System.out.println();
            System.out.println("-- shape --");
            MlxArray table = session.floats(new int[] {4, 2}, new float[] {1, 2, 3, 4, 5, 6, 7, 8});
            MlxArray ids = session.ints(new int[] {2, 1}, new int[] {3, 0});
            System.out.println("embedding table  = " + format(table.toFloatArray()));
            // The indices of take_along_axis must match the array in every
            // dimension but the one it takes along, so the row indices are
            // broadcast over the columns of the table.
            MlxArray rowIndices = ids.broadcastTo(2, 2);
            System.out.println("take_along_axis  = "
                    + format(table.takeAlongAxis(rowIndices, 0).toFloatArray()));
            System.out.println("broadcast_to     = " + format(x.broadcastTo(2, 4).toFloatArray()));
            System.out.println("repeat(2, axis=0)= " + format(x.repeat(2, 0).toFloatArray()));
            System.out.println("astype(float16)  = " + x.astype(DType.FLOAT16).dtype());
            MlxArrayVector parts = session.arrayVector(
                    session.floats(new int[] {2}, new float[] {1, 2}),
                    session.floats(new int[] {2}, new float[] {3, 4}));
            System.out.println("concatenate(0)   = "
                    + format(session.concatenate(parts, 0).toFloatArray()));

            System.out.println();
            System.out.println("-- fused kernels --");
            MlxArray hidden = session.floats(new int[] {1, 1, 4}, new float[] {1, 2, 3, 4});
            MlxArray normWeight = session.floats(new int[] {4}, new float[] {1, 1, 1, 1});
            System.out.println("rms_norm         = "
                    + format(hidden.rmsNorm(normWeight, 1e-6f).toFloatArray()));
            // The rotary kernel reads the last two dimensions as
            // (sequence, head dimension) and rotates the first `dims`
            // dimensions of every head.
            MlxArray heads = session.floats(new int[] {1, 1, 2, 4}, new float[] {
                    1, 0, 0, 0,
                    0, 1, 0, 0});
            System.out.println("rope(dims=4)     = " + format(heads.rope(4, false, 10000f, 1.0f, 0).toFloatArray()));
            MlxArray queries = session.floats(new int[] {1, 1, 2, 2}, new float[] {1, 0, 0, 1});
            MlxArray keys = session.floats(new int[] {1, 1, 2, 2}, new float[] {1, 0, 0, 1});
            MlxArray values = session.floats(new int[] {1, 1, 2, 2}, new float[] {1, 1, 2, 2});
            System.out.println("sdpa(causal)     = " + format(
                    queries.scaledDotProductAttention(keys, values, 1.0f, "causal", null).toFloatArray()));

            System.out.println();
            System.out.println("-- 4 bit weights --");
            // MLX packs 4 bit weights in groups of 32, 64 or 128 values.
            float[] weightData = new float[4 * 32];
            for (int index = 0; index < weightData.length; index++) {
                weightData[index] = (index % 17) * 0.1f - 0.8f;
            }
            MlxArray weight = session.floats(new int[] {4, 32}, weightData);
            MlxArrayVector quantized = session.quantize(weight, 32, 4, "affine");
            MlxArray packed = quantized.get(0);
            MlxArray scales = quantized.get(1);
            MlxArray biases = quantized.get(2);
            System.out.println("packed weights   = " + packed.shape()[0] + "x" + packed.shape()[1]
                    + " " + packed.dtype());
            System.out.println("scales           = " + format(scales.toFloatArray()));
            MlxArray restored = packed.dequantize(scales, biases, 32, 4, "affine", DType.FLOAT32);
            System.out.println("dequantized[0..7]= " + format(java.util.Arrays.copyOf(restored.toFloatArray(), 8)));

            System.out.println();
            System.out.println("-- random --");
            MlxArray key = session.randomKey(42);
            MlxRandomKeys keys2 = session.randomSplit(key);
            System.out.println("key shape        = " + Arrays.toString(key.shape()));
            System.out.println("split shapes     = " + Arrays.toString(keys2.first().shape())
                    + " and " + Arrays.toString(keys2.second().shape()));
            MlxArray sampled = logits.randomCategorical(0, keys2.second());
            System.out.println("sampled indices  = "
                    + format(sampled.astype(DType.INT32).toIntArray()));
        }
    }

    private static String format(float[] values) {
        StringBuilder result = new StringBuilder("[");
        for (int index = 0; index < values.length; index++) {
            if (index > 0) {
                result.append(", ");
            }
            result.append(String.format(Locale.ROOT, "%.5f", values[index]));
        }
        return result.append(']').toString();
    }

    private static String format(int[] values) {
        StringBuilder result = new StringBuilder("[");
        for (int index = 0; index < values.length; index++) {
            if (index > 0) {
                result.append(", ");
            }
            result.append(values[index]);
        }
        return result.append(']').toString();
    }
}
