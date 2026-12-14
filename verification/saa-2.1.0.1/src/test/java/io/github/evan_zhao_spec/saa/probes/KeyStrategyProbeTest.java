package io.github.evan_zhao_spec.saa.probes;

import com.alibaba.cloud.ai.graph.CompiledGraph;
import com.alibaba.cloud.ai.graph.KeyStrategyFactory;
import com.alibaba.cloud.ai.graph.StateGraph;
import com.alibaba.cloud.ai.graph.state.strategy.AppendStrategy;
import com.alibaba.cloud.ai.graph.state.strategy.ReplaceStrategy;
import io.github.evan_zhao_spec.saa.examples.KeyStrategyExample;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static com.alibaba.cloud.ai.graph.StateGraph.END;
import static com.alibaba.cloud.ai.graph.StateGraph.START;
import static com.alibaba.cloud.ai.graph.action.AsyncNodeAction.node_async;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

class KeyStrategyProbeTest {

    @Test
    void withoutParentDeclarationLastSubgraphWins() throws Exception {
        CompiledGraph compiled = parentWithoutExplicitStrategy().compile();

        assertInstanceOf(ReplaceStrategy.class, compiled.getKeyStrategyMap().get("shared"));
    }

    @Test
    void parentDeclarationIsNotOverriddenBySubgraphs() throws Exception {
        CompiledGraph compiled = KeyStrategyExample.parentWithExplicitStrategy().compile();

        assertInstanceOf(AppendStrategy.class, compiled.getKeyStrategyMap().get("shared"));
    }

    @Test
    void earlierSubgraphUniqueKeyStrategyIsDropped() throws Exception {
        CompiledGraph compiled = parentWithDistinctKeys().compile();

        assertFalse(compiled.getKeyStrategyMap().containsKey("firstOnly"));
        assertInstanceOf(ReplaceStrategy.class, compiled.getKeyStrategyMap().get("secondOnly"));
    }

    private static StateGraph parentWithoutExplicitStrategy() throws Exception {
        StateGraph parent = new StateGraph("parent", () -> Map.of());
        parent.addNode("first", child("first", new AppendStrategy()));
        parent.addNode("second", child("second", new ReplaceStrategy()));
        parent.addEdge(START, "first");
        parent.addEdge("first", "second");
        parent.addEdge("second", END);
        return parent;
    }

    private static StateGraph child(String name, com.alibaba.cloud.ai.graph.KeyStrategy strategy) throws Exception {
        return child(name, "shared", strategy);
    }

    private static StateGraph parentWithDistinctKeys() throws Exception {
        StateGraph parent = new StateGraph("parent-distinct", () -> Map.of());
        parent.addNode("first", child("first", "firstOnly", new AppendStrategy()));
        parent.addNode("second", child("second", "secondOnly", new ReplaceStrategy()));
        parent.addEdge(START, "first");
        parent.addEdge("first", "second");
        parent.addEdge("second", END);
        return parent;
    }

    private static StateGraph child(String name, String key, com.alibaba.cloud.ai.graph.KeyStrategy strategy)
            throws Exception {
        KeyStrategyFactory keys = () -> Map.of(key, strategy);
        StateGraph child = new StateGraph(name, keys);
        child.addNode(name, node_async(state -> Map.of(key, name)));
        child.addEdge(START, name);
        child.addEdge(name, END);
        return child;
    }
}
