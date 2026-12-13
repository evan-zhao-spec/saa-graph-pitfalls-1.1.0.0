# F5：resume metadata 丢失（SAA 1.1.0.0）

## 1. 现象

`RunnableConfig` 把 metadata 当作「一次运行的不可变环境信息」，但恢复执行时框架会基于 `STATE_UPDATE` / `HUMAN_FEEDBACK` 构造新的 config。调用方放在 metadata 里的普通环境字段不保证跨 resume 保留。

## 2. 最小复现

见 [ResumeMetadataProbeTest.java](../src/test/java/io/github/evan_zhao_spec/saa/probes/ResumeMetadataProbeTest.java)：

- 源 config 带 `traceTag = synthetic-tag`；
- 框架常用的 resume 路径是 `RunnableConfig.builder(config).addStateUpdate(...).build()`；
- 探针断言新 config 仍有 `traceTag`，用于锁定当前 1.1.0.0 行为；
- 若在自定义恢复路径中从 checkpoint 重建 config 而忘记 `builder(source)`，metadata 会消失。

## 3. 源码/版本依据

SAA Graph 1.1.0.0：

- `RunnableConfig` 注释写明 metadata 不可变，用于一次运行的环境信息；
- `Builder(RunnableConfig config)` 会复制 metadata；
- `Builder()` 不会复制 metadata；
- 自定义恢复若从空 builder 重建，仅恢复 checkpointId/threadId，就会丢掉普通 metadata。

## 4. 原理

metadata 不属于 `OverAllState`，不写入状态快照；恢复链路只保证框架自身所需的 `STATE_UPDATE`、`HUMAN_FEEDBACK` 等元数据被重新注入。普通业务环境字段若要跨 resume，必须显式复制到新 config，或改放持久化 state。

## 5. 问题边界

- 这是对扩展方的要求，不是所有 resume 路径都丢 metadata。
- 使用 `RunnableConfig.builder(sourceConfig)` 的路径会保留 metadata。
- 需要跨 resume 参与业务决策的数据应放持久化 state，不应放 metadata。

## 6. 修复方式

框架侧：在 checkpoint 中保存一份不可变 metadata，并在 resume 时合并回 config。

应用侧：恢复时显式 `builder(source).addStateUpdate(...)`；关键字段写入持久化 state。

## 7. 示例代码

见 [ResumeMetadataExample.java](../src/main/java/io/github/evan_zhao_spec/saa/examples/ResumeMetadataExample.java)：展示 `builder(source)` 保留 metadata，以及把关键字段写入 state 的落地方式。

## 8. 守卫测试

`ResumeMetadataProbeTest`：

1. `builder(source).addStateUpdate(...)` 保留自定义 metadata；
2. `builder().checkPointId(...)` 不保留自定义 metadata，说明风险来源。

## 9. 版本与退役/升级检查

`STATE_UPDATE` 元数据键在 `1.0.0.4` 未观察到，在 `1.1.0.0`–`1.1.2.3` 存在；本探针只在 `1.1.0.0` 执行。若框架未来把 metadata 纳入 checkpoint，第一条仍成立；第二条应改为「框架自动恢复」。届时删除应用侧显式复制逻辑。
