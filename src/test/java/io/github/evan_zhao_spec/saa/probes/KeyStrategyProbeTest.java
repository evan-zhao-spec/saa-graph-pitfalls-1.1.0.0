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
        KeyStrategyFactory keys = () -> Map.of("shared", strategy);
        StateGraph child = new StateGraph(name, keys);
        child.addNode(name, node_async(state -> Map.of("shared", name)));
        child.addEdge(START, name);
        child.addEdge(name, END);
        return child;
    }
}
