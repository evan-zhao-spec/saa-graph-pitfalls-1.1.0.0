package io.github.evan_zhao_spec.saa.probes;

import com.alibaba.cloud.ai.graph.agent.hook.AgentHook;
import com.alibaba.cloud.ai.graph.agent.hook.Hook;
import com.alibaba.cloud.ai.graph.agent.hook.HookPosition;
import com.alibaba.cloud.ai.graph.agent.hook.HookPositions;
import com.alibaba.cloud.ai.graph.agent.flow.agent.FlowAgent;
import com.alibaba.cloud.ai.graph.agent.Builder;
import com.alibaba.cloud.ai.graph.agent.ReactAgent;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HookScopeProbeTest {

    @HookPositions(HookPosition.BEFORE_MODEL)
    static final class BeforeModelHook extends AgentHook {
        @Override
        public String getName() {
            return "synthetic-before-model";
        }
    }

    @Test
    void hookPositionComesFromAnnotation() {
        Hook hook = new BeforeModelHook();

        assertEquals(List.of(HookPosition.BEFORE_MODEL), Arrays.asList(hook.getHookPositions()));
    }

    @Test
    void flowAgentDoesNotDeclareHookField() {
        assertThrows(NoSuchFieldException.class, () -> FlowAgent.class.getDeclaredField("hooks"));
    }

    @Test
    void reactAgentOwnsPrivateHooksAndBuilderCarriesThem() throws Exception {
        assertTrue(hasDeclaredField(ReactAgent.class, "hooks"));
        assertEquals(0, publicFieldCount(ReactAgent.class, "hooks"));
        assertTrue(hasDeclaredField(Builder.class, "hooks"));
    }

    @Test
    void hookInterfaceExposesDefaultPositions() {
        Hook hook = new AgentHook() {
            @Override
            public String getName() {
                return "synthetic-agent";
            }
        };

        assertEquals(List.of(HookPosition.BEFORE_AGENT, HookPosition.AFTER_AGENT),
                Arrays.asList(hook.getHookPositions()));
    }

    private static long publicFieldCount(Class<?> type, String name) {
        return Arrays.stream(type.getFields())
                .filter(field -> field.getName().equals(name))
                .count();
    }

    private static boolean hasDeclaredField(Class<?> type, String name) {
        try {
            Field field = type.getDeclaredField(name);
            return field != null;
        }
        catch (NoSuchFieldException exception) {
            return false;
        }
    }
}
