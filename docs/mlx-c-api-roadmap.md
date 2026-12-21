# mlx4j 全量 MLX C API 覆盖规划

本文件是 mlx4j-core 对 [MLX C 0.4.1 官方文档](https://ml-explore.github.io/mlx-c/build/html/index.html)
的全部 API 工作概览。它回答三件事：官方列了哪些模块、各模块何时做、做到什么程度算完成。

## 一、现状

- 契约锁定：`mlx-c v0.4.1` + MLX `v0.30.1`；语义以官方文档为准，公共头文件只核对 ABI。
- 已建立：原生库定位与加载（系统路径 / JVM 参数 / 环境变量 / 下载）、错误回调、资源生命周期、`DType`、`Device`、`Stream`、
  `MlxArray` 核心、10 个基础 ops、NPY/safetensors 路径 IO、safetensors 所需 map 的内部绑定。
- **M1（容器与补全层）已完成**：Array/Device/Stream/String 剩余入口、全部 Vectors、
  公开 Maps、Optionals、Memory。
- **Java 侧入口为 `MlxSession`**：设备 + 默认流的执行上下文，也是登记全部原生对象的
  生命周期作用域。数组 op 不再接收 stream 参数。
- 当前共绑定 **185 个** `mlx_*` 符号（含 14 个 `mlx_array_data_*` 与 14 个
  `mlx_array_item_*` 分派函数）。
- 公共头文件中共 **575 个** `mlx_*` 函数声明，覆盖率约 **32%**。
- **M2-LLM 子集已绑定**（22 个推理必需的入口，见 `PLAN.md` §6.2）；**M2.6 代际释放
  已完成**（`MlxSession.mark()` / `releaseTo(mark)`）。

## 二、覆盖口径

每个文档化入口只有四种状态：

| 状态 | 含义 |
| --- | --- |
| ✅ done | 有公开 Java API（或明确标注为内部支撑），有单元/集成测试和文档映射 |
| 🚧 partial | 只绑定了该模块的一部分 |
| ⏳ planned | 尚未开始 |
| ⏸ deferred | 平台不支持或 API 契约要求暂缓，必须写明原因 |

“全部完成”不以“能加载到符号”为标准，而是每个入口都通过上述四种状态之一被记录，
并有对应的生命周期、错误路径和数值测试。

## 三、官方模块总表

入口数按 `mlx/c/*.h` 中的 `mlx_*` 函数声明统计，作为工作量的相对尺度：

| 官方模块 | 官方文档页 | 入口数 | 当前状态 | 规划阶段 | Java 公开面目标 | 优先级 |
| --- | --- | ---: | --- | --- | --- | --- |
| Array | array.html | 63 | ✅ 51 | M1 | `MlxArray` 补全 tostring/item/标量构造及连续性和可用性查询；`set_*` 与空句柄入口 ⏸ | P0 |
| Device | device.html | 10 | ✅ 7 | M1 | `MlxDevice` 补全 equal/tostring/默认设备读取；`new`/`set`/`set_default_device` ⏸ | P0 |
| Stream | stream.html | 13 | ✅ 9 | M1 | `MlxStream` 补全 equal/tostring/device/index；`new`/`new_device`/`set`/`set_default_stream` ⏸ | P0 |
| String | string.html | 5 | ✅ 4 | M1 | `MlxString` 公开封装（new_data/set/data/free）；空句柄 `mlx_string_new` ⏸ | P0 |
| Vectors | vector.html | 44 | ✅ 44 | M1 | `MlxArrayVector`、`MlxArrayVectorVector`、`MlxIntVector`、`MlxStringVector`，每类型 11 个操作全部公开 | P0 |
| Maps | map.html | 16 | ✅ 16 | M1 | 公开 `MlxStringArrayMap`、`MlxStringStringMap`（put/find/copyFrom/entries 迭代快照） | P0 |
| Optionals | optional.html | 0（类型） | ✅ 3 类型 | M1 | `MlxOptionalInt/Float/DType` 值类型；按值传参 ABI 验证在 M2.1 | P0 |
| Memory | memory.h | 9 | ✅ 9 | M1 | `MlxMemory`：active/cache/peak/limit 读取、clear/reset、三个返回旧值的 setter | P1 |
| Operations | ops.html | 231 | 🚧 15 | M2.1–M2.5 | `MlxArray` 实例方法 + `MlxSession` 创建型 op，分五批交付 | P0 |
| Random | random.html | 19 | ⏳ 0 | M3 | `MlxRandom`：key/split/seed 与全部采样函数 | P0 |
| Linear Algebra | linalg.html | 19 | ⏳ 0 | M4 | `MlxLinalg` | P1 |
| FFT | fft.html | 14 | ⏳ 0 | M4 | `MlxFft` | P1 |
| IO Operations | io.html | 8 | 🚧 4 | M5 | 补齐 reader/writer 版本 | P0 |
| IO Types | io_types.h | 8 | ⏳ 0 | M5 | Java 文件流到 `mlx_io_reader/writer` 的 vtable upcall | P1 |
| Closures | closure.html | 37 | ⏳ 0 | M6 | Java 函数式接口到 C closure 的 upcall 与生命周期 | P1 |
| Transforms | transforms.html | 8 | ⏳ 0 | M6 | `vmap`/`vjp`/`jvp`/`grad`/`checkpoint` | P1 |
| Compilation | compile.html | 7 | ⏳ 0 | M6 | `Mlx.compile` | P1 |
| Distributed Group | distributed_group.html | 5 | ⏳ 0 | M7 | `MlxDistributedGroup` | P2 |
| Distributed Operations | distributed_ops.html | 8 | ⏳ 0 | M7 | `MlxDistributed` | P2 |
| Fast Custom Ops | fast.html | 31 | ⏳ 0 | M8 | `MlxFast`（需要 Metal 自定义算子设计） | P2 |
| Metal backend | metal.html | 4 | ⏳ 0 | M8 | `MlxMetal` | P2 |
| Function Serialization | export.html | 10 | ⏳ 0 | M8 | `MlxExport`/`MlxFunction` | P2 |
| Error Management | error.html | 2 | 🚧 1 | M0 | 回调已装；`_mlx_error` 是 MLX 内部宏，不公开 | P0 |
| Version | version.h | 1 | ✅ 1 | M0 | `Mlx.runtimeVersion()` | P0 |
| transforms_impl.h | 未在文档导航中出现 | 2 | ⏸ | — | 自动生成实现头，不进入公开契约 | — |

> `optional.h`、`half.h` 没有 `mlx_*` 函数声明：前者定义 C 结构类型，后者是 FLOAT16/BFLOAT16
> 位类型，都会在对应阶段作为 ABI 类型一起覆盖。

## 四、交付阶段与依赖

### M0 基础框架（已完成）

加载与下载校验、错误回调、句柄生命周期、FFM 符号校验、`DType`、`Device`/`Stream`、
`MlxArray` 基础。后续所有模块都建立在它的资源与错误契约上，不重复设计。

### M1 容器与补全层（P0，已完成）

交付：Array/Device/Stream/String 剩余入口、全部 Vectors、公开 Maps、Optionals、
Memory 统计，以及以 `MlxSession` 为入口的执行上下文与生命周期作用域。

依赖原因：
- `mlx_split`、`mlx_unflatten` 等多输出 ops 返回 `mlx_vector_array`，没有 vector 层无法绑定；
- `mlx_concatenate`、`mlx_stack`、部分 linalg/random 接收 vector 输入；
- 若干 ops 的语义要靠 `mlx_optional_*` 区分“未提供”和“默认值”；
- map 的 `get/set` 补齐后才能把 safetensors 的 map 容器升级为稳定公开 API。

验收结果：
- 容器 API 全覆盖：四个 vector 类型各 11 个操作全部绑定并公开，map 的 get/set/迭代快照
  公开为 `MlxStringArrayMap`/`MlxStringStringMap`；空容器、越界、双重关闭、单值/批量
  替换、关闭后使用均有测试。
- `Memory` 9 个入口全部绑定并公开（setter 返回旧值），数值语义有原生测试。
- CPU/GPU 在元数据、连续性、惰性求值、标量 item 与容器读值上结果一致。
- 绑定符号 147 → **161**；测试 13 + 25 → **19 单元 + 68 集成**，全部通过。
- 暂缓入口（Array 12、Device 3、Stream 4、String 1）及理由见 `PLAN.md` 6.2。
- 未完成项：optional 类型的**按值传参**原生验证，随 M2.1 第一个带 optional 参数的 op 落地。

### M2 全部 Operations（P0，按五个批次）

| 批次 | 内容 | 与下游关系 |
| --- | --- | --- |
| M2.1 | 元素级算术、比较、逻辑、位运算、数学函数 | 全部模型通用 |
| M2.2 | shape/stack/split/concatenate/padding/repeat/tile/broadcast/roll 等 | LLM 需要 KV cache、view 重排 |
| M2.3 | slice/take/gather/scatter/put_along_axis/masked 等索引与更新 | LLM/采样需要 |
| M2.4 | 归约与累计：max/min/arg* /var/std/prod/cumsum/logsumexp/topk/sort | 采样与统计 |
| M2.5 | matmul/addmm/卷积/池化/上采样、激活函数、量化与反量化 | LLM 权重与 TTS/ASR 需要 |

验收：`MlxArray` 实例方法（接收者自带 session）+ `MlxSession` 创建型 op 全覆盖，方法
签名里不出现 stream 参数；每个 op 至少一个 CPU/GPU 数值测试和广播边界测试；
参数化生成 optional/axes/vector 参数的 ABI 测试。

### M3 Random（P0）

全部 19 个入口，重点是 `mlx_random_key`、`split`、`categorical`、`randn`/`normal`，
用于生成器采样。验收包括状态可复现和 dtype/shape 边界。

### M4 Linear Algebra 与 FFT（P1）

`MlxLinalg` 19 项、`MlxFft` 14 项。矩阵分解需要输出 vector/map 的 ABI 组合，
因此排在容器和随机之后。验收与 NumPy/MLX Python 的对拍测试。

### M5 IO 收尾（P1）

在已完成的 `mlx_load/save`、`load/save_safetensors` 基础上补齐
`mlx_load_reader`、`mlx_save_writer`、`mlx_load_safetensors_reader`、
`mlx_save_safetensors_writer`，以及 `mlx_io_reader/writer` + vtable 的 FFM upcall。
重点是把 Java 流对象的生命周期一直保持到 MLX 惰性图不再引用它为止，并明确关闭归属。

### M6 Closures、Transforms、Compile（P1）

37 个 closure 入口会带出所有 C 函数签名（不同参数/返回数量的 typedef），需要一套
统一的上跳桩管理：Java 异常不得穿越 upcall；回调捕获状态要活过 closure 乃至编译结果。
完成 closure 后再做 8 个 transforms 和 7 个 compile 入口。

### M7 Distributed（P2）

`mlx_distributed_group` 5 项 + distributed ops 8 项。单机 M1 无法验证多进程语义，
测试会标记“多机门控”，本地只验证单 rank 初始化与错误路径。

### M8 Fast / Metal / Export（P2）

31 个 fast 入口涉及 Metal 自定义算子，4 个 metal 入口依赖 Metal 能力探测，
10 个 export 入口依赖 closure/compile 的抽象。三块一起做，避免把 ABI 决策做两遍。

### M9 覆盖审计（P0 收尾门槛）

生成 `docs/mlx-c-api-coverage.md`：逐符号列出 C 函数 → Java API → 文档链接 → 测试 → 状态。
在 P0 目标完成前，任何 ⏳ 状态都必须有计划依据；⏸ 状态必须有说明。此后本文件由每次
API 提交一起更新，不能只写代码不更新账本。

## 五、按下游模块的优先级切片

- **mlx4j-llm**：M2.1–M2.5 的线性代数/形状/索引/激活/量化子集、M3 采样、已完成的
  safetensors、M6 compile（性能可选）。达到该子集后即可开始 llm 管线。
- **mlx4j-tts / mlx4j-asr**：在 llm 基础上增加 conv/pool/upsample（M2.5）、FFT（M4）、
  更完整的 random/线性代数。音频前处理需要的自定义 IO 用 M5 的 reader/writer 支撑。
- **分布式训练类需求**：M7 之前不承诺；没有真实多机环境时保持 deferred。

## 六、主要风险与对策

| 风险 | 对策 |
| --- | --- |
| ops 的可选参数、vector 返回值使 FFM 签名易错 | 容器与 optional 先行；参数化 ABI 测试；与文档逐条对拍 |
| closure/vtable 的 Java 回调生命周期 | 独立阶段 M5/M6；明确 upcall stub 的所有权和释放时机 |
| 多输出（split/linalg/fft/random）的资源所有权 | 统一“结果容器对象”模式，沿用 `MlxSafetensors` 的所有权规则 |
| 分布式与 Metal/fast 在单台 M1 上无法完整验证 | 显式 ⏸ 或“单 rank 门控测试”，不伪装跨平台完成 |
| 文档快照是 0.4.1，上游已有新版本 | 覆盖率账本记录版本；升级是独立任务，不跟随 latest |

## 七、如何推动执行

1. 每个阶段开始前把该模块的符号清单写入覆盖账本（初始 ⏳）。
2. 按“绑定 → 公开 Java API → 单元/集成测试 → 文档映射”四步交付。
3. 阶段结束把账本状态批量更新，并给出“绑定数/测试数”变化。
4. 除非用户明确降优先级，否则按 M1 → M2 → M3 → M4 → M5 → M6 → M7 → M8 推进。
