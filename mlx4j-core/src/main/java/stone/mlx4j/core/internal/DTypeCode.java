package stone.mlx4j.core.internal;

import stone.mlx4j.core.DType;

final class DTypeCode {
    private DTypeCode() {
    }

    static int of(DType dtype) {
        return switch (dtype) {
            case BOOL -> 0;
            case UINT8 -> 1;
            case UINT16 -> 2;
            case UINT32 -> 3;
            case UINT64 -> 4;
            case INT8 -> 5;
            case INT16 -> 6;
            case INT32 -> 7;
            case INT64 -> 8;
            case FLOAT16 -> 9;
            case FLOAT32 -> 10;
            case FLOAT64 -> 11;
            case BFLOAT16 -> 12;
            case COMPLEX64 -> 13;
        };
    }

    static DType fromC(int code) {
        return switch (code) {
            case 0 -> DType.BOOL;
            case 1 -> DType.UINT8;
            case 2 -> DType.UINT16;
            case 3 -> DType.UINT32;
            case 4 -> DType.UINT64;
            case 5 -> DType.INT8;
            case 6 -> DType.INT16;
            case 7 -> DType.INT32;
            case 8 -> DType.INT64;
            case 9 -> DType.FLOAT16;
            case 10 -> DType.FLOAT32;
            case 11 -> DType.FLOAT64;
            case 12 -> DType.BFLOAT16;
            case 13 -> DType.COMPLEX64;
            default -> throw new IllegalStateException("MLX C returned an unknown mlx_dtype value: " + code);
        };
    }
}
