# mlx4j

`mlx4j` 用 Java 访问 Apple MLX。`mlx4j-core` 通过 JDK Foreign Function & Memory API
直接调用官方 MLX C API；`mlx4j-llm` 留给推理管线，`mlx4j-example` 提供可运行的
运行检测和 API 演示。

当前完成了 **M0 基础框架**、**M1 容器与补全层**、**M1.5 会话门面重构**、
**M2.6 代际释放**和 **M2-LLM 操作子集**：锁定 C API 版本，建立原生库加载、
错误处理和资源生命周期；补齐 Array/Device/Stream/String 的剩余入口、全部 Vectors、
公开 Maps、Optionals 值类型和 Memory 统计/限制，并在此基础上提供 NPY 单数组和
safetensors 文件 IO；随后加入推理链路的原生操作子集（融合核、4 bit 量化、采样）
和按代释放的会话作用域。

Java 侧的入口是 **`MlxSession`**：它同时是执行上下文（设备 + 该设备的默认流）和
生命周期作用域（登记它创建的全部原生对象）。数组操作不再接收 `MlxStream` 参数，
session 关闭时统一释放它创建的一切。它不是完整的 MLX C API 绑定，也没有实现 LLM
管线。

## 版本契约

- 语义、记号和所有权以 [MLX C 0.4.1 文档](https://ml-explore.github.io/mlx-c/build/html/index.html)为准。
- 原生夹具固定到 `mlx-c v0.4.1`（commit `d5e49a7078eb98b9afbc8e88d23ede6dec49fba5`）和
  MLX `v0.30.1`。
- 上游仓库后来还有更新的标签，但本切片只使用 0.4.1 文档覆盖的公开入口。升级必须先
  重新核对文档、ABI 和测试。
- C 公共头文件用于核对类型宽度与结构布局，不使用私有头文件或 C++ ABI。

完整映射和边界见 [docs/mlx-c-contract.md](docs/mlx-c-contract.md)。
官方全部模块的覆盖规划见 [docs/mlx-c-api-roadmap.md](docs/mlx-c-api-roadmap.md)。

## 环境与构建

本工程故意**不使用 Gradle wrapper**。开发和验证使用用户环境里的 JDK 25 和 Gradle 9.1.0：

```bash
export JAVA_HOME="$HOME/env/jdk/liberica-nik-25/Contents/Home"
export GRADLE_USER_HOME="$HOME/env/maven-local-repo"
export PATH="$JAVA_HOME/bin:$PATH"
GRADLE="$HOME/env/gradle/v9.1.0/bin/gradle"
```

当前只声明并验证 **64 位 macOS arm64**。`mlx4j-core` 是 Java 25 库，直接在
classpath 上使用，没有运行时第三方依赖。

### 构建原生夹具

```bash
./tools/build-native.sh
```

脚本把 `mlx-c v0.4.1` 构建成 `libmlxc.dylib`，并使用官方 `mlx-metal 0.30.1` wheel
提供的、已编译的 MLX 库、头文件、CMake 配置和 `mlx.metallib`。官方的 MLX 二进制
避免依赖本机未安装的 Apple Metal 命令行编译器；`mlx-c` 本身仍由本机 CMake 编译。
首次执行需要网络。构建中间产物位于被忽略的 `.native/` 下。

**原生库不再打进 jar。** 脚本最后把三个原生文件打成一个可发布归档
`dist/mlx4j-native-0.4.1-macos-aarch64.zip`，同时写出它的 SHA-256 摘要，并更新
jar 内的产物目录 `META-INF/mlx4j/native-artifacts.properties`。jar 里只有这份
几 KB 的目录，没有任何原生代码；运行时的原生库由加载器按需下载并校验。

上游 MLX 和 `mlx-c` 的 MIT 许可文本放入 `META-INF/licenses/`。

.native/install 安装目录包含：

- `libmlxc.dylib`
- `libmlx.dylib`
- `mlx.metallib`

### 编译和测试

```bash
"$GRADLE" :mlx4j-core:test
"$GRADLE" :mlx4j-core:integrationTest

# 可选：显式使用本地构建目录而不使用下载
MLX4J_NATIVE_DIR="$PWD/.native/install" "$GRADLE" :mlx4j-core:integrationTest
```

如果 `.native/install` 存在，Gradle 会自动把它作为 `-Dmlx4j.native.dir` 传给测试和
示例任务，因此刚构建完原生夹具就能直接跑集成测试。`test` 是不加载原生库的纯 Java
测试。`integrationTest` 只运行带 `native` 标签的测试，必须使用真实的固定版本原生库；
缺少库时会直接失败，不会跳过。

### 运行检测与示例

`mlx4j-example` 提供可直接运行的入口；Gradle 的示例任务已经加上所需的 FFM
启动参数。任务定义在 `gradle/demos.gradle`，不在 `build.gradle` 里：

```bash
"$GRADLE" :mlx4j-example:run
"$GRADLE" :mlx4j-example:runBasicDemo
"$GRADLE" :mlx4j-example:runArrayCompletionDemo
"$GRADLE" :mlx4j-example:runContainersDemo
"$GRADLE" :mlx4j-example:runGenerationScopeDemo
"$GRADLE" :mlx4j-example:runLlmOpsDemo
```

默认使用本机构建的原生夹具（`.native/install`）；也可以用 `MLX4J_NATIVE_DIR` 或
`-Dmlx4j.native.dir` 覆盖，或者配置产物仓库让加载器下载。`run` 会打印最终实际加载的
目录和它的来源。

- `run` 执行 `RuntimeCheck`：打印 Java、平台、MLX 版本，检查 CPU/GPU 的
  `softmax(x @ w + b)`，设备信息、全部 dtype 的字节往返以及 safetensors 文件
  往返。任何一项失败都以非零状态退出。
- `runBasicDemo` 执行 `BasicOperationsDemo`：演示创建、加减乘、矩阵乘、归约、
  重排、转置和 softmax，并打印每一步的形状和值。
- `runArrayCompletionDemo` 执行 `ArrayCompletionDemo`（M1 补全层）：数组元数据
  （itemsize/strides/dim/tostring）、惰性与 `isAvailable`/`waitForResult`、三种
  连续性查询、标量构造、14 个标量 item 访问器、非标量 item 的错误路径，以及
  Device/Stream 的默认设备、相等判断、device/index 查询和 `MlxString`。
- `runContainersDemo` 执行 `ContainersDemo`（M1 容器层）：四种 vector 的全部
  操作（含单值/批量替换与清空、元素独立于容器存活、越界错误）、两个公开 map 的
  put/find/entries/copyFrom 与所有权、三个 optional 值类型，以及 `MlxMemory` 的
  统计、clear/reset 和三个返回旧值的 setter（示例结束前恢复原值）。
- `runGenerationScopeDemo` 执行 `GenerationScopeDemo`（M2.6 代际释放）：同一个合成解码步
  跑两遍，一遍不做释放（每步多 73 个存活句柄），一遍用 `mark()`/`releaseTo()`
  释放每步中间结果（200 步后存活句柄仍是 2 个）。
- `runLlmOpsDemo` 执行 `LlmOpsDemo`（M2-LLM 操作子集）：逐元素算术与归约、
  embedding 查表、形状操作、`rms_norm`/`rope`/`scaled_dot_product_attention` 三个融合核、
  4 bit 量化与反量化往返，以及可复现的采样。

## 在应用中使用

```java
import stone.mlx4j.core.MlxArray;
import stone.mlx4j.core.MlxSession;

try (MlxSession mlx = MlxSession.gpu()) {
    MlxArray x = mlx.floats(new int[] {2, 3}, new float[] {1, 2, 3, 4, 5, 6});
    MlxArray w = mlx.floats(new int[] {3, 2}, new float[] {0.5f, -0.5f, 1, 0.25f, -1, 2});
    MlxArray logits = x.matmul(w);
    MlxArray probabilities = logits.softmax(-1);
    float[] values = probabilities.toFloatArray();
}
```

链式调用直接返回新数组，不需要手工关闭中间结果：

```java
MlxArray probabilities = x.matmul(w).add(bias).softmax(-1);
```

读取 safetensors 权重时：

```java
try (MlxSession mlx = MlxSession.cpu();
     MlxSafetensors archive = mlx.loadSafetensors(Path.of("model.safetensors"))) {
    MlxArray weight = archive.array("weight");
    float[] values = weight.toFloatArray();
}
```

`archive.close()`（由上例的 try-with-resources 自动执行）会关闭从文件加载出的全部
数组。单数组 NPY 使用 `mlx.save(Path, MlxArray)` 和 `mlx.load(Path)`。

Java 25 把 FFM 视为受限操作。调用方启动 JVM 时需要授予原生访问权限：

```text
--enable-native-access=ALL-UNNAMED
```

原生库**不打包进 jar**。加载器按下面的顺序查找，找到后不会静默回退到别的 MLX
安装：

1. **系统链接路径**：`java.library.path` 中的目录及其 `lib/` 子目录，然后是平台的
   常规安装前缀（macOS 的 `/usr/local/lib`、`/opt/homebrew/lib`、`/usr/lib` 等）。
   用包管理器装好的 MLX 无需任何配置就能被找到。
2. **JVM 参数** `-Dmlx4j.native.dir=...`
3. **环境变量** `MLX4J_NATIVE_DIR`
4. **网络下载**：从产物仓库拉取归档，校验 SHA-256 后解压到本地缓存
5. **降级报错**：错误信息列出上面每一步和失败原因

前两项的值可以是安装前缀（例如 `.native/install`），也可以直接是包含
`libmlxc.dylib` 的目录。加载前会检查三个文件；加载后再检查本切片使用的每个 C
符号。缺失符号会变成 `MlxLoadException`，而不是在调用中崩溃。

**显式指定的路径不会被忽略。** 如果 `-Dmlx4j.native.dir` 或 `MLX4J_NATIVE_DIR`
指向的目录里没有完整的运行时，加载器直接报错并列出缺了哪些文件，不会偷偷回退到
系统路径或下载。

下载步骤的配置项：

| 配置 | 系统属性 | 环境变量 | 说明 |
| --- | --- | --- | --- |
| 产物仓库 | `mlx4j.native.repo` | `MLX4J_NATIVE_REPO` | 归档所在的基地址，目录项按 `<base>/<file>` 拼接 |
| 单个归档 | `mlx4j.native.url` | — | 直接指定归档 URL，需要配 `mlx4j.native.sha256` |
| 摘要 | `mlx4j.native.sha256` | — | 归档的 SHA-256，缺失时拒绝下载 |
| 本地缓存 | `mlx4j.native.cache.dir` | `MLX4J_NATIVE_CACHE_DIR` | 默认 `~/.mlx4j/native` |

归档来自 jar 内的产物目录 `META-INF/mlx4j/native-artifacts.properties`，它固定了每个
平台归档的文件名和 SHA-256。下载会先比对摘要再解压；解压到缓存目录后写入摘要标记，
后续启动直接复用缓存。缓存目录用文件锁保护，多个 JVM 同时启动只会下载一次。

实际加载的目录可通过 `Mlx.nativeLibraryDirectory()` 查询，来源可通过
`Mlx.nativeLibrarySource()` 查询（`RuntimeCheck` 也会打印）。

## API 语义

- **session 是唯一的执行上下文。** 数组操作不再接收 stream 参数：每个数组记住创建
  它的 `MlxSession`，操作调度到该 session 的流上。session 内部统一走
  `mlx_get_default_stream(device)`，本切片不调用 `mlx_set_default_stream`，也不会在
  背后切换设备的全局默认值。
- **session 是作用域。** session 创建的数组、容器和字符串都登记在它名下；
  `close()` 先同步该 session 的流，再按创建的逆序释放全部对象，最后释放 session
  自己的流和设备。值不能活过它的 session；单个值也可以提前 `close()`，重复关闭无害。
  session 本身注册了 `Cleaner`，忘记关闭时兜底释放。
- **代际释放。** 逐 token 生成时，中间结果不能活到会话结束：
  `mark()` 记下当前登记位置，`releaseTo(mark)` 逆序释放此后创建的全部句柄，
  session 保持可用。KV cache、权重这类跨步存活的值在 `mark()` 之前创建，因此不受影响。
  `trackedHandles()` 给出当前存活句柄数，便于断言解码循环没有累积。
- **跨设备组合会被拒绝。** CPU 数组与 GPU 数组（或同一 kind 但不同 index 的设备）
  做二元运算时抛 `IllegalArgumentException`，在任何原生调用之前。同一设备但不同
  session 的数组可以组合，按接收者的 session 执行，结果归接收者的 session。
- **不提供无限创建的新 stream。** 固定版本的 MLX 调度器无法移除
  `mlx_stream_new_device` 注册的调度条目和线程（`mlx_stream_free` 只释放句柄）。
  本切片因此只提供默认流查询（`MlxStream.cpu()`、`gpu()`、按设备的 `onDevice()`）；
  需要非默认流时必须另行设计池化和生命周期。
- **惰性求值。** 数组操作创建 MLX 的惰性图；`eval()`、读取字节或浮点数组会触发
  求值。结果原生值持有它需要的图节点，因此创建结果后可以关闭输入数组。
- **所有权。** `MlxArray`、`MlxDevice`、`MlxStream`、`MlxString` 和容器类都拥有一个
  原生值并实现 `AutoCloseable`。关闭是幂等的；关闭后的对象在进入原生层前抛出
  `IllegalStateException`。一个 `Array` 的 Java 包装器不会和另一个包装器共享同一个
  可释放的 `ctx`。共享 `Cleaner` 只作漏关兜底，不决定求值语义。
- **关闭与并发。** Java 发起的原生调用由一把进程级可重入生命周期锁串行化：调用
  使用句柄期间持有锁，`close()` 会等在途调用结束。这避免 close/use 竞争，也避免
  在 MLX C 未承诺线程安全的原生图求值上并发修改引用计数；同一线程的嵌套调用可
  重入。它不是并行执行承诺，也不要在原生回调中重入关闭正在使用的对象。
- **错误。** 原生库加载后立即安装 FFM 错误回调。回调只复制错误消息，不抛异常回
  原生层；每次调用同时检查 C 状态、错误回调和空句柄。普通原生失败抛出
  `MlxNativeException`，保留 C 函数名和 MLX 给的原始消息，不会触发 MLX 默认的
  `exit()` 处理器。
- **数据。** 工厂方法复制调用方数据；读取返回新数组。`toByteArray` 返回原生字节序
  的行优先数据，先通过 `mlx_contiguous` 处理非连续结果。`toFloatArray`、
  `toDoubleArray`、`toIntArray`、`toLongArray`、`toBooleanArray` 只接受各自的
  dtype。
- **softmax 的两个入口不同。** `softmax()` 对应 C 的 `mlx_softmax`，在全部轴
  上归一化；`softmax(axis)` 对应 `mlx_softmax_axis`。不要把前者的行为当作
  Python `mx.softmax` 的默认“最后一个轴”。
- **IO 容器所有权。** `MlxSession.loadSafetensors` 返回的 `MlxSafetensors` 拥有加载出的
  全部数组；用 try-with-resources 关闭归档会释放它们。`MlxSession.saveSafetensors`
  只读取调用方的数组，不会关闭输入。当前只绑定基于路径的 NPY 和 safetensors
  入口；自定义 reader/writer vtable 尚未公开。
- **容器所有权（M1）。** 向量与映射的写入会把 MLX 值拷入容器，源句柄可随后关闭；
  `get()`/`toList()`/`entries()`/`find()` 返回新的拥有型句柄，由调用方关闭。缺键返回
  `Optional.empty()`（对应 C 的状态 2），越界访问抛 `MlxNativeException`。
- **内存统计与限制（M1）。** `MlxMemory` 读写**进程级**分配器状态，不持有句柄；
  三个 setter 返回旧值，调用方应在自己改动结束后恢复。负数入参在进入原生层前抛
  `IllegalArgumentException`。
- **可选参数类型（M1）。** `MlxOptionalInt`/`MlxOptionalFloat`/`MlxOptionalDType`
  对应按值传递的 C 结构；M1 只验证布局与编解码往返，按值传参的原生验证随 M2.1
  第一个带 optional 参数的 op 落地。

## 当前覆盖范围

已暴露并集成测试的接口：

- 加载、版本诊断、错误处理
- `MlxSession`：CPU/GPU/指定设备的执行上下文与生命周期作用域，数组与容器工厂、
  NPY/safetensors IO、同步与作用域关闭
- `DType` 全部 14 个 C 枚举值
- `MlxDevice` 的创建、类型、索引、默认设备读取、相等判断、描述和释放
- `MlxStream` 的 CPU/GPU 默认流、按设备取默认流、同步、device/index 查询、相等判断、
  描述和释放
- `MlxArray` 的数据创建、元数据（itemsize/strides/dim/describe）、求值、连续化读取、
  14 个标量 item 读取、可用性/等待/三种连续性查询和释放
- `MlxString`（`value`/`copyFrom`）
- `MlxArrayVector`、`MlxArrayVectorVector`、`MlxIntVector`、`MlxStringVector`：
  44 个 vector 入口全部绑定并公开
- `MlxStringArrayMap`、`MlxStringStringMap`：get/set 与迭代快照
- `MlxOptionalInt`、`MlxOptionalFloat`、`MlxOptionalDType`
- `MlxMemory`：9 个内存统计/限制入口
- `add`、`multiply`、`matmul`、`reshape`、`transpose`、`sum`/`sum(axis)`、
  `softmax`/`softmax(axis)`
- `zeros`、`ones`、`full`、`arange`、`linspace`：创建型 op
- **M2-LLM 操作子集**：`sigmoid`、`exp`、`rsqrt`、`subtract`、`divide`、`maximum`、`power`、
  `logsumexp(axis)`、`argmax(axis)`、`takeAlongAxis`、`broadcastTo`、`repeat`、`astype`、
  `concatenate`、`fast_rms_norm`、`fast_rope`、`fast_scaled_dot_product_attention`、
  `quantized_matmul`、`dequantize`、`quantize`、`randomKey`、`randomSplit`、`randomCategorical`
- `MlxSession.load` / `save`：NPY 单数组
- `MlxSession.loadSafetensors` / `saveSafetensors`：safetensors 数组与字符串 metadata

尚未包含：其余 ops、随机数、自定义 IO reader/writer、FFT、线性代数、闭包、变换/编译、
快速自定义算子、Metal、序列化和分布式。完整列表是后续 M2/M3 工作，不能把本切片当作
完整 binding。当前绑定 185 个 `mlx_*` 符号（公共头文件共 575 个声明）。

## 目录

```text
build.gradle              所有子工程共用的 Gradle 配置
settings.gradle           子工程声明
gradle/demos.gradle       mlx4j-example 的运行与 demo 任务
mlx4j-core/               FFM 绑定与稳定 Java API
mlx4j-llm/                推理管线（尚未实现）
mlx4j-example/            运行检测与 API 演示
tools/build-native.sh     固定版本原生夹具构建与产物打包
docs/mlx-c-contract.md    MLX C 0.4.1 契约与当前映射
docs/mlx-c-api-roadmap.md 全量官方 API 覆盖规划与阶段安排
```
