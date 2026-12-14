package io.github.evan_zhao_spec.saa.examples;

import com.alibaba.cloud.ai.graph.CompileConfig;
import com.alibaba.cloud.ai.graph.CompiledGraph;
import com.alibaba.cloud.ai.graph.GraphLifecycleListener;
import com.alibaba.cloud.ai.graph.KeyStrategyFactory;
import com.alibaba.cloud.ai.graph.NodeOutput;
import com.alibaba.cloud.ai.graph.OverAllState;
import com.alibaba.cloud.ai.graph.RunnableConfig;
import com.alibaba.cloud.ai.graph.StateGraph;
import com.alibaba.cloud.ai.graph.action.AsyncNodeActionWithConfig;
import com.alibaba.cloud.ai.graph.checkpoint.config.SaverConfig;
import com.alibaba.cloud.ai.graph.checkpoint.savers.MemorySaver;
import com.alibaba.cloud.ai.graph.exception.GraphStateException;
import com.alibaba.cloud.ai.graph.state.strategy.AppendStrategy;
import com.alibaba.cloud.ai.graph.state.strategy.ReplaceStrategy;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import static com.alibaba.cloud.ai.graph.StateGraph.END;
import static com.alibaba.cloud.ai.graph.StateGraph.START;

public final class WhyMetadataContextStateExample {

    public static final String TRACE_ID = "traceId";
    public static final String USER_ID = "userId";
    public static final String LISTENER_CONTEXT = "listenerContext";
    public static final String NODE_CONTEXT_RELAY = "nodeContextRelay";
    public static final String NOTES = "notes";
    public static final String FINAL_NOTE = "finalNote";

    public static final String TRACE_VALUE = "trace-xyz";
    public static final String USER_VALUE = "user-42";
    public static final String LISTENER_VALUE = "listener-" + TRACE_VALUE;
    public static final String NODE_RELAY_VALUE = "relay-once";

    private WhyMetadataContextStateExample() {
    }

    public static KeyStrategyFactory keyStrategies() {
        return () -> Map.of(
                USER_ID, new ReplaceStrategy(),
                LISTENER_CONTEXT, new ReplaceStrategy(),
                NODE_CONTEXT_RELAY, new ReplaceStrategy(),
                NOTES, new AppendStrategy(),
                FINAL_NOTE, new ReplaceStrategy()
        );
    }

    public static final class TraceListener implements GraphLifecycleListener {

        private final List<String> traces = new ArrayList<>();

        @Override
        public void before(String nodeId, Map<String, Object> state, RunnableConfig config, Long curTime) {
            traces.add(String.valueOf(config.metadata(TRACE_ID).orElse("")));
        }

        public List<String> traces() {
            return traces;
        }
    }

    public static StateGraph graph() throws GraphStateException {
        StateGraph graph = new StateGraph("why-metadata-context-state", keyStrategies());

        graph.addNode("write", (AsyncNodeActionWithConfig) (state, config) -> {
            Map<String, Object> update = new HashMap<>();
            update.put(LISTENER_CONTEXT, state.value(LISTENER_CONTEXT, String.class).orElse(""));
            config.context().put("relay", NODE_RELAY_VALUE);
            update.put(NOTES, List.of("note-written"));
            return CompletableFuture.completedFuture(update);
        });

        graph.addNode("read", (AsyncNodeActionWithConfig) (state, config) -> {
            Map<String, Object> update = new HashMap<>();
            update.put(NODE_CONTEXT_RELAY, String.valueOf(config.context().getOrDefault("relay", "")));
            update.put(FINAL_NOTE, state.value(USER_ID, String.class).orElse("")
                    + ":" + state.value(NOTES, List.class).orElse(List.of()));
            return CompletableFuture.completedFuture(update);
        });

        graph.addEdge(START, "write");
        graph.addEdge("write", "read");
        graph.addEdge("read", END);
        return graph;
    }

    public static CompiledGraph compiledGraph(MemorySaver saver, GraphLifecycleListener listener)
            throws GraphStateException {
        CompileConfig compileConfig = CompileConfig.builder()
                .recursionLimit(25)
                .saverConfig(SaverConfig.builder().register(saver).build())
                .withLifecycleListener(listener)
                .build();
        return graph().compile(compileConfig);
    }

    public static RunnableConfig config() {
        RunnableConfig config = RunnableConfig.builder()
                .threadId("session-why")
                .addMetadata(TRACE_ID, TRACE_VALUE)
                .build();
        config.context().put("callerOnly", "visible-inside-run");
        return config;
    }

    public static Map<String, Object> inputsWithoutUserId() {
        return Map.of(USER_ID, USER_VALUE);
    }

    public static OverAllState run(CompiledGraph compiled, RunnableConfig config) {
        NodeOutput last = compiled.stream(inputsWithoutUserId(), config).blockLast();
        return last.state();
    }

    public static RunnableConfig resumeConfig(RunnableConfig source) {
        return RunnableConfig.builder(source)
                .checkPointId("synthetic-checkpoint")
                .addStateUpdate(Map.of(USER_ID, "user-resumed"))
                .build();
    }
}
