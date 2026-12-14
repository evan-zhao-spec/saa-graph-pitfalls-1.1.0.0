# F2a：默认 Jackson 往返类型退化（SAA 1.1.0.0）

## 1. 现象

`SpringAIJacksonStateSerializer` 同一个实例做 `dataToBytes` → `dataFromBytes`，`Long`/枚举/`BigDecimal`/第三方容器（如 `JSONArray`）会退化成 `[类名, 值]` 的通用 `List`，原类型丢失。

## 2. 最小复现

见 [SerializerDriftProbeTest.java](../src/test/java/io/github/evan_zhao_spec/saa/probes/SerializerDriftProbeTest.java) 与 [ContainerTypeProbeTest.java](../src/test/java/io/github/evan_zhao_spec/saa/probes/ContainerTypeProbeTest.java)：

- 输入 `42L`、枚举 `SyntheticEnum.A`、`new BigDecimal("1.23")`、`List.of("a","b")`；
- 用 `SerializerRoundTripExample.roundTrip(...)` 调用 `SpringAIJacksonStateSerializer` 写入再读回；
- 断言 `Long`/枚举/`BigDecimal` 退化成 `[类名, 值]` 形态的 `List`；
- 断言普通 `List<String>` 仍是普通列表。
- 另用 `JSONArray` 验证第三方容器退化成 `[类名, 值]` 形态的通用 `List`。

复现链路：

```text
Map<String,Object>
  → SpringAIJacksonStateSerializer.writeData
  → Jackson DefaultTyping.NON_FINAL 写入 "@class"
  → JacksonStateSerializer.readData 按 Map<String,Object> 读出
  → JacksonDeserializer.deserializeArrayNode 把 "[类名, 值]" 当成普通数组
  → 返回通用 List，原 Java 类型或容器类型丢失
```

## 3. 源码/版本依据

SAA Graph 1.1.0.0：

- `SpringAIJacksonStateSerializer.java:67/96`：使用 `DefaultTyping.NON_FINAL`、`@class` 类型属性。
- `JacksonStateSerializer.java:95/104`：`writeData` 写 JSON，`readData` 按 `Map<String,Object>` 读取。
- `JacksonDeserializer.java:242/354`：`valueFromNode` 把数组节点交给 `deserializeArrayNode`，首项为类名时按类型标签数组处理。
- `StateGraph.java:111/163/170/178`：默认 serializer 是 `SpringAIJacksonStateSerializer`，未显式传入时使用它。

## 4. 原理

Jackson default typing 把非 final 值写成带 `@class` 的 JSON 结构。读回时，通用 Map 反序列化先看到数组节点，`deserializeArrayNode` 没有把 `[类名, 值]` 恢复为原类型，而是返回通用 `List`。Spring AI 消息类型有专门的 handler 和 typeMapper 分支，所以消息能正常还原；非白名单标量与第三方容器退化容易被忽略。

## 5. 问题边界

- 只在状态需要跨 checkpoint 往返且包含 `Long`/枚举/`BigDecimal`/第三方容器时暴露。
- String 与普通 `List<String>` 通常能往返，不能作为充分守卫。
- `JSONArray` 只是第三方容器的代表，不针对特定业务库。

## 6. 修复方式

应用侧：

1. 统一切到 `SpringAIStateSerializer`（std 路径），用 Java 对象流 + serializer mapper 保留类型；
2. 若继续使用 Jackson 路径，则把 state 值限定为 round-trip 安全类型（String/Integer/Double/Boolean/record/容器）。

框架侧：修复 Jackson default typing 与通用 Map 反序列化的类型还原链路。

## 7. 示例代码

见 [SerializerRoundTripExample.java](../src/main/java/io/github/evan_zhao_spec/saa/examples/SerializerRoundTripExample.java)：

- `roundTrip(...)`：缺陷复现，单一 Jackson serializer 自往返；
- `safeRoundTrip(...)`：修复示例，单一 std serializer 自往返，断言 `Long`/枚举/`BigDecimal`/普通 List 原类型保持。第三方容器需在入 state 前转成普通 List/Map，或显式注册类型映射。

```java
Map<String, Object> degraded = SerializerRoundTripExample.roundTrip(data);   // 缺陷
Map<String, Object> preserved = SerializerRoundTripExample.safeRoundTrip(data); // 修复
```

## 8. 守卫测试

`SerializerDriftProbeTest`：

1. `scalarValuesDegradeToTypeTaggedLists`：默认 Jackson 路径下标量退化；
2. `listValuesRemainPlainLists`：普通 List 不退化；
3. `sharedStdSerializerPreservesTypes`：修复路径下测试值原类型保持。

`ContainerTypeProbeTest`：

1. `jsonArrayDegradesToGenericListWithTypeTag`：第三方容器退化为带类名标签的通用 List。

## 9. 版本与退役/升级检查

`1.1.0.0`、`2.0.3.0`、`2.1.0.1` 的 `SpringAIJacksonStateSerializer` 仍使用 `DefaultTyping.NON_FINAL`。框架修复 Jackson 类型还原后，删除 `scalarValuesDegradeToTypeTaggedLists` 与 `jsonArrayDegradesToGenericListWithTypeTag`，保留 `sharedStdSerializerPreservesTypes` 作为正向回归。
