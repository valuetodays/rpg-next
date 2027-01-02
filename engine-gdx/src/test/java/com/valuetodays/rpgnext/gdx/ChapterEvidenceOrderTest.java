package com.valuetodays.rpgnext.gdx;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;

/** Authored checkpoints in actual dialogue waits. No assumption of shared knowledge from flags. */
class ChapterEvidenceOrderTest {
    @Test void distinguishObservationTestimonyAndLaterReports(@TempDir Path root) throws Exception {
        var bundle = StoryContentBundle.load((Path) null);
        for (String route : List.of("none", "dock", "pharmacy", "both")) {
            var facts = new ArrayList<String>();
            ChapterOnePlaythroughTest.recordedRoute(bundle, root.resolve(route), route, (game, restored) -> {
                var runtime = game.runtime();
                var event = runtime.activeEvent();
                var line = runtime.dialogue();
                if (event == null || line == null) {
                    return;
                }
                String fact = switch (line.text()) {
                    case "青岚门。收件人是掌门叶怀舟。" -> "许砚:recipient";
                    case "止血药和一卷包扎布。药包上有我铺子的红印。" -> "药铺经营者:stamp";
                    case "不好说。你看，断口边上还有血。" -> "柳清禾:blood";
                    case "昨夜渡口的缆绳被人割断了。" -> "沈舟:timing";
                    case "仓房里这张包装纸，是药铺的红印。" -> {
                        assertFalse(runtime.progress().flag("warehouse_packaging_investigated"));
                        yield "柳清禾:paper";
                    }
                    case "割缆绳时伤的。" -> "持短刀的男子:admission";
                    case "交代这件事的人说，信若送到叶怀舟手里，就会有人重新去找那些藏起来的人。" -> "持棍棒的男子:claim";
                    case "我不知道他说的是真是假。我只知道，如果他说的是真的，那些人会再一次被拖出来。" -> "持棍棒的男子:doubt";
                    case "有人把时间、地点和收件人都交代给了他们。其中一人说，送到青岚门就可能有人去找藏起来的人。但他自己也不知道真假。" -> "柳清禾:retell";
                    case "那我把信托给你。请亲手交给叶掌门。" -> "许砚:entrust";
                    case "信上说掌门失联。人还没找到？" -> "柳清禾:report";
                    case "我答应许砚，把信交到叶掌门手中。人既然失联，我就陪你回去，先找到他。" -> "沈舟:departure";
                    default -> null;
                };
                if (fact != null && !facts.contains(fact)) {
                    assertTrue(fact.startsWith(line.speaker() + ":"), fact);
                    facts.add(fact);
                }
            });
            var expected = new ArrayList<>(List.of("许砚:recipient"));
            if (route.equals("pharmacy") || route.equals("both")) {
                expected.add("药铺经营者:stamp");
            }
            if (route.equals("dock") || route.equals("both")) {
                expected.add("柳清禾:blood");
                expected.add("沈舟:timing");
            }
            if (route.equals("pharmacy") || route.equals("both")) {
                expected.add("柳清禾:paper");
            }
            expected.addAll(List.of("持短刀的男子:admission", "持棍棒的男子:claim", "持棍棒的男子:doubt",
                "柳清禾:retell", "许砚:entrust", "柳清禾:report", "沈舟:departure"));
            assertEquals(expected, facts, route);
            System.out.println("F32 " + route + " first-observed=" + facts);
        }
    }
}
