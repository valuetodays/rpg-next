package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.battle.BattleEngine;
import com.valuetodays.rpgnext.core.battle.CombatantDefinition;
import com.valuetodays.rpgnext.core.item.Inventory;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static com.valuetodays.rpgnext.gdx.BattleSimulation.*;
import static org.junit.jupiter.api.Assertions.*;

class BattleObservationsTest {
    @TempDir Path work;

    @Test void formalEncounterCatalogUsesOnlyObservedRoundZeroAndOneHundredIndependentSeeds() throws Exception {
        var bundle = StoryContentBundle.load((Path) null);
        var catalog = BattleObservations.capture(bundle, work.resolve("routes"));
        assertEquals(bundle.manifest().revision(), catalog.revision());
        assertEquals(bundle.base().battle().encounters().keySet(), catalog.triggers().keySet());
        assertFalse(catalog.observed().isEmpty());
        assertTrue(catalog.triggers().entrySet().stream().filter(e -> !e.getValue().isEmpty())
            .allMatch(e -> catalog.observed().containsKey(e.getKey())), "Formal authored encounters must be observed");
        int total = 0;
        for (String id : catalog.triggers().keySet()) {
            if (!catalog.observed().containsKey(id)) {
                System.out.println("F15_UNOBSERVED " + id + " " + catalog.status(id)
                    + " triggers=" + catalog.triggers().get(id));
                continue;
            }
            var source = catalog.observed().get(id);
            assertTrue(catalog.triggers().get(id).contains(source.map() + "/" + source.event()));
            assertTrue(catalog.routes().contains(source.route()));
            var first = BattleObservations.simulate(source.scenario(), Policy.BASIC_V1, 0, 100, 128);
            var repeated = BattleObservations.simulate(source.scenario(), Policy.BASIC_V1, 0, 100, 128);
            assertEquals(first, repeated);
            assertEquals(100, first.counts().values().stream().mapToInt(Integer::intValue).sum());
            assertEquals(100, first.samples().stream().map(BattleObservations.Sample::seed).distinct().count());
            assertEquals(1.0, java.util.Arrays.stream(End.values()).mapToDouble(first::ratio).sum(), 1e-10);
            assertTrue(first.min() <= first.median() && first.median() <= first.p95() && first.p95() <= first.max());
            assertEquals(0, first.samples().getFirst().seed());
            assertEquals(99, first.samples().getLast().seed());
            // A sample is independent of the route that supplied the initial state.
            assertEquals(source.scenario().newBattle(0).combatants(), source.scenario().newBattle(99).combatants());
            System.out.println(BattleObservations.summary(catalog, id, first));
            total += first.samples().size();
        }
        System.out.println("F15_CATALOG revision=" + catalog.revision() + " loaded=" + catalog.triggers().size()
            + " observed=" + catalog.observed().size() + " routes=" + catalog.routes() + " samples=" + total);
    }

    @Test void eachCompletedRouteKeepsItsOwnRealStartingStateAndPairedSeeds() throws Exception {
        var bundle = StoryContentBundle.load((Path) null);
        var catalogs = BattleObservations.captureEachRoute(bundle, work.resolve("all-routes"));
        assertEquals(List.copyOf(StoryCoverage.ROUTES.keySet()),
            catalogs.stream().flatMap(catalog -> catalog.routes().stream()).toList());
        var baselineSources = new java.util.TreeMap<String, BattleObservations.Source>();
        var baselineBatches = new java.util.TreeMap<String, BattleObservations.Batch>();
        int sources = 0;
        int comparisons = 0;
        int samples = 0;
        for (var catalog : catalogs) {
            String route = catalog.routes().getFirst();
            assertEquals(bundle.manifest().revision(), catalog.revision());
            for (String id : catalog.triggers().keySet()) {
                if (!catalog.observed().containsKey(id)) {
                    System.out.println("F15_ROUTE_ABSENT route=" + route + " encounter=" + id
                        + " status=" + catalog.status(id));
                    continue;
                }
                var source = catalog.observed().get(id);
                assertEquals(route, source.route());
                assertTrue(catalog.triggers().get(id).contains(source.map() + "/" + source.event()));
                var battle = source.scenario().newBattle(0);
                var party = battle.combatants().stream()
                    .filter(v -> v.definition().side() == CombatantDefinition.Side.PARTY)
                    .map(v -> v.definition().id() + ":hp=" + v.hp() + "/" + v.definition().maxHp()
                        + ":mp=" + v.mp() + "/" + v.definition().maxMp() + ":atk=" + v.definition().attack()
                        + ":def=" + v.definition().defense() + ":spd=" + v.definition().speed())
                    .toList();
                System.out.println("F15_ROUTE_STATE scenario=" + source.scenario().id() + " party=" + party
                    + " bag=" + new java.util.TreeMap<>(battle.bag().counts()));
                var batch = BattleObservations.simulate(source.scenario(), Policy.BASIC_V1, 0, 20, 128);
                assertEquals(20, batch.counts().values().stream().mapToInt(Integer::intValue).sum());
                System.out.println(BattleObservations.summary(catalog, id, batch));
                sources++;
                samples += batch.samples().size();
                if (!baselineSources.containsKey(id)) {
                    baselineSources.put(id, source);
                    baselineBatches.put(id, batch);
                    continue;
                }
                var first = baselineSources.get(id);
                var firstBatch = baselineBatches.get(id);
                var paired = BattleObservations.pair(first, firstBatch, source, batch);
                assertEquals(20, paired.size());
                assertEquals(firstBatch.samples(), paired.stream().map(BattleObservations.Pair::baseline).toList());
                assertEquals(batch.samples(), paired.stream().map(BattleObservations.Pair::comparison).toList());
                long changed = paired.stream().filter(p -> p.baseline().end() != p.comparison().end()).count();
                double roundDelta = paired.stream().mapToInt(p -> p.comparison().rounds() - p.baseline().rounds()).average().orElseThrow();
                double hpLossDelta = paired.stream().mapToLong(p ->
                    (p.comparison().hpBefore() - p.comparison().hpAfter())
                        - (p.baseline().hpBefore() - p.baseline().hpAfter())).average().orElseThrow();
                System.out.println("F15_ROUTE_PAIR encounter=" + id + " baseline=" + first.scenario().id()
                    + " comparison=" + source.scenario().id() + " n=" + paired.size()
                    + " changedEnd=" + changed + " meanRoundDelta=" + roundDelta + " meanHpLossDelta=" + hpLossDelta);
                comparisons++;
            }
        }
        assertTrue(comparisons > 0, "Expected shared encounters across completed formal routes");
        assertEquals(sources - baselineSources.size(), comparisons);
        assertEquals(sources * 20, samples);
        System.out.println("F15_ROUTE_MATRIX routes=" + catalogs.size() + " sources=" + sources
            + " pairs=" + comparisons + " samples=" + samples);
    }

    @Test void pairedComparisonRejectsDifferentSeedsAndRoundLimits() throws Exception {
        var bundle = StoryContentBundle.load((Path) null);
        var catalog = BattleObservations.capture(bundle, work.resolve("pair-validation"));
        var source = catalog.observed().values().iterator().next();
        var first = BattleObservations.simulate(source.scenario(), Policy.BASIC_V1, 0, 2, 128);
        var second = BattleObservations.simulate(source.scenario(), Policy.BASIC_V1, 1, 2, 128);
        var shortBatch = BattleObservations.simulate(source.scenario(), Policy.BASIC_V1, 0, 2, 1);
        assertThrows(IllegalArgumentException.class, () -> BattleObservations.pair(source, first, source, second));
        assertThrows(IllegalArgumentException.class, () -> BattleObservations.pair(source, first, source, shortBatch));
        var identical = BattleObservations.pair(source, first, source, first);
        assertEquals(2, identical.size());
        assertTrue(identical.stream().allMatch(pair -> pair.baseline().equals(pair.comparison())));
    }

    @Test void tacticalAndBasicUseIdenticalRealRouteStatesAndPairedSeeds() throws Exception {
        var bundle = StoryContentBundle.load((Path) null);
        var catalogs = BattleObservations.captureEachRoute(bundle, work.resolve("policy-routes"));
        int sourceCount = 0;
        int pairCount = 0;
        for (var catalog : catalogs) {
            for (var source : catalog.observed().values()) {
                var basic = BattleObservations.simulate(source.scenario(), Policy.BASIC_V1, 0, 20, 128);
                var tactical = BattleObservations.simulate(source.scenario(), Policy.TACTICAL_V1, 0, 20, 128);
                assertEquals(tactical, BattleObservations.simulate(source.scenario(), Policy.TACTICAL_V1, 0, 20, 128));
                assertEquals(20, basic.counts().values().stream().mapToInt(Integer::intValue).sum());
                assertEquals(20, tactical.counts().values().stream().mapToInt(Integer::intValue).sum());
                var pairs = BattleObservations.pair(source, basic, source, tactical);
                assertEquals(20, pairs.size());
                assertTrue(pairs.stream().allMatch(p -> p.baseline().hpBefore() == p.comparison().hpBefore()
                    && p.baseline().mpBefore() == p.comparison().mpBefore()));
                System.out.println("F15_POLICY_BASE " + BattleObservations.summary(catalog, source.encounter(), basic));
                System.out.println("F15_POLICY_CMP " + BattleObservations.summary(catalog, source.encounter(), tactical));
                long endChanges = pairs.stream().filter(p -> p.baseline().end() != p.comparison().end()).count();
                double rounds = pairs.stream().mapToInt(p -> p.comparison().rounds() - p.baseline().rounds()).average().orElseThrow();
                double hp = pairs.stream().mapToLong(p -> p.comparison().hpAfter() - p.baseline().hpAfter()).average().orElseThrow();
                double mp = pairs.stream().mapToLong(p -> p.comparison().mpAfter() - p.baseline().mpAfter()).average().orElseThrow();
                long medicineDelta = pairs.stream().mapToLong(p ->
                    p.comparison().consumed().values().stream().mapToInt(Integer::intValue).sum()
                        - p.baseline().consumed().values().stream().mapToInt(Integer::intValue).sum()).sum();
                System.out.println("F15_POLICY_PAIR scenario=" + source.scenario().id() + " n=" + pairs.size()
                    + " changedEnd=" + endChanges + " meanRoundDelta=" + rounds + " meanHpEndDelta=" + hp
                    + " meanMpEndDelta=" + mp + " medicineUnitsDelta=" + medicineDelta);
                sourceCount++;
                pairCount += pairs.size();
            }
        }
        assertTrue(sourceCount > 0);
        assertEquals(sourceCount * 20, pairCount);
        System.out.println("F15_POLICY_MATRIX routes=" + catalogs.size() + " sources=" + sourceCount
            + " pairs=" + pairCount + " samples=" + pairCount * 2);
    }

    @Test void batchCountsTimeoutInDenominatorAndValidatesBounds() {
        var a = new BattleEngine.Entry(new CombatantDefinition("a", "A", CombatantDefinition.Side.PARTY,
            true, 40, 10, 1, 0, 20), 40, 3, java.util.Set.of(), List.of());
        var z = new BattleEngine.Entry(new CombatantDefinition("z", "Z", CombatantDefinition.Side.ENEMY,
            false, 40, 10, 1, 0, 1), 40, 0, java.util.Set.of(), List.of());
        var scenario = new Scenario("two-seeds", List.of(a, z), Inventory.empty(), Map.of(), 50);
        var report = BattleObservations.simulate(scenario, Policy.ESCAPE_PROBE_V1, 0, 3, 1);
        assertEquals(3, report.samples().size());
        assertEquals(End.TIMEOUT, report.samples().getFirst().end());
        assertEquals(End.ESCAPED, report.samples().getLast().end());
        assertEquals(1.0, report.ratio(End.TIMEOUT) + report.ratio(End.ESCAPED), 1e-10);
        assertEquals(1, report.min());
        assertEquals(1.0, report.median());
        assertEquals(1, report.p95());
        assertEquals(1, report.max());
        assertThrows(IllegalArgumentException.class, () -> BattleObservations.simulate(scenario, Policy.BASIC_V1, 0, 0, 1));
        assertThrows(IllegalArgumentException.class, () -> BattleObservations.simulate(scenario, Policy.BASIC_V1, 0, 1001, 1));
        assertThrows(ArithmeticException.class, () -> BattleObservations.simulate(scenario, Policy.BASIC_V1, Long.MAX_VALUE, 2, 1));
    }

    private static final String EXPERIMENT_ENCOUNTER = "chapter_hired";
    private static final String EXPERIMENT_ENEMY = "chapter_shortknife";

    private static Map<String, String> snapshot(Path root) throws Exception {
        var result = new java.util.TreeMap<String, String>();
        try (var paths = java.nio.file.Files.walk(root)) {
            for (Path path : paths.filter(java.nio.file.Files::isRegularFile).toList()) {
                result.put(root.relativize(path).toString().replace('\\', '/'),
                    java.util.HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256")
                        .digest(java.nio.file.Files.readAllBytes(path))));
            }
        }
        return result;
    }

    private static com.badlogic.gdx.utils.JsonValue byId(com.badlogic.gdx.utils.JsonValue array, String id) {
        var matches = ClassifiedRuleFiles.array(array).stream()
            .filter(value -> id.equals(value.getString("id"))).toList();
        assertEquals(1, matches.size(), "Expected exactly one definition: " + id);
        return matches.getFirst();
    }

    private static StoryContentBundle attackCandidate(Path path, StoryContentBundle baseline, Path baselinePath,
                                                       String encounterId, String enemyId, int attack) throws Exception {
        StoryContentBundle.exportBundled(path);
        String rules = baseline.manifest().rules().get("encounters");
        var root = ClassifiedRuleFiles.readJson(rules, StoryContentBundle.directory(path));
        var encounter = byId(root.get("encounters"), encounterId);
        var enemy = byId(encounter.get("enemies"), enemyId);
        int original = enemy.getInt("attack");
        assertNotEquals(original, attack);
        enemy.remove("attack");
        enemy.addChild("attack", new com.badlogic.gdx.utils.JsonValue((long) attack));
        java.nio.file.Files.writeString(path.resolve(rules),
            root.toJson(com.badlogic.gdx.utils.JsonWriter.OutputType.json));
        Path manifest = path.resolve(StoryContentBundle.MANIFEST);
        String revision = baseline.manifest().revision();
        String candidateRevision = revision + "-f15-atk-" + attack;
        String originalManifest = java.nio.file.Files.readString(manifest);
        assertTrue(originalManifest.lines().anyMatch(line -> line.equals("revision=" + revision)));
        java.nio.file.Files.writeString(manifest,
            originalManifest.replace("revision=" + revision, "revision=" + candidateRevision));
        var candidate = StoryContentBundle.load(path);
        assertEquals(candidateRevision, candidate.manifest().revision());
        // Compare the complete flattened rule contract, including rewards, not just the target enemy.
        var expected = new java.util.HashMap<>(ClassifiedRuleFiles.load(baseline.manifest().rules(),
            StoryContentBundle.directory(baselinePath)));
        String key = "encounter." + encounterId + ".enemy." + enemyId + ".attack";
        assertEquals(Integer.toString(original), expected.put(key, Integer.toString(attack)));
        assertEquals(expected, ClassifiedRuleFiles.load(candidate.manifest().rules(), StoryContentBundle.directory(path)));
        var before = snapshot(baselinePath);
        var after = snapshot(path);
        assertEquals(before.keySet(), after.keySet());
        assertEquals(java.util.Set.of(StoryContentBundle.MANIFEST, rules),
            before.keySet().stream().filter(file -> !before.get(file).equals(after.get(file)))
                .collect(java.util.stream.Collectors.toSet()));
        var loaded = candidate.base().battle().encounter(encounterId).enemies().stream()
            .filter(entry -> entry.definition().id().equals(enemyId)).findFirst().orElseThrow();
        assertEquals(attack, loaded.definition().attack());
        for (var entry : baseline.base().battle().encounters().entrySet()) {
            if (!entry.getKey().equals(encounterId)) {
                assertEquals(entry.getValue(), candidate.base().battle().encounter(entry.getKey()));
            }
        }
        System.out.println("F15_CANDIDATE_ISOLATION revision=" + candidateRevision + " encounter=" + encounterId
            + " enemy=" + enemyId + " attack=" + original + "->" + attack + " files=" + before.size()
            + " changedFiles=2 changedRuleKeys=1");
        return candidate;
    }

    private static BattleObservations.Source frozenCandidate(BattleObservations.Source source,
                                                                StoryContentBundle candidate) {
        var original = source.scenario();
        var encounter = candidate.base().battle().encounter(source.encounter());
        var entries = new java.util.ArrayList<>(original.entries().stream()
            .filter(entry -> entry.definition().side() == CombatantDefinition.Side.PARTY).toList());
        entries.addAll(encounter.enemies());
        assertEquals(original.escapeChance(), encounter.escapeChance());
        var scenario = new Scenario(original.id() + "/" + candidate.manifest().revision(), entries,
            original.bag(), original.medicines(), original.escapeChance());
        return new BattleObservations.Source(source.encounter(), source.route(), source.map(), source.event(), scenario);
    }

    @Test void isolatedCandidateChangesOnlyOneClassifiedRuleAndItsRevision() throws Exception {
        Path path = work.resolve("baseline");
        StoryContentBundle.exportBundled(path);
        var baseline = StoryContentBundle.load(path);
        var before = snapshot(path);
        var enemy = baseline.base().battle().encounter(EXPERIMENT_ENCOUNTER).enemies().stream()
            .filter(entry -> entry.definition().id().equals(EXPERIMENT_ENEMY)).findFirst().orElseThrow();
        assertEquals(8, enemy.definition().attack());
        attackCandidate(work.resolve("low"), baseline, path, EXPERIMENT_ENCOUNTER, EXPERIMENT_ENEMY, 6);
        attackCandidate(work.resolve("high"), baseline, path, EXPERIMENT_ENCOUNTER, EXPERIMENT_ENEMY, 10);
        assertEquals(before, snapshot(path));
        assertEquals(baseline.base().battle(), StoryContentBundle.load((Path) null).base().battle());
    }

    @Test void isolatedCandidatesUseFrozenRealRouteStatesAndEqualSeedPairs() throws Exception {
        Path path = work.resolve("baseline");
        StoryContentBundle.exportBundled(path);
        var baseline = StoryContentBundle.load(path);
        var before = snapshot(path);
        var candidates = List.of(
            attackCandidate(work.resolve("low"), baseline, path, EXPERIMENT_ENCOUNTER, EXPERIMENT_ENEMY, 6),
            attackCandidate(work.resolve("high"), baseline, path, EXPERIMENT_ENCOUNTER, EXPERIMENT_ENEMY, 10));
        var lowBefore = snapshot(work.resolve("low"));
        var highBefore = snapshot(work.resolve("high"));
        var catalogs = BattleObservations.captureEachRoute(baseline, work.resolve("routes"));
        int sources = 0;
        int samples = 0;
        int pairCount = 0;
        for (var catalog : catalogs) {
            var source = catalog.observed().get(EXPERIMENT_ENCOUNTER);
            assertNotNull(source);
            sources++;
            for (var policy : List.of(Policy.BASIC_V1, Policy.TACTICAL_V1)) {
                var base = BattleObservations.simulate(source.scenario(), policy, 0, 20, 128);
                samples += base.samples().size();
                for (var candidate : candidates) {
                    var variant = frozenCandidate(source, candidate);
                    var first = source.scenario().newBattle(0);
                    var next = variant.scenario().newBattle(0);
                    assertEquals(first.combatants().stream().filter(v -> v.definition().side()
                        == CombatantDefinition.Side.PARTY).toList(), next.combatants().stream()
                        .filter(v -> v.definition().side() == CombatantDefinition.Side.PARTY).toList());
                    assertEquals(first.bag(), next.bag());
                    assertEquals(first.medicines(), next.medicines());
                    assertEquals(first.awaitingCommands(), next.awaitingCommands());
                    var batch = BattleObservations.simulate(variant.scenario(), policy, 0, 20, 128);
                    assertEquals(batch, BattleObservations.simulate(variant.scenario(), policy, 0, 20, 128));
                    var pairs = BattleObservations.pair(source, base, variant, batch);
                    assertEquals(20, pairs.size());
                    for (var pair : pairs) {
                        assertEquals(pair.baseline().hpBefore(), pair.comparison().hpBefore());
                        assertEquals(pair.baseline().mpBefore(), pair.comparison().mpBefore());
                    }
                    assertEquals(20, batch.counts().values().stream().mapToInt(Integer::intValue).sum());
                    samples += batch.samples().size();
                    pairCount += pairs.size();
                    long changed = pairs.stream().filter(pair -> pair.baseline().end() != pair.comparison().end()).count();
                    double rounds = pairs.stream().mapToInt(pair -> pair.comparison().rounds()
                        - pair.baseline().rounds()).average().orElseThrow();
                    double hp = pairs.stream().mapToLong(pair -> pair.comparison().hpAfter()
                        - pair.baseline().hpAfter()).average().orElseThrow();
                    double mp = pairs.stream().mapToLong(pair -> pair.comparison().mpAfter()
                        - pair.baseline().mpAfter()).average().orElseThrow();
                    long fallen = pairs.stream().mapToLong(pair -> pair.comparison().fallen()
                        - pair.baseline().fallen()).sum();
                    long consumed = batch.samples().stream().flatMap(row -> row.consumed().values().stream())
                        .mapToLong(Integer::longValue).sum() - base.samples().stream()
                        .flatMap(row -> row.consumed().values().stream()).mapToLong(Integer::longValue).sum();
                    System.out.println("F15_CANDIDATE_PAIR revision=" + candidate.manifest().revision()
                        + " scenario=" + source.scenario().id() + " policy=" + policy + " n=" + pairs.size()
                        + " base=" + base.counts() + " candidate=" + batch.counts() + " changedEnd=" + changed
                        + " meanRoundDelta=" + rounds + " meanHpEndDelta=" + hp + " meanMpEndDelta=" + mp
                        + " fallenDelta=" + fallen + " medicineUnitsDelta=" + consumed);
                }
            }
        }
        assertEquals(8, sources);
        assertEquals(960, samples);
        assertEquals(640, pairCount);
        assertEquals(before, snapshot(path));
        assertEquals(lowBefore, snapshot(work.resolve("low")));
        assertEquals(highBefore, snapshot(work.resolve("high")));
        System.out.println("F15_CANDIDATE_MATRIX routes=" + catalogs.size() + " sources=" + sources
            + " policies=2 candidates=2 samples=" + samples + " pairs=" + pairCount + " packsUnchanged=true");
    }
}
