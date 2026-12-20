package stone.mlx4j.example;

import stone.mlx4j.core.MlxArray;
import stone.mlx4j.core.MlxStream;

import java.util.Arrays;
import java.util.Locale;

/**
 * Prints a short tour of the M1 tensor API.
 */
public final class BasicOperationsDemo {
    private BasicOperationsDemo() {
    }

    public static void main(String[] args) {
        try (MlxStream stream = MlxStream.cpu();
             MlxArray x = MlxArray.ofFloats(new int[] {2, 3}, new float[] {1, 2, 3, 4, 5, 6});
             MlxArray y = MlxArray.ofFloats(new int[] {2, 3}, new float[] {6, 5, 4, 3, 2, 1});
             MlxArray w = MlxArray.ofFloats(
                     new int[] {3, 2}, new float[] {0.5f, -0.5f, 1, 0.25f, -1, 2});
             MlxArray bias = MlxArray.ofFloats(new int[] {2}, new float[] {0.25f, -0.5f});
             MlxArray sum = x.add(y, stream);
             MlxArray product = x.multiply(y, stream);
             MlxArray matmul = x.matmul(w, stream);
             MlxArray logits = matmul.add(bias, stream);
             MlxArray probabilities = logits.softmax(-1, stream);
             MlxArray reshaped = x.reshape(stream, 3, 2);
             MlxArray transposed = x.transpose(stream);
             MlxArray total = x.sum(stream);
            MlxArray rowSums = x.sum(1, true, stream)) {
            System.out.println("== mlx4j basic operations demo ==");
            System.out.println("x: " + describe(x, stream));
            System.out.println("x + y: " + describe(sum, stream));
            System.out.println("x * y: " + describe(product, stream));
            System.out.println("x @ w: " + describe(matmul, stream));
            System.out.println("logits = x @ w + bias: " + describe(logits, stream));
            System.out.println("softmax(logits, axis=-1): " + describe(probabilities, stream));
            System.out.println("reshape(x, [3, 2]): " + describe(reshaped, stream));
            System.out.println("transpose(x): " + describe(transposed, stream));
            System.out.println("sum(x): " + describe(total, stream));
            System.out.println("sum(x, axis=1, keepDims=true): " + describe(rowSums, stream));
        }
    }

    private static String describe(MlxArray array, MlxStream stream) {
        return "shape=" + Arrays.toString(array.shape())
                + ", dtype=" + array.dtype()
                + ", values=" + format(array.toFloatArray(stream));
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
