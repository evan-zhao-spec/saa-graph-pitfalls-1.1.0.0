package io.github.evan_zhao_spec.saa.examples;

import com.alibaba.cloud.ai.graph.agent.hook.HookPosition;

public final class HookBoundaryExample {

    private HookBoundaryExample() {
    }

    public enum Layer {
        AGENT(HookPosition.BEFORE_AGENT, HookPosition.AFTER_AGENT),
        MODEL(HookPosition.BEFORE_MODEL, HookPosition.AFTER_MODEL),
        FLOW();

        private final HookPosition[] positions;

        Layer(HookPosition... positions) {
            this.positions = positions;
        }

        public HookPosition[] positions() {
            return positions.clone();
        }
    }
}
