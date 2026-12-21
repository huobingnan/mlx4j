# mlx4j 实施计划（PLAN）

> 与官方 [MLX C 0.4.1 文档](https://ml-explore.github.io/mlx-c/build/html/index.html)
> 对齐的工作总览。`docs/mlx-c-api-roadmap.md` 是详细矩阵，本文件是执行主计划。
> 状态约定：`done` 已完成、`in-progress` 正在实现、`planned` 未开始、`deferred` 明确暂缓。

## 1. 目标

- `mlx4j-core`：用 JDK FFM 直接绑定官方 MLX C API，提供稳定、无原生细节泄漏的 Java API。
- `mlx4j-llm`：基于 core 的推理管线（后续）。
- `mlx4j-tts` / `mlx4j-asr`：语音管线（后续，优先级低于 llm）。
- 覆盖口径：官方文档列出的每个入口要么完成绑定并测试，要么在账本中记录 `deferred` 和原因。

## 2. 版本与工程约束

- 契约锁定 `mlx-c v0.4.1` + MLX `v0.30.1`；文档是语义依据，公共头文件只核对 ABI。
- JDK 25 FFM、Gradle 9.1.0、不使用 wrapper、不定义 JPMS 模块。
- Java 根包 `stone.mlx4j`，公开 API 在 `stone.mlx4j.core`，FFM 细节在 `stone.mlx4j.core.internal`。
- 原生库以 gzip 资源随 jar 发布，运行时解压到 `java.io.tmpdir`；保留 `-Dmlx4j.native.dir`
  和 `MLX4J_NATIVE_DIR` 覆盖。

## 3. 已完成（done）

| 项 | 说明 |
| --- | --- |
| 加载与资源 | 加载器、bundled resources 解压与清理、符号校验、`Mlx.nativeLibraryDirectory()` |
| 错误 | `mlx_set_error_handler` 上跳桩、同线程错误捕获、状态/空句柄检查 |
| 生命周期 | `NativeHandle`、全局可重入锁、关闭等待、Cleaner 兜底 |
| DType | 14 个枚举值和字节大小 |
| Device | `cpu/gpu/of/type/index/close` |
| Stream | `cpu/gpu/onDevice/synchronize/close` |
| Array 基础 | 数据工厂、dtype/shape/ndim/size/nbytes/eval、连续化读取、close |
| Ops（10） | add、multiply、matmul、reshape、transpose、sum、sum_axis、softmax、softmax_axis、contiguous |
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
| 示例与测试 | `mlx4j-example` RuntimeCheck/BasicOperationsDemo；17 单元 + 56 集成测试 |

## 4. 未完成（planned / in-progress / deferred）

| 官方模块 | 入口数 | 当前状态 | 阶段 |
| --- | ---: | --- | --- |
| M1 暂缓入口 | Array 12、Device 3、Stream 4、String 1 | deferred（理由见 6.2） | — |
| Operations 剩余 | 231 中 221 | planned | M2.1–M2.5 |
| Random | 19 | planned | M3 |
| Linalg | 19 | planned | M4 |
| FFT | 14 | planned | M4 |
| IO reader/writer + vtable | 8 + 8 | planned | M5 |
| Closures | 37 | planned | M6 |
| Transforms | 8 | planned | M6 |
| Compile | 7 | planned | M6 |
| Distributed Group / Ops | 5 / 8 | planned | M7 |
| Fast / Metal / Export | 31 / 4 / 10 | planned | M8 |
| transforms_impl.h | 2 | deferred（自动生成实现头，不进公开契约） | — |

## 5. 阶段安排

- **M0（done）** 基础框架：加载、错误、句柄、DType/Device/Stream/Array 基础。
- **M1（done）** 容器与补全层：Array/Device/Stream/String 剩余入口、Vectors、
  公开 Maps、Optionals、Memory。已完成，进入 M2。
- **M2** 全部 Ops：M2.1 元素级与数学、M2.2 形状组合、M2.3 索引更新、
  M2.4 归约与排序、M2.5 matmul/卷积/激活/量化。
- **M3** Random 19 项。
- **M4** Linalg 19 + FFT 14。
- **M5** IO reader/writer 与 vtable 生命周期。
- **M6** Closures/Transforms/Compile。
- **M7** Distributed。
- **M8** Fast/Metal/Export。
- **M9** 覆盖审计：逐符号账本、所有状态可追溯、P0 完成门槛。

## 6. M1 实施明细

### 6.1 交付结果（done）

补齐对象层，为剩余 Ops 的 vector 返回值和 optional 参数提供 ABI 支撑。按 `mlx/c/*.h`
的唯一声明统计：

| 模块 | 声明 | 已绑定 | 公开 Java API |
| --- | ---: | ---: | --- |
| Array | 63 | 51 | `MlxArray`：itemsize/strides/dim/describe、14 个标量 item 读取、标量构造、`isAvailable`/`waitForResult`/三种 contiguous |
| Device | 10 | 7 | `MlxDevice`：`defaultDevice()`、`describe()`、`sameAs()` |
| Stream | 13 | 9 | `MlxStream`：`describe()`、`sameAs()`、`device()`、`index()` |
| String | 5 | 4 | `MlxString`：`of`/`value`/`copyFrom`/`close` |
| Vectors | 44 | 44 | 四个容器类，每类型 11 个操作全部公开（`empty`/`of`/`from`/`ofValue`/`get`/`append`/`appendAll`/`replaceWith`/`replaceAll`/`replaceWithValue`/`size`/`toList`） |
| Maps | 16 | 16 | `MlxStringArrayMap`、`MlxStringStringMap`：`put`/`find`/`copyFrom`/`entries` |
| Optionals | 3 类型 | 3 | `MlxOptionalInt`/`MlxOptionalFloat`/`MlxOptionalDType` 与 `NativeOptionals` 编解码 |
| Memory | 9 | 9 | `MlxMemory`：4 个读取、2 个无状态操作、3 个返回旧值的 setter |

绑定符号总数 156（含 M0 的 ops/io/version/error），全部在固定的 `libmlxc.dylib` 中导出。

### 6.2 明确暂缓（deferred）

- `mlx_set_default_stream`、`mlx_set_default_device`：进程级可变默认值会造成隐式全局
  状态，当前 API 强制显式 stream；如需支持，放到 M2 之后单独设计。
- `mlx_stream_new`/`mlx_stream_set`、`mlx_device_new`/`mlx_device_set`、`mlx_array_new`、
  `mlx_string_new`：空句柄 + 赋值是 C 层的实现工具（`mlx_string_new` 返回 null-ctx
  句柄，必须先 `mlx_string_set` 才能读取），不暴露为稳定 Java API。
- `mlx_array_set`、`mlx_array_set_*`（9 个）：保持 `MlxArray` 不可变句柄模型，不公开。
- `mlx_stream_new_device`：固定版本调度器无法回收新建 stream 的调度条目与线程
  （见 `docs/mlx-c-contract.md`），继续只用 `mlx_get_default_stream`。
- `mlx_array_new_float32`、`mlx_array_new_double`：头文件标注与 `mlx_array_new_float`/
  `mlx_array_new_float64` 相同，由已绑定入口覆盖，不重复绑定。

### 6.3 验收结果

- 每项新 API 都有对应 C 函数映射和 Javadoc（含所有权、错误语义与官方文档链接）；
  `:mlx4j-core:javadoc`（`-Xdoclint:all,-missing`）通过。
- 容器覆盖：空、单元素、批量 append、越界、双重关闭、复制构造、单值/批量替换、
  关闭后使用均有测试；`MlxArrayVectorVector.toList()` 与四个容器的
  `ofValue`/`replaceAll`/`replaceWithValue` 已补齐。
- 数值验证：CPU/GPU 在同一套元数据、连续性、惰性求值、标量 item 与容器读值断言下
  结果一致。
- 测试总数：17 个单元测试 + 56 个集成测试全部通过（M0 基线为 13 + 25）。
- 可选类型的按值传参 ABI 验证留到 M2.1 第一个带 optional 参数的 op；M1 只做布局与
  编解码往返的单元测试。

## 7. 优先级与下游

- P0：M1 → M2（LLM 必需子集）→ M3 采样。
- P1：M4 linalg/FFT、M5 IO 流、M6 变换与编译。
- P2：M7 分布式、M8 Fast/Metal/Export。
- 与下游关系见 `docs/mlx-c-api-roadmap.md` 第五节。
