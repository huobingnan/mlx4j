# MLX C 0.4.1 契约

本文件记录 `mlx4j-core` 在 M0（基础框架）与 M1（容器与补全层）使用的 C API 基线。
函数语义和所有权以
[MLX C 0.4.1 文档](https://ml-explore.github.io/mlx-c/build/html/index.html)为准。

## 固定的输入

| 项 | 值 |
| --- | --- |
| 文档 | MLX C 0.4.1，<https://ml-explore.github.io/mlx-c/build/html/index.html> |
| C binding 源码 | `ml-explore/mlx-c` 标签 `v0.4.1`，commit `d5e49a7078eb98b9afbc8e88d23ede6dec49fba5` |
| MLX 库 | MLX `v0.30.1`，官方 macOS arm64 `mlx-metal` wheel |
| Java | Liberica NIK 25 |
| FFM | `java.lang.foreign`，Java 25 正式 API |

构建脚本把 `libmlxc.dylib`、`libmlx.dylib` 和 `mlx.metallib` 打成可发布归档
`dist/mlx4j-native-0.4.1-macos-aarch64.zip`，并把它的 SHA-256 写进 jar 内的产物目录
`META-INF/mlx4j/native-artifacts.properties`。**原生库不随 jar 发布**，jar 里只有这份
几 KB 的目录。

运行时加载器按顺序查找：系统链接路径（`java.library.path` 加平台常规安装前缀）→
`-Dmlx4j.native.dir` → `MLX4J_NATIVE_DIR` → 从产物仓库下载并校验 SHA-256 → 报错。
下载的归档解压到本地缓存目录（默认 `~/.mlx4j/native`），后续启动直接复用。
显式指定的目录若不完整会直接报错，不会回退。

文档站点没有单独的 `mlx_version` 页面。`Mlx.runtimeVersion()` 只作为诊断，使用固定
公共头文件 `version.h` 中的这个函数；它不参与张量行为或内存安全语义。文档没有覆盖
的较新符号不属于本切片。

## 公共句柄和 ABI

本切片使用的公共 C 对象都是：

```c
typedef struct mlx_<kind>_ {
  void* ctx;
} mlx_<kind>;
```

Java 的 `FfmLayouts.HANDLE` 因而是一个指针大小的结构布局。C 函数按值接收句柄、
用 `mlx_*_free` 释放；需要结果的函数用 `mlx_*` 输出指针。Java 包装器只持有自己的
句柄单元，并在归还给新包装器前把返回值复制到长期单元。读取指针型 C 返回值时只
在对应原生调用期间使用，随后复制成 Java 数据。

`ValueLayout.ADDRESS` 为 64 位、C `int` 为 32 位、`size_t` 为 64 位、C `_Bool`
为 1 字节、C 枚举为 32 位。当前加载器只接受 macOS arm64；不把其他平台的同名字段
当成已验证 ABI。

## 当前映射

`→` 右边是 `mlx4j-core` 的 Java API。Java 侧的入口是 `MlxSession`：它持有设备、
该设备的默认流和它创建的全部原生对象；数组操作不再接收 stream 参数，调度流由数组
所属的 session 提供。

| C API | Java API |
| --- | --- |
| `mlx_set_error_handler` | 加载器内部安装的一次性 FFM 回调 |
| `mlx_version` | `Mlx.runtimeVersion()`（诊断） |
| `mlx_device_new_type` + `mlx_get_default_stream` | `MlxSession.cpu()` / `gpu()` / `of(type, index)` |
| `mlx_dtype` 枚举（及文档中的 dtype 大小） | `DType` 与 `DType.byteSize()` |
| `mlx_device_new_type` | `MlxDevice.of`、`cpu()`、`gpu()` |
| `mlx_device_get_type` / `mlx_device_get_index` | `MlxDevice.type()` / `index()` |
| `mlx_get_default_device` | `MlxDevice.defaultDevice()` |
| `mlx_device_equal` | `MlxDevice.sameAs()` |
| `mlx_device_tostring` | `MlxDevice.describe()` |
| `mlx_device_free` | `MlxDevice.close()` |
| `mlx_default_cpu_stream_new` / `mlx_default_gpu_stream_new` | `MlxStream.cpu()` / `gpu()` |
| `mlx_get_default_stream` | `MlxStream.onDevice` |
| `mlx_synchronize` | `MlxStream.synchronize()` |
| `mlx_stream_equal` | `MlxStream.sameAs()` |
| `mlx_stream_get_device` / `mlx_stream_get_index` | `MlxStream.device()` / `index()` |
| `mlx_stream_tostring` | `MlxStream.describe()` |
| `mlx_stream_free` | `MlxStream.close()` |
| `mlx_array_new_data` | `MlxSession.array(dtype, shape, data)`、`MlxSession.floats/doubles/ints/longs/booleans` |
| `mlx_array_new_bool` / `new_int` / `new_float` / `new_float64` / `new_complex` | `MlxSession.scalar(...)`、`MlxSession.complex(...)` |
| `mlx_array_eval` | `MlxArray.eval()` |
| `mlx_array_dtype` / `shape` / `ndim` / `size` / `nbytes` | 同名 Java 元数据方法 |
| `mlx_array_itemsize` / `strides` / `dim` | `MlxArray.itemsize()` / `strides()` / `dim(int)` |
| `mlx_array_tostring` | `MlxArray.describe()` |
| `mlx_array_item_*`（14 个） | `MlxArray.itemBoolean()` … `itemComplex64()` |
| `_mlx_array_is_available` / `_mlx_array_wait` | `MlxArray.isAvailable()` / `waitForResult()` |
| `_mlx_array_is_contiguous` / `_mlx_array_is_row_contiguous` / `_mlx_array_is_col_contiguous` | `MlxArray.isContiguous()` / `isRowContiguous()` / `isColContiguous()` |
| `mlx_array_free` | `MlxArray.close()` |
| `mlx_contiguous` | `toByteArray` / `toFloatArray` 内部的行优先转换 |
| `mlx_array_data_*`（14 个） | 读取字节时按 dtype 分派到对应访问器 |
| `mlx_string_new_data` / `mlx_string_set` / `mlx_string_data` / `mlx_string_free` | `MlxSession.string` / `MlxString.copyFrom` / `value` / `close` |
| `mlx_vector_array_*`、`mlx_vector_vector_array_*`、`mlx_vector_int_*`、`mlx_vector_string_*`（44 个） | `MlxArrayVector`、`MlxArrayVectorVector`、`MlxIntVector`、`MlxStringVector`，每类型 11 个操作全部公开 |
| `mlx_map_string_to_array_*` / `mlx_map_string_to_string_*`（16 个） | `MlxStringArrayMap`、`MlxStringStringMap`（`put`/`find`/`copyFrom`/`entries` 迭代快照）；safetensors IO 仍走内部路径 |
| `mlx_optional_int` / `mlx_optional_float` / `mlx_optional_dtype` | `MlxOptionalInt` / `MlxOptionalFloat` / `MlxOptionalDType` 与 `NativeOptionals` 编解码 |
| `mlx_get_active_memory` / `get_cache_memory` / `get_peak_memory` / `get_memory_limit` | `MlxMemory.activeMemory()` / `cacheMemory()` / `peakMemory()` / `memoryLimit()` |
| `mlx_clear_cache` / `mlx_reset_peak_memory` | `MlxMemory.clearCache()` / `resetPeakMemory()` |
| `mlx_set_cache_limit` / `set_memory_limit` / `set_wired_limit` | `MlxMemory.setCacheLimit` / `setMemoryLimit` / `setWiredLimit`（返回旧值） |
| `mlx_add` | `MlxArray.add` |
| `mlx_multiply` | `MlxArray.multiply` |
| `mlx_matmul` | `MlxArray.matmul` |
| `mlx_reshape` | `MlxArray.reshape` |
| `mlx_transpose` | `MlxArray.transpose` |
| `mlx_sum` | `MlxArray.sum()`、`sum(keepDims)` |
| `mlx_sum_axis` | `MlxArray.sum(axis, keepDims)` |
| `mlx_softmax` | `MlxArray.softmax()`，全部轴 |
| `mlx_softmax_axis` | `MlxArray.softmax(axis)` |
| `mlx_sigmoid` / `mlx_exp` / `mlx_rsqrt` | `MlxArray.sigmoid()` / `exp()` / `rsqrt()` |
| `mlx_subtract` / `mlx_divide` / `mlx_maximum` / `mlx_power` | `MlxArray.subtract` / `divide` / `maximum` / `power` |
| `mlx_logsumexp_axis` | `MlxArray.logsumexp(axis, keepDims)` |
| `mlx_argmax_axis` | `MlxArray.argmax(axis, keepDims)`（结果是 UINT32） |
| `mlx_take_along_axis` | `MlxArray.takeAlongAxis(indices, axis)`（embedding 查表） |
| `mlx_broadcast_to` / `mlx_repeat_axis` / `mlx_astype` | `MlxArray.broadcastTo(shape)` / `repeat(repeats, axis)` / `astype(dtype)` |
| `mlx_concatenate_axis` / `mlx_concatenate` | `MlxSession.concatenate(vector, axis)` / `concatenateNoAxis(vector)` |
| `mlx_fast_rms_norm` | `MlxArray.rmsNorm(weight, eps)`（weight 可为 null） |
| `mlx_fast_rope` | `MlxArray.rope(dims, traditional, base, scale, offset)` |
| `mlx_fast_scaled_dot_product_attention` | `MlxArray.scaledDotProductAttention(keys, values, scale, maskMode, mask)` |
| `mlx_quantize` | `MlxSession.quantize(weights, groupSize, bits, mode)` → 打包权重、scales、biases |
| `mlx_quantized_matmul` | `MlxArray.quantizedMatmul(weights, scales, biases, transpose, groupSize, bits, mode)` |
| `mlx_dequantize` | `MlxArray.dequantize(scales, biases, groupSize, bits, mode, dtype)` |
| `mlx_random_key` / `mlx_random_split` / `mlx_random_categorical` | `MlxSession.randomKey(seed)` / `randomSplit(key)` / `MlxArray.randomCategorical(axis, key)` |
| `mlx_zeros` / `mlx_ones` | `MlxSession.zeros(...)` / `ones(...)` |
| `mlx_full` | `MlxSession.full(shape, value)` |
| `mlx_arange` / `mlx_linspace` | `MlxSession.arange(...)` / `linspace(...)` |
| `mlx_load` / `mlx_save` | `MlxSession.load(Path)` / `save(Path, MlxArray)`（NPY 单数组） |
| `mlx_load_safetensors` | `MlxSession.loadSafetensors` 返回 `MlxSafetensors` |
| `mlx_save_safetensors` | `MlxSession.saveSafetensors` |

当前共绑定 185 个 `mlx_*` 符号，全部在固定的 `libmlxc.dylib` 中导出；公共头文件共 575 个
`mlx_*` 声明。

### 明确不绑定的入口（deferred）

| 入口 | 理由 |
| --- | --- |
| `mlx_array_new`、`mlx_string_new`、`mlx_device_new`、`mlx_device_set`、`mlx_stream_new`、`mlx_stream_set` | 空句柄 + 赋值是 C 层实现工具；`mlx_string_new` 返回 null-ctx 句柄，必须先 `set` 才能读 |
| `mlx_array_set`、`mlx_array_set_*`（9 个） | 保持 `MlxArray` 不可变句柄模型 |
| `mlx_array_new_float32`、`mlx_array_new_double` | 头文件标注与 `mlx_array_new_float` / `mlx_array_new_float64` 相同，由已绑定入口覆盖 |
| `mlx_set_default_device`、`mlx_set_default_stream` | 进程级可变默认值会造成隐式全局状态；本 API 用显式的 `MlxSession` 表达执行上下文，不改 MLX 的全局默认值 |
| `mlx_stream_new_device` | 固定 MLX 0.30.1 调度器无法回收新建 stream 的调度条目与线程 |

本切片尚未绑定 `mlx_load_reader`、`mlx_save_writer`、
`mlx_load_safetensors_reader`、`mlx_save_safetensors_writer` 及其 vtable，因为那需要
把 Java 回调跨越 FFM upcall 生命周期并保持到 MLX 惰性图不再引用它为止；这部分留到
后续阶段。

## 资源与错误规则

1. 原生对象只有一个所有者。输出参数指向的空句柄在成功调用后才交给 Java 结果
   对象；输入句柄是借用。MLX 的按值数组会保留其图所需的引用。
2. Java 发起的 FFM 调用由一把进程级可重入生命周期锁串行化，关闭也要取得该锁并
   等待在途调用结束。它同时防止 close/use 竞争和未承诺线程安全的 MLX 原生图并发
   修改；不应把它理解为并行执行能力。关闭后使用会在 FFM 调用前得到
   `IllegalStateException`。
3. 加载器先加载固定目录的 `libmlxc.dylib` 并安装错误处理器，之后才执行可能失败
   的 MLX 操作。错误回调在同线程暂存复制的 UTF-8 消息；每次调用同时检查状态与
   回调记录。消息不参与分类。
4. C 函数返回的句柄为空、或者带状态的函数返回非零，都视为错误。清理失败不会
   覆盖原错误。
5. `cleaner` 仅为漏掉 `close()` 的兜底；不应依赖 GC 决定原生资源何时释放。

## 会话作用域规则

6. **会话即作用域。** `MlxSession` 登记它创建的每一个原生句柄（数组、容器、字符串）。
   `close()` 的顺序是：标记 session 已关闭 → 同步该 session 的流 → 按创建的逆序释放
   全部登记句柄 → 释放 session 自持的流和设备。单个失败不会中断其余释放；首个
   异常抛出，其余作为 suppressed 挂在其上。
7. **流解析。** 数组操作调度到接收者所属 session 的流。二元操作数来自其他 session
   时：**同一设备**（kind 与 index 都相同）则允许（按接收者的 session 执行，结果归
   接收者），否则抛 `IllegalArgumentException`，且在任何原生调用之前。
8. **session 的 Cleaner。** session 注册自己的 `Cleaner`，在 session 不可达时执行
   与 `close()` 相同的释放流程，但**不**同步流（Cleaner 线程没有 Java 调用方可以
   接收异步错误，因此异步 MLX 错误在这种路径上会被丢弃；显式 `close()` 才会浮现
   它们）。数组强引用其 session，因此"数组仍被用户持有 ⇒ session 仍可达 ⇒ 不会
   被提前释放"。
9. **锁序。** 登记表的锁与进程级生命周期锁**两个方向都不嵌套**：登记表方法只在
   锁内增删或快照，句柄释放在锁外进行；反过来，登记也一律发生在原生调用的
   `use(...)` 块返回之后，避免在持有生命周期锁时去拿登记表锁。

本切片有意不绑定 `mlx_stream_new_device`。固定 MLX 0.30.1 的调度器不能移除
新注册的 stream 调度条目；CPU 流还会留下一个存活线程。`mlx_stream_free` 只删除
C API 的包装值，无法回收这些调度资源。因此 M1 使用
`mlx_get_default_stream`，避免把一个看似普通、实际每次泄漏调度条目的入口作为
稳定 API 暴露。

## M2.6 代际释放与 M2-LLM 子集的附加规则

14. **代际释放。** `MlxSession.mark()` 返回当前登记序号，`MlxSession.releaseTo(mark)`
    逆序释放此后创建的全部句柄并把它们从登记表移除；session 本身保持可用，标记之前的
    句柄不受影响。`MlxSession.trackedHandles()` 给出存活句柄数。已经被释放的句柄，
    其 `MlxArray` 包装器表现为已关闭（`NativeHandle.use()` 抛 `IllegalStateException`），
    重复释放同一个标记没有副作用。
15. **按值传递的 C 结构必须用结构布局声明。** `mlx_vector_array`、`mlx_map_*`、
    `mlx_optional_*` 都是 `{void* ctx;}` 或带填充的按值结构。FFM 里这些参数要用
    `FfmLayouts.HANDLE` / `FfmLayouts.OPTIONAL_*` 声明，调用时传对应布局的
    `MemorySegment`；**用 `ValueLayout.ADDRESS` 传会把结构当成裸指针**，MLX 侧读到
    垃圾向量并抛 `std::length_error("vector")`（错误消息只有 "vector" 一个词）。
    `mlx_optional_int` 等可选类型同理：按值编解码的往返已在 M1 验证。
16. **空句柄参数。** C API 用空 `ctx` 表示"没有这个数组"（如 attention 的 mask、
    量化矩阵乘的 biases）。这类参数要传一个**清零的 8 字节句柄单元**，
    不能传 `MemorySegment.NULL`（长度为 0 的段会让 FFM 读越界）。
17. **融合核的约定要实测。** `mlx_fast_rope` 读取输入的最后两维作为
    `(序列长度, 头维度)`，非 traditional 布局旋转每头的前 `dims` 个元素
    （前半与后半配对），频率为 `base^(-2p/dims)`；`dims` 取 `head_dim` 时与
    HuggingFace 的实现一致。`mlx_fast_rms_norm` 的 weight 可为 null（单位权重）。

## M1 容器与补全层的附加规则

10. **向量与映射的所有权。** 写入容器（`new_data`/`new_value`/`append_*`/`set*`/
   `insert`）会把 MLX 值拷入容器，源句柄可随后关闭；读取（`get`/迭代器）返回新的
   拥有型句柄，调用方负责关闭。`mlx_vector_string_get` 与 map 迭代器返回的是**借用**
   指针，Java 在句柄生命周期锁内立即拷贝成 Java 字符串。
11. **缺键与越界。** `mlx_map_*_get` 缺键时返回状态 2，Java 映射为 `Optional.empty()`，
   不视为错误；vector 的 `get` 使用 `.at()`，越界返回状态 1 并抛
   `MlxNativeException`。
12. **可选类型。** `mlx_optional_int/float/dtype` 是按值传递的 C 结构（`value` +
   `has_value`，对齐后 8 字节）。`NativeOptionals` 负责编解码；M1 只验证布局与往返，
   按值传参的原生行为随 M2.1 第一个带 optional 参数的 op 一起验证。
13. **内存统计与限制。** `MlxMemory` 的 9 个入口读写**进程级**分配器状态，不持有句柄，
   同样在生命周期锁内串行执行。三个 setter 把旧值写入输出参数并返回，Java 直接返回该
   旧值，便于调用方恢复；负数入参在进入原生层前抛 `IllegalArgumentException`。

## 新增 op 的落地模板

每个新 op 按四步交付，四步都以 session 为中心：

1. **绑定**：在 `internal/NativeSymbols` 链接 C 符号，在 `internal/NativeArrayOps`
   （或对应模块的 `Native*Ops`）写出 downcall，沿用 `outCall`/`valueCall` 的所有权模板。
   符号字段名沿用 mlx-c 风格大写下划线：去掉 `mlx_` / `_mlx_` 前缀后整体大写，
   `mlx_array_new_data` 对应 `ARRAY_NEW_DATA`，`mlx_map_string_to_array_new` 对应
   `MAP_STRING_TO_ARRAY_NEW`；字段仍是实例字段，因为原生库是懒加载的。
2. **公开 Java API**：实例方法放在 `MlxArray`（接收者自带 session），创建型 op 放在
   `MlxSession`。**方法签名里不再出现 stream 参数。**
3. **测试**：CPU/GPU 各一个数值用例，加上广播/形状/参数边界用例。
4. **映射表**：把 C 入口补进本文件的映射表，并更新符号计数。

## 更新规则

1. 先更新固定文档版本和原生构建输入。
2. 对照文档逐项核对签名、返回状态、输出参数和所有权；公共 C 头文件只核对 ABI。
3. 加入公开 Java 包装和真实原生测试，不把“能链接到符号”当作行为验证。
4. 新 API 加进映射表；不支持的文档入口保留为明确缺口。升级需要单独审查，不能让
   加载器跟随 `main` 或最新标签。
