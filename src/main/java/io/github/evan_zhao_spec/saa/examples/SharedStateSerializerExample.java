package io.github.evan_zhao_spec.saa.examples;

import com.alibaba.cloud.ai.graph.OverAllState;
import com.alibaba.cloud.ai.graph.serializer.StateSerializer;
import com.alibaba.cloud.ai.graph.serializer.check_point.CheckPointSerializer;
import com.alibaba.cloud.ai.graph.serializer.plain_text.jackson.SpringAIJacksonStateSerializer;
import com.alibaba.cloud.ai.graph.serializer.std.SpringAIStateSerializer;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.util.Map;

public final class SharedStateSerializerExample {

    private SharedStateSerializerExample() {
    }

    public static StateSerializer sharedStateSerializer() {
        return new SpringAIStateSerializer(OverAllState::new);
    }

    public static StateSerializer jacksonStateSerializer() {
        return new SpringAIJacksonStateSerializer(OverAllState::new);
    }

    public static StateSerializer stdStateSerializer() {
        return new SpringAIStateSerializer(OverAllState::new);
    }

    public static CheckPointSerializer sharedCheckpointSerializer(StateSerializer stateSerializer) {
        return new CheckPointSerializer(stateSerializer);
    }

    public static byte[] checkpointBytes(CheckPointSerializer serializer,
                                         com.alibaba.cloud.ai.graph.checkpoint.Checkpoint checkpoint) throws Exception {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ObjectOutputStream output = new ObjectOutputStream(bytes)) {
            serializer.write(checkpoint, output);
            output.flush();
        }
        return bytes.toByteArray();
    }

    public static com.alibaba.cloud.ai.graph.checkpoint.Checkpoint readCheckpoint(
            CheckPointSerializer serializer, byte[] bytes) throws Exception {
        try (ObjectInputStream input = new ObjectInputStream(new ByteArrayInputStream(bytes))) {
            return serializer.read(input);
        }
    }

    public static com.alibaba.cloud.ai.graph.checkpoint.Checkpoint checkpointWith(Map<String, Object> data) {
        return com.alibaba.cloud.ai.graph.checkpoint.Checkpoint.builder()
                .state(data)
                .nodeId("gate")
                .nextNodeId("answer")
                .build();
    }

    public static String readWithOtherSerializer(StateSerializer writeSerializer,
                                                 StateSerializer readSerializer) {
        CheckPointSerializer writer = new CheckPointSerializer(writeSerializer);
        CheckPointSerializer reader = new CheckPointSerializer(readSerializer);
        try {
            byte[] bytes = checkpointBytes(writer, checkpointWith(Map.of("count", 7)));
            readCheckpoint(reader, bytes);
            return "OK";
        } catch (Exception exception) {
            return exception.getClass().getName();
        }
    }
}
