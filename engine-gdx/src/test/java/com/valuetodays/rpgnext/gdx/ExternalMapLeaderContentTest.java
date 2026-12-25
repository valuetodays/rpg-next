package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.content.GameSave.LeaderScope;
import com.valuetodays.rpgnext.core.content.GameSession;
import com.valuetodays.rpgnext.core.event.GameProgress.EventKey;
import com.valuetodays.rpgnext.core.event.RuntimeCoordinator;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;

/** Real external chapter, classified rules and art files; no synthetic roster or map snapshots. */
class ExternalMapLeaderContentTest {
    private static final String FIXTURE = "/fixtures/f02-08/";
    private static final LeaderScope COLLECT = new LeaderScope("fixture.collect", "char_z");
    private static final LeaderScope OVERLAY = new LeaderScope("fixture.overlay", "char_d");
    @TempDir Path directory;

    @Test void newExternalCompanionCanLeadAcrossEventsMapsBattleAndDiskSaves() throws Exception {
        var bundle = fixture();
        var p = new ChapterOnePlaythroughTest.Playthrough(bundle);

        leader(p, "char_a");
        assertFalse(p.game.characters().containsKey("char_z"));
        assertFalse(p.game.runtime().movement().positions().containsKey("kite_child"));

        p.interactActor("net_mender");
        p.expectEvent("fixture_leader_join");
        var start = p.player();
        var facing = p.game.runtime().facing("player");
        var bag = p.game.bag();
        long silver = p.game.silver();
        settle(p);
        leader(p, "char_z", COLLECT);
        assertEquals(new MapLeaderAppearance("char_z", "外置演练伙伴"),
            MapLeaderAppearance.resolve(bundle.art(), p.game));
        assertEquals(start, p.player());
        assertEquals(facing, p.game.runtime().facing("player"));
        assertEquals(bag, p.game.bag());
        assertEquals(silver, p.game.silver());
        assertEquals(List.of("char_a", "char_z"), party(p));

        talk(p, "merchant", "fixture_leader_overlay");
        leader(p, "char_d", COLLECT, OVERLAY);
        var roster = party(p);
        assertEquals(List.of("char_a", "char_d", "char_z"), roster);
        var members = p.game.characters();

        // Cancellation must undo both a non-LIFO restore and a same-scope replacement.
        p.interactActor("porter");
        p.expectEvent("fixture_leader_cancel");
        for (int i = 0; i < 32 && p.game.runtime().choicePrompt() == null; i++) {
            advance(p);
        }
        assertNotNull(p.game.runtime().choicePrompt());
        assertEquals("char_z", p.game.mapLeaderIdentity().orElseThrow());
        assertFalse(p.game.canSave());
        p.game.update(0, new RuntimeCoordinator.Input(null, null, false, false, List.of(), true));
        settle(p);
        leader(p, "char_d", COLLECT, OVERLAY);
        assertFalse(p.game.runtime().progress().completedOnce().contains(
            new EventKey("M01", "fixture_leader_cancel")));
        assertEquals(members, p.game.characters());

        p.door("inn_door", "M02", "player");
        leader(p, "char_d", COLLECT, OVERLAY);
        p.roundTrip(directory.resolve("two-scopes.sav"));
        leader(p, "char_d", COLLECT, OVERLAY);
        assertEquals(members, p.game.characters());

        p.interactActor("innkeeper");
        p.expectEvent("fixture_leader_battle");
        assertEquals(GameSession.Mode.BATTLE, p.game.mode());
        assertEquals("char_d", p.game.mapLeaderIdentity().orElseThrow());
        assertFalse(p.game.canSave());
        assertEquals(roster, party(p));
        assertEquals(roster, p.game.battle().awaitingCommands());
        p.fight(true);
        settle(p);
        leader(p, "char_d", COLLECT, OVERLAY);
        assertEquals(roster, party(p));
        p.door("exit_to_m01", "M01", "from_inn");

        talk(p, "equipment_vendor", "fixture_leader_release_old");
        leader(p, "char_d", OVERLAY);
        talk(p, "aunt", "fixture_leader_leave");
        leader(p, "char_a");
        assertFalse(p.game.isActiveIdentity("char_d"));
        assertTrue(p.game.characters().containsKey("char_d"));

        talk(p, "zhou", "fixture_leader_show");
        leader(p, "char_z", COLLECT);
        assertEquals(roster, party(p));
        assertTrue(p.game.runtime().progress().flag("fixture_leader_show_actor"));
        assertFalse(p.game.runtime().movement().positions().containsKey("kite_child"));
        p.roundTrip(directory.resolve("suppressed-actor.sav"));
        leader(p, "char_z", COLLECT);
        assertFalse(p.game.runtime().movement().positions().containsKey("kite_child"));

        talk(p, "merchant", "fixture_leader_release");
        leader(p, "char_a");
        assertTrue(p.game.runtime().movement().positions().containsKey("kite_child"));
        for (int i = 0; i < 2; i++) {
            talk(p, "net_mender", "fixture_leader_conflict");
            leader(p, "char_a");
            assertTrue(p.game.runtime().movement().positions().containsKey("kite_child"));
            assertFalse(p.game.runtime().progress().flag("fixture_leader_unreachable"));
            assertFalse(p.game.runtime().progress().completedOnce().contains(
                new EventKey("M01", "fixture_leader_conflict")));
        }
        p.roundTrip(directory.resolve("restored-actor.sav"));
        leader(p, "char_a");
        assertEquals(roster, party(p));
    }

    @Test void fixtureNeverChangesBundledContent() throws Exception {
        var external = fixture();
        assertTrue(external.base().battle().companions().stream()
            .anyMatch(companion -> companion.growth().id().equals("char_z")));
        var bundled = StoryContentBundle.load((Path) null);
        assertFalse(bundled.base().battle().companions().stream()
            .anyMatch(companion -> companion.growth().id().equals("char_z")));
        assertTrue(bundled.chapter().catalog().map("M01").events().stream()
            .noneMatch(event -> event.id().startsWith("fixture_leader_")));
        var p = new ChapterOnePlaythroughTest.Playthrough(bundled);
        assertEquals(List.of("char_a"), party(p));
        assertTrue(p.game.runtime().movement().positions().containsKey("kite_child"));
        leader(p, "char_a");
    }

    private StoryContentBundle fixture() throws Exception {
        Path source = directory.resolve("external-leader");
        // This external event fixture addresses the historical M01 shopkeeper.
        HistoricalV19.export(source);
        var manifest = StoryContentBundle.load(source).manifest();
        Path growth = source.resolve(manifest.rules().get("growth"));
        String json = Files.readString(growth);
        int close = json.lastIndexOf(']');
        assertTrue(close >= 0);
        Files.writeString(growth, json.substring(0, close) + "," + resource("companion.json") + json.substring(close));

        Path art = source.resolve(manifest.art());
        String artText = Files.readString(art);
        String oldRole = "actor.kite_child=CHILD";
        assertTrue(artText.lines().anyMatch(oldRole::equals));
        artText = String.join("\n", artText.lines().filter(line -> !line.equals(oldRole)).toList());
        Files.writeString(art, artText + "\n" + resource("art.properties"));

        Path chapter = source.resolve(manifest.chapter());
        String original = Files.readString(chapter);
        String events = resource("events.properties");
        for (String map : List.of("M01", "M02")) {
            String prefix = "map." + map + ".event.";
            var ids = events.lines().filter(line -> line.startsWith(prefix) && line.contains(".triggers="))
                .map(line -> line.substring(prefix.length(), line.indexOf(".triggers="))).toList();
            assertFalse(ids.isEmpty());
            String list = original.lines().filter(line -> line.startsWith("map." + map + ".events="))
                .findFirst().orElseThrow();
            original = original.replace(list, list + "," + String.join(",", ids));
        }
        Files.writeString(chapter, original.stripTrailing() + "\n" + events);
        return StoryContentBundle.load(source);
    }

    private static String resource(String name) throws Exception {
        try (var stream = ExternalMapLeaderContentTest.class.getResourceAsStream(FIXTURE + name)) {
            assertNotNull(stream, name);
            return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static List<String> party(ChapterOnePlaythroughTest.Playthrough p) {
        return p.game.party().stream().map(member -> member.growth().id()).toList();
    }

    private static void leader(ChapterOnePlaythroughTest.Playthrough p, String identity, LeaderScope... scopes) {
        assertTrue(p.game.canSave(), "Expected a stable event boundary");
        assertEquals(identity, p.game.mapLeaderIdentity().orElseThrow());
        assertEquals(List.of(scopes), p.game.snapshot().leaderScopes());
        assertFalse(p.game.runtime().locked("player"));
    }

    private static void talk(ChapterOnePlaythroughTest.Playthrough p, String actor, String event) {
        p.interactActor(actor);
        p.expectEvent(event);
        settle(p);
    }

    private static void advance(ChapterOnePlaythroughTest.Playthrough p) {
        boolean confirm = p.game.runtime().dialogue() != null;
        p.game.update(0.01, new RuntimeCoordinator.Input(null, null, false, confirm, List.of()));
    }

    private static void settle(ChapterOnePlaythroughTest.Playthrough p) {
        for (int i = 0; i < 64 && !p.game.canSave(); i++) {
            assertEquals(GameSession.Mode.EXPLORING, p.game.mode());
            assertNull(p.game.runtime().choicePrompt(), "Unexpected confirmation");
            advance(p);
        }
        assertTrue(p.game.canSave(), () -> "Fixture did not settle: " + p.game.runtime().history());
    }
}
