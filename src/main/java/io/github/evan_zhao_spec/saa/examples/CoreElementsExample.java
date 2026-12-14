package io.github.evan_zhao_spec.saa.examples;

import com.alibaba.cloud.ai.graph.CompileConfig;
import com.alibaba.cloud.ai.graph.CompiledGraph;
import com.alibaba.cloud.ai.graph.KeyStrategy;
import com.alibaba.cloud.ai.graph.KeyStrategyFactory;
import com.alibaba.cloud.ai.graph.NodeOutput;
import com.alibaba.cloud.ai.graph.OverAllState;
import com.alibaba.cloud.ai.graph.RunnableConfig;
import com.alibaba.cloud.ai.graph.StateGraph;
import com.alibaba.cloud.ai.graph.action.AsyncNodeActionWithConfig;
import com.alibaba.cloud.ai.graph.checkpoint.BaseCheckpointSaver;
import com.alibaba.cloud.ai.graph.checkpoint.config.SaverConfig;
import com.alibaba.cloud.ai.graph.checkpoint.savers.MemorySaver;
import com.alibaba.cloud.ai.graph.exception.GraphStateException;
import com.alibaba.cloud.ai.graph.state.strategy.AppendStrategy;
import com.alibaba.cloud.ai.graph.state.strategy.ReplaceStrategy;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import static com.alibaba.cloud.ai.graph.StateGraph.END;
import static com.alibaba.cloud.ai.graph.StateGraph.START;
import static com.alibaba.cloud.ai.graph.action.AsyncNodeAction.node_async;

public final class CoreElementsExample {

    public static final String INPUT = "input";
    public static final String USER_ID = "userId";
    public static final String TRACE_ID = "traceId";
    public static final String MESSAGES = "messages";
    public static final String ANSWER = "answer";
    public static final String RUN_CONTEXT_TRACE_ID = "runContextTraceId";
    public static final String RUN_ONLY_ONCE = "runOnlyOnce";

    private CoreElementsExample() {
    }

    public static KeyStrategyFactory keyStrategies() {
        return () -> Map.of(
                INPUT, new ReplaceStrategy(),
                USER_ID, new ReplaceStrategy(),
                TRACE_ID, new ReplaceStrategy(),
                MESSAGES, new AppendStrategy(),
                ANSWER, new ReplaceStrategy(),
                RUN_CONTEXT_TRACE_ID, new ReplaceStrategy(),
                RUN_ONLY_ONCE, new ReplaceStrategy()
        );
    }

    public static StateGraph graph() throws GraphStateException {
        StateGraph graph = new StateGraph("core-elements", keyStrategies());

        graph.addNode("inject", (AsyncNodeActionWithConfig) (state, config) -> {
            Map<String, Object> update = new HashMap<>();
            update.put(MESSAGES, List.of("user: " + state.value(INPUT, String.class).orElse("")));
            update.put(RUN_CONTEXT_TRACE_ID, config.metadata(TRACE_ID).orElse(""));
            update.put(RUN_ONLY_ONCE, config.context().compute("n",
                    (key, value) -> value == null ? 1 : ((Integer) value) + 1));
            return CompletableFuture.completedFuture(update);
        });

        graph.addNode("answer", node_async(state -> Map.of(
                ANSWER, "已收到：" + state.value(INPUT, String.class).orElse("")
        )));

        graph.addEdge(START, "inject");
        graph.addEdge("inject", "answer");
        graph.addEdge("answer", END);
        return graph;
    }

    public static CompiledGraph compiledGraph(BaseCheckpointSaver saver) throws GraphStateException {
        CompileConfig compileConfig = CompileConfig.builder()
                .recursionLimit(25)
                .saverConfig(SaverConfig.builder().register(saver).build())
                .build();
        return graph().compile(compileConfig);
    }

    public static CompiledGraph compiledGraph() throws GraphStateException {
        return compiledGraph(MemorySaver.builder().build());
    }

    public static RunnableConfig config() {
        return RunnableConfig.builder()
                .threadId("session-1001")
                .streamMode(CompiledGraph.StreamMode.VALUES)
                .addMetadata(USER_ID, "user-42")
                .addMetadata(TRACE_ID, "trace-abc")
                .build();
    }

    public static Map<String, Object> inputs(RunnableConfig config) {
        Map<String, Object> inputs = new HashMap<>();
        inputs.put(INPUT, "版权登记和存证有什么区别？");
        config.metadata(USER_ID).ifPresent(value -> inputs.put(USER_ID, value));
        config.metadata(TRACE_ID).ifPresent(value -> inputs.put(TRACE_ID, value));
        return inputs;
    }

    public static OverAllState run(CompiledGraph compiled, RunnableConfig config) {
        NodeOutput last = compiled.stream(inputs(config), config).blockLast();
        return last.state();
    }

    public static KeyStrategy messageStrategy() {
        return keyStrategies().apply().get(MESSAGES);
    }
}
