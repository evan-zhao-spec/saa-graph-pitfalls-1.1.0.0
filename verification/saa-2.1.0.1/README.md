# SAA 2.1.0.1 对照验证

本模块把主仓库 1.1.0.0 的探针复制到 `2.1.0.1` 依赖下执行，用来验证版本边界。

```bash
mvn test -DtrimStackTrace=false
```

预期：11 例，3 个预期失败。

- `KeyStrategyProbeTest.withoutParentDeclarationLastSubgraphWins`：2.1.0.1 保留首个声明，不再复现 1.1.0.0 的末位覆盖。
- `KeyStrategyProbeTest.earlierSubgraphUniqueKeyStrategyIsDropped`：2.1.0.1 保留靠前子图独有键，不再复现 1.1.0.0 的整表丢失。
- `HookScopeProbeTest.flowAgentDoesNotDeclareHookField`：2.1.0.1 的 `FlowAgent` 已有 hooks 字段。
