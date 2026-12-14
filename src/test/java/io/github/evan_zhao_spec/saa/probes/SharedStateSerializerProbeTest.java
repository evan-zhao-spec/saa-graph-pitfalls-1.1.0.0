package io.github.evan_zhao_spec.saa.probes;

import com.alibaba.cloud.ai.graph.StateGraph;
import com.alibaba.cloud.ai.graph.serializer.StateSerializer;
import com.alibaba.cloud.ai.graph.serializer.check_point.CheckPointSerializer;
import io.github.evan_zhao_spec.saa.examples.SharedStateSerializerExample;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SharedStateSerializerProbeTest {

    enum SyntheticEnum { A }

    @Test
    void graphAndSaverShareOneStateSerializer() {
        StateSerializer serializer = SharedStateSerializerExample.sharedStateSerializer();
        StateGraph graph = new StateGraph("shared-serializer", () -> Map.of(), serializer);
        CheckPointSerializer checkpointSerializer =
                SharedStateSerializerExample.sharedCheckpointSerializer(serializer);

        assertSame(serializer, graph.getStateSerializer());
        assertNotNull(checkpointSerializer);
    }

    @Test
    void checkpointRoundTripPreservesTypes() throws Exception {
        StateSerializer serializer = SharedStateSerializerExample.sharedStateSerializer();
        CheckPointSerializer checkpointSerializer =
                SharedStateSerializerExample.sharedCheckpointSerializer(serializer);
        var checkpoint = SharedStateSerializerExample.checkpointWith(Map.of(
                "count", 7,
                "text", "ok"));

        byte[] bytes = SharedStateSerializerExample.checkpointBytes(checkpointSerializer, checkpoint);
        var restored = SharedStateSerializerExample.readCheckpoint(checkpointSerializer, bytes);

        assertEquals(checkpoint.getId(), restored.getId());
        assertEquals("gate", restored.getNodeId());
        assertEquals("answer", restored.getNextNodeId());
        assertEquals(7, restored.getState().get("count"));
        assertEquals("ok", restored.getState().get("text"));
    }

    @Test
    void splitSerializerConfigFailsCheckpointRecovery() {
        StateSerializer jackson = SharedStateSerializerExample.jacksonStateSerializer();
        StateSerializer std = SharedStateSerializerExample.stdStateSerializer();

        String jacksonToStd = SharedStateSerializerExample.readWithOtherSerializer(jackson, std);
        String stdToJackson = SharedStateSerializerExample.readWithOtherSerializer(std, jackson);

        assertTrue(jacksonToStd.endsWith("EOFException"), jacksonToStd);
        assertTrue(stdToJackson.contains("JsonParseException"), stdToJackson);
    }
}
