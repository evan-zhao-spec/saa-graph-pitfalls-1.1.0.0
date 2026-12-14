package io.github.evan_zhao_spec.saa.probes;

import com.alibaba.cloud.ai.graph.CompiledGraph;
import com.alibaba.cloud.ai.graph.OverAllState;
import com.alibaba.cloud.ai.graph.RunnableConfig;
import com.alibaba.cloud.ai.graph.checkpoint.savers.MemorySaver;
import io.github.evan_zhao_spec.saa.examples.WhyMetadataContextStateExample;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WhyMetadataContextStateProbeTest {

    @Test
    void metadataIsForCrossCuttingRuntimeObservers() throws Exception {
        WhyMetadataContextStateExample.TraceListener listener =
                new WhyMetadataContextStateExample.TraceListener();
        CompiledGraph compiled = WhyMetadataContextStateExample.compiledGraph(
                MemorySaver.builder().build(), listener);
        RunnableConfig config = WhyMetadataContextStateExample.config();

        WhyMetadataContextStateExample.run(compiled, config);

        assertEquals(List.of(
                WhyMetadataContextStateExample.TRACE_VALUE,
                WhyMetadataContextStateExample.TRACE_VALUE
        ), listener.traces());
    }

    @Test
    void contextIsForRunLocalNodeRelay() throws Exception {
        WhyMetadataContextStateExample.TraceListener listener =
                new WhyMetadataContextStateExample.TraceListener();
        CompiledGraph compiled = WhyMetadataContextStateExample.compiledGraph(
                MemorySaver.builder().build(), listener);
        RunnableConfig config = WhyMetadataContextStateExample.config();

        OverAllState state = WhyMetadataContextStateExample.run(compiled, config);

        assertEquals(WhyMetadataContextStateExample.NODE_RELAY_VALUE,
                state.value(WhyMetadataContextStateExample.NODE_CONTEXT_RELAY, String.class).orElseThrow());
        assertFalse(config.context().containsKey("relay"));
    }

    @Test
    void stateIsTheBusinessLedgerAndCheckpointSource() throws Exception {
        MemorySaver saver = MemorySaver.builder().build();
        CompiledGraph compiled = WhyMetadataContextStateExample.compiledGraph(
                saver, new WhyMetadataContextStateExample.TraceListener());
        RunnableConfig config = WhyMetadataContextStateExample.config();

        OverAllState state = WhyMetadataContextStateExample.run(compiled, config);

        assertEquals(WhyMetadataContextStateExample.USER_VALUE,
                state.value(WhyMetadataContextStateExample.USER_ID, String.class).orElseThrow());
        assertEquals(List.of("note-written"),
                state.value(WhyMetadataContextStateExample.NOTES, List.class).orElseThrow());
        assertEquals(WhyMetadataContextStateExample.USER_VALUE + ":[note-written]",
                state.value(WhyMetadataContextStateExample.FINAL_NOTE, String.class).orElseThrow());
        assertTrue(compiled.stateOf(config).isPresent());
    }

    @Test
    void resumeControlLivesInConfigMetadataNotInStateOrInputs() {
        RunnableConfig source = WhyMetadataContextStateExample.config();

        RunnableConfig resumed = WhyMetadataContextStateExample.resumeConfig(source);

        assertTrue(resumed.checkPointId().isPresent());
        assertTrue(resumed.metadata(RunnableConfig.STATE_UPDATE_METADATA_KEY).isPresent());
        assertEquals(WhyMetadataContextStateExample.TRACE_VALUE,
                resumed.metadata(WhyMetadataContextStateExample.TRACE_ID).orElseThrow());
        assertEquals("visible-inside-run", resumed.context().get("callerOnly"));
    }
}
