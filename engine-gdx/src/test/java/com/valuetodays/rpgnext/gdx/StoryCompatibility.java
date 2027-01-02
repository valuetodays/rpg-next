package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.content.GameSession;
import com.valuetodays.rpgnext.core.content.SaveFile;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

/** Only generated checkpoints, never an installed pack or a player's save directory. */
public final class StoryCompatibility {
    static StoryContentBundle variablePack(String variables) throws Exception {
        return WhenIntegrationTest.fixture(text -> text + "\n" + variables);
    }

    static final String VISITS = """
        variables=practice_visits
        variable.practice_visits.initial=0
        variable.practice_visits.min=0
        variable.practice_visits.max=2
        """;

    static void variableMatrix(Path root) throws Exception {
        var original = StoryContentBundle.load((Path) null);
        var variable = variablePack(VISITS);
        var expanded = variablePack(VISITS.replace("variables=practice_visits", "variables=practice_visits,rank")
            .replace("initial=0", "initial=1") + """
            variable.rank.initial=-2
            variable.rank.min=-3
            variable.rank.max=5
            """);
        var legacy = new ChapterOnePlaythroughTest.Playthrough(original).game;
        var old = SaveFile.slot(root, false, false, true);
        SaveFile.write(old, legacy.snapshot());
        var originalBytes = Files.readAllBytes(old);
        var first = new ChapterOnePlaythroughTest.Playthrough(variable).game;
        first.restore(SaveFile.read(SaveFile.slot(root, false, true, false)));
        assertEquals(java.util.Map.of("practice_visits", 0), first.runtime().progress().variables());
        var slot = SaveFile.slot(root, false, true, true);
        SaveFile.write(slot, first.snapshot());
        var disk = SaveFile.read(slot);
        assertEquals(first.snapshot(), disk);
        var upgraded = new ChapterOnePlaythroughTest.Playthrough(expanded).game;
        upgraded.restore(disk);
        assertEquals(java.util.Map.of("practice_visits", 0, "rank", -2), upgraded.runtime().progress().variables());
        var before = legacy.snapshot();
        assertThrows(IllegalArgumentException.class, () -> legacy.restore(disk));
        assertEquals(before, legacy.snapshot());
        var originalState = first.snapshot();
        assertThrows(IllegalArgumentException.class, () -> first.restore(upgraded.snapshot()));
        assertEquals(originalState, first.snapshot());
        var narrow = variablePack(VISITS.replace("initial=0", "initial=1").replace("min=0", "min=1"));
        var restricted = new ChapterOnePlaythroughTest.Playthrough(narrow).game;
        var prior = restricted.snapshot();
        assertThrows(IllegalArgumentException.class, () -> restricted.restore(disk));
        assertEquals(prior, restricted.snapshot());
        assertArrayEquals(originalBytes, Files.readAllBytes(old));
        assertEquals(disk, SaveFile.read(slot));
        assertTrue(StoryDiff.variables(variable, expanded).stream().anyMatch(s -> s.startsWith("VARIABLE+ rank")));
        assertTrue(StoryDiff.variables(expanded, variable).stream().anyMatch(s -> s.startsWith("VARIABLE- rank")));
        assertTrue(StoryDiff.variables(variable, narrow).stream().anyMatch(s -> s.startsWith("RANGE ")));
        assertTrue(StoryDiff.variables(variable, narrow).stream().anyMatch(s -> s.startsWith("INITIAL ")));
        System.out.println("F14_COMPAT legacy=preserved v4_to_v5=ok add=ok remove=reject narrow=reject rollback=ok");
    }

    static void formal(Path root) throws Exception {
        var original = StoryContentBundle.load((Path) null);
        var trial = StoryCleanup.candidate(root.resolve("candidate"));
        for (var source : List.of(original, trial)) {
            var dir = root.resolve(source.manifest().revision());
            ChapterOnePlaythroughTest.recordedRoute(source, dir, "full", (game, restored) -> {});
            for (var target : List.of(original, trial)) {
                verify(source, target, dir);
            }
        }
    }

    static void integrated(Path root) throws Exception {
        var current = IntegratedPlaytestTest.assembled(root);
        // F13 deliberately exercises the historical authoring data on a private copy.
        var art = root.resolve("new").resolve(current.manifest().art());
        try (var in = java.util.Objects.requireNonNull(
                StoryCompatibility.class.getResourceAsStream("/playtest/dialogue.properties"))) {
            Files.writeString(art, "\n" + new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8),
                java.nio.file.StandardOpenOption.APPEND);
        }
        var original = StoryContentBundle.load(root.resolve("new"));
        var old = QuestHandoffTest.presentationCandidate(root.resolve("D"));
        var source = root.resolve("new");
        Path copy = Files.createDirectory(root.resolve("clean"));
        var input = StoryContentBundle.directory(source);
        for (String name : original.manifest().files()) {
            var file = copy.resolve(name);
            Files.createDirectories(file.getParent());
            try (var stream = input.open(name)) {
                Files.copy(stream, file);
            }
        }
        var trial = StoryCleanup.pruneCopy(copy, StoryContentBundle.load(copy), "chapter-01-integrated-f13-test");
        var a = StoryDiff.Pack.open(source);
        var b = StoryDiff.Pack.open(copy);
        var left = StoryIndex.from(original);
        var right = StoryIndex.from(trial);
        assertTrue(StoryBindings.orphans(left).isEmpty());
        assertEquals(java.util.Set.of("M03/npc_liuqinghe_treated#1"), StoryBindings.orphans(right));
        assertEquals(361, bound(left));
        assertEquals(360, bound(right));
        assertEquals(128, PlaytestAudit.inspect(trial).events());
        assertEquals(51, PlaytestAudit.inspect(trial).images());
        var cues = StoryBindings.pairs(a);
        assertEquals(90, cues.size());
        assertEquals(19, cues.keySet().stream().map(k -> k.split("#")[0]).distinct().count());
        assertEquals(cues, StoryBindings.pairs(b));
        assertEquals(List.of("IDENTITY M03/npc_liuqinghe_treated#1"),
            StoryBindings.compare(a, b, left, right));
        for (var pack : List.of(old, original, trial)) {
            PlaytestEntry.prepare(pack, root.resolve(pack.manifest().revision()));
        }
        verify(old, original, root.resolve(old.manifest().revision()));
        verify(original, trial, root.resolve(original.manifest().revision()));
        verify(trial, original, root.resolve(trial.manifest().revision()));
        assertEquals(131, StoryIndex.from(StoryContentBundle.load(source)).nodes().size());
        System.out.println("F13_BINDINGS bound=361->360 pairEvents=19 cues=90 images=51");
    }

    private static long bound(StoryIndex index) {
        return StoryBindings.lines(index).values().stream().filter(l -> l.portraitActor() != null).count();
    }

    static void verify(StoryContentBundle from, StoryContentBundle to, Path dir) throws Exception {
        for (int id = 2; id <= 11; id++) {
            boolean ending = id == 11;
            var file = dir.resolve(ending ? "f09-ending.sav" : "point-" + id + ".sav");
            var bytes = Files.readAllBytes(file);
            var disk = SaveFile.read(file);
            var baseline = GameSession.forChapter(from.base(), from.chapter());
            baseline.restore(disk);
            var fresh = GameSession.forChapter(to.base(), to.chapter());
            fresh.restore(disk);
            assertEquals(ending ? GameSession.Mode.ENDING : GameSession.Mode.EXPLORING, fresh.mode());
            assertEquals(disk, fresh.snapshot());
            assertEquals(baseline.objective(), fresh.objective());
            assertEquals(baseline.storyTasks(), fresh.storyTasks());
            assertEquals(baseline.storyItems(), fresh.storyItems());
            assertEquals(baseline.mapLeaderIdentity(), fresh.mapLeaderIdentity());
            assertTrue(fresh.drainResourceFeedback().isEmpty());
            assertArrayEquals(bytes, Files.readAllBytes(file));
        }
        var p = new ChapterOnePlaythroughTest.Playthrough(to);
        p.game.restore(SaveFile.read(dir.resolve("point-8.sav")));
        p.speed();
        p.enter("warehouse_battle");
        p.expectEvent("warehouse_battle_both");
        p.drain();
        p.fight(true);
        p.drain();
        var victory = SaveFile.read(dir.resolve("point-9.sav"));
        assertEquals(victory, p.game.snapshot());
        p.game.restore(victory);
        p.speed();
        var bag = p.game.bag();
        long silver = p.game.silver();
        long exp = p.game.experience();
        p.door("exit_to_m04", "M04", "from_warehouse");
        p.door("warehouse_door", "M05", "player");
        p.enter("warehouse_battle");
        assertNull(p.game.runtime().activeEvent());
        assertEquals(GameSession.Mode.EXPLORING, p.game.mode());
        assertEquals(bag, p.game.bag());
        assertEquals(silver, p.game.silver());
        assertEquals(exp, p.game.experience());
        p.game.restore(SaveFile.read(dir.resolve("point-10.sav")));
        p.speed();
        p.enter("chapter_exit");
        p.expectEvent("chapter_finish");
        p.drain();
        assertEquals(GameSession.Mode.ENDING, p.game.mode());
        assertTrue(p.game.completed());
        System.out.println("F13_COMPAT " + from.manifest().revision() + " -> " + to.manifest().revision()
            + " points=9 ending=1 battle=ok reentry=ok");
    }

    public static void main(String[] args) throws Exception {
        if (args.length != 0) {
            throw new IllegalArgumentException("No external slots accepted");
        }
        long start = System.nanoTime();
        System.out.println("START " + Instant.now());
        var root = Files.createTempDirectory("story-compat-");
        try {
            formal(root);
            integrated(root);
            variableMatrix(root);
        } finally {
            StoryDiff.clean(root);
            System.out.println("END " + Instant.now() + " elapsed=" + (System.nanoTime() - start) / 1_000_000 + "ms");
        }
    }
}
