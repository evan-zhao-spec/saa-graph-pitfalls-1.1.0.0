package io.github.evan_zhao_spec.saa.probes;

import com.alibaba.cloud.ai.graph.CompiledGraph;
import com.alibaba.cloud.ai.graph.OverAllState;
import com.alibaba.cloud.ai.graph.RunnableConfig;
import com.alibaba.cloud.ai.graph.StateGraph;
import com.alibaba.cloud.ai.graph.checkpoint.savers.MemorySaver;
import com.alibaba.cloud.ai.graph.state.strategy.AppendStrategy;
import com.alibaba.cloud.ai.graph.state.strategy.ReplaceStrategy;
import io.github.evan_zhao_spec.saa.examples.CoreElementsExample;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CoreElementsProbeTest {

    @Test
    void compiledGraphStreamsStateFromInputsMetadataAndRunContext() throws Exception {
        MemorySaver saver = MemorySaver.builder().build();
        CompiledGraph compiled = CoreElementsExample.compiledGraph(saver);
        RunnableConfig config = CoreElementsExample.config();

        OverAllState state = CoreElementsExample.run(compiled, config);

        assertEquals("user-42", state.value(CoreElementsExample.USER_ID, String.class).orElseThrow());
        assertEquals("trace-abc", state.value(CoreElementsExample.TRACE_ID, String.class).orElseThrow());
        assertEquals("已收到：版权登记和存证有什么区别？",
                state.value(CoreElementsExample.ANSWER, String.class).orElseThrow());
        assertEquals("trace-abc",
                state.value(CoreElementsExample.RUN_CONTEXT_TRACE_ID, String.class).orElseThrow());
        assertEquals(1, state.value(CoreElementsExample.RUN_ONLY_ONCE, Integer.class).orElseThrow());
        assertEquals(List.of("user: 版权登记和存证有什么区别？"),
                state.value(CoreElementsExample.MESSAGES, List.class).orElseThrow());
        assertEquals("session-1001", config.threadId().orElseThrow());
        assertFalse(config.context().containsKey("n"),
                "addCheckpoint 经 saver 重建运行期 config，节点写入的是副本 context，调用方原 config 不可见");
        assertFalse(CoreElementsExample.config().context().containsKey("n"));

        assertFalse(saver.list(config).isEmpty());
        assertTrue(compiled.stateOf(config).isPresent());
        assertEquals("版权登记和存证有什么区别？",
                compiled.getState(config).state().value(CoreElementsExample.INPUT, String.class).orElseThrow());
        assertEquals(StateGraph.END, compiled.lastStateOf(config).orElseThrow().next());
    }

    @Test
    void keyStrategiesDefineNodeUpdateSemantics() throws Exception {
        CompiledGraph compiled = CoreElementsExample.compiledGraph();

        assertInstanceOf(AppendStrategy.class,
                compiled.getKeyStrategyMap().get(CoreElementsExample.MESSAGES));
        assertInstanceOf(ReplaceStrategy.class,
                compiled.getKeyStrategyMap().get(CoreElementsExample.ANSWER));
        assertFalse(compiled.getKeyStrategyMap().isEmpty());
    }
}
