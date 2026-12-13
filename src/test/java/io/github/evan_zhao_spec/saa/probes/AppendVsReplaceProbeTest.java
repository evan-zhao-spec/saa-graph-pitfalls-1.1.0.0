package io.github.evan_zhao_spec.saa.probes;

import io.github.evan_zhao_spec.saa.examples.AppendVsReplaceExample;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AppendVsReplaceProbeTest {

    @Test
    void listReturnAppendsToAppendChannel() {
        Map<String, Object> result = AppendVsReplaceExample.append(List.of("m1", "m2"), List.of("m3"));

        assertEquals(List.of("m1", "m2", "m3"), result.get("messages"));
    }

    @Test
    void replaceAllWithReplacesAppendChannel() {
        Map<String, Object> result = AppendVsReplaceExample.replaceWithSummary(List.of("m1", "m2"), "summary");

        assertEquals(List.of("summary"), result.get("messages"));
    }
}
