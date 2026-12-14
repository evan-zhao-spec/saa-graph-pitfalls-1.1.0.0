# F13：Hook 覆盖范围（SAA 1.1.0.0）

## 1. 现象

Hook 只在 `ReactAgent.initGraph()` 内注册为图节点。`FlowAgent` 用 `FlowGraphBuildingStrategy.addSubAgentNode(...)` 把子 Agent 作为 `AgentSubGraphNode` 挂到父图；父图本身不重放子 Agent 的 Hook 节点。

这是**框架边界**，不是 bug。

## 2. 最小复现

见 [HookScopeProbeTest.java](../src/test/java/io/github/evan_zhao_spec/saa/probes/HookScopeProbeTest.java)：

- `HookPositions` 注解和 `Hook.getHookPositions()` 决定 Hook 落在 `BEFORE_AGENT` / `AFTER_AGENT` / `BEFORE_MODEL` / `AFTER_MODEL`；
- `ReactAgent` 源码在 `initGraph()` 中按位置把 Hook 加入自己的 `StateGraph`；
- `FlowAgent` 源码没有 hook 字段或注册逻辑，只构建父图并挂子 Agent 节点。

该探针是源码结构与注册语义探针，不启动模型。

## 3. 源码/版本依据

SAA Agent Framework 1.1.0.0（版本边界很重要）：

- `Hook.java:52/59`：`getHookPositions()` 读取 `@HookPositions`，默认 `AgentHook` 为 `BEFORE_AGENT`/`AFTER_AGENT`。
- `ReactAgent.java:254`：`initGraph()` 按四个 HookPosition 把 Hook 加入自己的图。
- `FlowAgent.java:31`：1.1.0.0 的 `FlowAgent` 没有 hooks 字段。
- `FlowGraphBuildingStrategy.java:142`：`addSubAgentNode(...)` 把子 Agent 作为父图节点挂入，不重放子 Agent 的 Hook 节点。

覆盖链路：

```text
ReactAgent + Hook(BEFORE_MODEL)
  → ReactAgent.initGraph() 注册 Hook 节点
  → Hook 在该 Agent 内触发

FlowAgent + 子 ReactAgent(Hook)
  → FlowGraphBuildingStrategy.addSubAgentNode(subAgent, graph)
  → 父图只看到子 Agent 节点
  → 子 Agent Hook 不自动成为父图节点
```
- 抽样中 `1.1.2.x` 的 `FlowAgent` 已有 `hooks` 字段并传入 `FlowGraphBuilder.FlowGraphConfig`，因此本条不能外推为 1.x 通用。

## 4. 原理

Hook 的生命周期是 ReactAgent 内部图的一部分。FlowAgent 负责跨 Agent 编排，不负责重放每个子 Agent 的内部图节点。因此，父级编排决策、路由、汇聚、中断等不属于 Hook 覆盖范围。

## 5. 问题边界

- Hook 覆盖单个 ReactAgent 的 agent/model 位置。
- Hook 不自动覆盖 FlowAgent 的父级编排节点。
- 探针只验证 Hook 位置注册契约与 FlowAgent 字段结构，不启动模型、不做网络调用。
- 需要父级拦截时，应使用 Flow 层扩展点或显式父节点，而不是给子 Agent 挂 Hook 后期待父级触发。

## 6. 修复方式

不适用。正确做法是明确分层：

- Agent 内策略（模型前后、消息改写、PII 检测）用 Hook；
- 跨 Agent 编排、路由、汇聚、预算与终态决策用 Flow/Graph 节点或 Interceptor；
- 文档和代码命名不要混用「Hook 覆盖全流程」这类表述。

## 7. 示例代码

见 [HookBoundaryExample.java](../src/main/java/io/github/evan_zhao_spec/saa/examples/HookBoundaryExample.java)：用一个枚举展示四类 Hook 位置，并说明 Flow 层需要显式节点。

## 8. 守卫测试

`HookScopeProbeTest` 断言：

1. 自定义 Hook 的位置来自 `@HookPositions`；
2. `FlowAgent` 类没有 hooks 字段；
3. `ReactAgent` 内部持有私有 `hooks` 列表，`Builder` 负责收集 hooks；Hook 注册发生在 `ReactAgent.initGraph()` 内，符合「Hook 属于 ReactAgent 构建期」的边界。

## 9. 退役/升级检查

1.1.2.x 已观察到 FlowAgent hooks 字段。升级到该线后必须重新确认 Hook 的实际注册位置与覆盖范围；本条只在 1.1.0.0 成立。若未来 FlowAgent 原生支持父级 Hook，应新增字段和注册测试；本条改为「已支持」并删除边界说明。
