package io.github.evan_zhao_spec.saa.probes;

import io.github.evan_zhao_spec.saa.examples.ContainerTypeExample;
import io.github.evan_zhao_spec.saa.examples.SerializerRoundTripExample;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

class ContainerTypeProbeTest {

    @Test
    void jsonArrayDegradesToGenericListWithTypeTag() throws Exception {
        Map<String, Object> roundTrip = SerializerRoundTripExample.roundTrip(
                Map.of("raw", ContainerTypeExample.unsafeArray()));

        Object value = roundTrip.get("raw");
        assertInstanceOf(List.class, value);
        List<?> list = (List<?>) value;
        assertEquals(2, list.size());
        assertEquals(com.alibaba.fastjson.JSONArray.class.getName(), list.get(0));
        assertEquals(List.of("a", "b"), list.get(1));
    }

    @Test
    void plainListRoundTripsAsPlainList() throws Exception {
        Map<String, Object> roundTrip = SerializerRoundTripExample.roundTrip(
                Map.of("safe", ContainerTypeExample.safeList()));

        assertEquals(List.of("a", "b"), roundTrip.get("safe"));
    }
}
