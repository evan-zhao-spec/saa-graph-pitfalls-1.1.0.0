# F4：`CompileConfig` 无防御性拷贝（SAA 1.1.0.0）

## 1. 现象

`CompileConfig.builder(config)` 会复制配置对象，但生命周期监听器队列和 `Store` 引用仍与源配置共享。用同一基础配置构建两份配置并分别添加 listener，两个配置都会看到全部 listener。

## 2. 最小复现

见 [CompileConfigIsolationProbeTest.java](../src/test/java/io/github/evan_zhao_spec/saa/probes/CompileConfigIsolationProbeTest.java)：

- `base = CompileConfig.builder().build()`；
- `left = CompileConfig.builder(base).withLifecycleListener(leftListener).build()`；
- `right = CompileConfig.builder(base).withLifecycleListener(rightListener).build()`；
- 断言 `left.lifecycleListeners()` 同时含 `leftListener` 与 `rightListener`；`right` 也同样。

## 3. 源码/版本依据

SAA Graph 1.1.0.0 的 `CompileConfig(CompileConfig config)`（`CompileConfig.java:331/334`）：

```java
this.lifecycleListeners = config.lifecycleListeners;
this.store = config.store;
```

其余字段多为值或不可变集合；这两处是引用共享。

污染链路：

```text
base.lifecycleListeners 队列
  → builder(base) 只复制引用
  → left/right 的 lifecycleListeners 指向同一队列
  → left.addListener(L) / right.addListener(R)
  → left 和 right 同时看到 L、R
```

## 4. 原理

Builder 看起来提供「从现有配置派生新配置」的隔离语义，但拷贝构造器没有复制可变容器。`Deque<GraphLifecycleListener>` 是共享队列，后续 `offer` 会污染所有派生配置。

## 5. 问题边界

- 只在复用同一个 `CompileConfig` 派生多份配置时暴露。
- 每次都从 `CompileConfig.builder()` 新建时不会暴露。
- listener 队列有容量上限 25，_probe_ 不测试容量边界。

## 6. 修复方式

框架侧：拷贝构造器复制队列，例如 `new LinkedBlockingDeque<>(config.lifecycleListeners)`；`Store` 是否复制取决于其契约，至少不要在文档上暗示隔离。

应用侧：每次从空 builder 构造配置，或用工厂函数按调用生成全新 `CompileConfig`。

## 7. 示例代码

见 [CompileConfigExample.java](../src/main/java/io/github/evan_zhao_spec/saa/examples/CompileConfigExample.java)：用 `Supplier<CompileConfig>` 生成独立配置，避免共享基础对象。

修复装配：

```java
Supplier<CompileConfig> factory = CompileConfigExample.isolatedFactory();
CompileConfig left = factory.get();
CompileConfig right = factory.get();
// left/right 各自新建 LinkedBlockingDeque，互不污染。
```

## 8. 守卫测试

`CompileConfigIsolationProbeTest` 断言派生配置互不影响；修复版用独立 builder。

## 9. 版本与退役/升级检查

抽样显示共享引用在 `1.0.0.4`–`1.1.2.3` 均存在，但本探针只在 `1.1.0.0` 执行。框架修复后，删除应用侧 `Supplier` 或工厂式绕行，并保留隔离断言作为回归守卫。
