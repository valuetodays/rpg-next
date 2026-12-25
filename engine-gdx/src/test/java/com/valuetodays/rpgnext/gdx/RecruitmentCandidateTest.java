package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.GridMovement.Direction;
import com.valuetodays.rpgnext.core.TilePosition;
import com.valuetodays.rpgnext.core.content.GameSave;
import com.valuetodays.rpgnext.core.content.SaveFile;
import com.valuetodays.rpgnext.core.event.GameProgress.EventKey;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

/** F10.11B: run an isolated external candidate through the real chapter, never promote it. */
class RecruitmentCandidateTest {
    private static final String PREFIX = "map.M03.event.next_day_visit.";
    private static final String V21 = "chapter-01-classified-v21";
    private static final String CANDIDATE = "fixture-f10-11b";
    private static final String LIU = "那我就放心些了。许兄说的渡口，我也想去看看。一起走吧。";
    private static final String SHEN = "好。先去渡口，回来再看许兄。";
    private static final EventKey VISIT = new EventKey("M03", "next_day_visit");
    @TempDir Path directory;

    private StoryContentBundle candidate(String name, boolean rejectCommit) throws Exception {
        Path root = directory.resolve(name);
        HistoricalV21.export(root);
        var official = StoryContentBundle.load(root).manifest();
        assertEquals(V21, official.revision());
        Path file = root.resolve(official.chapter());
        String source = Files.readString(file).replace("\r\n", "\n");
        int start = source.indexOf(PREFIX + "triggers=");
        int end = source.indexOf(PREFIX + "lock=ALL", start) + (PREFIX + "lock=ALL").length();
        assertTrue(start >= 0 && end > start);
        String original = source.substring(start, end);
        assertTrue(original.contains(PREFIX + "actions=15\n"));
        String replacement;
        try (var resource = getClass().getResourceAsStream("/fixtures/f10-11b/next-day-visit.properties")) {
            assertNotNull(resource);
            replacement = new String(resource.readAllBytes(), StandardCharsets.UTF_8).replace("\r\n", "\n").stripTrailing();
        }
        // Verify all pre-existing treatment actions and the exact guarded transaction.
        assertEquals(original.substring(0, original.indexOf(PREFIX + "action.14.type=")).replace("actions=15", "actions=20"),
            replacement.substring(0, replacement.indexOf(PREFIX + "action.14.type=")));
        assertEquals(original.substring(original.indexOf(PREFIX + "action.15.type=")).replace(PREFIX + "action.15.", PREFIX + "action.20."),
            replacement.substring(replacement.indexOf(PREFIX + "action.20.type=")));
        if (rejectCommit) {
            replacement = replacement.replace(".expected=night_scene_done:true;", ".expected=night_scene_done:false;");
            assertTrue(replacement.contains(".expected=night_scene_done:false;"));
        }
        Files.writeString(file, source.substring(0, start) + replacement + source.substring(end));
        Path manifest = root.resolve(StoryContentBundle.MANIFEST);
        Files.writeString(manifest, Files.readString(manifest).replace("revision=" + V21, "revision=" + CANDIDATE));
        var result = StoryContentBundle.load(root);
        assertEquals(CANDIDATE, result.manifest().revision());
        assertEquals("chapter-01-classified-v22", StoryContentBundle.load((Path) null).manifest().revision());
        return result;
    }

    static List<String> party(ChapterOnePlaythroughTest.Playthrough p) {
        return p.game.party().stream().map(c -> c.growth().id()).toList();
    }

    static void unjoined(ChapterOnePlaythroughTest.Playthrough p) {
        assertEquals(List.of("char_a"), party(p));
        assertFalse(p.game.runtime().progress().flag("healer_joined"));
        assertFalse(p.game.runtime().progress().flag("investigation_open"));
    }

    static void joined(ChapterOnePlaythroughTest.Playthrough p) {
        assertEquals(List.of("char_a", "char_b"), party(p));
        assertTrue(p.game.runtime().progress().flag("healer_joined"));
        assertTrue(p.game.runtime().progress().flag("investigation_open"));
        assertTrue(p.game.runtime().progress().completedOnce().contains(VISIT));
        assertFalse(p.game.runtime().movement().positions().containsKey("liuqinghe"));
        assertNull(p.game.runtime().activeEvent());
        assertTrue(p.game.runtime().pendingEvents().isEmpty());
        assertTrue(p.game.canSave());
    }

    static void beforeInterview(ChapterOnePlaythroughTest.Playthrough p) {
        unjoined(p);
        p.door("pharmacy_door", "M03", "player");
        unjoined(p);
        p.talkRegion("patient_area", "patient_scene");
        unjoined(p);
        p.door("exit_to_m01", "M01", "from_pharmacy");
        p.door("inn_door", "M02", "player");
        unjoined(p);
        assertTrue(p.game.runtime().movement().positions().containsKey("liuqinghe"));
        p.talkActor("innkeeper", "night_scene");
        unjoined(p);
        assertTrue(p.game.canSave());
    }

    static void read(ChapterOnePlaythroughTest.Playthrough p, Path file) throws Exception {
        GameSave saved = SaveFile.read(file);
        p.game.restore(saved);
        p.speed();
        assertEquals(saved, p.game.snapshot());
    }

    @Test void visibleMutualDecisionPrecedesExactlyOneMembershipCommitAndCrossReadsV21() throws Exception {
        var bundle = candidate("decision", false);
        var p = new ChapterOnePlaythroughTest.Playthrough(bundle);
        unjoined(p);
        var lines = new ArrayList<String>();
        p.openInvestigation(runtime -> {
            unjoined(p);
            var dialogue = runtime.dialogue();
            if (dialogue == null || !Set.of(LIU, SHEN).contains(dialogue.text())) {
                return;
            }
            lines.add(dialogue.text());
            assertEquals(dialogue.text().equals(LIU) ? "柳清禾" : "沈舟", dialogue.speaker());
            assertEquals(new TilePosition(8, 3), runtime.movement().position("liuqinghe"));
            assertEquals(new TilePosition(8, 2), runtime.movement().position("player"));
            assertEquals(Direction.DOWN, runtime.facing("liuqinghe"));
            assertEquals(Direction.UP, runtime.facing("player"));
            assertEquals("player", runtime.cameraActor());
            assertFalse(p.game.canSave());
        });
        assertEquals(List.of(LIU, SHEN), lines);
        joined(p);
        var baseline = new ChapterOnePlaythroughTest.Playthrough(HistoricalV21.load());
        baseline.openInvestigation();
        var before = baseline.game.snapshot();
        var after = p.game.snapshot();
        assertEquals(before.characters(), after.characters());
        assertEquals(before.bag(), after.bag());
        assertEquals(before.silver(), after.silver());
        assertEquals(before.leaderScopes(), after.leaderScopes());
        assertEquals(before.world().flags(), after.world().flags());
        assertEquals(before.world().completedOnce(), after.world().completedOnce());
        assertEquals(before.world().positions(), after.world().positions());
        Path original = directory.resolve("v21.sav");
        Path changed = directory.resolve("candidate.sav");
        SaveFile.write(original, before);
        SaveFile.write(changed, after);
        read(p, original);
        joined(p);
        read(baseline, changed);
        joined(baseline);
        p.roundTrip(directory.resolve("joined-restore.sav"));
        joined(p);
    }

    static void retryViaFamily(ChapterOnePlaythroughTest.Playthrough p) {
        p.interactActor("child_family");
        // SCENE_TRANSFER completes the retry event synchronously; the new map owns a queued continuation.
        assertEquals("M03", p.map());
        assertEquals(new TilePosition(8, 2), p.player());
        assertNull(p.game.runtime().activeEvent());
        assertEquals(List.of("next_day_visit"), p.game.runtime().pendingEvents().stream()
            .map(e -> e.eventId()).toList());
        assertFalse(p.game.canSave());
        unjoined(p);
        p.drain(runtime -> {
            unjoined(p);
            assertFalse(runtime.progress().completedOnce().contains(VISIT));
            assertFalse(p.game.canSave());
        });
    }

    @Test void rejectedGuardLeavesSoloSaveAndRealRetryJoinsWithoutConsumingOnceEarly() throws Exception {
        var official = new ChapterOnePlaythroughTest.Playthrough(HistoricalV21.load());
        beforeInterview(official);
        Path old = directory.resolve("before.sav");
        SaveFile.write(old, official.game.snapshot());
        assertEquals(Set.of("char_a"), SaveFile.read(old).characters().keySet());
        var failure = new ChapterOnePlaythroughTest.Playthrough(candidate("reject-guard", true));
        read(failure, old);
        unjoined(failure);
        failure.talkActor("xuyan", "xuyan_interview");
        assertEquals("M03", failure.map());
        unjoined(failure);
        assertTrue(failure.game.runtime().progress().flag("interview_discussed"));
        assertFalse(failure.game.runtime().progress().flag("child_revisited"));
        assertFalse(failure.game.runtime().progress().flag("xuyan_interviewed"));
        assertFalse(failure.game.runtime().progress().completedOnce().contains(VISIT));
        assertFalse(failure.game.runtime().movement().positions().containsKey("liuqinghe"));
        assertTrue(failure.game.canSave());
        Path failed = directory.resolve("failed.sav");
        SaveFile.write(failed, failure.game.snapshot());
        assertEquals(Set.of("char_a"), SaveFile.read(failed).characters().keySet());
        var retry = new ChapterOnePlaythroughTest.Playthrough(candidate("retry", false));
        read(retry, failed);
        unjoined(retry);
        retryViaFamily(retry);
        joined(retry);
        retry.roundTrip(directory.resolve("retried.sav"));
        joined(retry);
        read(official, failed);
        retryViaFamily(official);
        joined(official);
        assertEquals(official.game.snapshot().characters(), retry.game.snapshot().characters());
        assertEquals(official.game.snapshot().world().flags(), retry.game.snapshot().world().flags());
        var production = new ChapterOnePlaythroughTest.Playthrough();
        read(production, failed);
        retryViaFamily(production);
        joined(production);
        assertEquals(retry.game.snapshot(), production.game.snapshot());
    }

    @Test void allFourInvestigationRoutesReachExistingEndingInCandidate() throws Exception {
        var bundle = candidate("routes", false);
        for (boolean dock : List.of(false, true)) {
            for (boolean pharmacy : List.of(false, true)) {
                var p = new ChapterOnePlaythroughTest.Playthrough(bundle);
                var suite = new ChapterOnePlaythroughTest();
                suite.directory = Files.createDirectory(directory.resolve("route-" + dock + "-" + pharmacy));
                suite.run(p, dock, pharmacy, true);
                assertTrue(p.game.completed());
                assertEquals(List.of("char_a", "char_b"), party(p));
                p.roundTrip(suite.directory.resolve("ending.sav"));
                assertTrue(p.game.completed());
            }
        }
    }
}
