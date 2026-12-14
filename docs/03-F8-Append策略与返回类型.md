# F8：Append 策略与压缩返回类型（SAA 1.1.0.0）

## 1. 现象

状态键配成 `AppendStrategy` 后，节点直接返回 `List<Message>` 会被追加，而不是替换。压缩节点若想用短摘要替换历史，必须返回 `ReplaceAllWith`，否则旧消息仍在状态中。

## 2. 最小复现

见 [AppendVsReplaceProbeTest.java](../src/test/java/io/github/evan_zhao_spec/saa/probes/AppendVsReplaceProbeTest.java)：

- `messages` 键配 `AppendStrategy`；
- 初始 state 有 `m1`/`m2`；
- 节点返回 `List.of(m3)` 后，`messages` 变成 `m1,m2,m3`；
- 节点返回 `ReplaceAllWith.of(List.of(summary))` 后，`messages` 只剩 `summary`。

## 3. 源码/版本依据

SAA Graph 1.1.0.0：

- `AppendStrategy.java:31/43/48`：`AppendStrategy.apply` 先判断 `newValue instanceof ReplaceAllWith`，命中则直接返回新内容；否则把 List/数组/Collection 展开追加。
- `ReplaceAllWith.of(...)` 是框架提供的 append channel 覆盖入口。

状态合并链路：

```text
state.messages = [m1, m2]
  → 节点返回 List.of(m3)
  → AppendStrategy 追加
  → [m1, m2, m3]

state.messages = [m1, m2]
  → 节点返回 ReplaceAllWith.of(List.of(summary))
  → AppendStrategy 直接替换
  → [summary]
```

## 4. 原理

Append channel 的合并语义是「事件流累加」。压缩属于状态重写，必须显式选择 replace 语义；若沿用 append 返回类型，压缩结果会追加到原历史，形成「越压越长」。

## 5. 问题边界

- `AppendStrategy` 对 `List` 追加、对 `ReplaceAllWith` 替换，都符合它的公开语义；本条记录的是「压缩节点误用 append 返回类型」的易误用边界，不是框架行为错误。
- 只在压缩/截断/重写节点把结果写回 append 键时暴露。
- 普通追加节点返回 `List` 是正确用法。
- `ReplaceStrategy` 或普通 replace 键不受影响。

## 6. 修复方式

框架侧：文档层面强化 append 键的 replace 用法，或在 Compaction 节点内封装返回 `ReplaceAllWith`。

应用侧：所有压缩写入统一返回 `ReplaceAllWith.of(summaryMessages)`，并加断言检查旧消息不再出现。

## 7. 示例代码

见 [AppendVsReplaceExample.java](../src/main/java/io/github/evan_zhao_spec/saa/examples/AppendVsReplaceExample.java)：用 `OverAllState.updateState` 演示两种返回值的差异，不依赖模型。

修复写入：

```java
return Map.of("messages", ReplaceAllWith.of(List.of(summary)));
// 不能用 return Map.of("messages", List.of(summary))，那会追加而不是替换。
```

## 8. 守卫测试

`AppendVsReplaceProbeTest` 断言：

1. 返回 `List` 时旧消息保留；
2. 返回 `ReplaceAllWith` 时旧消息消失。

## 9. 版本与退役/升级检查

`ReplaceAllWith` 分支在 `1.0.0.4` 未观察到，在 `1.1.0.0`–`1.1.2.3` 存在；本探针只在 `1.1.0.0` 执行。若框架新增压缩原语并保证 replace 语义，应用侧 `ReplaceAllWith` 包装可移除；保留「旧消息不可见」断言。
