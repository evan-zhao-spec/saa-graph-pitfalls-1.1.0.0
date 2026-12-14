# SAA Graph Pitfalls 1.1.0.0

本仓库只收录 Spring AI Alibaba Graph 1.1.0.0 的**可复现行为**、**边界说明**和**最小修复示例**。

不收录业务链路、奥卡姆工作流、内部协作记录、PR 流水账、生产配置或真实数据。

## 口径

- 每个条目都必须有最小复现；没有复现的观察只写「边界」，不写成缺陷。
- 结论限定为「SAA 1.1.0.0 观察」。这些条目**不是 1.x 或 2.x 全系列共同边界**：抽样对比 `1.0.0.4`、`1.1.0.0`、`1.1.2.x`、`2.0.3.0`、`2.1.0.1` 后，各条目存在版本差异。
- 示例全部合成，不依赖网络、模型、Redis、数据库或真实业务系统。

## 条目

| 编号 | 主题 | 类型（限 1.1.0.0） | 文档 | 探针 |
|---|---|---|---|---|
| F1 | 子图 `keyStrategy` 覆盖 | 缺陷 | [docs/01](docs/01-F1-子图键策略覆盖.md) | [KeyStrategyProbeTest](src/test/java/io/github/evan_zhao_spec/saa/probes/KeyStrategyProbeTest.java) |
| F4 | `CompileConfig` 无防御性拷贝 | 缺陷 | [docs/02](docs/02-F4-CompileConfig防御性拷贝.md) | [CompileConfigIsolationProbeTest](src/test/java/io/github/evan_zhao_spec/saa/probes/CompileConfigIsolationProbeTest.java) |
| F8 | Append 策略与压缩返回类型 | 边界（易误用） | [docs/03](docs/03-F8-Append策略与返回类型.md) | [AppendVsReplaceProbeTest](src/test/java/io/github/evan_zhao_spec/saa/probes/AppendVsReplaceProbeTest.java) |
| F13 | Hook 覆盖范围 | 边界 | [docs/04](docs/04-F13-Hook覆盖范围.md) | [HookScopeProbeTest](src/test/java/io/github/evan_zhao_spec/saa/probes/HookScopeProbeTest.java) |
| F2a | 默认 Jackson 往返类型退化 | 缺陷 | [docs/05](docs/05-F2a-默认Jackson往返类型退化.md) | [SerializerDriftProbeTest](src/test/java/io/github/evan_zhao_spec/saa/probes/SerializerDriftProbeTest.java) / [ContainerTypeProbeTest](src/test/java/io/github/evan_zhao_spec/saa/probes/ContainerTypeProbeTest.java) |
| F2b | 双序列化配置漂移 | 边界（配置风险） | [docs/06](docs/06-F2b-双序列化配置漂移.md) | [SharedStateSerializerProbeTest](src/test/java/io/github/evan_zhao_spec/saa/probes/SharedStateSerializerProbeTest.java) |

分类口径见 [docs/00](docs/00-分类口径-缺陷与边界.md)。

SAA 2.x 对照验证见 [docs/08](docs/08-SAA-2.x版本验证.md)：在 `2.1.0.1` 上，F4 仍复现，F8 语义一致；F1 与 F13 的 1.1.0.0 断言失败，证明不能外推。

## 版本边界摘要

| 条目 | 1.0.0.4 | 1.1.0.0 | 1.1.2.x |
|---|---|---|---|
| F1 子图策略覆盖 | 源码路径不同，未复用本探针 | 观察成立 | 1.1.2.0/2.2/2.3 源码路径不同，未复用本探针 |
| F4 配置共享引用 | 存在 | 存在 | 存在至 1.1.2.3 |
| F8 Append 覆盖入口 | `ReplaceAllWith` 分支缺失 | 存在 | 存在至 1.1.2.3 |
| F13 FlowAgent Hook 边界 | agent-framework 无对应本地版本 | 无 hooks 字段，观察成立 | 1.1.2.x 已有 hooks 字段并传入配置 |
| F2a Jackson 往返类型退化 | `DefaultTyping` 路径不同 | 退化成立 | 2.x 仍保留 default typing |
| F2b 配置漂移 | 未提供统一入口 | 两个入口存在 | 2.x 仍保留两个入口 |

| 条目 | 2.0.3.0 | 2.1.0.1 |
|---|---|---|
| F1 子图策略覆盖 | 源码路径不同 | 断言失败：保留靠前子图独有键；冲突键保留首个声明 |
| F4 配置共享引用 | 仍共享 | 仍共享 |
| F8 Append 覆盖入口 | 仍支持 `ReplaceAllWith` | 仍支持 `ReplaceAllWith` |
| F13 FlowAgent Hook 边界 | 已有 hooks 字段 | 已有 hooks 字段并进入 Flow 构建策略 |

本仓库的 named repository / Maven artifact 均带 `1.1.0.0`，避免被误解为 1.x 或 2.x 通用结论。

## 核心概念

核心对象层级与运行边界见 [docs/07](docs/07-核心对象层级与运行边界.md)：`CompileConfig → StateGraph → CompiledGraph`，每次执行携带 `RunnableConfig`，节点读写 `OverAllState`，`Checkpoint` 保存 state 快照。示例与守卫分别见 [CoreElementsExample](src/main/java/io/github/evan_zhao_spec/saa/examples/CoreElementsExample.java) 与 [CoreElementsProbeTest](src/test/java/io/github/evan_zhao_spec/saa/probes/CoreElementsProbeTest.java)。

F2a 修复示例见 [SerializerRoundTripExample](src/main/java/io/github/evan_zhao_spec/saa/examples/SerializerRoundTripExample.java)：单一 std serializer 完成类型无损往返。

F2b 修复示例见 [SharedStateSerializerExample](src/main/java/io/github/evan_zhao_spec/saa/examples/SharedStateSerializerExample.java)：`StateGraph` 与 Saver 共享同一个 `StateSerializer`。

## 运行

```bash
mvn test
```

源码位置：

- 示例：[`src/main/java/io/github/evan_zhao_spec/saa/examples/`](src/main/java/io/github/evan_zhao_spec/saa/examples/)
- 探针：[`src/test/java/io/github/evan_zhao_spec/saa/probes/`](src/test/java/io/github/evan_zhao_spec/saa/probes/)

## 版本

- Spring AI Alibaba Graph / Agent Framework：1.1.0.0
- Spring AI：1.1.0
- Java：21
