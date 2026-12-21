package stone.mlx4j.core.internal;

import stone.mlx4j.core.DType;
import stone.mlx4j.core.MlxNativeException;
import stone.mlx4j.core.MlxOptionalDType;
import stone.mlx4j.core.MlxOptionalFloat;
import stone.mlx4j.core.MlxOptionalInt;

import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;
import java.lang.invoke.MethodHandle;
import java.util.Objects;

/**
 * The fused kernels and the quantized matrix product of the M2-LLM subset.
 *
 * <p>These entry points are the ones an LLM inference path spends its time
 * in: {@code mlx_fast_rms_norm}, {@code mlx_fast_rope} and
 * {@code mlx_fast_scaled_dot_product_attention} are the fused replacements
 * for the arithmetic their names suggest, and {@code mlx_quantized_matmul}
 * multiplies with weights that stay packed in 4 bit.</p>
 *
 * <p>The by-value optional arguments of the MLX C API are passed as C
 * structs. They are encoded here with {@link NativeOptionals}.</p>
 */
public final class NativeFastOps {
    private NativeFastOps() {
    }

    /**
     * Normalizes with {@code mlx_fast_rms_norm}. The weight may be null, in
     * which case MLX uses a unit weight.
     */
    public static NativeHandle rmsNorm(
            NativeHandle array, NativeHandle weight, float eps, NativeHandle stream) {
        NativeSymbols symbols = NativeRuntime.symbols();
        try (Arena temporary = Arena.ofConfined()) {
            MemorySegment weightCell = temporary.allocate(FfmLayouts.HANDLE);
            if (weight != null) {
                weight.use(cell -> {
                    NativeHandle.copyHandle(cell, weightCell);
                    return null;
                });
            }
            return NativeArrayOps.outCall("mlx_fast_rms_norm", NativeArrayOps::release, out ->
                    array.use(arrayCell -> stream.use(streamCell -> {
                        NativeErrors.clear();
                        int status = (int) NativeSymbols.invoke(
                                symbols.FAST_RMS_NORM, out, arrayCell, weightCell, eps, streamCell);
                        NativeErrors.checkStatus("mlx_fast_rms_norm", status);
                        return null;
                    })));
        }
    }

    /**
     * Applies rotary position embeddings with {@code mlx_fast_rope}. The
     * frequencies are computed by MLX when {@code freqs} is null.
     */
    public static NativeHandle rope(
            NativeHandle array, int dims, boolean traditional, MlxOptionalFloat base, float scale,
            int offset, NativeHandle freqs, NativeHandle stream) {
        Objects.requireNonNull(base, "base");
        NativeSymbols symbols = NativeRuntime.symbols();
        try (Arena temporary = Arena.ofConfined()) {
            MemorySegment baseCell = NativeOptionals.encode(temporary, base);
            MemorySegment freqsCell = temporary.allocate(FfmLayouts.HANDLE);
            if (freqs != null) {
                freqs.use(cell -> {
                    NativeHandle.copyHandle(cell, freqsCell);
                    return null;
                });
            }
            return NativeArrayOps.outCall("mlx_fast_rope", NativeArrayOps::release, out ->
                    array.use(arrayCell -> stream.use(streamCell -> {
                        NativeErrors.clear();
                        int status = (int) NativeSymbols.invoke(
                                symbols.FAST_ROPE, out, arrayCell, dims, traditional, baseCell,
                                scale, offset, freqsCell, streamCell);
                        NativeErrors.checkStatus("mlx_fast_rope", status);
                        return null;
                    })));
        }
    }

    /**
     * Computes attention with {@code mlx_fast_scaled_dot_product_attention}.
     * The mask mode is one of the documented modes: an empty string for no
     * mask, {@code "causal"} for a causal mask, or {@code "array"} to use the
     * mask array. The mask array may be null when the mode is not
     * {@code "array"}.
     */
    public static NativeHandle scaledDotProductAttention(
            NativeHandle queries, NativeHandle keys, NativeHandle values, float scale, String maskMode,
            NativeHandle mask, NativeHandle stream) {
        Objects.requireNonNull(maskMode, "maskMode");
        NativeSymbols symbols = NativeRuntime.symbols();
        try (Arena temporary = Arena.ofConfined()) {
            MemorySegment maskCell = temporary.allocate(FfmLayouts.HANDLE);
            if (mask != null) {
                mask.use(cell -> {
                    NativeHandle.copyHandle(cell, maskCell);
                    return null;
                });
            }
            MemorySegment mode = NativeStrings.cString(temporary, maskMode);
            MemorySegment sinksCell = nullableHandle(temporary, null);
            return NativeArrayOps.outCall("mlx_fast_scaled_dot_product_attention",
                    NativeArrayOps::release, out ->
                            queries.use(queriesCell -> keys.use(keysCell ->
                                    values.use(valuesCell -> stream.use(streamCell -> {
                                        NativeErrors.clear();
                                        int status = (int) NativeSymbols.invoke(
                                                symbols.FAST_SCALED_DOT_PRODUCT_ATTENTION, out,
                                                queriesCell, keysCell, valuesCell, scale, mode,
                                                maskCell, sinksCell, streamCell);
                                        NativeErrors.checkStatus(
                                                "mlx_fast_scaled_dot_product_attention", status);
                                        return null;
                                    })))));
        }
    }

    /**
     * Multiplies with packed weights using {@code mlx_quantized_matmul}.
     */
    public static NativeHandle quantizedMatmul(
            NativeHandle array, NativeHandle weights, NativeHandle scales, NativeHandle biases,
            boolean transpose, MlxOptionalInt groupSize, MlxOptionalInt bits, String mode,
            NativeHandle stream) {
        Objects.requireNonNull(groupSize, "groupSize");
        Objects.requireNonNull(bits, "bits");
        Objects.requireNonNull(mode, "mode");
        NativeSymbols symbols = NativeRuntime.symbols();
        try (Arena temporary = Arena.ofConfined()) {
            MemorySegment groupSizeCell = NativeOptionals.encode(temporary, groupSize);
            MemorySegment bitsCell = NativeOptionals.encode(temporary, bits);
            MemorySegment modeCell = NativeStrings.cString(temporary, mode);
            MemorySegment biasesCell = nullableHandle(temporary, biases);
            return NativeArrayOps.outCall("mlx_quantized_matmul", NativeArrayOps::release, out ->
                    array.use(arrayCell -> weights.use(weightsCell ->
                            scales.use(scalesCell -> stream.use(streamCell -> {
                                NativeErrors.clear();
                                int status = (int) NativeSymbols.invoke(
                                        symbols.QUANTIZED_MATMUL, out, arrayCell, weightsCell,
                                        scalesCell, biasesCell, transpose, groupSizeCell, bitsCell,
                                        modeCell, streamCell);
                                NativeErrors.checkStatus("mlx_quantized_matmul", status);
                                return null;
                            })))));
        }
    }

    /**
     * Expands packed weights with {@code mlx_dequantize}.
     */
    public static NativeHandle dequantize(
            NativeHandle weights, NativeHandle scales, NativeHandle biases, MlxOptionalInt groupSize,
            MlxOptionalInt bits, String mode, MlxOptionalDType dtype, NativeHandle stream) {
        Objects.requireNonNull(groupSize, "groupSize");
        Objects.requireNonNull(bits, "bits");
        Objects.requireNonNull(mode, "mode");
        Objects.requireNonNull(dtype, "dtype");
        NativeSymbols symbols = NativeRuntime.symbols();
        try (Arena temporary = Arena.ofConfined()) {
            MemorySegment groupSizeCell = NativeOptionals.encode(temporary, groupSize);
            MemorySegment bitsCell = NativeOptionals.encode(temporary, bits);
            MemorySegment dtypeCell = NativeOptionals.encode(temporary, dtype);
            MemorySegment modeCell = NativeStrings.cString(temporary, mode);
            MemorySegment biasesCell = nullableHandle(temporary, biases);
            return NativeArrayOps.outCall("mlx_dequantize", NativeArrayOps::release, out ->
                    weights.use(weightsCell -> scales.use(scalesCell -> stream.use(streamCell -> {
                        NativeErrors.clear();
                        int status = (int) NativeSymbols.invoke(
                                symbols.DEQUANTIZE, out, weightsCell, scalesCell, biasesCell,
                                groupSizeCell, bitsCell, modeCell, dtypeCell, streamCell);
                        NativeErrors.checkStatus("mlx_dequantize", status);
                        return null;
                    }))));
        }
    }

    /**
     * Quantizes weights with {@code mlx_quantize}. The result is a vector of
     * three arrays: the packed weights, the scales and the biases.
     */
    public static NativeHandle quantize(
            NativeHandle weights, MlxOptionalInt groupSize, MlxOptionalInt bits, String mode,
            NativeHandle stream) {
        Objects.requireNonNull(groupSize, "groupSize");
        Objects.requireNonNull(bits, "bits");
        Objects.requireNonNull(mode, "mode");
        NativeSymbols symbols = NativeRuntime.symbols();
        try (Arena temporary = Arena.ofConfined()) {
            MemorySegment groupSizeCell = NativeOptionals.encode(temporary, groupSize);
            MemorySegment bitsCell = NativeOptionals.encode(temporary, bits);
            MemorySegment modeCell = NativeStrings.cString(temporary, mode);
            return NativeArrayOps.outCall("mlx_quantize", NativeVectorOps::releaseArrayVector, out ->
                    weights.use(weightsCell -> stream.use(streamCell -> {
                        NativeErrors.clear();
                        int status = (int) NativeSymbols.invoke(
                                symbols.QUANTIZE, out, weightsCell, groupSizeCell, bitsCell,
                                modeCell, streamCell);
                        NativeErrors.checkStatus("mlx_quantize", status);
                        return null;
                    })));
        }
    }

    /**
     * Copies a handle into a fresh cell, or leaves the cell zeroed when the
     * handle is null. A null {@code ctx} is how the MLX C API spells an
     * absent optional array.
     */
    static MemorySegment nullableHandle(Arena arena, NativeHandle handle) {
        MemorySegment cell = arena.allocate(FfmLayouts.HANDLE);
        if (handle != null) {
            handle.use(value -> {
                NativeHandle.copyHandle(value, cell);
                return null;
            });
        }
        return cell;
    }
}
