package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.event.EventDefinition;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static com.valuetodays.rpgnext.core.event.EventDefinition.*;
import static org.junit.jupiter.api.Assertions.*;

class StoryVerificationTest {
    @TempDir Path root;

    @Test void removalChangesOnlyThreeDefinitionsAndLeavesOneDReference() throws Exception {
        var source = StoryDiff.Pack.open(null);
        var path = root.resolve("trial");
        StoryCleanup.candidate(path);
        var trial = StoryDiff.Pack.open(path);
        assertEquals(List.of(), StoryDiff.compare(source, source));
        var rows = StoryDiff.compare(source, trial);
        var expected = new TreeSet<>(List.of("FILE content-pack.properties",
            "FILE " + source.bundle().manifest().chapter()));
        StoryCleanup.REMOVED.forEach(key -> expected.add("EVENT- " + key));
        assertEquals(expected, new TreeSet<>(rows));
        assertEquals(Set.of("M03/npc_liuqinghe_treated#1"),
            StoryBindings.newlyBroken(StoryIndex.from(source.bundle()), StoryIndex.from(trial.bundle())));
        assertEquals(3, StoryDiff.compare(trial, source).stream().filter(r -> r.startsWith("EVENT+")).count());
        StoryDiff.main(new String[0]);
        System.out.println("F13_DIFF removed=3 orphan=1 persistedChanges=0");
    }

    @Test void stableIdsExposeOrderConditionsActionsAndLostPersistence() {
        var one = new EventDefinition("one", List.of(new ActorInteraction("host")), List.of(),
            List.of(new SetFlag("started", true)), Eligibility.PLAYER, Repeat.ONCE, 0, LockScope.ALL);
        var two = new EventDefinition("two", one.triggers(), List.of(), List.of(new Say("甲", "好")),
            Eligibility.PLAYER, Repeat.REPEATABLE, 0, LockScope.ALL);
        var changed = new EventDefinition("one", one.triggers(), List.of(new FlagCondition("started", true)),
            List.of(new Say("甲", "已完成")), Eligibility.PLAYER, Repeat.REPEATABLE, 1, LockScope.ALL);
        var rows = StoryDiff.events(index(one, two), index(two, changed));
        assertTrue(rows.contains("PERSIST- ONCE M01/one"));
        assertTrue(rows.contains("PERSIST- FLAG started"));
        for (String prefix : List.of("ORDER ", "CONDITIONS ", "WRITES ", "SAY ", "DISPATCH ")) {
            assertTrue(rows.stream().anyMatch(s -> s.startsWith(prefix + "M01/one")), rows.toString());
        }
    }

    private static StoryIndex index(EventDefinition... entries) {
        var nodes = new LinkedHashMap<String, StoryIndex.Node>();
        for (var event : entries) {
            var node = StoryIndex.describe("M01", event);
            nodes.put(node.key(), node);
        }
        return new StoryIndex(nodes, List.of());
    }

    @Test void sameActorTextDriftIsVisibleAndDanglingCueFailsLoading() throws Exception {
        var before = IntegratedPlaytestTest.assembled(root);
        var pack = root.resolve("new");
        var file = pack.resolve(before.manifest().chapter());
        String original = Files.readString(file);
        String key = "map.M03.event.patient_scene.action.15.text=";
        assertTrue(original.contains(key));
        Files.writeString(file, original.replace(key, key + "复查"));
        var after = StoryDiff.Pack.open(pack);
        Files.writeString(file, original);
        var baseline = StoryDiff.Pack.open(pack);
        assertTrue(StoryBindings.compare(baseline, after, StoryIndex.from(before), StoryIndex.from(after.bundle()))
            .contains("REVIEW_TEXT M03/patient_scene#15"));
        Files.writeString(file, original + "\nmap.M03.event.missing.action.1.portraitActor=char_b\n");
        var error = assertThrows(java.io.IOException.class, () -> StoryContentBundle.load(pack));
        assertInstanceOf(IllegalArgumentException.class, error.getCause());
        assertTrue(error.getMessage().contains("missing"));
    }

    @Test void formalSavesInBothDirectionsAndBothSelfReads() throws Exception {
        StoryCompatibility.formal(root);
    }

    @Test void originalDAndBothIntegratedDirections() throws Exception {
        StoryCompatibility.integrated(root);
    }

    @Test void replayChecksCharacterResourcesAcrossReload() throws Exception {
        var checks = List.of("vitals char_a 1 48 12", "knows char_a slash true",
            "knows char_a wind false", "poisoned char_a false");
        var lines = new ArrayList<>(checks);
        lines.add("saveReload");
        lines.addAll(checks);
        StoryReplay.run("resources.story", lines, root);
    }

    @Test void replayChecksRecruitedMemberAfterBattleAndReload() throws Exception {
        var lines = new ArrayList<>(StoryReplay.sample());
        int save = lines.lastIndexOf("saveReload");
        assertTrue(save > lines.indexOf("battle kite_robbery"));
        var checks = List.of("knows char_b heal true", "poisoned char_b false", "knows char_a slash true");
        lines.addAll(save, checks);
        lines.addAll(checks);
        StoryReplay.run("recruit.story", lines, root);
    }

    @Test void replayRejectsMissingMembersAndUnknownSkillsEvenForNegativeAssertions() throws Exception {
        var bundle = StoryContentBundle.load((Path) null);
        for (var line : List.of("poisoned nonexistent false", "knows char_b heal false",
                "knows char_a unknown_skill false", "knows char_a slash yes", "vitals char_a 1 48")) {
            var error = assertThrows(AssertionError.class,
                () -> StoryReplay.run("bad.story", List.of("# probe", line), root, bundle));
            assertTrue(error.getMessage().contains("bad.story:2 [M01] " + line));
        }
    }

    @Test void replayIdentifiesWhichCharacterValueDiffers() throws Exception {
        var bundle = StoryContentBundle.load((Path) null);
        var cases = Map.of("vitals char_a 2 48 12", "Level", "vitals char_a 1 47 12", "HP",
            "vitals char_a 1 48 11", "MP", "knows char_a slash false", "Known skill",
            "poisoned char_a true", "Poison");
        for (var entry : cases.entrySet()) {
            var error = assertThrows(AssertionError.class,
                () -> StoryReplay.run("wrong.story", List.of(entry.getKey()), root, bundle));
            assertTrue(error.getMessage().contains(entry.getValue()), error::getMessage);
        }
    }

    private static List<String> throughKite() throws Exception {
        var lines = StoryReplay.sample();
        int index = lines.indexOf("battle kite_robbery");
        assertTrue(index >= 0);
        return new ArrayList<>(lines.subList(0, index + 1));
    }

    @Test void separatesKiteBattleFromRewardsAndStoryContinuation() throws Exception {
        var lines = throughKite();
        lines.addAll(List.of("battleDelta FIGHT mp/char_a -3", "battleDelta FIGHT mp/char_b 0",
            "battleDelta FIGHT bag/herb 0", "battleDelta REWARD silver 0", "battleDelta REWARD xp/char_a 0",
            "drain", "battleDelta STORY mp/char_a 0", "battleDelta STORY silver 0", "saveReload"));
        StoryReplay.run("kite-delta.story", lines, root);
    }

    @Test void checksActualDropsExperienceAndLevelOnlyAtSettlement() throws Exception {
        var pack = root.resolve("isolated");
        StoryContentBundle.exportBundled(pack);
        Path encounters;
        try (var files = Files.walk(pack)) {
            encounters = files.filter(p -> p.endsWith("encounters.json")).findFirst().orElseThrow();
        }
        String original = Files.readString(encounters);
        int start = original.indexOf("\"kite_robbery\"");
        assertTrue(start > 0);
        String changed = original.substring(start).replaceFirst("\"experience\": 0", "\"experience\": 20")
            .replaceFirst("\"silver\": 0", "\"silver\": 7")
            .replaceFirst("\"drops\": \\{\\}", "\"drops\": {\"herb\": 2}");
        Files.writeString(encounters, original.substring(0, start) + changed);
        var lines = throughKite();
        lines.addAll(List.of("battleDelta FIGHT xp/char_a 0", "battleDelta FIGHT silver 0",
            "battleDelta FIGHT bag/herb 0", "battleDelta REWARD xp/char_a 20",
            "battleDelta REWARD level/char_a 1", "battleDelta REWARD mp/char_a 0",
            "battleDelta REWARD bag/herb 2", "battleDelta REWARD silver 7",
            "drain", "battleDelta STORY xp/char_a 0", "battleDelta STORY bag/herb 0", "saveReload"));
        StoryReplay.run("drops.story", lines, root, StoryContentBundle.load(pack));
    }

    @Test void rejectsStaleBattleDeltasAfterReloadOrBeforeBattle() throws Exception {
        var bundle = StoryContentBundle.load((Path) null);
        var lines = throughKite();
        String delta = "battleDelta FIGHT silver 0";
        lines.addAll(List.of("drain", "saveReload", delta));
        for (var script : List.of(List.of(delta), lines)) {
            var error = assertThrows(AssertionError.class,
                () -> StoryReplay.run("expired.story", script, root, bundle));
            assertTrue(error.getMessage().contains("Expected adjacent battle"), error::getMessage);
        }
    }

    @Test void rejectsWrongResourcePhaseTimingAndDelta() throws Exception {
        var bundle = StoryContentBundle.load((Path) null);
        var cases = Map.of("FIGHT hp/char_d 0", "nonparticipant", "FIGHT bag/unknown 0", "Unknown resource",
            "STORY silver 0", "requires drain", "OTHER silver 0", "Unknown battle phase",
            "REWARD silver 1", "REWARD silver");
        for (var entry : cases.entrySet()) {
            var lines = throughKite();
            lines.add("battleDelta " + entry.getKey());
            var error = assertThrows(AssertionError.class,
                () -> StoryReplay.run("delta.story", lines, root, bundle));
            assertTrue(error.getMessage().contains("delta.story:" + lines.size()), error::getMessage);
            assertTrue(error.getMessage().contains(entry.getValue()), error::getMessage);
        }
    }
}
