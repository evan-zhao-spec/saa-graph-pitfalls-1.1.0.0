package io.github.evan_zhao_spec.saa.examples;

import com.alibaba.cloud.ai.graph.CompileConfig;
import com.alibaba.cloud.ai.graph.GraphLifecycleListener;
import com.alibaba.cloud.ai.graph.StateGraph;
import com.alibaba.cloud.ai.graph.exception.GraphStateException;

import java.util.Map;

import static com.alibaba.cloud.ai.graph.StateGraph.END;
import static com.alibaba.cloud.ai.graph.StateGraph.START;

public final class InterruptCompletionExample {

    private InterruptCompletionExample() {
    }

    public static CompiledGraphWithListener graphWithSuspendCompletion(GraphLifecycleListener listener)
            throws GraphStateException {
        StateGraph graph = new StateGraph("interrupt-boundary", () -> Map.of());
        graph.addNode("gate", state -> java.util.concurrent.CompletableFuture.completedFuture(Map.of("v", 1)));
        graph.addEdge(START, "gate");
        graph.addEdge("gate", END);
        return new CompiledGraphWithListener(
                graph.compile(CompileConfig.builder()
                        .withLifecycleListener(listener)
                        .interruptBefore("gate")
                        .build()), listener);
    }

    public record CompiledGraphWithListener(com.alibaba.cloud.ai.graph.CompiledGraph graph,
                                            GraphLifecycleListener listener) {
    }
}
