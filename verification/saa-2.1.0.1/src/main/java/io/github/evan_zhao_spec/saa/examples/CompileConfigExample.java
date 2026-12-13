package io.github.evan_zhao_spec.saa.examples;

import com.alibaba.cloud.ai.graph.CompileConfig;

import java.util.function.Supplier;

public final class CompileConfigExample {

    private CompileConfigExample() {
    }

    public static Supplier<CompileConfig> isolatedFactory() {
        return () -> CompileConfig.builder().build();
    }
}
