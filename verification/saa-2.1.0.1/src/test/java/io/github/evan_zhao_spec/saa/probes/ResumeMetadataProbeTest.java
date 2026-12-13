package io.github.evan_zhao_spec.saa.probes;

import com.alibaba.cloud.ai.graph.RunnableConfig;
import io.github.evan_zhao_spec.saa.examples.ResumeMetadataExample;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ResumeMetadataProbeTest {

    private static final String TRACE_TAG = "traceTag";

    @Test
    void builderFromSourceKeepsCustomMetadata() {
        RunnableConfig source = RunnableConfig.builder()
                .threadId("synthetic-thread")
                .addMetadata(TRACE_TAG, "synthetic-tag")
                .build();

        RunnableConfig resumed = ResumeMetadataExample.resumeKeepingMetadata(source, Map.of("decision", "retry"));

        assertEquals("synthetic-tag", resumed.metadata(TRACE_TAG).orElse(null));
        assertTrue(resumed.metadata(RunnableConfig.STATE_UPDATE_METADATA_KEY).isPresent());
    }

    @Test
    void freshBuilderLosesCustomMetadata() {
        RunnableConfig source = RunnableConfig.builder()
                .threadId("synthetic-thread")
                .addMetadata(TRACE_TAG, "synthetic-tag")
                .build();

        RunnableConfig rebuilt = RunnableConfig.builder()
                .threadId(source.threadId().orElseThrow())
                .checkPointId("synthetic-checkpoint")
                .build();

        assertTrue(rebuilt.metadata(TRACE_TAG).isEmpty());
    }
}
