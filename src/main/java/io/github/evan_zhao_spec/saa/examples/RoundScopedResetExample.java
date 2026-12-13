package io.github.evan_zhao_spec.saa.examples;

import com.alibaba.cloud.ai.graph.KeyStrategyFactory;
import com.alibaba.cloud.ai.graph.OverAllState;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class RoundScopedResetExample {

    private RoundScopedResetExample() {
    }

    public static final KeyStrategyFactory KEYS = () -> Map.of();

    public static Map<String, Object> nextRound(Map<String, Object> previous, Map<String, Object> input) {
        Map<String, Object> reset = new LinkedHashMap<>();
        for (String key : List.of("intent", "confirmed", "finalReply")) {
            if (!input.containsKey(key)) {
                reset.put(key, null);
            }
        }
        reset.putAll(input);
        return OverAllState.updateState(previous, reset, KEYS.apply());
    }
}
