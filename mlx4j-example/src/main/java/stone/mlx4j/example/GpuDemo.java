package stone.mlx4j.example;

import stone.mlx4j.core.MlxArray;
import stone.mlx4j.core.MlxSession;

public class GpuDemo {

    static void main() {
        try (MlxSession session = MlxSession.gpu()) {
            MlxArray a = session.floats(new int[]{2, 3}, new float[]{
                    1, 2, 3,
                    4, 5, 6
            });
            MlxArray b = session.floats(new int[]{3, 2}, new float[]{
                    1, 2,
                    3, 4,
                    5, 6
            });
            MlxArray c = a.matmul(b);
            System.out.println(c.describe());
        }
    }
}
