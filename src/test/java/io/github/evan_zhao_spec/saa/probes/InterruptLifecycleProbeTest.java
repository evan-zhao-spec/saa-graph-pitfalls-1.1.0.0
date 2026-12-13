package io.github.evan_zhao_spec.saa.probes;

import com.alibaba.cloud.ai.graph.GraphLifecycleListener;
import com.alibaba.cloud.ai.graph.RunnableConfig;
import io.github.evan_zhao_spec.saa.examples.InterruptCompletionExample;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

class InterruptLifecycleProbeTest {

    static final class CountingListener implements GraphLifecycleListener {
        int start;
        int complete;
        int error;

        @Override
        public void onStart(String nodeId, Map<String, Object> state, RunnableConfig config) {
            start++;
        }

        @Override
        public void onComplete(String nodeId, Map<String, Object> state, RunnableConfig config) {
            complete++;
        }

        @Override
        public void onError(String nodeId, Map<String, Object> state, Throwable ex, RunnableConfig config) {
            error++;
        }
    }

    @Test
    void interruptExitDoesNotEmitEndCompletion() throws Exception {
        CountingListener listener = new CountingListener();
        var holder = InterruptCompletionExample.graphWithSuspendCompletion(listener);

        holder.graph().stream(Map.of(), RunnableConfig.builder()
                        .threadId("synthetic-" + UUID.randomUUID())
                        .build())
                .blockLast(Duration.ofSeconds(3));

        assertEquals(1, listener.start);
        assertEquals(0, listener.complete);
        assertEquals(0, listener.error);
    }
}
