# F7：`ReplaceStrategy` 跨轮不清零（SAA 1.1.0.0）

## 1. 现象

`ReplaceStrategy` 只保证同一次 `updateState` 覆盖，不保证同一 thread 的下一轮请求清除上一轮状态键。上一轮的 `intent`/`finalReply` 等会残留。

## 2. 最小复现

见 [RoundScopedResetProbeTest.java](../src/test/java/io/github/evan_zhao_spec/saa/probes/RoundScopedResetProbeTest.java)：

- 第一轮状态含 `intent` 与 `finalReply`；
- 第二轮只写入 `newKey`；
- 断言旧键仍在；
- 显式写入 `null` 的修复路径会清掉旧键。

## 3. 源码/版本依据

SAA Graph 1.1.0.0 的 `OverAllState.updateState` 只对 `partialState` 中出现的键应用策略；未出现的键保持原值。`MARK_FOR_REMOVAL` 才会移除键。

## 4. 原理

Replace 是“键级覆盖”，不是“轮次级生命周期”。跨轮清零属于应用语义，需要显式更新。

## 5. 问题边界

- 这是边界，不是缺陷：框架并没有承诺跨轮自动清零。
- 需要清零的键必须由应用定义生命周期。
- 若使用 `Optional` 语义，写 `null` 比空串更适合表达“本轮无值”。

## 6. 修复方式

应用侧在每轮非 resume 入口对轮次级键统一写 `null`，再合并本轮注入值。

框架侧只有提供“轮次作用域键”语义后，应用补丁才可退役。

## 7. 示例代码

见 [RoundScopedResetExample.java](../src/main/java/io/github/evan_zhao_spec/saa/examples/RoundScopedResetExample.java)：按轮次级键列表先清零再注入。

## 8. 守卫测试

`RoundScopedResetProbeTest` 断言旧键残留，以及显式清零后的结果。

## 9. 版本与退役/升级检查

`1.1.0.0`–`2.1.0.1` 都保留同样的 partial update 语义。框架提供 round-scoped key 后可删除应用侧重置。
