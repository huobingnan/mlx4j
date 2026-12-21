# mlx4j 实施计划（PLAN）

> 与官方 [MLX C 0.4.1 文档](https://ml-explore.github.io/mlx-c/build/html/index.html)
> 对齐的工作总览。`docs/mlx-c-api-roadmap.md` 是详细矩阵，本文件是执行主计划。
> 状态约定：`done` 已完成、`in-progress` 正在实现、`planned` 未开始、`deferred` 明确暂缓。

## 1. 目标

- `mlx4j-core`：用 JDK FFM 直接绑定官方 MLX C API，提供稳定、无原生细节泄漏的 Java API。
- `mlx4j-tokenizer`：schema 驱动的分词器引擎，直接消费 HuggingFace `tokenizer.json`。
- `mlx4j-llm`：基于 core 与 tokenizer 的**全流程 LLM 推理管线**（当前最高优先级）。
- `mlx4j-tts` / `mlx4j-asr`：语音管线（后续，优先级低于 llm）。
- 覆盖口径：官方文档列出的每个入口要么完成绑定并测试，要么在账本中记录 `deferred` 和原因。

### 1.1 本轮的方向决策（2026-12-21 定）

1. **优先跑通 LLM 全流程推理**，而不是先补齐全量 C API。
2. **推理链路的工程质量优先**：高效、稳定、不 OOM、能及时优化。
3. **分词器单独成模块**，按 `tokenizer.json` 的 schema 实现，支持多模型族。
4. **训练与 nn 层暂缓**（MLX C API 只有自动微分原语，没有优化器/nn/loss，见 §5.2）。
5. **首个（并长期沿用）目标模型**：`mlx-community/Qwen2.5-0.5B-Instruct-4bit`。

### 1.2 为什么重排阶段顺序

通往"能推理一个神经网络模型"真正需要的原生入口只有 **约 22 个**（M2-LLM 子集），
而 M2 全量是 216 个、M3 是 19 个。按原顺序走完 M2+M3 才动手写管线，
意味着约 **60% 的绑定工作与目标无关**，目标被推迟约两个提交。

真实工作量分布（不是绑定）：

| 部分 | 规模 | 说明 |
| --- | ---: | --- |
| 原生绑定（M2-LLM 子集） | ~250 行 | 参数化模板后每个 op ≈ 12 行 |
| 分词器 | ~900 行 | schema 驱动，见 §4.3 |
| 推理管线 | ~1,100 行 | config/权重映射/前向/KV cache/采样 |
| 稳定性与可观测性 | ~250 行 | 内存护栏、上下文上限、指标 |
| 代际释放（core） | ~80 行 | 解锁逐 token 生成 |

> **PLAN.md 原来的漏洞**：第 1 节把 `mlx4j-llm` 写成"基于 core 的推理管线（后续）"，
> 但从未给管线本身（分词器、配置、权重映射、前向）排预算。§4 是补齐这部分。

## 2. 版本与工程约束

- 契约锁定 `mlx-c v0.4.1` + MLX `v0.30.1`；文档是语义依据，公共头文件只核对 ABI。
- JDK 25 FFM、Gradle 9.1.0、不使用 wrapper、不定义 JPMS 模块。
- Java 根包 `stone.mlx4j`，公开 API 在 `stone.mlx4j.core`，FFM 细节在 `stone.mlx4j.core.internal`。
- 原生库**不进 jar**：jar 只带一份产物目录（文件名 + SHA-256），运行时按
  系统链接路径 → `-Dmlx4j.native.dir` → `MLX4J_NATIVE_DIR` → 网络下载（校验后进本地
  缓存）→ 报错的顺序解析。
- **零第三方运行时依赖**（分词器、JSON 解析都自己写）。
- 分词器与推理管线放在**独立子工程**：`mlx4j-tokenizer`（不依赖 core）、
  `mlx4j-llm`（依赖 core + tokenizer）。

## 3. 已完成（done）

| 项 | 说明 |
| --- | --- |
| 加载与资源 | 加载器（系统路径 → JVM 参数 → 环境变量 → 下载 → 报错）、产物目录与 SHA-256 校验、下载缓存、符号校验、`Mlx.nativeLibraryDirectory()` |
| 错误 | `mlx_set_error_handler` 上跳桩、同线程错误捕获、状态/空句柄检查 |
| 生命周期 | `NativeHandle`、全局可重入锁、关闭等待、Cleaner 兜底、`NativeRegistry` 作用域登记 |
| 会话门面 | `MlxSession`：设备 + 默认流 + 作用域；数组/容器/字符串工厂、IO、创建型 op |
| DType | 14 个枚举值和字节大小 |
| Device | `cpu/gpu/of/type/index/close` |
| Stream | `cpu/gpu/onDevice/synchronize/close` |
| Array 基础 | 数据工厂、dtype/shape/ndim/size/nbytes/eval、连续化读取、close |
| Ops（15） | add、multiply、matmul、reshape、transpose、sum、sum_axis、softmax、softmax_axis、contiguous、zeros、ones、full、arange、linspace |
| IO（路径版） | `mlx_load/save`、`mlx_load_safetensors/save_safetensors`；map/迭代器内部绑定 |
| Version | `mlx_version` 诊断 |
| Array 补全（M1） | itemsize/strides/dim/tostring、14 个标量 item 读取、标量构造、`is_available`/`wait`/三种 contiguous |
| Device 补全（M1） | 默认设备读取、`equal`、`tostring` |
| Stream 补全（M1） | `equal`、device/index 查询、`tostring` |
| String（M1） | `MlxString` 公开封装（`new_data`/`set`/`data`/`free`） |
| Vectors（M1） | `MlxArrayVector`、`MlxArrayVectorVector`、`MlxIntVector`、`MlxStringVector`；44 个入口全部绑定并公开 |
| Maps（M1） | `MlxStringArrayMap`、`MlxStringStringMap` 公开封装，get/set 与迭代快照 |
| Optionals（M1） | `MlxOptionalInt`/`MlxOptionalFloat`/`MlxOptionalDType` 值类型与 ABI 编解码 |
| Memory（M1） | `MlxMemory`：9 个统计/限制入口（setter 返回旧值） |
| 示例与测试 | `mlx4j-example` RuntimeCheck/BasicOperationsDemo；19 单元 + 68 集成测试 |

## 4. 阶段安排（重排后）

```
M0 ─→ M1 ─→ M1.5 ─→ M2.6 ─→ M2-LLM ─→ M2.7 ─→ M2.8 ─→ M2.9 ─→ M2.10 ─→ M9 ─→ 剩余 M2/M3
 done   done    done   代际释放   op 子集    分词器    推理管线  稳定性   下载脚本  覆盖审计  后置
```

| 阶段 | 内容 | 状态 | 依赖 |
| --- | --- | --- | --- |
| M0 | 基础框架：加载、错误、句柄、DType/Device/Stream/Array 基础 | done | — |
| M1 | 容器与补全层：Array/Device/Stream/String 剩余入口、Vectors、公开 Maps、Optionals、Memory | done | M0 |
| M1.5 | API 门面重构：引入 `MlxSession`，op 不再传 stream | done | M1 |
| **M2.6** | **代际释放**：`MlxSession.mark()` / `releaseTo(mark)` / `trackedHandles()` | done | M1.5 |
| **M2-LLM** | **推理必需的 op 子集（~22 个）** + 参数化模板 | in-progress | M2.6 |
| **M2.7** | **`mlx4j-tokenizer` 模块**：schema 驱动分词器 | planned | M0 |
| **M2.8** | **`mlx4j-llm` 推理管线**：config/权重映射/Qwen2 前向/KV cache/采样/指标 | planned | M2-LLM、M2.7 |
| **M2.9** | **稳定性与可观测性**：内存护栏、上下文上限、错误路径、指标 | planned | M2.8 |
| **M2.10** | 模型获取脚本（hf-mirror endpoint + 校验） | planned | M2.8 |
| M9 | 覆盖审计：脚本生成覆盖表 + 账本同步 | planned | 各里程碑 |
| M2-rest | M2 剩余 ~194 个 op | planned（后置） | M2-LLM |
| M3 | Random：先只做采样必需的 3 个，其余后置 | planned | M2-LLM |
| M8a | 内置融合核：`fast_rms_norm`/`fast_rope`/`fast_sdpa`/`fast_layer_norm` | planned（随 M2-LLM） | M2-LLM |
| M8b | 自定义 Metal kernel、`mlx_export_function` | planned（P2） | — |
| M4 | Linalg 19 + FFT 14 | planned（P1） | — |
| M5 | IO reader/writer + vtable | planned（P1） | — |
| M6 | Closures / Transforms / Compile | planned（P1，后置） | — |
| M7 | Distributed | planned（P2） | — |
| M10 | 训练栈：F1 手写梯度 / F2 MLX 自动微分 | planned（后置） | — |

## 5. 能力边界（决定路线的事实）

### 5.1 MLX C 0.4.1 的推理能力：够用

| 能力 | C API | 备注 |
| --- | --- | --- |
| 张量运算 | 231 个 ops 入口 | 推理所需只是其中约 22 个 |
| 融合核 | `mlx_fast_rms_norm`/`rope`/`scaled_dot_product_attention`/`layer_norm` | **M8a 提到 P0**，它们是推理性能主力 |
| 量化 | `mlx_quantized_matmul`/`mlx_dequantize`/`mlx_softmax` 等 | 4bit 模型主力路径 |
| 内存护栏 | `mlx_set_memory_limit`/`set_wired_limit`/`set_cache_limit` + 峰值统计 | **M1 已绑定**，零新增原生工作即可用 |
| 停止梯度 | `mlx_stop_gradient` | 训练用 |

### 5.2 MLX C 0.4.1 的训练能力：只有自动微分原语

| 能力 | C API | 说明 |
| --- | --- | --- |
| 自动微分 | ✅ `mlx_value_and_grad`、`mlx_vjp`、`mlx_jvp`、`mlx_checkpoint` | 全部以 `mlx_closure` 为入口 → 需要 M6 的 37 个 closure 入口 + FFM upcall |
| **优化器** | ❌ **没有** | `mlx/c/` 28 个公开头里没有 optimizer.h；`libmlx.dylib` 中 optimizer 符号数为 0 |
| **损失函数** | ❌ 没有 | MLX 的 `mlx.optimizers.losses` 是 Python 层实现 |
| **nn 层** | ❌ 没有 | MLX 的 `mlx.nn` 是 Python 层实现 |
| **参数树遍历** | ❌ 没有 | MLX 的 `mlx.utils.tree_flatten` 是 Python 层实现 |

> **结论**：MLX C API 只提供"张量运算 + 自动微分原语"，训练栈的上层全在 Python 侧。
> 在 Java 里训练不是**绑定**而是要**自己实现** nn 层 + optimizer + loss + 参数树 + 训练循环
> （~1,700–2,100 行），再叠加 ~44 个原生入口和全项目最难的 upcall 机制。
>
> **因此本轮不做训练**（§1.1 决策 4）。未来两条路径：
> - **F1 手写梯度**（低风险）：MLP/小 CNN 的前向 + Java 手推反向（~300–500 行），零新增原生入口。
> - **F2 MLX 自动微分**（高投入）：M6 closure + `mlx_value_and_grad` 等，再自建 nn/optimizer/loss。
>   只在需要训练 transformer 时才值得。

### 5.3 结构性约束（写进 README 与契约）

1. **MLX 是函数式数组，没有 in-place 写**：`mlx_slice_update` 返回新数组，`mlx_array_set*` 已 deferred。
   → KV cache 每步 append 是 O(ctx) 拷贝（mlx-lm 同样如此）→ 上下文长度要有上限。
2. **无法创建多 stream**：`mlx_stream_new_device` deferred（调度器不可回收）。
   → 所有 session 共享设备默认流 → **没有真并行**；并行靠合批或多进程。
3. **C API 缺口**（已核实，记入账本）：
   - 无 pooling（`mlx_max_pool`/`avg_pool` 都不存在）→ 池化用 `reshape` + `mlx_max_axes` 组合。
   - 无 `mlx_silu`/`mlx_gelu` → SiLU = `x·sigmoid(x)`；GELU 用 `erf` 组合。
   - `mlx_custom_jvp` 在 `transforms.h` 有声明但 **未导出** → deferred。
   - `mlx_vmap` 无独立入口 → 只在 `mlx_custom_function(fun_vmap=…)` 里，且依赖 deferred 的 `transforms_impl.h`。

## 6. 里程碑明细

### 6.1 M2.6 代际释放（done）

- **问题**：`MlxSession` 登记每一个句柄到 `close()` 才释放。24 层模型每步产生约 350 个中间数组，
  生成数百 token 就是数万个句柄 + 全部中间 buffer 常驻 → 8GB 机器上 OOM。
- **形态**：`MlxSession.mark()` 返回登记序号；`MlxSession.releaseTo(mark)` 逆序释放此后创建的全部句柄；
  底层 `NativeRegistry.releaseFrom(int)`。已被释放的句柄，其 `MlxArray` 包装器表现为"已关闭"
  （`NativeHandle.use()` 抛 `IllegalStateException`），与既有契约一致。
- **语义**：KV cache 等长生命周期对象在 `mark()` 之前创建 → 不受影响；每步临时量每步回收一次。
- **验收**：200 步合成解码后 `NativeRegistry.size()` 不随步数增长；重复 `releaseTo` 无副作用；
  `releaseTo` 后使用对应数组抛 `IllegalStateException`。**已通过**（`MlxSessionNativeTest` 4 个用例，
  `GenerationScopeDemo` 打印对比：不做释放时每步多 73 个句柄，做释放时 200 步后仍是 2 个）。

### 6.2 M2-LLM op 子集（约 17 个）

按依赖分组（新增）：

| 组 | C 符号 | 用途 |
| --- | --- | --- |
| 嵌入 | `mlx_take_along_axis` | token id → embedding 行 |
| 归一化 | `mlx_fast_rms_norm` | RMSNorm（M8a 一并提上来） |
| 位置 | `mlx_fast_rope` | RoPE（`int offset` 重载正好用于 KV cache 位置） |
| 注意力 | `mlx_fast_scaled_dot_product_attention` | causal 注意力 |
| 激活 | `mlx_sigmoid` | SiLU = `x·sigmoid(x)` |
| 线性 | `mlx_quantized_matmul` | 4bit 矩阵乘 |
| 线性 | `mlx_dequantize` | 反量化 embedding 表 |
| 精度 | `mlx_astype` | BF16 → FP16 |
| 采样 | `mlx_argmax_axis` | greedy 采样 |
| 采样 | `mlx_random_categorical` | 温度采样 |
| 缓存 | `mlx_concatenate` | KV cache 追加 |
| GQA | `mlx_broadcast_to` / `mlx_repeat_axis` | 2 KV 头 → 14 Q 头展开 |
| 数值 | `mlx_maximum`/`mlx_divide`/`mlx_logsumexp_axis`/`mlx_subtract`/`mlx_exp` | clamp、温度、log-softmax |

- **落地方式**：先在 `internal/NativeArrayOps` 抽参数化模板
  （`unary`/`binary`/`axisInt`），之后每个 op ≈ **10–14 行**
  （符号字段 + 绑定 + 一次模板调用 + 公开方法 + 一行 Javadoc）。
- **已绑定的入口**：`mlx_sigmoid`、`mlx_exp`、`mlx_rsqrt`、`mlx_subtract`、`mlx_divide`、
  `mlx_maximum`、`mlx_power`、`mlx_logsumexp_axis`、`mlx_argmax_axis`、`mlx_take_along_axis`、
  `mlx_concatenate_axis`、`mlx_concatenate`、`mlx_broadcast_to`、`mlx_repeat_axis`、`mlx_astype`、
  `mlx_fast_rms_norm`、`mlx_fast_rope`、`mlx_fast_scaled_dot_product_attention`、
  `mlx_quantized_matmul`、`mlx_dequantize`、`mlx_quantize`、`mlx_random_key`、`mlx_random_split`、
  `mlx_random_categorical`。
- **踩过的坑（写进契约）**：MLX 的 `mlx_vector_array` 是**按值传递的 C 结构**，
  FFM 里必须用结构布局（`FfmLayouts.HANDLE`）声明该参数；用 `ADDRESS` 传会把手柄当裸指针，
  MLX 侧读到垃圾向量并抛 `std::length_error("vector")`。
- **测试**：**表驱动**参数化测试（op, 入参, 期望）覆盖全部新 op，CPU/GPU 一致性 +
  1 组广播/形状边界；不再"每个 op 写 3 个测试方法"。
- **验收**：新符号全部链接成功；fast 三件套与手写参考实现对拍 1e-5；
  `mlx_quantized_matmul` 与 fp16 matmul 结果 1e-2 内一致。

### 6.3 M2.7 `mlx4j-tokenizer`（schema 驱动）

- **原理**：HuggingFace `tokenizer.json` 是 `tokenizers` 库把分词器**完全声明化**的产物，
  结构是固定五段流水线：`Normalizer → PreTokenizer → Model → PostProcessor → Decoder`，
  外加 `added_tokens`。
- **因此**：Java 侧实现这套 schema，**新模型族只换 JSON、不写新代码**。
- **实现范围**（覆盖现代 LLM 的最小集）：

  | 段 | type | 覆盖模型族 |
  | --- | --- | --- |
  | Normalizer | `NFC`/`NFD`/`NFKC`（用 JDK `java.text.Normalizer`）、`Replace`、`Sequence`、`Strip` | 全部 |
  | PreTokenizer | `ByteLevel`、`Split`(Regex)、`Whitespace`/`WhitespaceSplit`、`Metaspace`、`Sequence` | GPT-2/4、Qwen2/3、Llama-3、Gemma、Llama-2 |
  | Model | **`BPE`**（先做）、`Unigram`、`WordPiece` | 全部 |
  | PostProcessor | `ByteLevel`、`TemplateProcessing`、`Sequence` | 全部 |
  | Decoder | `ByteLevel`、`Metaspace`/`Replace`、`Fuse`/`Strip` | 全部 |

- **兼容性**：Qwen2.5 的预分词正则用 `(?i:...)`、`\p{L}`、`\p{N}`、`\s`、负向前瞻 ——
  **Java 正则全部支持**，且 Java 与 Rust 的 `\p{L}`/`\p{N}` 语义一致（比 Python `re` 更接近 HF）。
- **ByteLevel 字母表**用 GPT-2 的 `bytes_to_unicode` 规则算出来，不硬编码 256 项表。
- **chat_template**：`tokenizer_config.json` 里是 Jinja2 文本。v1 用**内置模板**
  （ChatML/Qwen、Llama-3、Mistral）+ **逃生口**（调用方传入渲染好的 prompt）；
  后续实现 Jinja2 子集（~250–350 行）。
- **验收**：与 `transformers`/`tokenizers` 参考实现对 20 条固定样例逐 token 一致；
  模块独立可测、零第三方依赖。

### 6.4 M2.8 `mlx4j-llm` 推理管线

| 类 | 职责 |
| --- | --- |
| `ModelConfig` | `config.json` → 强类型参数（层数/头数/KV 头/rope_theta/rms_norm_eps/vocab/tie_word_embeddings/**quantization.group_size,bits**） |
| `WeightStore` | safetensors 张量名 → 内部结构（区分 `weight`/`scales`/`biases`） |
| `Qwen2Model` | embed → N×(RMSNorm→QKV→RoPE→GQA-attn→o_proj→RMSNorm→SwiGLU)→final norm→lm_head |
| `KvCache` | 每层 k/v 拼接式缓存 |
| `Sampler` | greedy → 温度 → top-k/top-p → repetition penalty |
| `Generation` | 预填充 + 逐 token 解码 + 每步 `releaseTo` 回收 |
| `GenerationMetrics` | prefill ms / decode ms / tok/s / 峰值内存 / 句柄数 / stop reason |

- **权重路径（主线）**：线性层用 `mlx_quantized_matmul(x, w(U32), scales, biases, transpose=true,
  group_size=64, bits=4)`；**embedding 表单独 `dequantize`**（151936×896 → 272MB fp16）。
  权重常驻 ≈ 262MB。
- **目标模型实测**：`mlx-community/Qwen2.5-0.5B-Instruct-4bit` = 628 张量
  （169 个 U32 4bit 打包 + 459 个 F16）；24 层 / hidden 896 / 14 Q 头 / **2 KV 头** /
  intermediate 4864 / rope_theta 1e6 / vocab 151936 / `tie_word_embeddings=true`。
- **`tie_word_embeddings`** → lm_head 复用 embedding 表，不额外加载权重。
- **验收**：固定 prompt → 贪心解码前 8 个 token 与 Python `mlx-lm` **逐 token 相同**；
  中文可读；峰值内存 < 1GB；prefill/decode tok/s 有基线数字。

### 6.5 M2.9 稳定性与可观测性

- **内存护栏**（用 M1 已绑定的 `MlxMemory`，零新增原生工作）：
  `setMemoryLimit`（超限 MLX 抛错而不是被 OOM killer 杀）/ `setWiredLimit`（限制统一内存占用）/
  `setCacheLimit`（限制分配器缓存膨胀）/ `activeMemory`/`cacheMemory`/`peakMemory`/
  `resetPeakMemory`/`clearCache`。
- **上下文上限**：默认 4k（8GB 机器的稳妥值），超限明确异常，不静默截断。
- **采样稳定性**：greedy 默认；温度/top-k/top-p/repetition penalty 可选；seed 固定可复现；
  双停止符 `<|im_end|>`/`<|endoftext|>`；首 token 用 prefill 的 logits。
- **错误路径**：量化元数据缺失/权重 dtype 异常 → **启动时拒绝**（不猜）。
- **可观测性**：`GenerationMetrics` 每步打点。
- **并发边界**：单一 session 串行；合批或多进程并行；不承诺线程内并行。

### 6.6 效率优化：图编译的 ROI 结论

- `mlx_compile` 只依赖 closure 家族里的 **6 个入口**
  （`mlx_closure_new_func`/`_new_func_payload`/`_set`/`_apply`/`_free` + `mlx_compile`），
  **不需要 M6 的全部 37 个**（其余 31 个只服务自动微分）。
- 但语义复杂：MLX 的 compile 会**缓存图**，回调只在首次 trace 时被调用一次 →
  **KV cache 必须是编译函数的输入和输出**（每层一个编译函数：输入 (x,k,v)，输出 (x',k',v')），
  否则 cache 更新不会发生。
- **决策**：v1 不上 compile。先用 M8a 融合核 + 参数化模板压住 eager 开销；
  **测量 decode 中"图构建占比"**，> 20% 才启动 M2.11（compile + 每层 cache 进出改造）。

### 6.7 省 token 的两条机制（贯穿全部阶段）

1. **op 参数化模板**（5 个 helper）→ 每个 op 从 ~28 行降到 ~12 行。
2. **文档按里程碑批量更新 + 覆盖表脚本生成** → 取消"每个 op 提交同步 4 个文档"的开销。

## 7. 优先级与下游

- **P0（当前）**：M2.6 → M2-LLM → M2.7 → M2.8 → M2.9 → M2.10 → M9。
- **P1**：M4 linalg/FFT、M5 IO 流、M6 变换与编译（其中"最小 closure 集"可独立取用）。
- **P2**：M7 分布式、M8b 自定义 Metal kernel / export。
- **后置**：M2-rest、M3 其余、M10 训练栈。
- 与下游关系见 `docs/mlx-c-api-roadmap.md` 第五节。
