package io.github.evan_zhao_spec.saa.examples;

import com.alibaba.cloud.ai.graph.RunnableConfig;

import java.util.Map;

public final class ResumeMetadataExample {

    private ResumeMetadataExample() {
    }

    public static RunnableConfig resumeKeepingMetadata(RunnableConfig source, Map<String, Object> stateUpdate) {
        return RunnableConfig.builder(source)
                .checkPointId("synthetic-checkpoint")
                .addStateUpdate(stateUpdate)
                .build();
    }

    public static Map<String, Object> durableDecisionInput(String decision) {
        return Map.of("toolDecision", decision);
    }
}
