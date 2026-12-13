package io.github.evan_zhao_spec.saa.examples;

import com.alibaba.fastjson.JSONArray;

import java.util.List;

public final class ContainerTypeExample {

    private ContainerTypeExample() {
    }

    public static JSONArray unsafeArray() {
        JSONArray array = new JSONArray();
        array.add("a");
        array.add("b");
        return array;
    }

    public static List<String> safeList() {
        return List.of("a", "b");
    }
}
