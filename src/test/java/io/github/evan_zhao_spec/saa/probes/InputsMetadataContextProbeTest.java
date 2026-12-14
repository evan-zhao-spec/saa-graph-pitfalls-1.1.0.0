package io.github.evan_zhao_spec.saa.probes;

import com.alibaba.cloud.ai.graph.CompiledGraph;
import com.alibaba.cloud.ai.graph.OverAllState;
import com.alibaba.cloud.ai.graph.RunnableConfig;
import com.alibaba.cloud.ai.graph.checkpoint.savers.MemorySaver;
import io.github.evan_zhao_spec.saa.examples.InputsMetadataContextExample;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class InputsMetadataContextProbeTest {

    @Test
    void metadataDoesNotBecomeStateAutomatically() throws Exception {
        MemorySaver saver = MemorySaver.builder().build();
        CompiledGraph compiled = InputsMetadataContextExample.compiledGraph(saver);
        RunnableConfig config = InputsMetadataContextExample.config("without-injection");

        OverAllState state = InputsMetadataContextExample.run(
                compiled,
                config,
                InputsMetadataContextExample.inputsWithoutInjectedUserId("你好")
        );

        assertEquals(InputsMetadataContextExample.META_USER_ID,
                state.value(InputsMetadataContextExample.METADATA_SEEN_BY_NODE, String.class).orElseThrow());
        assertEquals("", state.value(InputsMetadataContextExample.STATE_SEEN_BY_NODE, String.class).orElseThrow());
    }

    @Test
    void explicitInjectionMakesUserIdPartOfStateAndCheckpoint() throws Exception {
        MemorySaver saver = MemorySaver.builder().build();
        CompiledGraph compiled = InputsMetadataContextExample.compiledGraph(saver);
        RunnableConfig config = InputsMetadataContextExample.config("with-injection");

        OverAllState state = InputsMetadataContextExample.run(
                compiled,
                config,
                InputsMetadataContextExample.inputsWithInjectedUserId(config, "你好")
        );

        assertEquals(InputsMetadataContextExample.META_USER_ID,
                state.value(InputsMetadataContextExample.USER_ID, String.class).orElseThrow());
        assertEquals(InputsMetadataContextExample.META_USER_ID,
                state.value(InputsMetadataContextExample.STATE_SEEN_BY_NODE, String.class).orElseThrow());
        assertEquals(InputsMetadataContextExample.META_USER_ID,
                compiled.getState(config).state()
                        .value(InputsMetadataContextExample.USER_ID, String.class).orElseThrow());
    }

    @Test
    void contextIsRunLocalButNotVisibleToCallerIn110() throws Exception {
        MemorySaver saver = MemorySaver.builder().build();
        CompiledGraph compiled = InputsMetadataContextExample.compiledGraph(saver);
        RunnableConfig config = InputsMetadataContextExample.config("context-boundary");

        OverAllState state = InputsMetadataContextExample.run(
                compiled,
                config,
                InputsMetadataContextExample.inputsWithoutInjectedUserId("你好")
        );

        assertEquals(InputsMetadataContextExample.CALLER_CONTEXT_TOKEN,
                state.value(InputsMetadataContextExample.CALLER_CONTEXT_SEEN_BY_NODE, String.class).orElseThrow());
        assertEquals(InputsMetadataContextExample.NODE_CONTEXT_TOKEN,
                state.value(InputsMetadataContextExample.CONTEXT_RELAYED, String.class).orElseThrow());
        assertEquals(InputsMetadataContextExample.CALLER_CONTEXT_TOKEN,
                config.context().get("callerToken"));
        assertFalse(config.context().containsKey("nodeToken"),
                "1.1.0.0 中节点写入 context 后，调用方原 config 看不到 nodeToken");
    }
}
