package com.valuetodays.rpgnext.gdx;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Objects;

enum ReplayFileGuide {
    DOCK("dock", "仅调查码头"),
    PHARMACY("pharmacy", "仅调查药铺"),
    NONE("none", "不调查码头和药铺"),
    COUNTER("pharmacy-counter", "M03/q02_confirm", "检查点 04 · 药铺柜台",
        "调查已开放，药铺尚未调查。回村接取委托，再从柜台正面确认和交付。",
        "dispatchHere q02_confirm:COMPLETED,q02_deliver:CANCELLED", "dispatchHere q02_deliver:COMPLETED");

    final String id;
    final String key;
    final String start;
    final String prerequisites;
    final String trigger;
    final String milestone;

    ReplayFileGuide(String route, String condition) {
        this("warehouse-" + route, "M05/warehouse_battle_" + route, "新局 · " + condition,
            "从青溪村出发，完成首诊和夜谈。" + condition + "，随后进入仓房。无需检查点 08。",
            "enter warehouse_battle warehouse_battle_" + route, "battle chapter_hired");
    }

    ReplayFileGuide(String id, String key, String start, String prerequisites, String trigger, String milestone) {
        this.id = id;
        this.key = key;
        this.start = start;
        this.prerequisites = prerequisites;
        this.trigger = trigger;
        this.milestone = milestone;
    }

    String command() {
        return "./gradlew storyReplay --args=\"engine-gdx/src/test/resources/f13/" + id + ".story\"";
    }

    List<String> lines() throws IOException {
        try (var stream = Objects.requireNonNull(getClass().getResourceAsStream("/f13/" + id + ".story"))) {
            return new String(stream.readAllBytes(), StandardCharsets.UTF_8).lines().toList();
        }
    }
}
