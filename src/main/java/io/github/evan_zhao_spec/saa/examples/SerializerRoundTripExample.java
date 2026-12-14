package io.github.evan_zhao_spec.saa.examples;

import com.alibaba.cloud.ai.graph.OverAllState;
import com.alibaba.cloud.ai.graph.serializer.std.SpringAIStateSerializer;
import com.alibaba.cloud.ai.graph.serializer.plain_text.jackson.SpringAIJacksonStateSerializer;

import java.util.Map;

public final class SerializerRoundTripExample {

    private SerializerRoundTripExample() {
    }

    public static Map<String, Object> safeRoundTrip(Map<String, Object> data) throws Exception {
        SpringAIStateSerializer serializer = new SpringAIStateSerializer(OverAllState::new);
        return serializer.dataFromBytes(serializer.dataToBytes(data));
    }

    public static Map<String, Object> roundTrip(Map<String, Object> data) throws Exception {
        SpringAIJacksonStateSerializer serializer = new SpringAIJacksonStateSerializer(OverAllState::new);
        return serializer.dataFromBytes(serializer.dataToBytes(data));
    }
}
