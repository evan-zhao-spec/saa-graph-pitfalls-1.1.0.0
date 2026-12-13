package io.github.evan_zhao_spec.saa.examples;

import com.alibaba.cloud.ai.graph.KeyStrategyFactory;
import com.alibaba.cloud.ai.graph.StateGraph;
import com.alibaba.cloud.ai.graph.exception.GraphStateException;
import com.alibaba.cloud.ai.graph.state.strategy.AppendStrategy;

import static com.alibaba.cloud.ai.graph.StateGraph.END;
import static com.alibaba.cloud.ai.graph.StateGraph.START;
import static com.alibaba.cloud.ai.graph.action.AsyncNodeAction.node_async;

public final class KeyStrategyExample {

    private KeyStrategyExample() {
    }

    public static StateGraph parentWithExplicitStrategy() throws GraphStateException {
        KeyStrategyFactory parentKeys = () -> java.util.Map.of("shared", new AppendStrategy());
        StateGraph parent = new StateGraph("parent", parentKeys);
        parent.addNode("first", child("first"));
        parent.addNode("second", child("second"));
        parent.addEdge(START, "first");
        parent.addEdge("first", "second");
        parent.addEdge("second", END);
        return parent;
    }

    private static StateGraph child(String name) throws GraphStateException {
        KeyStrategyFactory childKeys = () -> java.util.Map.of("shared", name.equals("first")
                ? new AppendStrategy()
                : new com.alibaba.cloud.ai.graph.state.strategy.ReplaceStrategy());
        StateGraph child = new StateGraph(name, childKeys);
        child.addNode(name, node_async(state -> java.util.Map.of("shared", name)));
        child.addEdge(START, name);
        child.addEdge(name, END);
        return child;
    }
}
