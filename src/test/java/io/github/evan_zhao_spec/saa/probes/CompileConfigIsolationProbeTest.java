package io.github.evan_zhao_spec.saa.probes;

import com.alibaba.cloud.ai.graph.CompileConfig;
import com.alibaba.cloud.ai.graph.GraphLifecycleListener;
import io.github.evan_zhao_spec.saa.examples.CompileConfigExample;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CompileConfigIsolationProbeTest {

    @Test
    void derivedConfigsShareLifecycleListenerQueue() {
        CompileConfig base = CompileConfig.builder().build();
        GraphLifecycleListener leftListener = new GraphLifecycleListener() { };
        GraphLifecycleListener rightListener = new GraphLifecycleListener() { };

        CompileConfig left = CompileConfig.builder(base).withLifecycleListener(leftListener).build();
        CompileConfig right = CompileConfig.builder(base).withLifecycleListener(rightListener).build();

        assertNotSame(left, right);
        assertEquals(2, left.lifecycleListeners().size());
        assertEquals(2, right.lifecycleListeners().size());
        assertTrue(left.lifecycleListeners().contains(leftListener));
        assertTrue(left.lifecycleListeners().contains(rightListener));
    }

    @Test
    void freshBuilderIsIsolated() {
        GraphLifecycleListener leftListener = new GraphLifecycleListener() { };
        GraphLifecycleListener rightListener = new GraphLifecycleListener() { };

        CompileConfig left = CompileConfig.builder().withLifecycleListener(leftListener).build();
        CompileConfig right = CompileConfig.builder().withLifecycleListener(rightListener).build();

        assertEquals(1, left.lifecycleListeners().size());
        assertEquals(1, right.lifecycleListeners().size());
        assertTrue(left.lifecycleListeners().contains(leftListener));
        assertTrue(right.lifecycleListeners().contains(rightListener));
        assertTrue(CompileConfigExample.isolatedFactory().get().lifecycleListeners().isEmpty());
    }
}
