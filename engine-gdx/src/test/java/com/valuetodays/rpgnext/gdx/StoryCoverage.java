package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.content.GameSession;
import com.valuetodays.rpgnext.core.event.EventScheduler;
import com.valuetodays.rpgnext.core.event.RuntimeCoordinator;
import com.valuetodays.rpgnext.core.event.TriggerFact;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import static com.valuetodays.rpgnext.core.event.EventDefinition.*;

/** Measured on named formal routes only. Event hits require a COMPLETED scheduler receipt. */
final class StoryCoverage {
    enum Metric {
        MAP("地图"), NPC("交互演员"), EVENT("完成事件"), BRANCH("对白选择"), TASK("任务步骤"),
        BATTLE("进入战斗"), SAVE("读档检查点");

        final String label;
        Metric(String label) { this.label = label; }
    }

    static final Map<String, String> ROUTES = new LinkedHashMap<>();
    static {
        ROUTES.put("none", "无调查线索");
        ROUTES.put("dock", "仅码头");
        ROUTES.put("pharmacy", "仅药铺");
        ROUTES.put("both", "双线索");
        ROUTES.put("kite-first", "纸鸢优先");
        ROUTES.put("medicine-first", "白沿草优先");
        ROUTES.put("family-first", "家书优先");
        ROUTES.put("full", "综合存读档");
    }

    static final Map<String, String> PROBES = Map.of(
        "village", "片段·村中走访", "rescue", "片段·诊脉与雨夜",
        "waiter", "片段·伙计跨图", "family-clues", "片段·家书旁证",
        "herb-visit", "片段·药铺候诊", "herb-return", "片段·送药回访",
        "kite-return", "片段·纸鸢与修补", "perimeter", "片段·仓房外围");

    private final Map<Metric, Map<String, Set<String>>> metrics = new LinkedHashMap<>();
    private final StoryContentBundle bundle;

    StoryCoverage(StoryContentBundle bundle, StoryIndex index) {
        this.bundle = bundle;
        for (var metric : Metric.values()) {
            metrics.put(metric, new TreeMap<>());
        }
        bundle.chapter().catalog().maps().keySet().forEach(map -> define(Metric.MAP, map));
        for (var n : index.nodes().values()) {
            define(Metric.EVENT, n.key());
            for (var trigger : n.event().triggers()) {
                if (trigger instanceof ActorInteraction a) {
                    define(Metric.NPC, n.map() + "/" + a.actorId());
                }
            }
            for (var step : n.steps()) {
                String key = n.key() + "#" + step.path() + "/";
                if (step.action() instanceof StartBattle b) {
                    define(Metric.BATTLE, n.key() + "/" + b.encounterId());
                } else if (step.action() instanceof ConfirmChoice) {
                    define(Metric.BRANCH, key + "confirm");
                    define(Metric.BRANCH, key + "cancel");
                } else if (step.action() instanceof DialogueChoice choice) {
                    choice.options().forEach(option -> define(Metric.BRANCH, key + option.id()));
                    define(Metric.BRANCH, key + "cancel");
                }
            }
        }
        bundle.chapter().journal().tasks().forEach(task -> task.steps().forEach(step ->
            define(Metric.TASK, task.id() + "/" + step.doneFlag())));
        PlaytestEntry.ALL.stream().filter(e -> e.map() != null).forEach(e ->
            define(Metric.SAVE, "point-" + Integer.parseInt(e.id())));
    }

    private void define(Metric metric, String key) {
        rows(metric).put(key, new TreeSet<>());
    }

    Map<String, Set<String>> rows(Metric metric) { return metrics.get(metric); }
    long count(Metric metric) { return rows(metric).values().stream().filter(routes -> !routes.isEmpty()).count(); }

    String summary(Metric metric) {
        return rows(metric).isEmpty() ? "N/A" : count(metric) + "/" + rows(metric).size();
    }

    static StoryCoverage run(StoryContentBundle bundle, StoryIndex index, Path work) throws Exception {
        var coverage = new StoryCoverage(bundle, index);
        Files.createDirectories(work);
        for (String route : ROUTES.keySet()) {
            var sample = coverage.new Sample(route);
            ChapterOnePlaythroughTest.recordedRoute(bundle, work.resolve(route), route, sample::observe);
            System.out.println("STORY_ROUTE_PASS " + route);
        }
        org.junit.jupiter.api.Assertions.assertAll("Focused story observations",
            PROBES.keySet().stream().sorted().map(probe -> () -> {
                var sample = coverage.new Sample(probe);
                ChapterOnePlaythroughTest.recordedProbe(bundle, probe, sample::observe);
                System.out.println("STORY_PROBE_PASS " + probe);
            }));
        for (var metric : Metric.values()) {
            System.out.println("STORY_COVERAGE " + metric + " " + coverage.summary(metric));
        }
        return coverage;
    }

    final class Sample {
        private final String route;
        private RuntimeCoordinator runtime;
        private String map;
        private EventScheduler.Trace last;

        Sample(String route) { this.route = route; }

        private void hit(Metric metric, String id) {
            var routes = rows(metric).get(id);
            if (routes != null) {
                routes.add(route);
            }
        }

        void observe(GameSession game, String restored) {
            var current = game.runtime();
            if (runtime != current) {
                runtime = current;
                map = null;
                last = null;
            }
            String next = current.map().id();
            if (!next.equals(map)) {
                if (map != null) {
                    scan(current.previousHistory());
                }
                map = next;
                last = null;
                hit(Metric.MAP, map);
            }
            if (!restored.isEmpty()) {
                hit(Metric.SAVE, restored);
            }
            var history = current.history();
            if (!history.isEmpty() && history.getLast() != last) {
                scan(history);
                last = history.getLast();
            }
            if (game.mode() == GameSession.Mode.BATTLE && current.activeEvent() != null && current.battleRequest() != null) {
                hit(Metric.BATTLE, map + "/" + current.activeEvent().eventId() + "/" + current.battleRequest().encounterId());
            }
        }

        private void scan(List<EventScheduler.Trace> traces) {
            int i = traces.size();
            while (i > 0 && traces.get(i - 1) != last) {
                i--;
            }
            for (; i < traces.size(); i++) {
                var trace = traces.get(i);
                String key = map + "/" + trace.eventId();
                if (trace.state() == EventScheduler.State.COMPLETED) {
                    hit(Metric.EVENT, key);
                    if (trace.fact() instanceof TriggerFact.Interaction fact && fact.targetActorId() != null) {
                        hit(Metric.NPC, map + "/" + fact.targetActorId());
                    }
                    for (var task : bundle.chapter().journal().tasks()) {
                        for (var step : task.steps()) {
                            if (runtime.progress().flag(step.doneFlag())) {
                                hit(Metric.TASK, task.id() + "/" + step.doneFlag());
                            }
                        }
                    }
                }
                String action = trace.actionType();
                if ("CONFIRM".equals(action) || "CHOICE".equals(action)) {
                    String branch = key + "#" + (trace.actionIndex() + 1) + "/";
                    if (trace.state() == EventScheduler.State.CANCELLED && "player declined".equals(trace.detail())) {
                        hit(Metric.BRANCH, branch + "cancel");
                    } else if (trace.outcome() == EventScheduler.Outcome.SUCCESS) {
                        hit(Metric.BRANCH, branch + ("CONFIRM".equals(action)
                            ? "confirm" : trace.detail().substring("selected ".length())));
                    }
                }
            }
        }
    }
}
