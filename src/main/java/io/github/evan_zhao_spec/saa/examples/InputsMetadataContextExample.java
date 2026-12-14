package io.github.evan_zhao_spec.saa.examples;

import com.alibaba.cloud.ai.graph.CompileConfig;
import com.alibaba.cloud.ai.graph.CompiledGraph;
import com.alibaba.cloud.ai.graph.KeyStrategyFactory;
import com.alibaba.cloud.ai.graph.NodeOutput;
import com.alibaba.cloud.ai.graph.OverAllState;
import com.alibaba.cloud.ai.graph.RunnableConfig;
import com.alibaba.cloud.ai.graph.StateGraph;
import com.alibaba.cloud.ai.graph.action.AsyncNodeActionWithConfig;
import com.alibaba.cloud.ai.graph.checkpoint.config.SaverConfig;
import com.alibaba.cloud.ai.graph.checkpoint.savers.MemorySaver;
import com.alibaba.cloud.ai.graph.exception.GraphStateException;
import com.alibaba.cloud.ai.graph.state.strategy.ReplaceStrategy;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import static com.alibaba.cloud.ai.graph.StateGraph.END;
import static com.alibaba.cloud.ai.graph.StateGraph.START;

public final class InputsMetadataContextExample {

    public static final String INPUT = "input";
    public static final String USER_ID = "userId";
    public static final String METADATA_SEEN_BY_NODE = "metadataSeenByNode";
    public static final String STATE_SEEN_BY_NODE = "stateSeenByNode";
    public static final String CALLER_CONTEXT_SEEN_BY_NODE = "callerContextSeenByNode";
    public static final String CONTEXT_RELAYED = "contextRelayed";

    public static final String META_USER_ID = "user-42";
    public static final String CALLER_CONTEXT_TOKEN = "caller-token";
    public static final String NODE_CONTEXT_TOKEN = "node-token";

    private InputsMetadataContextExample() {
    }

    public static KeyStrategyFactory keyStrategies() {
        return () -> Map.of(
                INPUT, new ReplaceStrategy(),
                USER_ID, new ReplaceStrategy(),
                METADATA_SEEN_BY_NODE, new ReplaceStrategy(),
                STATE_SEEN_BY_NODE, new ReplaceStrategy(),
                CALLER_CONTEXT_SEEN_BY_NODE, new ReplaceStrategy(),
                CONTEXT_RELAYED, new ReplaceStrategy()
        );
    }

    public static StateGraph graph() throws GraphStateException {
        StateGraph graph = new StateGraph("inputs-metadata-context", keyStrategies());

        graph.addNode("inspect", (AsyncNodeActionWithConfig) (state, config) -> {
            Map<String, Object> update = new HashMap<>();
            update.put(METADATA_SEEN_BY_NODE, config.metadata(USER_ID).orElse(""));
            update.put(STATE_SEEN_BY_NODE, state.value(USER_ID, String.class).orElse(""));
            update.put(CALLER_CONTEXT_SEEN_BY_NODE,
                    String.valueOf(config.context().getOrDefault("callerToken", "")));
            config.context().put("nodeToken", NODE_CONTEXT_TOKEN);
            return CompletableFuture.completedFuture(update);
        });

        graph.addNode("relay", (AsyncNodeActionWithConfig) (state, config) -> {
            Map<String, Object> update = new HashMap<>();
            update.put(CONTEXT_RELAYED,
                    String.valueOf(config.context().getOrDefault("nodeToken", "")));
            return CompletableFuture.completedFuture(update);
        });

        graph.addEdge(START, "inspect");
        graph.addEdge("inspect", "relay");
        graph.addEdge("relay", END);
        return graph;
    }

    public static CompiledGraph compiledGraph(MemorySaver saver) throws GraphStateException {
        CompileConfig compileConfig = CompileConfig.builder()
                .recursionLimit(25)
                .saverConfig(SaverConfig.builder().register(saver).build())
                .build();
        return graph().compile(compileConfig);
    }

    public static RunnableConfig config(String threadId) {
        RunnableConfig config = RunnableConfig.builder()
                .threadId(threadId)
                .addMetadata(USER_ID, META_USER_ID)
                .build();
        config.context().put("callerToken", CALLER_CONTEXT_TOKEN);
        return config;
    }

    public static Map<String, Object> inputsWithoutInjectedUserId(String question) {
        return Map.of(INPUT, question);
    }

    public static Map<String, Object> inputsWithInjectedUserId(RunnableConfig config, String question) {
        Map<String, Object> inputs = new HashMap<>();
        inputs.put(INPUT, question);
        config.metadata(USER_ID).ifPresent(value -> inputs.put(USER_ID, value));
        return inputs;
    }

    public static OverAllState run(CompiledGraph compiled, RunnableConfig config, Map<String, Object> inputs) {
        NodeOutput last = compiled.stream(inputs, config).blockLast();
        return last.state();
    }
}
