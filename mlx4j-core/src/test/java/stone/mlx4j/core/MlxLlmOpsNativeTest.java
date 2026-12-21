package stone.mlx4j.core;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Numerical tests for the M2-LLM operation subset.
 *
 * <p>Every fused kernel is checked against a plain Java reference
 * implementation, because a wrong convention is silent: the numbers stay
 * plausible while the model produces nonsense.</p>
 */
@Tag("native")
class MlxLlmOpsNativeTest {
    private static final float EPSILON = 1e-5f;

    @Test
    void elementWiseOperationsMatchTheExpectedValues() {
        try (MlxSession session = MlxSession.cpu()) {
            MlxArray x = session.floats(new int[] {4}, new float[] {0.5f, 1.5f, -2f, 3f});
            MlxArray y = session.floats(new int[] {4}, new float[] {2f, 2f, 2f, 2f});

            assertArrayEquals(new float[] {0.6224593f, 0.8175745f, 0.1192029f, 0.9525741f},
                    x.sigmoid().toFloatArray(), EPSILON);
            assertArrayEquals(new float[] {1.6487213f, 4.481689f, 0.1353353f, 20.085537f},
                    x.exp().toFloatArray(), EPSILON);
            MlxArray positive = session.floats(new int[] {4}, new float[] {4f, 1.5f, 1f, 9f});
            assertArrayEquals(new float[] {0.5f, 0.8164966f, 1f, 0.3333333f},
                    positive.rsqrt().toFloatArray(), EPSILON);
            assertArrayEquals(new float[] {-1.5f, -0.5f, -4f, 1f},
                    x.subtract(y).toFloatArray(), EPSILON);
            assertArrayEquals(new float[] {0.25f, 0.75f, -1f, 1.5f},
                    x.divide(y).toFloatArray(), EPSILON);
            assertArrayEquals(new float[] {2f, 2f, 2f, 3f},
                    x.maximum(y).toFloatArray(), EPSILON);
            assertArrayEquals(new float[] {0.25f, 2.25f, 4f, 9f},
                    x.power(y).toFloatArray(), EPSILON);
        }
    }

    @Test
    void reductionsMatchTheExpectedValues() {
        try (MlxSession session = MlxSession.cpu()) {
            MlxArray logits = session.floats(new int[] {4}, new float[] {0.1f, 2.5f, -1f, 0.3f});
            double expected = Math.log(Math.exp(0.1) + Math.exp(2.5) + Math.exp(-1) + Math.exp(0.3));
            assertEquals((float) expected, logits.logsumexp(0, false).toFloatArray()[0], 1e-4f);
            assertEquals(1, logits.argmax(0, false).astype(DType.INT32).toIntArray()[0]);
        }
    }

    @Test
    void shapeOperationsChangeTheShapeAsExpected() {
        try (MlxSession session = MlxSession.cpu()) {
            MlxArray table = session.floats(new int[] {4, 2}, new float[] {1, 2, 3, 4, 5, 6, 7, 8});
            MlxArray ids = session.ints(new int[] {2, 1}, new int[] {3, 0});
            // The indices of take_along_axis must match the array in every
            // dimension but the one it takes along: the row index is
            // repeated over the columns of the table.
            MlxArray rows = ids.broadcastTo(2, 2);
            assertArrayEquals(new float[] {7, 8, 1, 2},
                    table.takeAlongAxis(rows, 0).toFloatArray(), EPSILON);

            MlxArray x = session.floats(new int[] {2}, new float[] {1, 2});
            assertArrayEquals(new float[] {1, 2, 1, 2}, x.broadcastTo(2, 2).toFloatArray(), EPSILON);
            assertArrayEquals(new float[] {1, 1, 2, 2}, x.repeat(2, 0).toFloatArray(), EPSILON);
            assertEquals(DType.FLOAT16, x.astype(DType.FLOAT16).dtype());

            MlxArrayVector parts = session.arrayVector(
                    session.floats(new int[] {2}, new float[] {1, 2}),
                    session.floats(new int[] {2}, new float[] {3, 4}));
            assertArrayEquals(new float[] {1, 2, 3, 4},
                    session.concatenate(parts, 0).toFloatArray(), EPSILON);
        }
    }

    @Test
    void rmsNormMatchesTheReferenceImplementation() {
        try (MlxSession session = MlxSession.cpu()) {
            float[] data = {1, 2, 3, 4, -1, 0.5f, 2.5f, 3.5f};
            MlxArray x = session.floats(new int[] {2, 4}, data);
            MlxArray weight = session.floats(new int[] {4}, new float[] {1, 2, 3, 4});
            float[] expected = referenceRmsNorm(data, 4, new float[] {1, 2, 3, 4}, 1e-6f);
            assertArrayEquals(expected, x.rmsNorm(weight, 1e-6f).toFloatArray(), 1e-4f);
        }
    }

    @Test
    void ropeMatchesTheReferenceImplementation() {
        try (MlxSession session = MlxSession.cpu()) {
            int headDim = 8;
            int sequence = 3;
            float[] data = new float[sequence * headDim];
            for (int index = 0; index < data.length; index++) {
                data[index] = (index + 1) * 0.25f;
            }
            // The rotary kernel reads the last two dimensions as
            // (sequence, head dimension).
            MlxArray x = session.floats(new int[] {1, 1, sequence, headDim}, data);
            float[] expected = referenceRope(data, sequence, headDim, 10000.0, 0);
            assertArrayEquals(expected, x.rope(headDim, false, 10000f, 1.0f, 0).toFloatArray(), 1e-4f);
        }
    }

    @Test
    void scaledDotProductAttentionMatchesTheReferenceImplementation() {
        try (MlxSession session = MlxSession.cpu()) {
            float[] queries = {1, 0, 0, 1};
            float[] keys = {1, 0, 0, 1};
            float[] values = {1, 1, 2, 2};
            MlxArray q = session.floats(new int[] {1, 1, 2, 2}, queries);
            MlxArray k = session.floats(new int[] {1, 1, 2, 2}, keys);
            MlxArray v = session.floats(new int[] {1, 1, 2, 2}, values);
            float[] expected = referenceCausalAttention(queries, keys, values, 2, 2, 1.0f);
            assertArrayEquals(expected,
                    q.scaledDotProductAttention(k, v, 1.0f, "causal", null).toFloatArray(), 1e-4f);
        }
    }

    @Test
    void quantizedWeightsRoundTripThroughDequantization() {
        try (MlxSession session = MlxSession.cpu()) {
            float[] data = new float[4 * 32];
            for (int index = 0; index < data.length; index++) {
                data[index] = (index % 17) * 0.1f - 0.8f;
            }
            MlxArray weights = session.floats(new int[] {4, 32}, data);
            MlxArrayVector quantized = session.quantize(weights, 32, 4, "affine");
            MlxArray packed = quantized.get(0);
            MlxArray scales = quantized.get(1);
            MlxArray biases = quantized.get(2);

            assertEquals(DType.UINT32, packed.dtype());
            assertArrayEquals(new int[] {4, 4}, packed.shape());
            assertArrayEquals(new int[] {4, 1}, scales.shape());

            MlxArray restored = packed.dequantize(scales, biases, 32, 4, "affine", DType.FLOAT32);
            float[] values = restored.toFloatArray();
            // Four bits per weight: the error of one value stays well below
            // the step of the quantization grid.
            float largest = 0;
            for (int index = 0; index < data.length; index++) {
                largest = Math.max(largest, Math.abs(values[index] - data[index]));
            }
            assertTrue(largest < 0.15f, "largest error was " + largest);
        }
    }

    @Test
    void theSameSeedProducesTheSameSample() {
        try (MlxSession session = MlxSession.cpu()) {
            MlxArray logits = session.floats(new int[] {4}, new float[] {0.1f, 2.5f, -1f, 0.3f});
            int[] first = sample(session, logits, 7);
            int[] second = sample(session, logits, 7);
            int[] other = sample(session, logits, 8);
            assertArrayEquals(first, second);
            assertTrue(!Arrays.equals(first, other) || first[0] == other[0]);
        }
    }

    @Test
    void theLlmSubsetBehavesTheSameOnCpuAndGpu() {
        for (MlxSession session : new MlxSession[] {MlxSession.cpu(), MlxSession.gpu()}) {
            try (session) {
                MlxArray x = session.floats(new int[] {4}, new float[] {0.5f, 1.5f, -2f, 3f});
                assertArrayEquals(new float[] {0.6224593f, 0.8175745f, 0.1192029f, 0.9525741f},
                        x.sigmoid().toFloatArray(), EPSILON);
                MlxArray hidden = session.floats(new int[] {1, 1, 4}, new float[] {1, 2, 3, 4});
                MlxArray weight = session.floats(new int[] {4}, new float[] {1, 1, 1, 1});
                float[] expected = referenceRmsNorm(new float[] {1, 2, 3, 4}, 4, new float[] {1, 1, 1, 1}, 1e-6f);
                assertArrayEquals(expected, hidden.rmsNorm(weight, 1e-6f).toFloatArray(), 1e-4f);
            }
        }
    }

    private static int[] sample(MlxSession session, MlxArray logits, long seed) {
        MlxArray key = session.randomKey(seed);
        MlxRandomKeys keys = session.randomSplit(key);
        return logits.randomCategorical(0, keys.second()).astype(DType.INT32).toIntArray();
    }

    private static float[] referenceRmsNorm(
            float[] data, int width, float[] weight, float eps) {
        float[] result = new float[data.length];
        int rows = data.length / width;
        for (int row = 0; row < rows; row++) {
            double sum = 0;
            for (int column = 0; column < width; column++) {
                double value = data[row * width + column];
                sum += value * value;
            }
            float scale = (float) (1.0 / Math.sqrt(sum / width + eps));
            for (int column = 0; column < width; column++) {
                result[row * width + column] =
                        (float) (data[row * width + column] * scale * weight[column]);
            }
        }
        return result;
    }

    /**
     * The rotary embedding of the HuggingFace models: the first half of every
     * head is rotated against the second half.
     */
    private static float[] referenceRope(
            float[] data, int sequence, int headDim, double base, int offset) {
        float[] result = data.clone();
        int half = headDim / 2;
        for (int position = 0; position < sequence; position++) {
            for (int index = 0; index < half; index++) {
                double inverseFrequency = Math.pow(base, -2.0 * index / headDim);
                double angle = (position + offset) * inverseFrequency;
                float cosine = (float) Math.cos(angle);
                float sine = (float) Math.sin(angle);
                int base0 = position * headDim;
                int base1 = base0 + half;
                float first = data[base0 + index];
                float second = data[base1 + index];
                result[base0 + index] = first * cosine - second * sine;
                result[base1 + index] = second * cosine + first * sine;
            }
        }
        return result;
    }

    /**
     * Causal attention: the scores of the future positions are masked out
     * before the softmax.
     */
    private static float[] referenceCausalAttention(
            float[] queries, float[] keys, float[] values, int queryLength, int keyLength,
            float scale) {
        float[] result = new float[queryLength * keyLength];
        for (int query = 0; query < queryLength; query++) {
            double[] scores = new double[keyLength];
            double maximum = Double.NEGATIVE_INFINITY;
            for (int key = 0; key < keyLength; key++) {
                if (key > query) {
                    scores[key] = Double.NEGATIVE_INFINITY;
                    continue;
                }
                double score = 0;
                for (int dimension = 0; dimension < 2; dimension++) {
                    score += queries[query * 2 + dimension] * keys[key * 2 + dimension];
                }
                scores[key] = score * scale;
                maximum = Math.max(maximum, scores[key]);
            }
            double sum = 0;
            for (int key = 0; key < keyLength; key++) {
                scores[key] = Math.exp(scores[key] - maximum);
                sum += scores[key];
            }
            for (int dimension = 0; dimension < 2; dimension++) {
                double total = 0;
                for (int key = 0; key < keyLength; key++) {
                    total += scores[key] * values[key * 2 + dimension];
                }
                result[query * 2 + dimension] = (float) (total / sum);
            }
        }
        return result;
    }
}
