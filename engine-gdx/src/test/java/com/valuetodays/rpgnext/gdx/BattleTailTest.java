package com.valuetodays.rpgnext.gdx;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.badlogic.gdx.utils.JsonWriter;
import com.valuetodays.rpgnext.core.content.GameSession;
import com.valuetodays.rpgnext.core.event.EventDefinition.CommitFlags;
import com.valuetodays.rpgnext.core.event.EventDefinition.ConfirmChoice;
import com.valuetodays.rpgnext.core.event.EventDefinition.Repeat;
import com.valuetodays.rpgnext.core.event.EventDefinition.StartBattle;
import com.valuetodays.rpgnext.core.event.EventScheduler.State;
import com.valuetodays.rpgnext.core.event.GameProgress.EventKey;
import com.valuetodays.rpgnext.core.event.RuntimeCoordinator;
import com.valuetodays.rpgnext.gdx.ChapterOnePlaythroughTest.Playthrough;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;

/** Characterize the settlement boundary. Duplicate credits in the probes are a risk, not a gameplay requirement. */
class BattleTailTest {
    private static final String TREE = "kite_tree";
    private static final EventKey KEY = new EventKey("M04", TREE);
    private static final String FLAG = "paper_kite_taken";
    private static final String PREFIX = "map.M04.event.kite_tree.";
    private enum Tail { NORMAL, CANCEL, REJECT }
    @TempDir Path root;

    @Test
    void formalInventorySeparatesBattlePayoutsFromLaterQuestAwards() throws Exception {
        var bundle = StoryContentBundle.load((Path) null);
        var inventory = new TreeMap<String, String>();
        for (var node : StoryIndex.from(bundle).nodes().values()) {
            var actions = node.event().actions();
            for (int i = 0; i < actions.size(); i++) {
                if (!(actions.get(i) instanceof StartBattle battle)) {
                    continue;
                }
                assertEquals(Repeat.ONCE, node.event().repeat());
                var tail = actions.subList(i + 1, actions.size());
                assertFalse(tail.stream().anyMatch(ConfirmChoice.class::isInstance));
                var commit = assertInstanceOf(CommitFlags.class, tail.getLast());
                var encounter = bundle.base().battle().encounter(battle.encounterId());
                assertEquals(0, encounter.silver());
                assertTrue(bundle.base().inventory().drops(battle.encounterId()).isEmpty());
                String flag = node.key().equals("M04/kite_tree") ? FLAG : "warehouse_resolved";
                assertEquals(Boolean.TRUE, commit.updates().get(flag));
                String row = battle.encounterId() + "/" + (i + 1) + "/" + actions.size() + "/" + encounter.experience();
                assertNull(inventory.put(node.key(), row));
            }
        }
        assertEquals(Map.of("M04/kite_tree", "kite_robbery/14/23/0",
            "M05/warehouse_battle_both", "chapter_hired/27/86/12",
            "M05/warehouse_battle_dock", "chapter_hired/23/80/12",
            "M05/warehouse_battle_pharmacy", "chapter_hired/23/80/12",
            "M05/warehouse_battle_none", "chapter_hired/19/74/12"), inventory);
        System.out.println("F24_FORMAL " + inventory);
    }

    private StoryContentBundle probe(Tail tail) throws Exception {
        Path dir = root.resolve("isolated");
        StoryContentBundle.exportBundled(dir);
        Path rules = dir.resolve("content/encounters.json");
        var reader = new JsonReader();
        var json = reader.parse(Files.readString(rules));
        JsonValue kite = null;
        // Encounters are an array. Select by stable ID, independently of array order.
        for (var entry : json.require("encounters")) {
            if ("kite_robbery".equals(entry.getString("id"))) {
                kite = entry;
                break;
            }
        }
        assertNotNull(kite);
        kite.remove("experience");
        kite.addChild("experience", new JsonValue(20L));
        kite.remove("silver");
        kite.addChild("silver", new JsonValue(7L));
        kite.require("drops").addChild("herb", new JsonValue(2L));
        Files.writeString(rules, json.toJson(JsonWriter.OutputType.json));

        Path chapter = dir.resolve("content/chapter-01-map-content.properties");
        String source = Files.readString(chapter);
        String last = PREFIX + "action.23.";
        String changed = switch (tail) {
            case NORMAL -> source;
            case CANCEL -> source.replace(last, PREFIX + "action.24.")
                .replace(PREFIX + "actions=23", PREFIX + "actions=24\n" + last + "type=CONFIRM\n"
                    + last + "prompt=确认取下纸鸢吗？");
            case REJECT -> source.replace(last + "expected=", last + "expected=investigation_open:false;");
        };
        if (tail != Tail.NORMAL) {
            assertNotEquals(source, changed);
            Files.writeString(chapter, changed);
        }
        return StoryContentBundle.load(dir);
    }

    private record Rewards(long heroXp, long allyXp, long silver, int herbs) {
        static Rewards read(GameSession game) {
            return new Rewards(game.experience(), game.characterByIdentity("char_b").orElseThrow().experience(),
                game.silver(), game.bag().count("herb"));
        }

        Rewards credited() {
            return new Rewards(heroXp + 20, allyXp + 20, silver + 7, herbs + 2);
        }
    }

    private static void progress(GameSession game, boolean complete) {
        var progress = game.runtime().progress();
        assertTrue(progress.flag("investigation_open"));
        assertTrue(progress.flag("paper_kite_requested"));
        assertEquals(complete, progress.flag(FLAG));
        assertEquals(complete, progress.completedOnce().contains(KEY));
        assertEquals("char_a", game.mapLeaderIdentity().orElseThrow());
    }

    private static void win(Playthrough p, Rewards before) {
        var game = p.game;
        progress(game, false);
        p.interactRegion(TREE);
        p.expectEvent(TREE);
        p.drain();
        assertEquals(GameSession.Mode.BATTLE, game.mode());
        assertEquals("kite_robbery", game.runtime().battleRequest().encounterId());
        p.resolveFight(true);
        assertEquals(before, Rewards.read(game));
        assertFalse(game.canSave());
        game.acknowledgeBattle();
        assertThrows(IllegalStateException.class, game::acknowledgeBattle);
        assertEquals(before.credited(), Rewards.read(game));
        p.expectEvent(TREE);
        assertNotNull(game.runtime().dialogue());
        progress(game, false);
        assertThrows(IllegalStateException.class, game::snapshot);
    }

    private static void settle(Playthrough p, State expected, Rewards rewards) {
        var game = p.game;
        p.drain(runtime -> {
            if (expected == State.CANCELLED && runtime.choicePrompt() != null) {
                assertFalse(game.canSave());
                p.update(0, new RuntimeCoordinator.Input(null, null, false, false, List.of(), true));
            }
        });
        var trace = game.runtime().history().stream().filter(t -> TREE.equals(t.eventId())).toList().getLast();
        assertEquals(expected, trace.state(), trace::detail);
        if (expected == State.FAILED) {
            assertTrue(trace.detail().contains("Story transition guard rejected: investigation_open"), trace::detail);
        }
        assertEquals(rewards, Rewards.read(game));
        progress(game, expected == State.COMPLETED);
        assertTrue(game.canSave());
        assertTrue(game.snapshot().leaderScopes().isEmpty());
        assertFalse(game.runtime().movement().positions().containsKey("kite_thug"));
        assertFalse(game.runtime().movement().positions().containsKey("liuqinghe"));
        System.out.println("F24_TAIL " + expected + " " + rewards + " once="
            + game.runtime().progress().completedOnce().contains(KEY) + " flag=" + game.runtime().progress().flag(FLAG));
    }

    private void exercise(Tail tail, State first) throws Exception {
        var p = new Playthrough(probe(tail));
        p.openInvestigation();
        p.door("exit_to_m01", "M01", "from_pharmacy");
        p.talkActor("kite_child", "kite_child_request");
        p.door("east_exit", "M04", "player");
        var start = Rewards.read(p.game);
        System.out.println("F24_START " + tail + " " + start);
        win(p, start);
        settle(p, first, start.credited());
        p.roundTrip(root.resolve("after-first.sav"));
        progress(p.game, first == State.COMPLETED);
        assertEquals(start.credited(), Rewards.read(p.game));
        if (first != State.COMPLETED) {
            win(p, start.credited());
            settle(p, tail == Tail.REJECT ? State.FAILED : State.COMPLETED, start.credited().credited());
            p.roundTrip(root.resolve("after-reentry.sav"));
            progress(p.game, tail != Tail.REJECT);
            assertEquals(start.credited().credited(), Rewards.read(p.game));
        }
        if (tail != Tail.REJECT) {
            var saved = Rewards.read(p.game);
            p.interactRegion(TREE);
            p.drain();
            assertEquals(GameSession.Mode.EXPLORING, p.game.mode());
            assertTrue(p.game.runtime().history().stream().noneMatch(t -> TREE.equals(t.eventId())));
            assertEquals(saved, Rewards.read(p.game));
            progress(p.game, true);
        }
    }

    @Test
    void normalCompletionStopsReentryAfterReload() throws Exception {
        exercise(Tail.NORMAL, State.COMPLETED);
    }

    @Test
    void cancelledConfirmationLeavesRewardsButNoOnceReceiptAcrossReload() throws Exception {
        exercise(Tail.CANCEL, State.CANCELLED);
    }

    @Test
    void rejectedGuardCanRepeatAfterReload() throws Exception {
        exercise(Tail.REJECT, State.FAILED);
    }

    @Test
    void sameSessionReplayDistinguishesReentryFromRepeatedAcknowledgement() throws Exception {
        var sample = StoryReplay.sample();
        int trigger = sample.indexOf("region kite_tree kite_tree");
        assertTrue(trigger > 0);
        var steps = new ArrayList<>(sample.subList(0, trigger));
        for (String choice : List.of("cancel", "confirm")) {
            steps.addAll(List.of("region kite_tree kite_tree", "drain", "battle kite_robbery",
                "battleDelta REWARD xp/char_a 20", "battleDelta REWARD xp/char_b 20",
                "battleDelta REWARD silver 7", "battleDelta REWARD bag/herb 2", "choose " + choice, "drain",
                "flag paper_kite_taken " + choice.equals("confirm")));
        }
        steps.addAll(List.of("complete kite_tree", "saveReload", "flag paper_kite_taken true"));
        StoryReplay.run("tail-reentry.story", steps, root, probe(Tail.CANCEL));
    }
}
