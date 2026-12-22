package com.valuetodays.rpgnext.core.content;

import com.valuetodays.rpgnext.core.TilePosition;
import com.valuetodays.rpgnext.core.character.CharacterState;
import com.valuetodays.rpgnext.core.event.EventCatalog;
import com.valuetodays.rpgnext.core.event.EventDefinition;
import com.valuetodays.rpgnext.core.event.EventMap;
import com.valuetodays.rpgnext.core.event.EventScheduler;
import com.valuetodays.rpgnext.core.event.GameProgress.EventKey;
import com.valuetodays.rpgnext.core.event.RuntimeCoordinator;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

import static com.valuetodays.rpgnext.core.GridMovement.Direction.*;
import static org.junit.jupiter.api.Assertions.*;

class MapLeaderEventTest {
    private static final String EVENT = "map.village.event.briefing.";
    private static final EventKey BRIEFING = new EventKey("village", "briefing");
    private static final String BRIEFED = "type=SET_FLAG\nflag=briefed\nvalue=true";

    private static String fixture(String lock, String... actions) throws Exception {
        String source;
        try (var stream = ContentLoader.class.getResourceAsStream("/content/prologue.properties")) {
            assertNotNull(stream);
            source = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        }
        int start = source.indexOf(EVENT + "lock=");
        int end = source.indexOf("map.village.event.gate_closed.triggers=", start);
        assertTrue(start >= 0 && end > start);
        var configured = new StringBuilder(EVENT).append("lock=").append(lock).append('\n')
            .append(EVENT).append("actions=").append(actions.length).append('\n');
        for (int i = 0; i < actions.length; i++) {
            for (String line : actions[i].split("\n")) {
                configured.append(EVENT).append("action.").append(i + 1).append('.').append(line).append('\n');
            }
        }
        return source.substring(0, start) + configured + source.substring(end);
    }

    private static GameSession game(String source) throws Exception {
        var game = new GameSession(ContentLoader.load(new StringReader(source)), bound -> 0);
        game.newGame();
        game.update(.2, new RuntimeCoordinator.Input(RIGHT, null, false, false, List.of()));
        return game;
    }

    private static String set(String scope, String target) {
        return "type=SET_MAP_LEADER\nscope=" + scope + "\ntarget=" + target;
    }

    private static String restore(String scope) {
        return "type=RESTORE_MAP_LEADER\nscope=" + scope;
    }

    private static String say(String text) {
        return "type=SAY\nspeaker=演练\ntext=" + text;
    }

    private static void interact(GameSession game) {
        game.update(0, new RuntimeCoordinator.Input(null, null, true, false, List.of()));
    }

    private static void confirm(GameSession game) {
        game.update(0, new RuntimeCoordinator.Input(null, null, false, true, List.of()));
    }

    @Test void configuredActionsSwitchDuringDialogueAndRestoreWithoutChangingPartyOrResources() throws Exception {
        var game = game(fixture("ALL", "type=SET_FLAG\nflag=healer_joined\nvalue=true",
            set("collect", "char_b"), say("第一段"), set("main", "char_a"), say("第二段"),
            restore("main"), say("第三段"), restore("collect"), BRIEFED));
        var bag = game.bag();
        var position = game.runtime().movement().position("player");
        interact(game);
        assertEquals("char_b", game.mapLeaderIdentity().orElseThrow());
        assertEquals("第一段", game.runtime().dialogue().text());
        assertFalse(game.canSave());
        assertThrows(IllegalStateException.class, game::snapshot);
        assertEquals(List.of("char_a", "char_b"), game.party().stream().map(c -> c.growth().id()).toList());
        var characters = game.characters();
        confirm(game);
        assertEquals("char_a", game.mapLeaderIdentity().orElseThrow());
        assertEquals("第二段", game.runtime().dialogue().text());
        confirm(game);
        assertEquals("char_b", game.mapLeaderIdentity().orElseThrow());
        assertEquals("第三段", game.runtime().dialogue().text());
        confirm(game);
        assertEquals("char_a", game.mapLeaderIdentity().orElseThrow());
        assertNull(game.runtime().activeEvent());
        assertFalse(game.runtime().locked("player"));
        assertTrue(game.runtime().progress().completedOnce().contains(BRIEFING));
        assertTrue(game.runtime().progress().flag("briefed"));
        assertEquals(position, game.runtime().movement().position("player"));
        assertEquals(characters, game.characters());
        assertEquals(bag, game.bag());
        assertEquals(0, game.silver());
        assertTrue(game.canSave());
        assertEquals(2, game.runtime().history().stream()
            .filter(t -> "SET_MAP_LEADER".equals(t.actionType()) && t.outcome() == EventScheduler.Outcome.SUCCESS).count());
        assertEquals(2, game.runtime().history().stream()
            .filter(t -> "RESTORE_MAP_LEADER".equals(t.actionType()) && t.outcome() == EventScheduler.Outcome.SUCCESS).count());
    }

    @Test void knownButInactiveCharacterFailsWithoutReplacingScopeOrConsumingOnce() throws Exception {
        var game = game(fixture("ALL", set("keep", "char_b"), BRIEFED));
        game.assignMapLeader("keep", "char_a");
        interact(game);
        assertEquals("char_a", game.mapLeaderIdentity().orElseThrow());
        assertFalse(game.runtime().progress().flag("briefed"));
        assertFalse(game.runtime().progress().completedOnce().contains(BRIEFING));
        assertFalse(game.runtime().locked("player"));
        assertNull(game.runtime().activeEvent());
        assertEquals("人物不在队伍中", game.notice());
        assertTrue(game.runtime().history().stream().anyMatch(t -> "SET_MAP_LEADER".equals(t.actionType())
            && t.outcome() == EventScheduler.Outcome.FAILED));
        assertTrue(game.canSave());
        assertEquals(List.of(new GameSave.LeaderScope("keep", "char_a")), game.snapshot().leaderScopes());
        game.releaseMapLeader("keep");
        assertTrue(game.canSave());
        interact(game);
        assertFalse(game.runtime().progress().completedOnce().contains(BRIEFING));
    }

    @Test void liveSceneActorRejectsLeaderSwitchWithoutChangingOccupancy() throws Exception {
        var base = ContentLoader.load(new StringReader(fixture("ALL",
            "type=SET_FLAG\nflag=healer_joined\nvalue=true", set("collect", "char_b"), BRIEFED)));
        var chapter = new ChapterOneMapContent(base.title(), base.playerName(), base.initialMap(),
            base.catalog(), base.views()).withActorIdentities(Map.of("player", "char_a", "elder", "char_b"));
        var game = GameSession.forChapter(base, chapter, bound -> 0);
        game.newGame();
        game.update(.2, new RuntimeCoordinator.Input(RIGHT, null, false, false, List.of()));
        var positions = game.runtime().movement().positions();
        interact(game);
        assertEquals("char_a", game.mapLeaderIdentity().orElseThrow());
        assertTrue(game.isActiveIdentity("char_b"));
        assertEquals(positions, game.runtime().movement().positions());
        assertEquals("人物已在场景中", game.notice());
        assertFalse(game.runtime().progress().completedOnce().contains(BRIEFING));
        assertFalse(game.runtime().locked("player"));
        assertNull(game.runtime().activeEvent());
    }

    @Test void cancellationBeforeAssignmentDoesNotChangeState() throws Exception {
        var game = game(fixture("ALL", "type=CONFIRM\nprompt=继续？", set("collect", "char_a"), BRIEFED));
        interact(game);
        assertNotNull(game.runtime().choicePrompt());
        game.update(0, new RuntimeCoordinator.Input(null, null, false, false, List.of(), true));
        assertNull(game.runtime().activeEvent());
        assertFalse(game.runtime().progress().completedOnce().contains(BRIEFING));
        assertEquals("char_a", game.mapLeaderIdentity().orElseThrow());
        assertTrue(game.canSave());
    }

    private static final String JOIN = "type=SET_FLAG\nflag=healer_joined\nvalue=true";
    private static final String LEAVE = "type=SET_FLAG\nflag=healer_joined\nvalue=false";
    private static final String CHOICE = "type=CONFIRM\nprompt=继续？";

    private static void recruitFromSnapshot(GameSession game) {
        var saved = game.snapshot();
        var flags = new java.util.HashMap<>(saved.world().flags());
        flags.put("healer_joined", true);
        var characters = new java.util.HashMap<>(saved.characters());
        var companion = game.content().battle().companions().stream()
            .filter(member -> member.growth().id().equals("char_b")).findFirst().orElseThrow();
        characters.put("char_b", GameSave.Person.of(CharacterState.start(companion.growth(), companion.startingLevel())));
        var world = saved.world();
        game.restore(new GameSave(new RuntimeCoordinator.Snapshot(world.mapId(), world.positions(),
            world.facing(), flags, world.completedOnce(), world.completedPerLoad()),
            characters, saved.bag(), saved.silver()));
    }

    private static void cancel(GameSession game) {
        assertNotNull(game.runtime().choicePrompt());
        game.update(0, new RuntimeCoordinator.Input(null, null, false, false, List.of(), true));
        assertNull(game.runtime().activeEvent());
        assertFalse(game.runtime().locked("player"));
        assertFalse(game.runtime().progress().completedOnce().contains(BRIEFING));
    }

    @Test void cancelledEventRestoresOverwrittenAndReleasedScopesInOriginalOrder() throws Exception {
        var game = game(fixture("ALL", restore("collect"), set("main", "char_b"), CHOICE, BRIEFED));
        recruitFromSnapshot(game);
        game.assignMapLeader("collect", "char_b");
        game.assignMapLeader("main", "char_a");
        interact(game);
        game.update(0, RuntimeCoordinator.Input.NONE);
        assertEquals("char_b", game.mapLeaderIdentity().orElseThrow());
        cancel(game);
        assertEquals("char_a", game.mapLeaderIdentity().orElseThrow());
        game.releaseMapLeader("main");
        assertEquals("char_b", game.mapLeaderIdentity().orElseThrow());
        game.releaseMapLeader("collect");
        assertTrue(game.canSave());
    }

    @Test void failedEventRollsBackLeaderButRetainsCommittedMembership() throws Exception {
        var game = game(fixture("ALL", JOIN, set("collect", "char_b"), set("invalid", "char_d"), BRIEFED));
        interact(game);
        assertEquals("char_b", game.mapLeaderIdentity().orElseThrow());
        game.update(0, RuntimeCoordinator.Input.NONE);
        assertEquals("char_a", game.mapLeaderIdentity().orElseThrow());
        assertTrue(game.isActiveIdentity("char_b"));
        assertFalse(game.runtime().progress().flag("briefed"));
        assertFalse(game.runtime().progress().completedOnce().contains(BRIEFING));
        assertFalse(game.runtime().locked("player"));
        assertTrue(game.canSave());
    }

    @Test void cancelledEventCannotResurrectScopeOfMemberWhoLeftAndRejoined() throws Exception {
        var game = game(fixture("ALL", set("main", "char_a"), LEAVE, JOIN, CHOICE, BRIEFED));
        recruitFromSnapshot(game);
        game.assignMapLeader("collect", "char_b");
        interact(game);
        cancel(game);
        assertTrue(game.isActiveIdentity("char_b"));
        assertEquals("char_a", game.mapLeaderIdentity().orElseThrow());
        assertTrue(game.canSave());
    }

    private static GameSession temporaryActorScene() throws Exception {
        // The frozen prototype properties parser does not support SCENE_ONLY.
        // Compose the chapter map model used by the production loader instead.
        var base = ContentLoader.load(new StringReader(fixture("ALL", set("main", "char_a"), CHOICE, BRIEFED)));
        var maps = new java.util.HashMap<>(base.catalog().maps());
        var village = maps.get("village");
        var events = village.events().stream().map(event -> {
            if (!event.id().equals("briefing")) {
                return event;
            }
            var actions = new java.util.ArrayList<>(event.actions());
            actions.add(1, new EventDefinition.SpawnActor("merchant", new TilePosition(2, 4), DOWN));
            actions.add(3, new EventDefinition.DespawnActor("merchant"));
            return new EventDefinition(event.id(), event.triggers(), event.conditions(), actions,
                event.eligibility(), event.repeat(), event.priority(), event.lockScope());
        }).toList();
        maps.put("village", new EventMap(village.id(), village.collision(), village.defaultSpawn(),
            village.npcSpawns(), village.regions(), events, Map.of(), java.util.Set.of("merchant")));
        var chapter = new ChapterOneMapContent(base.title(), base.playerName(), base.initialMap(),
            new EventCatalog(maps), base.views()).withActorIdentities(
                Map.of("player", "char_a", "merchant", "char_b", "healer", "char_b"));
        var game = GameSession.forChapter(base, chapter, bound -> 0);
        game.newGame();
        game.update(.2, new RuntimeCoordinator.Input(RIGHT, null, false, false, List.of()));
        recruitFromSnapshot(game);
        game.assignMapLeader("collect", "char_b");
        interact(game);
        assertEquals("char_a", game.mapLeaderIdentity().orElseThrow());
        assertTrue(game.runtime().movement().positions().containsKey("merchant"));
        return game;
    }

    @Test void cancelledEventRestoresLeaderBeforeRemovingMatchingTemporaryActor() throws Exception {
        var game = temporaryActorScene();
        cancel(game);
        assertEquals("char_b", game.mapLeaderIdentity().orElseThrow());
        assertFalse(game.runtime().movement().positions().containsKey("merchant"));
        assertTrue(game.runtime().canRepresentLeader("char_b"));
        assertTrue(game.runtime().canSnapshot());
    }

    @Test void interruptedEventRestoresLeaderBeforePublishingDiagnosticDestination() throws Exception {
        var game = temporaryActorScene();
        game.runtime().resetMap("trail", new TilePosition(2, 2));
        assertEquals("char_b", game.mapLeaderIdentity().orElseThrow());
        assertEquals("trail", game.runtime().map().id());
        assertFalse(game.runtime().movement().positions().containsKey("healer"));
        assertTrue(game.runtime().canRepresentLeader("char_b"));
        assertFalse(game.runtime().progress().completedOnce().contains(BRIEFING));
        assertTrue(game.runtime().canSnapshot());
    }

    @Test void savedLeaderDeterminesOccupancyAndMalformedStateCannotReplaceSession() throws Exception {
        var game = temporaryActorScene();
        game.runtime().resetMap("trail", new TilePosition(2, 2));
        var saved = game.snapshot();
        assertEquals(List.of(new GameSave.LeaderScope("collect", "char_b")), saved.leaderScopes());
        assertFalse(saved.world().positions().containsKey("healer"));
        game.newGame();
        game.restore(saved);
        assertEquals(saved, game.snapshot());
        assertEquals("char_b", game.mapLeaderIdentity().orElseThrow());

        var world = saved.world();
        var positions = new java.util.HashMap<>(world.positions());
        var facing = new java.util.HashMap<>(world.facing());
        positions.put("healer", game.runtime().map().npcSpawns().get("healer"));
        facing.put("healer", DOWN);
        var duplicate = new RuntimeCoordinator.Snapshot(world.mapId(), positions, facing, world.flags(),
            world.completedOnce(), world.completedPerLoad());
        assertThrows(IllegalArgumentException.class, () -> game.restore(new GameSave(duplicate,
            saved.characters(), saved.bag(), saved.silver(), saved.leaderScopes())));
        assertEquals(saved, game.snapshot());

        var flags = new java.util.HashMap<>(world.flags());
        flags.put("healer_joined", false);
        var inactive = new RuntimeCoordinator.Snapshot(world.mapId(), world.positions(), world.facing(), flags,
            world.completedOnce(), world.completedPerLoad());
        assertThrows(IllegalArgumentException.class, () -> game.restore(new GameSave(inactive,
            saved.characters(), saved.bag(), saved.silver(), saved.leaderScopes())));
        assertEquals(saved, game.snapshot());

        flags.put("healer_joined", true);
        flags.put("story_finished", true);
        var ended = new RuntimeCoordinator.Snapshot(world.mapId(), world.positions(), world.facing(), flags,
            world.completedOnce(), world.completedPerLoad());
        assertThrows(IllegalArgumentException.class, () -> game.restore(new GameSave(ended,
            saved.characters(), saved.bag(), saved.silver(), saved.leaderScopes())));
        assertEquals(saved, game.snapshot());
    }

    @Test void completedScopeSurvivesNormalTransferAndChapterEndingClearsAllScopes() throws Exception {
        var game = game(fixture("ALL", JOIN, set("collect", "char_b"), BRIEFED));
        interact(game);
        assertTrue(game.runtime().progress().completedOnce().contains(BRIEFING));
        assertEquals("char_b", game.mapLeaderIdentity().orElseThrow());
        game.update(0, RuntimeCoordinator.Input.NONE);
        game.update(.2, new RuntimeCoordinator.Input(UP, null, false, false, List.of()));
        for (int i = 0; i < 4; i++) {
            game.update(.2, new RuntimeCoordinator.Input(RIGHT, null, false, false, List.of()));
        }
        game.update(.2, new RuntimeCoordinator.Input(DOWN, null, false, false, List.of()));
        assertEquals("trail", game.runtime().map().id());
        assertEquals("char_b", game.mapLeaderIdentity().orElseThrow());
        assertTrue(game.canSave());
        var travel = game.snapshot();
        assertEquals(List.of(new GameSave.LeaderScope("collect", "char_b")), travel.leaderScopes());
        game.newGame();
        game.restore(travel);
        assertEquals(travel, game.snapshot());
        assertEquals("char_b", game.mapLeaderIdentity().orElseThrow());

        var ending = game(fixture("ALL", JOIN, set("collect", "char_b"),
            "type=SET_FLAG\nflag=story_finished\nvalue=true", BRIEFED));
        interact(ending);
        assertFalse(ending.canSave()); // chapter boundary has not cleared scopes yet
        ending.update(0, RuntimeCoordinator.Input.NONE);
        assertEquals(GameSession.Mode.ENDING, ending.mode());
        assertEquals("char_a", ending.mapLeaderIdentity().orElseThrow());
        assertTrue(ending.canSave());
        assertTrue(ending.snapshot().leaderScopes().isEmpty());
        ending.leaveEnding();
        assertTrue(ending.mapLeaderIdentity().isEmpty());
        ending.newGame();
        assertEquals("char_a", ending.mapLeaderIdentity().orElseThrow());
    }

    @Test void illegalReferencesParametersAndLocksAreRejectedAtLoadTime() throws Exception {
        for (String action : List.of(set("collect", "char_missing"), set("collect", "player"),
            set("collect", "PARTY"), set("bad scope", "char_a"),
            "type=SET_MAP_LEADER\ntarget=char_a", "type=RESTORE_MAP_LEADER",
            restore(""), set("collect", "char_a") + "\nextra=value")) {
            var source = fixture("ALL", action, BRIEFED);
            assertThrows(IllegalArgumentException.class, () -> ContentLoader.load(new StringReader(source)), action);
        }
        for (String action : List.of(set("collect", "char_a"), restore("collect"))) {
            var source = fixture("PARTICIPANTS", action, BRIEFED);
            assertThrows(IllegalArgumentException.class, () -> ContentLoader.load(new StringReader(source)));
        }
    }
}


