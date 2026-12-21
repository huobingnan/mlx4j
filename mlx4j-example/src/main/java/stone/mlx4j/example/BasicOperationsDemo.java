package stone.mlx4j.example;

import stone.mlx4j.core.MlxArray;
import stone.mlx4j.core.MlxSession;

import java.util.Arrays;
import java.util.Locale;

/**
 * Prints a short tour of the M1 tensor API.
 *
 * <p>Every operation runs on the session's stream, so no stream argument
 * appears in the calls, and the session releases every array it created when
 * the block ends.</p>
 */
public final class BasicOperationsDemo {
    private BasicOperationsDemo() {
    }

    public static void main(String[] args) {
        try (MlxSession session = MlxSession.cpu()) {
            MlxArray x = session.floats(new int[]{2, 3}, new float[]{1, 2, 3, 4, 5, 6});
            MlxArray y = session.floats(new int[]{2, 3}, new float[]{6, 5, 4, 3, 2, 1});
            MlxArray w = session.floats(
                    new int[]{3, 2}, new float[]{0.5f, -0.5f, 1, 0.25f, -1, 2});
            MlxArray bias = session.floats(new int[]{2}, new float[]{0.25f, -0.5f});
            MlxArray sum = x.add(y);
            MlxArray product = x.multiply(y);
            MlxArray matmul = x.matmul(w);
            MlxArray logits = matmul.add(bias);
            MlxArray probabilities = logits.softmax(-1);
            MlxArray reshaped = x.reshape(3, 2);
            MlxArray transposed = x.transpose();
            MlxArray total = x.sum();
            MlxArray rowSums = x.sum(1, true);
            System.out.println("== mlx4j basic operations demo ==");
            System.out.println("x: " + describe(x));
            System.out.println("x + y: " + describe(sum));
            System.out.println("x * y: " + describe(product));
            System.out.println("x @ w: " + describe(matmul));
            System.out.println("logits = x @ w + bias: " + describe(logits));
            System.out.println("softmax(logits, axis=-1): " + describe(probabilities));
            System.out.println("reshape(x, [3, 2]): " + describe(reshaped));
            System.out.println("transpose(x): " + describe(transposed));
            System.out.println("sum(x): " + describe(total));
            System.out.println("sum(x, axis=1, keepDims=true): " + describe(rowSums));
        }
    }

    private static String describe(MlxArray array) {
        return "shape=" + Arrays.toString(array.shape())
                + ", dtype=" + array.dtype()
                + ", values=" + format(array.toFloatArray());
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

}
