package io.github.evan_zhao_spec.saa.probes;

import io.github.evan_zhao_spec.saa.examples.SerializerRoundTripExample;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

class SerializerDriftProbeTest {

    enum SyntheticEnum { A }

    @Test
    void scalarValuesDegradeToTypeTaggedLists() throws Exception {
        Map<String, Object> roundTrip = SerializerRoundTripExample.roundTrip(Map.of(
                "long", 42L,
                "enum", SyntheticEnum.A,
                "decimal", new BigDecimal("1.23")));

        assertTypeTaggedList(roundTrip.get("long"), "java.lang.Long");
        assertTypeTaggedList(roundTrip.get("enum"), SyntheticEnum.class.getName());
        assertTypeTaggedList(roundTrip.get("decimal"), BigDecimal.class.getName());
    }

    @Test
    void listValuesRemainPlainLists() throws Exception {
        Map<String, Object> roundTrip = SerializerRoundTripExample.roundTrip(Map.of(
                "safe", List.of("a", "b")));

        assertEquals(List.of("a", "b"), roundTrip.get("safe"));
    }

    private static void assertTypeTaggedList(Object value, String className) {
        assertInstanceOf(List.class, value);
        List<?> list = (List<?>) value;
        assertEquals(2, list.size());
        assertEquals(className, list.get(0));
    }
}
