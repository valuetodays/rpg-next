package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.battle.BattleEngine;
import com.valuetodays.rpgnext.core.battle.BattleEngine.Entry;
import com.valuetodays.rpgnext.core.battle.BattleEngine.View;
import com.valuetodays.rpgnext.core.battle.CombatantDefinition.Side;
import com.valuetodays.rpgnext.core.character.CharacterState;
import com.valuetodays.rpgnext.core.content.GameSession;
import com.valuetodays.rpgnext.core.event.EventDefinition.StartBattle;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;

/** Read-only route observations and independent seeded samples, never gameplay balance mutations. */
final class BattleObservations {
    static final int MAX_SAMPLES = 1000;
    private BattleObservations() {}

    record Source(String encounter, String route, String map, String event, BattleSimulation.Scenario scenario) {}

    record Catalog(String revision, Map<String, List<String>> triggers, Map<String, Source> observed,
                   List<String> routes) {
        Catalog {
            triggers = Collections.unmodifiableMap(new TreeMap<>(triggers));
            observed = Collections.unmodifiableMap(new TreeMap<>(observed));
            routes = List.copyOf(routes);
        }

        String status(String encounter) {
            if (observed.containsKey(encounter)) {
                return "OBSERVED";
            }
            return triggers.get(encounter).isEmpty() ? "NO_STORY_TRIGGER" : "NOT_OBSERVED";
        }
    }

    private static Map<String, List<String>> triggers(StoryContentBundle bundle) {
        var triggerSets = new TreeMap<String, TreeSet<String>>();
        bundle.base().battle().encounters().keySet().forEach(id -> triggerSets.put(id, new TreeSet<>()));
        for (var node : StoryIndex.from(bundle).nodes().values()) {
            for (var step : node.steps()) {
                if (step.action() instanceof StartBattle start) {
                    var sources = triggerSets.get(start.encounterId());
                    if (sources == null) {
                        throw new IllegalStateException("Unknown encounter " + start.encounterId());
                    }
                    sources.add(node.key());
                }
            }
        }
        var triggers = new TreeMap<String, List<String>>();
        triggerSets.forEach((id, sources) -> triggers.put(id, List.copyOf(sources)));
        return triggers;
    }

    // One first observed round-zero source per encounter per completed route. No cross-route deduplication.
    static List<Catalog> captureEachRoute(StoryContentBundle bundle, Path work) throws Exception {
        var triggers = triggers(bundle);
        var result = new ArrayList<Catalog>();
        Files.createDirectories(work);
        for (String route : StoryCoverage.ROUTES.keySet()) {
            var observed = new TreeMap<String, Source>();
            ChapterOnePlaythroughTest.recordedRoute(bundle, work.resolve(route), route,
                (game, restored) -> observe(game, route, triggers, observed));
            result.add(new Catalog(bundle.manifest().revision(), triggers, observed, List.of(route)));
        }
        return List.copyOf(result);
    }

    static Catalog capture(StoryContentBundle bundle, Path work) throws Exception {
        var triggers = triggers(bundle);
        var observed = new TreeMap<String, Source>();
        var routes = new ArrayList<String>();
        Files.createDirectories(work);
        // Prefer the existing complete route. Fall back to the other asserted routes only for missing authored encounters.
        var order = new ArrayList<>(List.of("full"));
        StoryCoverage.ROUTES.keySet().stream().filter(route -> !route.equals("full")).forEach(order::add);
        for (String route : order) {
            ChapterOnePlaythroughTest.recordedRoute(bundle, work.resolve(route), route,
                (game, restored) -> observe(game, route, triggers, observed));
            routes.add(route);
            if (triggers.entrySet().stream().allMatch(e -> e.getValue().isEmpty() || observed.containsKey(e.getKey()))) {
                break;
            }
        }
        return new Catalog(bundle.manifest().revision(), triggers, observed, routes);
    }

    static void observe(GameSession game, String route, Map<String, List<String>> triggers,
                                Map<String, Source> observed) {
        if (game.mode() != GameSession.Mode.BATTLE || game.battle().round() != 0) {
            return;
        }
        var runtime = game.runtime();
        var request = runtime.battleRequest();
        if (request == null || runtime.activeEvent() == null) {
            throw new IllegalStateException("Round zero without a story battle request");
        }
        String id = request.encounterId();
        String map = runtime.map().id();
        String event = runtime.activeEvent().eventId();
        if (!triggers.getOrDefault(id, List.of()).contains(map + "/" + event)) {
            throw new IllegalStateException("Unregistered story battle source " + map + "/" + event + "/" + id);
        }
        if (observed.containsKey(id)) {
            return;
        }
        var encounter = game.content().battle().encounter(id);
        var entries = new ArrayList<Entry>();
        game.party().stream().filter(member -> !request.excluded().contains(member.growth().id()))
            .map(CharacterState::battleEntry).forEach(entries::add);
        entries.addAll(encounter.enemies());
        var battle = game.battle();
        var scenario = new BattleSimulation.Scenario(route + "/" + map + "/" + event + "/" + id,
            entries, battle.bag(), battle.medicines(), encounter.escapeChance(), encounter.phases());
        var copy = scenario.newBattle(0);
        if (!copy.combatants().equals(battle.combatants()) || !copy.bag().equals(game.bag())
            || !copy.medicines().equals(battle.medicines()) || copy.escapeAllowed() != battle.escapeAllowed()
            || !copy.awaitingCommands().equals(battle.awaitingCommands())
            || battle.result() != BattleEngine.Result.ONGOING) {
            throw new IllegalStateException("Scenario differs from live round-zero state " + scenario.id());
        }
        observed.put(id, new Source(id, route, map, event, scenario));
    }

    record Sample(long seed, BattleSimulation.End end, int rounds, long hpBefore, long hpAfter,
                  long mpBefore, long mpAfter, long fallen, Map<String, Integer> consumed) {
        Sample {
            consumed = Collections.unmodifiableMap(new TreeMap<>(consumed));
        }
    }

    record Batch(String scenarioId, BattleSimulation.Policy policy, int maxRounds, List<Sample> samples,
                 Map<BattleSimulation.End, Integer> counts, int min, double median, int p95, int max,
                 Map<BattleSimulation.End, Long> firstSeed) {
        Batch {
            samples = List.copyOf(samples);
            counts = Collections.unmodifiableMap(new EnumMap<>(counts));
            firstSeed = Collections.unmodifiableMap(new EnumMap<>(firstSeed));
        }

        double ratio(BattleSimulation.End end) {
            return counts.get(end) / (double) samples.size();
        }
    }

    static Batch simulate(BattleSimulation.Scenario scenario, BattleSimulation.Policy policy,
                          long startSeed, int samples, int maxRounds) {
        if (samples < 1 || samples > MAX_SAMPLES
            || maxRounds < 1 || maxRounds > BattleSimulation.MAX_ROUNDS) {
            throw new IllegalArgumentException("Invalid sample or round count");
        }
        Math.addExact(startSeed, samples - 1L);
        var rows = new ArrayList<Sample>();
        var counts = new EnumMap<BattleSimulation.End, Integer>(BattleSimulation.End.class);
        var firstSeed = new EnumMap<BattleSimulation.End, Long>(BattleSimulation.End.class);
        for (var end : BattleSimulation.End.values()) {
            counts.put(end, 0);
        }
        for (int i = 0; i < samples; i++) {
            long seed = startSeed + i;
            // An exception aborts the batch; it cannot become a fabricated defeat.
            var report = BattleSimulation.run(scenario, policy, seed, maxRounds);
            rows.add(new Sample(seed, report.end(), report.rounds(), hp(report.initial()), hp(report.terminal()),
                mp(report.initial()), mp(report.terminal()), report.fallenParty(), report.consumed()));
            counts.merge(report.end(), 1, Integer::sum);
            firstSeed.putIfAbsent(report.end(), seed);
        }
        var sorted = rows.stream().map(Sample::rounds).sorted().toList();
        double median = (sorted.get((samples - 1) / 2) + sorted.get(samples / 2)) / 2.0;
        return new Batch(scenario.id(), policy, maxRounds, rows, counts, sorted.getFirst(), median,
            sorted.get((int) Math.ceil(samples * 0.95) - 1), sorted.getLast(), firstSeed);
    }

    record Pair(Sample baseline, Sample comparison) {
        Pair {
            if (baseline.seed() != comparison.seed()) {
                throw new IllegalArgumentException("Seed mismatch");
            }
        }
    }

    static List<Pair> pair(Source baseline, Batch first, Source comparison, Batch second) {
        if (!baseline.encounter().equals(comparison.encounter())
            || !baseline.scenario().id().equals(first.scenarioId())
            || !comparison.scenario().id().equals(second.scenarioId())
            || first.maxRounds() != second.maxRounds() || first.samples().size() != second.samples().size()) {
            throw new IllegalArgumentException("Incompatible comparison inputs");
        }
        var result = new ArrayList<Pair>();
        for (int i = 0; i < first.samples().size(); i++) {
            result.add(new Pair(first.samples().get(i), second.samples().get(i)));
        }
        return List.copyOf(result);
    }

    private static long hp(List<View> views) {
        return views.stream().filter(v -> v.definition().side() == Side.PARTY).mapToLong(View::hp).sum();
    }

    private static long mp(List<View> views) {
        return views.stream().filter(v -> v.definition().side() == Side.PARTY).mapToLong(View::mp).sum();
    }

    static String summary(Catalog catalog, String encounter, Batch batch) {
        var source = catalog.observed().get(encounter);
        return String.format(Locale.ROOT,
            "F15_OBSERVED revision=%s encounter=%s route=%s map=%s event=%s policy=%s seeds=%d..%d n=%d "
                + "escape=%d outcomes=%s rounds=%d/%.1f/%d/%d hpStart=%d hpEndMin=%d hpEndMax=%d "
                + "mpStart=%d mpEndMin=%d mpEndMax=%d fallenMax=%d consumedUnits=%d firstSeeds=%s",
            catalog.revision(), encounter, source.route(), source.map(), source.event(), batch.policy(),
            batch.samples().getFirst().seed(), batch.samples().getLast().seed(), batch.samples().size(),
            source.scenario().escapeChance(), batch.counts(), batch.min(), batch.median(), batch.p95(), batch.max(),
            batch.samples().getFirst().hpBefore(), batch.samples().stream().mapToLong(Sample::hpAfter).min().orElseThrow(),
            batch.samples().stream().mapToLong(Sample::hpAfter).max().orElseThrow(),
            batch.samples().getFirst().mpBefore(), batch.samples().stream().mapToLong(Sample::mpAfter).min().orElseThrow(),
            batch.samples().stream().mapToLong(Sample::mpAfter).max().orElseThrow(),
            batch.samples().stream().mapToLong(Sample::fallen).max().orElseThrow(),
            batch.samples().stream().flatMap(s -> s.consumed().values().stream()).mapToLong(Integer::longValue).sum(),
            batch.firstSeed());
    }
}
