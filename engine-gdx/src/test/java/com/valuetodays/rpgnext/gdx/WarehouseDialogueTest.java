package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.content.GameSession;
import com.valuetodays.rpgnext.core.event.GameProgress.EventKey;
import com.valuetodays.rpgnext.core.event.RuntimeCoordinator;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;

/** F27. Capture the actual confirmation waits, not the configured list or the bounded event log. */
class WarehouseDialogueTest {
    @TempDir Path root;

    private record Line(String speaker, String text) {}

    // Script sections 8.2 and 8.5, independent of the content under test.
    private static final List<Line> DOCK_QUESTIONS = List.of(
        new Line("沈舟", "昨夜渡口的缆绳被人割断了。"),
        new Line("持棍棒的男子", "那又如何？"),
        new Line("沈舟", "割绳的人可能伤了手。"),
        new Line("持短刀的男子", "你是在问我，还是在给我定罪？"));
    private static final List<Line> PHARMACY_QUESTIONS = List.of(
        new Line("沈舟", "昨夜有人来买止血药。手掌受伤，来得很急。"),
        new Line("持短刀的男子", "买药的人多了。"),
        new Line("柳清禾", "仓房里这张包装纸，是药铺的红印。"),
        new Line("持短刀的男子", "那又怎样？药是我买的。"));
    private static final List<Line> PHARMACY_REPLIES = List.of(
        new Line("沈舟", "药铺老板记得一个手掌受伤的人。"),
        new Line("持短刀的男子", "那就是我。"));
    private static final List<Line> DOCK_REPLIES = List.of(
        new Line("柳清禾", "血迹就在割口附近。"),
        new Line("持短刀的男子", "我没想到会留在那里。"));

    private record Route(String id, boolean dock, boolean pharmacy) {}
    private static final Route NONE = new Route("none", false, false);
    private static final Route DOCK = new Route("dock", true, false);
    private static final Route PHARMACY = new Route("pharmacy", false, true);
    private static final Route BOTH = new Route("both", true, true);

    private static final class Transcript {
        private final Route route;
        private final List<Line> before = new ArrayList<>();
        private final List<Line> after = new ArrayList<>();
        private boolean heardPharmacy;
        private boolean sawBlood;
        private RuntimeCoordinator session;
        private long load;
        private long execution;
        private int lastAction = -1;
        private int battle = -1;

        Transcript(Route route) {
            this.route = route;
        }

        void observe(GameSession game, String restored) {
            var runtime = game.runtime();
            var event = runtime.activeEvent();
            if (event == null) {
                return;
            }
            var say = runtime.dialogue();
            var progress = runtime.progress();
            if (say != null && event.eventId().equals("pharmacy_evidence_before")
                && say.text().equals("止血药和一卷包扎布。药包上有我铺子的红印。")) {
                assertEquals("M03", runtime.map().id());
                assertEquals("药铺经营者", say.speaker());
                assertFalse(progress.flag("pharmacy_investigated"));
                heardPharmacy = true;
            }
            if (say != null && event.eventId().equals("dock_evidence_before")
                && say.text().equals("不好说。你看，断口边上还有血。")) {
                assertEquals("M04", runtime.map().id());
                assertEquals("柳清禾", say.speaker());
                assertFalse(progress.flag("dock_investigated"));
                sawBlood = true;
            }
            if (!runtime.map().id().equals("M05")
                || !event.eventId().startsWith("warehouse_battle_")) {
                return;
            }
            assertEquals("warehouse_battle_" + route.id(), event.eventId());
            if (session == null) {
                session = runtime;
                load = runtime.mapLoadId();
                execution = event.id();
            }
            assertSame(session, runtime);
            assertEquals(load, runtime.mapLoadId());
            assertEquals(execution, event.id());
            // The no-clue route visits both sites later. Sample facts during the encounter.
            assertEquals(route.dock(), sawBlood);
            assertEquals(route.pharmacy(), heardPharmacy);
            assertEquals(route.dock(), progress.flag("dock_investigated"));
            assertEquals(route.pharmacy(), progress.flag("pharmacy_investigated"));
            assertEquals(route.dock(), progress.completedOnce().contains(new EventKey("M04", "dock_evidence_before")));
            assertEquals(route.pharmacy(), progress.completedOnce().contains(new EventKey("M03", "pharmacy_evidence_before")));
            assertFalse(progress.flag("warehouse_resolved"));
            boolean fighting = game.mode() == GameSession.Mode.BATTLE;
            if ((!fighting && say == null) || event.actionIndex() == lastAction) {
                return;
            }
            assertTrue(event.actionIndex() > lastAction, "Warehouse action order");
            lastAction = event.actionIndex();
            if (fighting) {
                assertNull(say);
                assertEquals(-1, battle);
                assertEquals("chapter_hired", runtime.battleRequest().encounterId());
                battle = lastAction + 1;
            } else {
                var lines = battle < 0 ? before : after;
                lines.add(new Line(say.speaker(), say.text()));
            }
        }
    }

    private Transcript run(StoryContentBundle bundle, Route route, String directory) throws Exception {
        var result = new Transcript(route);
        ChapterOnePlaythroughTest.recordedRoute(bundle, root.resolve(directory), route.id(), result::observe);
        assertTrue(result.battle > 0, route.id());
        return result;
    }

    private static void checkPhase(String name, List<Line> expected, List<Line> actual) {
        for (int i = 0; i < Math.min(expected.size(), actual.size()); i++) {
            assertEquals(expected.get(i), actual.get(i), name + " line " + (i + 1));
        }
        assertEquals(expected.size(), actual.size(), name + " length");
    }

    private static void checkCommon(Transcript none) {
        assertEquals(18, none.before.size());
        assertEquals(52, none.after.size());
        assertEquals(new Line("持短刀的男子", "不劳费心。"), none.before.get(8));
        assertEquals(new Line("沈舟", "昨夜渡口有人受了伤。两位可曾见过？"), none.before.get(9));
        assertEquals(new Line("持短刀的男子", "去了药铺，买了止血药。"), none.after.get(20));
        assertEquals(new Line("沈舟", "为什么到旧仓房？"), none.after.get(21));
        for (var group : List.of(DOCK_QUESTIONS, PHARMACY_QUESTIONS, PHARMACY_REPLIES, DOCK_REPLIES)) {
            for (var conditional : group) {
                for (var phase : List.of(none.before, none.after)) {
                    assertFalse(phase.stream().anyMatch(line -> line.text().equals(conditional.text())),
                        conditional::text);
                }
            }
        }
    }

    private static void compare(Transcript common, Transcript actual) {
        var route = actual.route;
        var before = new ArrayList<>(common.before);
        var after = new ArrayList<>(common.after);
        // Insert each block before the next common line. The order reverses after the fight.
        var questions = new ArrayList<Line>();
        var replies = new ArrayList<Line>();
        if (route.dock()) {
            questions.addAll(DOCK_QUESTIONS);
        }
        if (route.pharmacy()) {
            questions.addAll(PHARMACY_QUESTIONS);
            replies.addAll(PHARMACY_REPLIES);
        }
        if (route.dock()) {
            replies.addAll(DOCK_REPLIES);
        }
        before.addAll(9, questions);
        after.addAll(21, replies);
        checkPhase(route.id() + " before", before, actual.before);
        checkPhase(route.id() + " after", after, actual.after);
    }

    private static String digest(Transcript actual) throws Exception {
        var hash = MessageDigest.getInstance("SHA-256");
        for (var phase : List.of(actual.before, actual.after)) {
            for (var line : phase) {
                hash.update((line.speaker() + "\t" + line.text() + "\n").getBytes(StandardCharsets.UTF_8));
            }
            hash.update((byte) 0);
        }
        return HexFormat.of().formatHex(hash.digest());
    }

    private static void report(Transcript actual) throws Exception {
        System.out.printf("F27 route=%s battle=%d before=%d after=%d sha256=%s%n", actual.route.id(),
            actual.battle, actual.before.size(), actual.after.size(), digest(actual));
    }

    @Test void fourJourneysRespectSourcesAndReverseTheClueOrderAfterBattle() throws Exception {
        var bundle = StoryContentBundle.load((Path) null);
        var common = run(bundle, NONE, "none");
        checkCommon(common);
        report(common);
        for (var route : List.of(DOCK, PHARMACY, BOTH)) {
            var actual = run(bundle, route, route.id());
            compare(common, actual);
            report(actual);
        }
    }

    private void reject(StoryContentBundle bundle, Transcript common, Route route, String location)
        throws Exception {
        // Finish the entire mutated journey before expecting a comparison failure.
        var actual = run(bundle, route, "changed-" + route.id());
        var error = assertThrows(AssertionError.class, () -> compare(common, actual));
        assertTrue(error.getMessage().startsWith(location + " "), error::getMessage);
        System.out.println("F27 rejected=" + location);
    }

    @Test void isolatedRoutesExposePrematureMissingAndMisattributedLines() throws Exception {
        var common = run(StoryContentBundle.load((Path) null), NONE, "reference");
        checkCommon(common);
        var pack = root.resolve("changed");
        StoryContentBundle.exportBundled(pack);
        var path = pack.resolve("content/chapter-01-map-content.properties");
        String prefix = "map.M05.event.warehouse_battle_";
        String missing = prefix + "pharmacy.action.45.";
        // Separate branches in one disposable pack. A wait preserves the remaining action numbers.
        String data = Files.readString(path).replace("\r\n", "\n");
        String altered = data.replace(prefix + "none.action.10.text=昨夜渡口有人受了伤。两位可曾见过？",
                prefix + "none.action.10.text=" + PHARMACY_QUESTIONS.getFirst().text())
            .replace(missing + "type=SAY\n" + missing + "speaker=沈舟\n" + missing + "text=药铺老板记得一个手掌受伤的人。",
                missing + "type=WAIT\n" + missing + "seconds=0.1")
            .replace(prefix + "both.action.51.speaker=柳清禾", prefix + "both.action.51.speaker=沈舟");
        Files.writeString(path, altered);
        var bundle = StoryContentBundle.load(pack);
        reject(bundle, common, NONE, "none before line 10");
        reject(bundle, common, PHARMACY, "pharmacy after line 22");
        reject(bundle, common, BOTH, "both after line 24");
    }

    @Test void composedOpeningRunsOnAllFourRoutesWithoutChangingTheOriginalTranscript() throws Exception {
        var editor = new StoryCompose(null, StoryComposeTest.layout());
        var output = editor.expand(StoryComposeTest.insert(editor.draft()), root);
        var layout = Files.readAllLines(output.resolve("result.segments"));
        assertEquals(4, layout.stream().filter(s -> s.contains("opening=10 ")).count());
        assertTrue(Files.readString(output.resolve("review.txt")).contains("M05/warehouse_battle_both#10"));
        var pack = output.resolve("pack");
        var bundle = StoryContentBundle.load(pack);
        assertTrue(StorySegments.compare(StoryIndex.from(bundle), layout).isEmpty());

        // F27 frozen observations, not reread from either the draft or the generated pack.
        var expected = java.util.Map.of(
            NONE, "6cb74d0e152727b79634827b5fa98248c26a316f6a737baeb0942c425c0cbb7d",
            DOCK, "2daacb3a64f3a6211878b0af0d3ca69a230ceb41506236b718a2a702fd99c2e0",
            PHARMACY, "d4368390eb0d5aff73ad324d8b4b3302afe743445d77e20fbf1198aa1d3a7c92",
            BOTH, "d00071cca224ca2d6f0e8376bdc019e4284a7ab831810d10f239269697b6de9f");
        var common = run(StoryContentBundle.load((Path) null), NONE, "reference");
        checkCommon(common);
        for (var route : List.of(NONE, DOCK, PHARMACY, BOTH)) {
            var actual = run(bundle, route, "edited-" + route.id());
            int battle = 20 + (route.dock() ? 4 : 0) + (route.pharmacy() ? 4 : 0);
            assertEquals(battle, actual.battle);
            assertEquals(new Line("沈舟", "等一下。"), actual.before.remove(9));
            assertEquals(expected.get(route), digest(actual), route.id());
            compare(common, actual);
        }
    }
}
