package io.github.evan_zhao_spec.saa.probes;

import com.alibaba.cloud.ai.graph.OverAllState;
import io.github.evan_zhao_spec.saa.examples.RoundScopedResetExample;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class RoundScopedResetProbeTest {

    @Test
    void replaceStrategyDoesNotClearKeysAcrossRounds() {
        Map<String, Object> first = Map.of("intent", "query", "finalReply", "old");
        Map<String, Object> result = OverAllState.updateState(first, Map.of("newKey", "value"),
                RoundScopedResetExample.KEYS.apply());

        assertEquals("query", result.get("intent"));
        assertEquals("old", result.get("finalReply"));
        assertEquals("value", result.get("newKey"));
    }

    @Test
    void explicitNullClearsRoundScopedKeys() {
        Map<String, Object> first = Map.of("intent", "query", "finalReply", "old");
        Map<String, Object> result = RoundScopedResetExample.nextRound(first, Map.of("intent", "write"));

        assertEquals("write", result.get("intent"));
        assertFalse(result.containsKey("finalReply"));
        assertFalse(result.containsKey("missing"));
    }
}
