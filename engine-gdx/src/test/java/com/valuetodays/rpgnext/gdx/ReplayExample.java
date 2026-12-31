package com.valuetodays.rpgnext.gdx;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

/** Trusted test resources only. No authored event text is interpolated into a shell command or path. */
enum ReplayExample {
    KITE("kite", "M04/kite_tree", "region kite_tree kite_tree", "kite_robbery",
        "新局 · 从青溪村出发", "先完成首诊、夜谈和调查，再接取纸鸢委托。柳清禾已入队，纸鸢尚未取下。"),
    WAREHOUSE("warehouse-both", "M05/warehouse_battle_both", "enter warehouse_battle warehouse_battle_both",
        "chapter_hired", "检查点 08 · 仓房战前", "先自动跑完 full 路线，再读临时档。码头和药铺均已调查，仓房尚未解决。");

    final String id;
    final String key;
    final String trigger;
    final String encounter;
    final String start;
    final String prerequisites;

    ReplayExample(String id, String key, String trigger, String encounter, String start, String prerequisites) {
        this.id = id;
        this.key = key;
        this.trigger = trigger;
        this.encounter = encounter;
        this.start = start;
        this.prerequisites = prerequisites;
    }

    static ReplayExample named(String id) {
        return Arrays.stream(values()).filter(example -> example.id.equals(id)).findFirst()
            .orElseThrow(() -> new IllegalArgumentException("Unknown bundled replay example: " + id));
    }

    String filename() {
        return id + ".story";
    }

    String command() {
        return "./gradlew storyReplay --args=\"--example " + id + "\"";
    }

    List<String> lines() throws IOException {
        try (var in = Objects.requireNonNull(ReplayExample.class.getResourceAsStream("/f13/" + filename()), filename())) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8).lines().toList();
        }
    }

    /** Report physical line numbers, including comments and blank lines, just like StoryReplay. */
    static int lineOf(List<String> lines, String command) {
        int index = lines.indexOf(command);
        if (index < 0 || index != lines.lastIndexOf(command)) {
            throw new IllegalStateException("Expected a unique replay step: " + command);
        }
        return index + 1;
    }
}
