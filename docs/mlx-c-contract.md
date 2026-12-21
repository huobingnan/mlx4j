# MLX C 0.4.1 契约

本文件记录 `mlx4j-core` P0-1 使用的 C API 基线。函数语义和所有权以
[MLX C 0.4.1 文档](https://ml-explore.github.io/mlx-c/build/html/index.html)为准。

## 固定的输入

| 项 | 值 |
| --- | --- |
| 文档 | MLX C 0.4.1，<https://ml-explore.github.io/mlx-c/build/html/index.html> |
| C binding 源码 | `ml-explore/mlx-c` 标签 `v0.4.1`，commit `d5e49a7078eb98b9afbc8e88d23ede6dec49fba5` |
| MLX 库 | MLX `v0.30.1`，官方 macOS arm64 `mlx-metal` wheel |
| Java | Liberica NIK 25 |
| FFM | `java.lang.foreign`，Java 25 正式 API |

构建脚本把 `libmlxc.dylib`、`libmlx.dylib` 和 gzip 压缩的 `mlx.metallib.gz` 放到
`mlx4j-core/src/main/resources/stone/mlx4j/core/native/mlx-c-0.4.1/macos-aarch64/`，
使它们成为随 `mlx4j-core` jar 发布的资源。压缩 metallib 是为了避开 GitHub 的
100 MB 单文件限制。未显式指定原生目录时，加载器把资源解包到 `java.io.tmpdir` 下
当前进程私有的 `mlx4j-native-*` 目录（还原出未压缩的 `mlx.metallib`）后链接；
显式指定 `-Dmlx4j.native.dir` 或 `MLX4J_NATIVE_DIR` 时仍然优先使用指定目录。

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

`→` 右边是 `mlx4j-core` 的 Java API。所有操作都显式接收 `MlxStream`。

| C API | Java API |
| --- | --- |
| `mlx_set_error_handler` | 加载器内部安装的一次性 FFM 回调 |
| `mlx_version` | `Mlx.runtimeVersion()`（诊断） |
| `mlx_dtype` 枚举（及文档中的 dtype 大小） | `DType` 与 `DType.byteSize()` |
| `mlx_device_new_type` | `MlxDevice.of`、`cpu()`、`gpu()` |
| `mlx_device_get_type` / `mlx_device_get_index` | `MlxDevice.type()` / `index()` |
| `mlx_device_free` | `MlxDevice.close()` |
| `mlx_default_cpu_stream_new` / `mlx_default_gpu_stream_new` | `MlxStream.cpu()` / `gpu()` |
| `mlx_get_default_stream` | `MlxStream.onDevice` |
| `mlx_synchronize` | `MlxStream.synchronize()` |
| `mlx_stream_free` | `MlxStream.close()` |
| `mlx_array_new_data` | `MlxArray.of`、`ofBytes` 和标量数组工厂 |
| `mlx_array_eval` | `MlxArray.eval()` |
| `mlx_array_dtype` / `shape` / `ndim` / `size` / `nbytes` | 同名 Java 元数据方法 |
| `mlx_array_free` | `MlxArray.close()` |
| `mlx_contiguous` | `toByteArray` / `toFloatArray` 内部的行优先转换 |
| `mlx_array_data_*`（14 个） | 读取字节时按 dtype 分派到对应访问器 |
| `mlx_add` | `MlxArray.add` |
| `mlx_multiply` | `MlxArray.multiply` |
| `mlx_matmul` | `MlxArray.matmul` |
| `mlx_reshape` | `MlxArray.reshape` |
| `mlx_transpose` | `MlxArray.transpose` |
| `mlx_sum` | `MlxArray.sum(stream)`、`sum(keepDims, stream)` |
| `mlx_sum_axis` | `MlxArray.sum(axis, keepDims, stream)` |
| `mlx_softmax` | `MlxArray.softmax(stream)`，全部轴 |
| `mlx_softmax_axis` | `MlxArray.softmax(axis, stream)` |
| `mlx_load` / `mlx_save` | `MlxIO.load(Path, MlxStream)` / `MlxIO.save(Path, MlxArray)`（NPY 单数组） |
| `mlx_load_safetensors` | `MlxIO.loadSafetensors` 返回 `MlxSafetensors` |
| `mlx_save_safetensors` | `MlxIO.saveSafetensors` |
| `mlx_map_string_to_array_*` / `mlx_map_string_to_string_*` | safetensors 内部容器与迭代器；尚未公开通用 map API |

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

本切片有意不绑定 `mlx_stream_new_device`。固定 MLX 0.30.1 的调度器不能移除
新注册的 stream 调度条目；CPU 流还会留下一个存活线程。`mlx_stream_free` 只删除
C API 的包装值，无法回收这些调度资源。因此 M1 使用
`mlx_get_default_stream`，避免把一个看似普通、实际每次泄漏调度条目的入口作为
稳定 API 暴露。

## 更新规则

1. 先更新固定文档版本和原生构建输入。
2. 对照文档逐项核对签名、返回状态、输出参数和所有权；公共 C 头文件只核对 ABI。
3. 加入公开 Java 包装和真实原生测试，不把“能链接到符号”当作行为验证。
4. 新 API 加进映射表；不支持的文档入口保留为明确缺口。升级需要单独审查，不能让
   加载器跟随 `main` 或最新标签。
