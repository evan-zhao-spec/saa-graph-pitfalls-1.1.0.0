package io.github.evan_zhao_spec.saa.examples;

import com.alibaba.cloud.ai.graph.OverAllState;
import com.alibaba.cloud.ai.graph.KeyStrategyFactory;
import com.alibaba.cloud.ai.graph.state.ReplaceAllWith;
import com.alibaba.cloud.ai.graph.state.strategy.AppendStrategy;

import java.util.List;
import java.util.Map;

public final class AppendVsReplaceExample {

    private AppendVsReplaceExample() {
    }

    private static final KeyStrategyFactory KEYS = () -> Map.of("messages", new AppendStrategy());

    public static Map<String, Object> append(List<String> previous, List<String> added) {
        return OverAllState.updateState(Map.of("messages", previous), Map.of("messages", added), KEYS.apply());
    }

    public static Map<String, Object> replaceWithSummary(List<String> previous, String summary) {
        return OverAllState.updateState(Map.of("messages", previous),
                Map.of("messages", ReplaceAllWith.of(List.of(summary))), KEYS.apply());
    }
}
